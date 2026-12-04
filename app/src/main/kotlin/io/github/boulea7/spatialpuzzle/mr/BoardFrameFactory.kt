package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.BoardFrame
import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import kotlin.math.sqrt

/**
 * 把选中的 [PlaneCandidate] 构造成拼图棋盘 [BoardFrame]（WP9 纯 Kotlin 内核，
 * SPEC §2.4）。面板模式不使用本工厂；MR Stage（deferred 真机包）在平面选定后
 * 调用，随后 [io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout.scatterPoses]
 * 与 [MrCoordinateBridge] 共用同一 frame。
 *
 * 基向量约定（右手系 `right × up = normal`，与 SnapMath.frameToNormalized 的
 * `u = dot(P-C,right)/w + 0.5`、`v = dot(P-C,up)/h + 0.5` 一致）：
 * - 水平桌面/其他水平面：`normal = (0,1,0)`；平面内 `up = (0,0,-1)`
 *   （v 轴向 -Z），`right = up × normal = (1,0,0)`；
 * - 垂直墙面：`up = (0,1,0)`；`normal` 取从墙面中心指向玩家的水平方向
 *   （[playerPosition] 投影到水平面归一；缺省 `(0,0,1)`）；
 *   `right = normalize(up × normal)`，保证正交单位右手基；
 * - frame 中心沿 normal 抬升 [CENTER_LIFT_M] = 1 mm（与 PuzzleTuning.POSE_LIFT_M
 *   一致，避免棋盘/散片与检测平面 z-fighting）；
 * - 宽高均为 [boardMeters]（棋盘为正方形：n × 单片边长）。
 */
object BoardFrameFactory {

    /** 棋盘中心相对检测平面沿法向的抬升（米）。 */
    const val CENTER_LIFT_M: Double = 0.001

    /**
     * @param candidate 已由 [PlaneSelector.selectDefault] 选出的合格平面。
     * @param boardMeters 棋盘边长（米，>0；如 4×4@0.16 → 0.64）。
     * @param playerPosition 玩家头部/控制器位置（米）；仅墙面用于决定法向朝向。
     * @throws IllegalArgumentException boardMeters 非正或 candidate.kind=UNKNOWN。
     */
    fun frameFor(
        candidate: PlaneCandidate,
        boardMeters: Double,
        playerPosition: Vec3? = null,
    ): BoardFrame {
        require(boardMeters > 0.0 && boardMeters.isFinite()) {
            "boardMeters must be positive finite, was $boardMeters"
        }
        val (normal, up) = when (candidate.kind) {
            PlaneKind.DESK_HORIZONTAL, PlaneKind.OTHER_HORIZONTAL ->
                Vec3(0.0, 1.0, 0.0) to Vec3(0.0, 0.0, -1.0)

            PlaneKind.WALL_VERTICAL -> {
                val wallUp = Vec3(0.0, 1.0, 0.0)
                val towardPlayer = playerPosition?.let { p ->
                    Vec3(p.x - candidate.center.x, 0.0, p.z - candidate.center.z)
                }
                val wallNormal = towardPlayer?.normalizedOrNull()
                    ?: Vec3(0.0, 0.0, 1.0)
                wallNormal to wallUp
            }

            PlaneKind.UNKNOWN ->
                throw IllegalArgumentException(
                    "Cannot build a BoardFrame from an UNKNOWN plane ${candidate.id}",
                )
        }

        // right = up × normal；对正交单位基即保证 right × up = normal（右手系）。
        val right = cross(up, normal).normalizedOrNull()
            ?: throw IllegalArgumentException("Degenerate plane basis for ${candidate.id}")

        val liftedCenter = candidate.center + scale(normal, CENTER_LIFT_M)
        return BoardFrame(
            center = liftedCenter,
            right = right,
            up = up,
            normal = normal,
            widthM = boardMeters,
            heightM = boardMeters,
        )
    }
}

// ---- 轻量 Vec3 运算（domain.puzzle.Vec3 是纯数据类，运算集中在此供 mr 包复用）----

internal fun cross(a: Vec3, b: Vec3): Vec3 = Vec3(
    x = a.y * b.z - a.z * b.y,
    y = a.z * b.x - a.x * b.z,
    z = a.x * b.y - a.y * b.x,
)

internal fun dot(a: Vec3, b: Vec3): Double = a.x * b.x + a.y * b.y + a.z * b.z

internal fun scale(a: Vec3, s: Double): Vec3 = Vec3(a.x * s, a.y * s, a.z * s)

internal operator fun Vec3.plus(b: Vec3): Vec3 = Vec3(x + b.x, y + b.y, z + b.z)

internal fun Vec3.length(): Double = sqrt(dot(this, this))

/** 归一化；零向量/非有限分量返回 null（调用方决定兜底）。 */
internal fun Vec3.normalizedOrNull(): Vec3? {
    if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return null
    val len = length()
    if (len <= 1e-12 || !len.isFinite()) return null
    return scale(this, 1.0 / len)
}
