package io.github.boulea7.spatialpuzzle.domain.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * WP3 确定性布局测试（SPEC §2.2/§2.3/§2.6、§11.1 PuzzleLayoutTest）：
 * 片数与 target 双射、trayOrder 种子复现与槽位排列、scatter 同种子一致、
 * 间距/半径/棋盘间隙硬约束、极端几何终止与 relaxedAttempts 有界、frame 往返。
 */
class PuzzleLayoutTest {

    // ------------------------------------------------------------ buildPieces

    @Test
    fun buildPiecesCoversExactlyAllCellsForThreeDifficulties() {
        for (n in listOf(3, 4, 5)) {
            val pieces = PuzzleLayout.buildPieces(n, seed = 123L)
            assertEquals("n=$n piece count", n * n, pieces.size)

            val expectedIds = (0 until n).flatMap { r ->
                (0 until n).map { c -> "$r-$c" }
            }.toSet()
            assertEquals("n=$n ids are r-c bijective", expectedIds, pieces.map { it.id }.toSet())

            val targets = pieces.map { it.target }.toSet()
            val expectedCells = (0 until n).flatMap { r ->
                (0 until n).map { c -> Cell(r, c) }
            }.toSet()
            assertEquals("n=$n target cells cover every grid cell exactly once", expectedCells, targets)
            assertEquals(n * n, targets.size)

            pieces.forEach { p ->
                val (r, c) = p.id.split("-").map { it.toInt() }
                assertEquals("id ${p.id} target row", r, p.targetRow)
                assertEquals("id ${p.id} target col", c, p.targetCol)
                assertTrue("id ${p.id} starts in tray", p.placement is Placement.Tray)
            }

            val slots = pieces.map { (it.placement as Placement.Tray).slot }.sorted()
            assertEquals("n=$n tray slots are 0..N-1 permutation", (0 until n * n).toList(), slots)
        }
    }

    @Test
    fun buildPiecesSameSeedIdenticalAndDifferentSeedMayDiffer() {
        val a = PuzzleLayout.buildPieces(4, 777L)
        val b = PuzzleLayout.buildPieces(4, 777L)
        assertEquals(a, b)

        val signatures = (1L..12L).map { seed ->
            PuzzleLayout.buildPieces(4, seed).map { p ->
                p.id to (p.placement as Placement.Tray).slot
            }
        }
        assertTrue("different seeds should produce at least two layouts", signatures.toSet().size >= 2)
    }

    // ------------------------------------------------------------ trayOrder

    @Test
    fun trayOrderIsDeterministicPermutationWithUniqueSlots() {
        val ids = (0 until 16).map { "p-$it" }
        val first = PuzzleLayout.trayOrder(ids, 42L)
        val second = PuzzleLayout.trayOrder(ids, 42L)
        assertEquals(first, second)
        assertEquals(ids.toSet(), first.toSet())
        assertEquals(ids.size, first.size)

        // 槽位 = 下标：0..15 各一次。
        val slots = first.indices.toList()
        assertEquals((0 until 16).toList(), slots)
        assertTrue(first.none { it !in ids })
    }

    @Test
    fun trayOrderDifferentSeedsProduceDifferentOrders() {
        val ids = (0 until 9).map { "r${it / 3}c${it % 3}" }
        val orders = (1L..20L).map { PuzzleLayout.trayOrder(ids, it) }
        assertTrue("seeded shuffles must vary across seeds", orders.toSet().size > 1)
        // 每个种子仍是合法排列。
        orders.forEach { order -> assertEquals(ids.toSet(), order.toSet()) }
    }

    // ------------------------------------------------------------ board/cell

    @Test
    fun boardMetersEqualsNTimesPieceMeters() {
        assertEquals(0.48, PuzzleLayout.boardMeters(3, 0.16), 1e-12)
        assertEquals(0.64, PuzzleLayout.boardMeters(4, 0.16), 1e-12)
        assertEquals(0.80, PuzzleLayout.boardMeters(5, 0.16), 1e-12)
        assertEquals(1.10, PuzzleLayout.boardMeters(5, 0.22), 1e-12)
        assertEquals(0.36, PuzzleLayout.boardMeters(3, 0.12), 1e-12)
    }

    @Test
    fun cellContainingStrictInteriorMapping() {
        assertEquals(Cell(1, 1), PuzzleLayout.cellContaining(0.5, 0.5, 3))
        assertEquals(Cell(0, 0), PuzzleLayout.cellContaining(0.01, 0.01, 3))
        assertEquals(Cell(2, 2), PuzzleLayout.cellContaining(0.99, 0.99, 3))
        assertEquals(Cell(0, 1), PuzzleLayout.cellContaining(0.4, 0.1, 3))
        assertEquals(Cell(1, 2), PuzzleLayout.cellContaining(0.9, 0.5, 3))
        // 内部网格线（0.25 在二进制中精确，0.25*4=1）按 floor 归入线的右/下侧格；
        // 紧贴线的前一侧仍属前一格。
        assertEquals(Cell(0, 0), PuzzleLayout.cellContaining(0.24, 0.24, 4))
        assertEquals(Cell(0, 1), PuzzleLayout.cellContaining(0.25, 0.24, 4))
        assertEquals(Cell(1, 0), PuzzleLayout.cellContaining(0.24, 0.25, 4))
        assertEquals(Cell(1, 1), PuzzleLayout.cellContaining(0.25, 0.25, 4))

        // 严格包含：棋盘外边界与外部一律 null。
        listOf(
            0.0 to 0.5, 1.0 to 0.5, 0.5 to 0.0, 0.5 to 1.0,
            -0.01 to 0.5, 1.01 to 0.5, 0.5 to -0.01, 0.5 to 1.01,
        ).forEach { (u, v) ->
            assertEquals("u=$u v=$v must be outside strict board", null, PuzzleLayout.cellContaining(u, v, 4))
        }
    }

    // ------------------------------------------------------------ scatter

    @Test
    fun scatterPosesSameSeedValueIdentical() {
        val frame = squareFrame(n = 4, pieceMeters = 0.16)
        val a = PuzzleLayout.scatterPoses(4, seed = 2024L, frame = frame, pieceMeters = 0.16)
        val b = PuzzleLayout.scatterPoses(4, seed = 2024L, frame = frame, pieceMeters = 0.16)
        assertEquals(a, b)
        assertEquals(16, a.poses.size)
    }

    @Test
    fun scatterPosesSatisfySpacingRadiusAndBoardGapAcrossDifficultiesAndSeeds() {
        for (n in listOf(3, 4, 5)) {
            for (pm in listOf(0.12, 0.16, 0.22)) {
                val frame = squareFrame(n, pm)
                for (seed in listOf(1L, 42L, 2024L, 99999L)) {
                    val result = PuzzleLayout.scatterPoses(n, seed, frame, pm)
                    val tag = "n=$n pm=$pm seed=$seed"
                    assertEquals("$tag pose count", n * n, result.poses.size)
                    assertTrue("$tag relaxedAttempts bounded by piece count", result.relaxedAttempts in 0..n * n)

                    val minGap = pm * PuzzleTuning.RELAXED
                    result.poses.forEachIndexed { i, pose ->
                        // 半径：世界位姿（含 1mm 抬升）距中心 ≤ 1.2 m。
                        val r = distance(pose.position, frame.center)
                        assertTrue("$tag pose#$i radius $r <= 1.2", r <= PuzzleTuning.MAX_RADIUS_M + 1e-9)

                        // 棋盘矩形外留 0.02 m 间隙（在 frame 平面基坐标中量）。
                        val (x, y) = planarOffset(pose.position, frame)
                        val dRect = distanceToBoardRect(x, y, frame.widthM / 2, frame.heightM / 2)
                        assertTrue("$tag pose#$i board gap d=$dRect >= 0.02", dRect >= PuzzleTuning.BOARD_GAP_M - 1e-9)
                        // 环带标称上界 0.55、下界 0.08（标准参数下不收紧到下界以下）。
                        assertTrue("$tag pose#$i band lower d=$dRect >= 0.08", dRect >= PuzzleTuning.BAND_MIN_M - 1e-6)
                        assertTrue("$tag pose#$i band upper d=$dRect <= 0.55", dRect <= PuzzleTuning.BAND_MAX_M + 1e-6)

                        assertEquals("$tag normal", frame.normal, pose.normal)
                        assertTrue("$tag yaw small jitter", abs(pose.yawRad) <= 0.2 + 1e-9)

                        for (j in i + 1 until result.poses.size) {
                            val d = distance(pose.position, result.poses[j].position)
                            assertTrue(
                                "$tag pair $i/$j distance $d >= relaxed gap $minGap",
                                d >= minGap - 1e-9,
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun scatterPosesRotatedAndWallFramesKeepConstraintsAndRoundTrip() {
        // 平面在 XY 内旋转 0.37 rad（right/up 仍正交单位）。
        val rotated = rotatedSquareFrame(n = 5, pm = 0.22, angleRad = 0.37)
        val r1 = PuzzleLayout.scatterPoses(5, seed = 7L, frame = rotated, pieceMeters = 0.22)
        assertEquals(25, r1.poses.size)
        assertTrue(r1.relaxedAttempts in 0..25)
        assertScatterHardConstraints(r1, rotated, 0.22)
        assertFrameRoundTrip(r1, rotated)

        // 桌面水平平面：normal 朝上 +Y，right=+X，up=+Z，中心高 0.75 m。
        val table = BoardFrame(
            center = Vec3(0.0, 0.75, 0.0),
            right = Vec3(1.0, 0.0, 0.0),
            up = Vec3(0.0, 0.0, 1.0),
            normal = Vec3(0.0, 1.0, 0.0),
            widthM = PuzzleLayout.boardMeters(4, 0.16),
            heightM = PuzzleLayout.boardMeters(4, 0.16),
        )
        val r2 = PuzzleLayout.scatterPoses(4, seed = 31337L, frame = table, pieceMeters = 0.16)
        assertScatterHardConstraints(r2, table, 0.16)
        assertFrameRoundTrip(r2, table)
        // 抬升沿 +Y 1mm：所有位姿 y ≈ 0.751。
        r2.poses.forEach { assertTrue(abs(it.position.y - 0.751) < 1e-9) }

        // 墙面垂直平面：up 取重力 +Y，normal 朝玩家 +Z。
        val wall = BoardFrame(
            center = Vec3(0.0, 1.4, 0.0),
            right = Vec3(1.0, 0.0, 0.0),
            up = Vec3(0.0, 1.0, 0.0),
            normal = Vec3(0.0, 0.0, 1.0),
            widthM = PuzzleLayout.boardMeters(3, 0.16),
            heightM = PuzzleLayout.boardMeters(3, 0.16),
        )
        val r3 = PuzzleLayout.scatterPoses(3, seed = 5L, frame = wall, pieceMeters = 0.16)
        assertScatterHardConstraints(r3, wall, 0.16)
        assertFrameRoundTrip(r3, wall)
    }

    @Test
    fun scatterPosesPathologicalLargePieceTerminatesWithBoundedCounter() {
        // 极端：n=5 但片宽 1.0 m（棋盘 5 m，远超 1.2 m 半径）。
        // 几何约束不可能同时满足，但算法必须有界终止、返回 n² 个位姿、
        // relaxedAttempts 不超过点数，绝不死循环。
        val huge = squareFrame(n = 5, pieceMeters = 1.0)
        val result = PuzzleLayout.scatterPoses(5, seed = 999L, frame = huge, pieceMeters = 1.0)
        assertEquals(25, result.poses.size)
        assertTrue(result.relaxedAttempts in 0..25)
        result.poses.forEach { pose ->
            // 位姿仍是合法 Vec3 且法向正确。
            assertEquals(huge.normal, pose.normal)
            assertTrue(pose.position.x.isFinite() && pose.position.y.isFinite() && pose.position.z.isFinite())
        }

        // n=1 边界：单片环带采样。
        val one = squareFrame(n = 1, pieceMeters = 0.16)
        val rOne = PuzzleLayout.scatterPoses(1, seed = 1L, frame = one, pieceMeters = 0.16)
        assertEquals(1, rOne.poses.size)
        assertTrue(rOne.relaxedAttempts in 0..1)
    }

    // ------------------------------------------------------------ helpers

    private fun squareFrame(n: Int, pieceMeters: Double): BoardFrame {
        val b = PuzzleLayout.boardMeters(n, pieceMeters)
        return BoardFrame(
            center = Vec3(0.0, 0.0, 0.0),
            right = Vec3(1.0, 0.0, 0.0),
            up = Vec3(0.0, 1.0, 0.0),
            normal = Vec3(0.0, 0.0, 1.0),
            widthM = b,
            heightM = b,
        )
    }

    private fun rotatedSquareFrame(n: Int, pm: Double, angleRad: Double): BoardFrame {
        val b = PuzzleLayout.boardMeters(n, pm)
        val c = cos(angleRad)
        val s = sin(angleRad)
        return BoardFrame(
            center = Vec3(0.0, 0.0, 0.0),
            right = Vec3(c, s, 0.0),
            up = Vec3(-s, c, 0.0),
            normal = Vec3(0.0, 0.0, 1.0),
            widthM = b,
            heightM = b,
        )
    }

    private fun assertScatterHardConstraints(result: ScatterResult, frame: BoardFrame, pm: Double) {
        val minGap = pm * PuzzleTuning.RELAXED
        result.poses.forEachIndexed { i, pose ->
            assertTrue(distance(pose.position, frame.center) <= PuzzleTuning.MAX_RADIUS_M + 1e-9)
            val (x, y) = planarOffset(pose.position, frame)
            val dRect = distanceToBoardRect(x, y, frame.widthM / 2, frame.heightM / 2)
            assertTrue("pose#$i gap $dRect", dRect >= PuzzleTuning.BOARD_GAP_M - 1e-9)
            for (j in i + 1 until result.poses.size) {
                assertTrue(
                    "pair $i/$j gap ${distance(pose.position, result.poses[j].position)}",
                    distance(pose.position, result.poses[j].position) >= minGap - 1e-9,
                )
            }
        }
    }

    /** frame 归一化往返：pose → (u,v) → 平面点，与去掉 1mm 抬升的原位姿差 < 1e-9。 */
    private fun assertFrameRoundTrip(result: ScatterResult, frame: BoardFrame) {
        result.poses.forEach { pose ->
            val (u, v) = SnapMath.frameToNormalized(pose.position, frame)
            val back = SnapMath.normalizedToFrame(u, v, frame)
            val unlifted = Vec3(
                x = pose.position.x - frame.normal.x * PuzzleTuning.POSE_LIFT_M,
                y = pose.position.y - frame.normal.y * PuzzleTuning.POSE_LIFT_M,
                z = pose.position.z - frame.normal.z * PuzzleTuning.POSE_LIFT_M,
            )
            val err = distance(back, unlifted)
            assertTrue("frame round-trip error $err < 1e-9", err < 1e-9)
        }
    }

    private fun planarOffset(p: Vec3, frame: BoardFrame): Pair<Double, Double> {
        val dx = p.x - frame.center.x
        val dy = p.y - frame.center.y
        val dz = p.z - frame.center.z
        val x = dx * frame.right.x + dy * frame.right.y + dz * frame.right.z
        val y = dx * frame.up.x + dy * frame.up.y + dz * frame.up.z
        return x to y
    }

    private fun distanceToBoardRect(x: Double, y: Double, hw: Double, hh: Double): Double {
        val dx = maxOf(abs(x) - hw, 0.0)
        val dy = maxOf(abs(y) - hh, 0.0)
        return hypot(dx, dy)
    }

    private fun distance(a: Vec3, b: Vec3): Double =
        hypot(hypot(a.x - b.x, a.y - b.y), a.z - b.z)
}
