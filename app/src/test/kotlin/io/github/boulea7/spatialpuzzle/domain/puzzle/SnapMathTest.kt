package io.github.boulea7.spatialpuzzle.domain.puzzle

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SnapMath] 纯数学契约测试（WP2）：格心换算、0.42 半径边界、
 * 邻格不串扰、边界外吸附带、远处 null、BoardFrame 往返与对错判定。
 */
class SnapMathTest {

    /** 由连续格坐标 gx 反推归一化 u（与 UI/射线层同一换算方向）。 */
    private fun uOfGx(gx: Double, n: Int): Double = (gx + 0.5) / n

    private fun vOfGy(gy: Double, n: Int): Double = (gy + 0.5) / n

    @Test
    fun cellCenterExactForN3N4N5() {
        for (n in listOf(3, 4, 5)) {
            assertEquals((0 + 0.5) / n, SnapMath.cellCenterU(0, n), 0.0)
            assertEquals((n - 1 + 0.5) / n, SnapMath.cellCenterU(n - 1, n), 0.0)
            assertEquals((0 + 0.5) / n, SnapMath.cellCenterV(0, n), 0.0)
            assertEquals((n - 1 + 0.5) / n, SnapMath.cellCenterV(n - 1, n), 0.0)

            // 每个格心落点必须精确吸附回自身格。
            for (row in 0 until n) {
                for (col in 0 until n) {
                    val cell = SnapMath.snapCell(
                        SnapMath.cellCenterU(col, n),
                        SnapMath.cellCenterV(row, n),
                        n,
                    )
                    assertEquals("n=$n r=$row c=$col center must snap to itself", Cell(row, col), cell)
                }
            }
        }
    }

    @Test
    fun radiusBoundary042Hit043Miss() {
        val n = 3
        // gx = 1.42：距最近格 c=1 的偏差 0.42（半径含端点）→ 命中 Cell(1,1)。
        val hit = SnapMath.snapCell(uOfGx(1.42, n), vOfGy(0.0, n), n)
        assertEquals(Cell(row = 0, col = 1), hit)

        // gx = 1.43：偏差 0.43 > 0.42 → 不吸附。
        val miss = SnapMath.snapCell(uOfGx(1.43, n), vOfGy(0.0, n), n)
        assertNull(miss)

        // 对角方向同样按欧氏距离判定：(0.30, 0.30) 合距离 ≈ 0.424 > 0.42 → miss；
        // (0.29, 0.29) ≈ 0.410 → hit。
        val diagonalMiss = SnapMath.snapCell(uOfGx(1.0 + 0.30, n), vOfGy(1.0 + 0.30, n), n)
        assertNull(diagonalMiss)
        val diagonalHit = SnapMath.snapCell(uOfGx(1.0 + 0.29, n), vOfGy(1.0 + 0.29, n), n)
        assertEquals(Cell(row = 1, col = 1), diagonalHit)
    }

    @Test
    fun nearestCellNoCrossTalk() {
        for (n in listOf(3, 4, 5)) {
            for (row in 0 until n) {
                for (col in 0 until n) {
                    // 在格心周围 ±0.10 格宽内抖动，必须仍归本格且行列不互换。
                    for (delta in listOf(-0.10, -0.05, 0.05, 0.10)) {
                        val u = uOfGx(col + delta, n)
                        val v = vOfGy(row + delta * 0.7, n)
                        val cell = SnapMath.snapCell(u, v, n)
                        assertEquals(
                            "n=$n expected Cell($row,$col) at delta=$delta",
                            Cell(row, col),
                            cell,
                        )
                    }
                }
            }
        }

        // 显式行列防互换：u 偏向列 2、v 偏向行 1。
        val swapped = SnapMath.snapCell(
            SnapMath.cellCenterU(col = 2, n = 3) + 0.01,
            SnapMath.cellCenterV(row = 1, n = 3) - 0.01,
            3,
        )
        assertEquals(Cell(row = 1, col = 2), swapped)
    }

    @Test
    fun cornerAndOuterBand() {
        val n = 3
        // 四角格心。
        assertEquals(Cell(0, 0), SnapMath.snapCell(SnapMath.cellCenterU(0, n), SnapMath.cellCenterV(0, n), n))
        assertEquals(Cell(0, 2), SnapMath.snapCell(SnapMath.cellCenterU(2, n), SnapMath.cellCenterV(0, n), n))
        assertEquals(Cell(2, 0), SnapMath.snapCell(SnapMath.cellCenterU(0, n), SnapMath.cellCenterV(2, n), n))
        assertEquals(Cell(2, 2), SnapMath.snapCell(SnapMath.cellCenterU(2, n), SnapMath.cellCenterV(2, n), n))

        // 边界格保留向外吸附带：gx=-0.3（最近格 c=0，偏差 0.30 ≤ 0.42）→ 仍归角格 (0,0)。
        val outerBand = SnapMath.snapCell(uOfGx(-0.30, n), vOfGy(0.0, n), n)
        assertEquals(Cell(0, 0), outerBand)

        // 向外超过半径（gx=-0.43）→ null。
        assertNull(SnapMath.snapCell(uOfGx(-0.43, n), vOfGy(0.0, n), n))

        // 半径命中但最近格索引越界（gx=-1.0 正对连续格 -1 中心）→ 索引过滤拒绝。
        assertNull(SnapMath.snapCell(uOfGx(-1.0, n), vOfGy(0.0, n), n))
    }

    @Test
    fun farOutsideNull() {
        val n = 3
        assertNull(SnapMath.snapCell(-1.0, -1.0, n))
        assertNull(SnapMath.snapCell(2.0, 2.0, n))
        assertNull(SnapMath.snapCell(10.0, 10.0, n))
        assertNull(SnapMath.snapCell(-5.0, 0.5, n))
        assertNull(SnapMath.snapCell(0.5, 5.0, n))
    }

    @Test
    fun frameRoundTripBelow1e6() {
        // 旋转 0.37 rad 的正交基（right/up 构成棋盘平面，normal = right × up）。
        val theta = 0.37
        val frame = BoardFrame(
            center = Vec3(0.30, -0.20, 1.50),
            right = Vec3(cos(theta), sin(theta), 0.0),
            up = Vec3(-sin(theta), cos(theta), 0.0),
            normal = Vec3(0.0, 0.0, 1.0),
            widthM = 1.20,
            heightM = 0.90,
        )

        val samples = listOf(
            0.0 to 0.0,
            0.5 to 0.5,
            1.0 to 1.0,
            0.137 to 0.863,
            0.71 to 0.29,
            0.02 to 0.98,
        )
        for ((u, v) in samples) {
            val world = SnapMath.normalizedToFrame(u, v, frame)
            val (u2, v2) = SnapMath.frameToNormalized(world, frame)
            assertTrue("u round-trip $u -> $u2", kotlin.math.abs(u2 - u) < 1e-6)
            assertTrue("v round-trip $v -> $v2", kotlin.math.abs(v2 - v) < 1e-6)
        }

        // 单位轴恒等帧：归一化坐标直接映射为中心 ± 半边长。
        val identity = BoardFrame(
            center = Vec3(0.0, 0.0, 0.0),
            right = Vec3(1.0, 0.0, 0.0),
            up = Vec3(0.0, 1.0, 0.0),
            normal = Vec3(0.0, 0.0, 1.0),
            widthM = 2.0,
            heightM = 2.0,
        )
        val p = SnapMath.normalizedToFrame(0.25, 0.75, identity)
        assertEquals(-0.5, p.x, 1e-12)
        assertEquals(0.5, p.y, 1e-12)
        val (u, v) = SnapMath.frameToNormalized(p, identity)
        assertEquals(0.25, u, 1e-12)
        assertEquals(0.75, v, 1e-12)
    }

    @Test
    fun isCorrect() {
        val piece = Piece(
            id = "p-3",
            targetRow = 1,
            targetCol = 2,
            placement = Placement.Tray(slot = 3),
        )
        assertTrue(SnapMath.isCorrect(piece, Cell(row = 1, col = 2)))
        // 行列互换不算对（吸附 ≠ 正确）。
        assertFalse(SnapMath.isCorrect(piece, Cell(row = 2, col = 1)))
        assertFalse(SnapMath.isCorrect(piece, Cell(row = 1, col = 3)))
        assertFalse(SnapMath.isCorrect(piece, Cell(row = 0, col = 2)))
    }
}
