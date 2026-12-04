package io.github.boulea7.spatialpuzzle.domain.puzzle

import java.util.Random
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * 确定性布局与 MR 散片几何（SPEC §2.2 / §2.3「布局生成」/ §2.6 S1）。
 *
 * 纯 Kotlin、零 Android 依赖：随机源固定为 `java.util.Random(seed)`，
 * 同一种子在干净安装上逐值复现托盘顺序与散片位姿（SPEC §2.2 种子可复现原则）。
 *
 * 本文件只产出逻辑/米制几何；MR Stage 的 Transform 映射由 WP8+ 的
 * `mr/` 层消费 [ScatterPose]，面板托盘槽位由 WP6 的 TrayArea 消费。
 */
object PuzzleLayout {

    /**
     * 托盘顺序：对 [pieceIds] 做 `java.util.Random(seed)` 驱动的 Fisher–Yates
     * 洗牌（从尾向头，`nextInt(i + 1)`）。同种子、同输入列表逐值一致；
     * 返回列表是新列表，不修改入参。
     */
    fun trayOrder(pieceIds: List<String>, seed: Long): List<String> {
        val rng = Random(seed)
        val order = pieceIds.toMutableList()
        for (i in order.size - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = order[i]
            order[i] = order[j]
            order[j] = tmp
        }
        return order
    }

    /**
     * 构建 n×n 初始对局片：id 固定为 `"r-c"`（行优先 r,c ∈ 0..n-1），
     * target 双射覆盖全部 n² 格；初始 placement 为 [Placement.Tray]，
     * `slot` 等于该片 id 在 [trayOrder]（同种子）中的下标——槽位 0..n²-1
     * 各出现一次、不重复。
     */
    fun buildPieces(n: Int, seed: Long): List<Piece> {
        require(n > 0) { "gridN must be positive, was $n" }
        val ids = ArrayList<String>(n * n)
        for (r in 0 until n) {
            for (c in 0 until n) {
                ids += "$r-$c"
            }
        }
        val order = trayOrder(ids, seed)
        val slotOf = HashMap<String, Int>(ids.size * 2)
        order.forEachIndexed { index, id -> slotOf[id] = index }
        return ids.map { id ->
            val dash = id.indexOf('-')
            val r = id.substring(0, dash).toInt()
            val c = id.substring(dash + 1).toInt()
            Piece(
                id = id,
                targetRow = r,
                targetCol = c,
                placement = Placement.Tray(slot = slotOf[id] ?: error("tray slot missing for $id")),
            )
        }
    }

    /** 棋盘边长（米）= 格数 × 单片边长（SPEC §2.2 表：3×3@0.16 → 0.48 m）。 */
    fun boardMeters(n: Int, pieceMeters: Double): Double {
        require(n > 0) { "gridN must be positive, was $n" }
        require(pieceMeters > 0.0) { "pieceMeters must be positive, was $pieceMeters" }
        return n * pieceMeters
    }

    /**
     * 严格包含命中：归一化棋盘坐标 `(u,v)`（u 沿列、v 沿行，∈ [0,1]）
     * 落在棋盘**内部**时返回对应 [Cell]；落在棋盘边界（u/v 恰为 0 或 1）
     * 或棋盘外返回 null。内部网格线按 `floor` 归入线右侧/下侧格。
     *
     * 与 [SnapMath.snapCell] 的区别：本函数是精确点-in-格查询（无吸附半径、
     * 无向外带），供命中测试与几何断言使用。
     */
    fun cellContaining(u: Double, v: Double, n: Int): Cell? {
        require(n > 0) { "gridN must be positive, was $n" }
        if (u <= 0.0 || u >= 1.0 || v <= 0.0 || v >= 1.0) return null
        val c = floor(u * n).toInt().coerceIn(0, n - 1)
        val r = floor(v * n).toInt().coerceIn(0, n - 1)
        return Cell(row = r, col = c)
    }

    /**
     * MR 散片位姿生成（SPEC §2.3 布局生成 / §2.6 S1）。
     *
     * 在 [frame] 的 `(right, up)` 二维基坐标中采样棋盘矩形外的环形带：
     * 环带距棋盘边 [PuzzleTuning.BAND_MIN_M]–[PuzzleTuning.BAND_MAX_M]（米），
     * 候选点必须在棋盘矩形外留 [PuzzleTuning.BOARD_GAP_M] 间隙；逐点拒绝采样
     * 保证与已接受中心距 ≥ `pieceMeters * 1.15`，每点最多
     * [PuzzleTuning.MAX_ATTEMPTS] 次重试；失败后放宽到 `pieceMeters * 1.05`
     * 再试同样有界次数，并把该点计入 [ScatterResult.relaxedAttempts]。
     * 所有点距 `frame.center` ≤ [PuzzleTuning.MAX_RADIUS_M]；若片宽/格数
     * 使标称环带超出半径上限，自动收紧环带上界。最后还有有限枚举的确定性
     * 兜底，保证本函数对任何输入都终止且恰好返回 n² 个位姿（绝不死循环）。
     *
     * 位姿位置 = `center + right*x + up*y + normal*0.001`（1 mm 抬升防
     * z-fighting），法向取 `frame.normal`，yaw 为种子驱动的小抖动（±0.2 rad）。
     */
    fun scatterPoses(
        n: Int,
        seed: Long,
        frame: BoardFrame,
        pieceMeters: Double,
    ): ScatterResult {
        require(n > 0) { "gridN must be positive, was $n" }
        require(pieceMeters > 0.0) { "pieceMeters must be positive, was $pieceMeters" }

        val count = n * n
        val rng = Random(seed)

        val hw = frame.widthM / 2.0
        val hh = frame.heightM / 2.0
        // 半径约束下环带外沿的理论上界：环带点相对中心的最大距离为
        // 棋盘半对角线 + 环带外扩 d（角点方向），故 d ≤ MAX_RADIUS - hypot(hw,hh)。
        val bandHi = tightenBandHigh(hw, hh)
        val bandLo = min(PuzzleTuning.BAND_MIN_M, bandHi)

        val strictGap = pieceMeters * PuzzleTuning.SCATTER_MIN_GAP_FACTOR
        val relaxedGap = pieceMeters * PuzzleTuning.RELAXED

        val accepted = ArrayList<L2>(count)
        val poses = ArrayList<ScatterPose>(count)
        var relaxedAttempts = 0

        for (i in 0 until count) {
            // 每片一个固定顺序的种子小抖动 yaw（先于采样消耗随机流，保证稳定）。
            val yawRad = (rng.nextDouble() - 0.5) * 0.4

            var chosen: L2? = sampleUntilAccepted(
                rng = rng,
                hw = hw,
                hh = hh,
                bandLo = bandLo,
                bandHi = bandHi,
                accepted = accepted,
                minGap = strictGap,
                maxTries = PuzzleTuning.MAX_ATTEMPTS,
            )

            if (chosen == null) {
                // 严格 1.15 倍间距在 200 次内未找到：放宽到 1.05 倍再做有界采样。
                relaxedAttempts++
                chosen = sampleUntilAccepted(
                    rng = rng,
                    hw = hw,
                    hh = hh,
                    bandLo = bandLo,
                    bandHi = bandHi,
                    accepted = accepted,
                    minGap = relaxedGap,
                    maxTries = PuzzleTuning.MAX_ATTEMPTS,
                )
            }

            if (chosen == null) {
                // 确定性有限枚举兜底：在环带格点上选满足放宽间距的最优候选；
                // 几何上确实不可行时取与已接受点最大最小距的候选（仍保证终止）。
                chosen = rescuePoint(hw, hh, bandLo, bandHi, accepted, relaxedGap)
            }

            accepted += chosen
            poses += toPose(chosen, frame, yawRad)
        }

        return ScatterResult(poses = poses, relaxedAttempts = relaxedAttempts)
    }

    /** 环带外沿自动收紧：不超过标称 [PuzzleTuning.BAND_MAX_M]，且保证环带点（含 1mm 抬升）在 1.2 m 半径内。 */
    private fun tightenBandHigh(hw: Double, hh: Double): Double {
        // 位姿沿 normal 还有 POSE_LIFT_M 的正交抬升，平面半径预算先扣掉它。
        val radiusRoom = PuzzleTuning.MAX_RADIUS_M - PuzzleTuning.POSE_LIFT_M - hypot(hw, hh)
        var hi = min(PuzzleTuning.BAND_MAX_M, radiusRoom)
        if (hi < PuzzleTuning.BAND_MIN_M) {
            // 极端几何（棋盘本身已接近/超过半径上限）：保留一个非退化的最小环带，
            // 由兜底枚举与调用方的极端用例覆盖；正常设置（pm 0.12–0.22、n≤5）不会走到。
            hi = max(hi, MIN_BAND_FLOOR_M)
        }
        return hi
    }

    /** 平面内允许的最大中心距：为沿法向的 1mm 抬升预留预算，保证世界距离 ≤ 1.2 m。 */
    private fun planarRadiusLimit(): Double =
        PuzzleTuning.MAX_RADIUS_M - PuzzleTuning.POSE_LIFT_M

    /** 有界拒绝采样：最多 [maxTries] 个随机环带候选，返回第一个满足全部约束者。 */
    private fun sampleUntilAccepted(
        rng: Random,
        hw: Double,
        hh: Double,
        bandLo: Double,
        bandHi: Double,
        accepted: List<L2>,
        minGap: Double,
        maxTries: Int,
    ): L2? {
        repeat(maxTries) {
            val p = sampleRingPoint(rng, hw, hh, bandHi)
            if (isRingPoint(p, hw, hh, bandLo, bandHi) &&
                withinCenterRadius(p, planarRadiusLimit()) &&
                accepted.all { distance(it, p) >= minGap - EPS }
            ) {
                return p
            }
        }
        return null
    }

    /** 在「棋盘矩形 + bandHi 外扩」的轴对齐包围正方形内均匀采样。 */
    private fun sampleRingPoint(rng: Random, hw: Double, hh: Double, bandHi: Double): L2 {
        val spanX = hw + bandHi
        val spanY = hh + bandHi
        return L2(
            x = rng.nextDouble() * 2.0 * spanX - spanX,
            y = rng.nextDouble() * 2.0 * spanY - spanY,
        )
    }

    /** 候选点必须在环带距离区间内，且与棋盘矩形保持 [PuzzleTuning.BOARD_GAP_M] 间隙。 */
    private fun isRingPoint(p: L2, hw: Double, hh: Double, bandLo: Double, bandHi: Double): Boolean {
        val d = distanceToBoardRect(p, hw, hh)
        if (d < PuzzleTuning.BOARD_GAP_M - EPS) return false
        return d >= bandLo - EPS && d <= bandHi + EPS
    }

    private fun withinCenterRadius(p: L2, maxRadius: Double): Boolean =
        hypot(p.x, p.y) <= maxRadius + EPS

    /** 点到轴对齐棋盘矩形（半宽 [hw]/半高 [hh]）的距离；矩形内为 0。 */
    private fun distanceToBoardRect(p: L2, hw: Double, hh: Double): Double {
        val dx = max(abs(p.x) - hw, 0.0)
        val dy = max(abs(p.y) - hh, 0.0)
        return hypot(dx, dy)
    }

    private fun distance(a: L2, b: L2): Double = hypot(a.x - b.x, a.y - b.y)

    /**
     * 确定性兜底：在环带内按固定步长枚举格点候选，优先返回满足 [minGap]
     * 的候选；否则返回使「与已接受点最小距离」最大的候选（best-effort）。
     * 枚举数量有限，保证终止。
     */
    private fun rescuePoint(
        hw: Double,
        hh: Double,
        bandLo: Double,
        bandHi: Double,
        accepted: List<L2>,
        minGap: Double,
    ): L2 {
        val step = max(minGap / 2.0, RESCUE_STEP_FLOOR_M)
        val spanX = hw + bandHi
        val spanY = hh + bandHi
        var best: L2? = null
        var bestMinDist = -1.0
        var satisfying: L2? = null
        var y = -spanY
        while (y <= spanY + EPS) {
            var x = -spanX
            while (x <= spanX + EPS) {
                val p = L2(x, y)
                if (isRingPoint(p, hw, hh, bandLo, bandHi) &&
                    withinCenterRadius(p, planarRadiusLimit())
                ) {
                    val minDist = if (accepted.isEmpty()) Double.MAX_VALUE
                    else accepted.minOf { distance(it, p) }
                    if (minDist > bestMinDist) {
                        bestMinDist = minDist
                        best = p
                    }
                    if (satisfying == null && minDist >= minGap - EPS) {
                        satisfying = p
                    }
                }
                x += step
            }
            y += step
        }
        return satisfying ?: best ?: L2(0.0, -(hh + bandLo + (bandHi - bandLo) / 2.0))
    }

    private fun toPose(p: L2, frame: BoardFrame, yawRad: Double): ScatterPose = ScatterPose(
        position = Vec3(
            x = frame.center.x + frame.right.x * p.x + frame.up.x * p.y + frame.normal.x * PuzzleTuning.POSE_LIFT_M,
            y = frame.center.y + frame.right.y * p.x + frame.up.y * p.y + frame.normal.y * PuzzleTuning.POSE_LIFT_M,
            z = frame.center.z + frame.right.z * p.x + frame.up.z * p.y + frame.normal.z * PuzzleTuning.POSE_LIFT_M,
        ),
        normal = frame.normal,
        yawRad = yawRad,
    )

    /** 二维基坐标点（frame 的 right/up 平面内，相对 center 的米制偏移）。 */
    private data class L2(val x: Double, val y: Double)

    private const val EPS = 1e-9
    private const val MIN_BAND_FLOOR_M = 0.001
    private const val RESCUE_STEP_FLOOR_M = 0.01
}

/** [scatterPoses] 的结果：每个散片一个位姿 + 触发放宽间距的点数（有界 0..n²）。 */
data class ScatterResult(val poses: List<ScatterPose>, val relaxedAttempts: Int)
