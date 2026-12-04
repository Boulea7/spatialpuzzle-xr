package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import kotlin.math.abs

/**
 * MR 检测平面的分类（WP9 纯 Kotlin 内核，SPEC §2.4/§5.6）。
 *
 * 真机 PlaneTracking 运行时（deferred Stage 包）把系统检测到的平面
 * （锚点 id、边界多边形、面积、中心、法向）映射为 [PlaneCandidate]；
 * 本文件只做分类、打分与默认选择，不依赖 Android/Spatial SDK，JVM 可测。
 */
enum class PlaneKind {
    /** 水平桌面：法向朝上且中心高度在 0.6–1.1 m（MR 主路径，优先）。 */
    DESK_HORIZONTAL,

    /** 其他水平平面（架子/台面等）：法向朝上但高度不在桌面区间。 */
    OTHER_HORIZONTAL,

    /** 垂直墙面：法向近似水平且中心高度在 0.8–1.8 m。 */
    WALL_VERTICAL,

    /** 面积不足、倾斜或高度不合规：不可作为棋盘锚定平面。 */
    UNKNOWN,
}

/**
 * 一个候选平面（米制跟踪空间坐标）。
 *
 * @param id 跟踪运行时的平面/锚点 id（选择 tie-break 与恢复匹配用）。
 * @param kind 分类结果（通常由 [PlaneSelector.classify] 得出，测试可直接构造）。
 * @param areaM2 多边形面积（平方米）。
 * @param center 多边形中心（米）。
 * @param heightM 平面中心的世界 Y 高度（米），与 [Vec3.y] 同源，单独暴露便于规则断言。
 * @param polygon 有序边界顶点（米）；供 vendored 有界求交构造 PlanePatch。
 */
data class PlaneCandidate(
    val id: String,
    val kind: PlaneKind,
    val areaM2: Double,
    val center: Vec3,
    val heightM: Double,
    val polygon: List<Vec3>,
)

/**
 * 平面分类与默认选择规则（任务 WP9 契约）。
 *
 * - 最小合格面积 [MIN_AREA_M2] = 0.6 m²（约 0.77×0.77 m，容得下 5×5@0.16
 *   的 0.8 m 棋盘外加散片环带的锚定需求下限；棋盘本身 0.48–0.8 m）；
 * - 优选面积 [PREFERRED_AREA_M2] = 1.96 m²（1.4×1.4 m 桌面），面积分按
 *   `min(area/preferred, 1)` 归一；
 * - 水平（|normal.y| ≥ 0.7）且中心高 y∈[0.6,1.1] → [PlaneKind.DESK_HORIZONTAL]；
 *   其余水平 → [PlaneKind.OTHER_HORIZONTAL]；
 * - 垂直（|normal.y| ≤ 0.3）且中心高 y∈[0.8,1.8] → [PlaneKind.WALL_VERTICAL]；
 * - 面积不足或倾斜/高度不合规 → [PlaneKind.UNKNOWN]。
 *
 * [selectDefault] 在合格候选（kind≠UNKNOWN 且面积达标）中按 [score] 降序、
 * id 升序 tie-break 取第一个；空列表/全不合格返回 null。
 */
object PlaneSelector {

    const val MIN_AREA_M2: Double = 0.6
    const val PREFERRED_AREA_M2: Double = 1.96

    /** 桌面中心高度区间（米）。 */
    const val DESK_HEIGHT_MIN_M: Double = 0.6
    const val DESK_HEIGHT_MAX_M: Double = 1.1

    /** 墙面中心高度区间（米）。 */
    const val WALL_HEIGHT_MIN_M: Double = 0.8
    const val WALL_HEIGHT_MAX_M: Double = 1.8

    /** 法向竖直分量阈值：≥ 视为水平平面。 */
    const val HORIZONTAL_NORMAL_Y: Double = 0.7

    /** 法向竖直分量阈值：≤ 视为垂直平面。 */
    const val VERTICAL_NORMAL_Y: Double = 0.3

    fun classify(areaM2: Double, centerY: Double, normal: Vec3): PlaneKind {
        if (!areaM2.isFinite() || areaM2 < MIN_AREA_M2) return PlaneKind.UNKNOWN
        val ny = abs(normal.y)
        return when {
            ny >= HORIZONTAL_NORMAL_Y ->
                if (centerY in DESK_HEIGHT_MIN_M..DESK_HEIGHT_MAX_M) {
                    PlaneKind.DESK_HORIZONTAL
                } else {
                    PlaneKind.OTHER_HORIZONTAL
                }
            ny <= VERTICAL_NORMAL_Y ->
                if (centerY in WALL_HEIGHT_MIN_M..WALL_HEIGHT_MAX_M) {
                    PlaneKind.WALL_VERTICAL
                } else {
                    PlaneKind.UNKNOWN
                }
            else -> PlaneKind.UNKNOWN // 倾斜平面不锚定棋盘
        }
    }

    /**
     * 候选打分：类别权重（桌面 10 > 墙面 6 > 其他水平 3）+ 归一面积分（0..1）。
     * UNKNOWN 给负分且不会被 [selectDefault] 选中。分数越高越优先。
     */
    fun score(candidate: PlaneCandidate): Double {
        val kindScore = when (candidate.kind) {
            PlaneKind.DESK_HORIZONTAL -> SCORE_DESK
            PlaneKind.WALL_VERTICAL -> SCORE_WALL
            PlaneKind.OTHER_HORIZONTAL -> SCORE_OTHER_HORIZONTAL
            PlaneKind.UNKNOWN -> SCORE_UNKNOWN
        }
        val areaScore = candidate.areaM2.coerceAtMost(PREFERRED_AREA_M2) / PREFERRED_AREA_M2
        return kindScore + areaScore
    }

    /**
     * 选择默认锚定平面：合格候选按 score 降序、id 升序（确定性 tie-break）。
     * 不修改入参列表；无合格候选返回 null。
     */
    fun selectDefault(candidates: List<PlaneCandidate>): PlaneCandidate? =
        candidates
            .filter { it.kind != PlaneKind.UNKNOWN && it.areaM2 >= MIN_AREA_M2 }
            .sortedWith(compareByDescending<PlaneCandidate> { score(it) }.thenBy { it.id })
            .firstOrNull()

    private const val SCORE_DESK: Double = 10.0
    private const val SCORE_WALL: Double = 6.0
    private const val SCORE_OTHER_HORIZONTAL: Double = 3.0
    private const val SCORE_UNKNOWN: Double = -100.0
}
