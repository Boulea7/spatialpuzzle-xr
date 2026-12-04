package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.BoardFrame
import io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath
import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.PlanePatch
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.V3
import io.github.boulea7.spatialpuzzle.mr.vendored.measure.nearestSurfaceHit

/**
 * MR 射线 ↔ 棋盘归一化坐标桥（WP9 纯 Kotlin 内核，SPEC §2.4/§5.3）。
 *
 * 手柄射线/头部射线在 MR Stage 中以跟踪空间米制 [Vec3] 给出；本桥：
 * 1. 用 [BoardFrame] 的四个角构造**有界**凸多边形（vendored
 *    `mr.vendored.measure` 的射线/多边形求交，含平行 null、多边形外 null、
 *    距离上限与自交校验），求射线与棋盘平面的前向交点；
 * 2. 把交点经 [SnapMath.frameToNormalized] 换算成与面板拖拽完全相同的
 *    归一化 `(u,v)`（u 沿 right/列、v 沿 up/行，∈[0,1]²），随后控制器
 *    走同一 `SnapMath.snapCell` 判定，面板/MR 两条通道共用状态机；
 * 3. [normalizedToWorld] 是反向映射（[SnapMath.normalizedToFrame]），
 *    供 MR 散片/格位高亮把归一化格中心变回世界点。
 *
 * 本类不依赖 Android/Spatial SDK；Float  vendored 求交与 Double 领域数学
 * 之间的精度损失在米制 1–2 m 尺度下约 1e-7，往返断言阈值 1e-6。
 */
object MrCoordinateBridge {

    /** 射线最大有效距离（米），与 vendored 几何内核 2cm–3m 物理范围同量级。 */
    const val MAX_RAY_DISTANCE_M: Float = 3f

    /**
     * 射线求交棋盘平面并返回归一化坐标。
     *
     * @param origin 射线原点（控制器/头部位置，米）。
     * @param dir 射线方向（任意长度，内部归一；通常传单位方向）。
     * @param frame 目标棋盘坐标系（[BoardFrameFactory.frameFor] 产物）。
     * @return `(u,v)`；射线平行平面、反向、超出 [MAX_RAY_DISTANCE_M]、
     *         或交点落在棋盘有界多边形外时返回 null。
     */
    fun rayPlaneToNormalized(
        origin: Vec3,
        dir: Vec3,
        frame: BoardFrame,
    ): Pair<Double, Double>? {
        val patch = PlanePatch(id = BOARD_PATCH_ID, vertices = boardPolygon(frame).map { it.toV3() })
        val hit = nearestSurfaceHit(
            origin = origin.toV3(),
            direction = dir.toV3(),
            planes = listOf(patch),
            maxDistanceM = MAX_RAY_DISTANCE_M,
        ) ?: return null
        val hitWorld = Vec3(hit.point.x.toDouble(), hit.point.y.toDouble(), hit.point.z.toDouble())
        return SnapMath.frameToNormalized(hitWorld, frame)
    }

    /** 归一化 `(u,v)` → 棋盘平面上的世界点（共用 [SnapMath.normalizedToFrame]）。 */
    fun normalizedToWorld(u: Double, v: Double, frame: BoardFrame): Vec3 =
        SnapMath.normalizedToFrame(u, v, frame)

    /**
     * 棋盘有界矩形的有序四角（与 [BoardFrame] 的 right/up 基一致）：
     * `(-,-) → (+,-) → (+,+) → (-,+)`，多边形几何法向 = right × up = normal。
     */
    fun boardPolygon(frame: BoardFrame): List<Vec3> {
        val hw = frame.widthM / 2.0
        val hh = frame.heightM / 2.0
        val c = frame.center
        fun corner(sr: Double, su: Double): Vec3 = Vec3(
            x = c.x + frame.right.x * hw * sr + frame.up.x * hh * su,
            y = c.y + frame.right.y * hw * sr + frame.up.y * hh * su,
            z = c.z + frame.right.z * hw * sr + frame.up.z * hh * su,
        )
        return listOf(
            corner(-1.0, -1.0),
            corner(1.0, -1.0),
            corner(1.0, 1.0),
            corner(-1.0, 1.0),
        )
    }

    private fun Vec3.toV3(): V3 = V3(x = x.toFloat(), y = y.toFloat(), z = z.toFloat())

    private const val BOARD_PATCH_ID: String = "spatialpuzzle-board"
}
