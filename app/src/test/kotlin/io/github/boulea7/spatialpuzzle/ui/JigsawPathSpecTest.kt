package io.github.boulea7.spatialpuzzle.ui

import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeKind
import io.github.boulea7.spatialpuzzle.domain.puzzle.JigsawEdgeTable
import io.github.boulea7.spatialpuzzle.domain.puzzle.PathCmd
import io.github.boulea7.spatialpuzzle.domain.puzzle.Side
import io.github.boulea7.spatialpuzzle.domain.puzzle.buildJigsawPathSpec
import io.github.boulea7.spatialpuzzle.domain.puzzle.FloatRect as DRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP7 齿形路径规格纯命令测试（[buildJigsawPathSpec] / [JigsawEdgeTable]）：
 * - 每条轮廓以 MoveTo 起、Close 收；
 * - STRAIGHT 边只产生 1 条 LineTo、0 个 CubicTo；
 * - TAB/BLANK 边各产生 3 个 CubicTo（齿根→齿头左、齿头圆顶、齿头右→齿根）；
 * - TAB 沿外法线凸出、BLANK 反向凹入（几何符号相反）；
 * - 齿边表共享边两侧 EdgeKind 互补（TAB↔BLANK），外边界恒 STRAIGHT；
 * - 表驱动 pathSpec 的命令数与非直边数一致（WP7 PiecePainter 逐命令映射
 *   到 android.graphics.Path，映射本身由 Roborazzi 帧渲染覆盖）。
 */
class JigsawPathSpecTest {

    private val cell = DRect(left = 100f, top = 200f, right = 500f, bottom = 600f) // 400×400

    private fun cubicCount(commands: List<PathCmd>): Int =
        commands.count { it is PathCmd.CubicTo }

    @Test
    fun allStraightSpecIsMoveToFourLineToAndClose() {
        val spec = buildJigsawPathSpec(cell, EdgeKind.STRAIGHT, emptyMap())
        val cmds = spec.commands
        assertEquals(6, cmds.size)
        val first = cmds.first()
        assertTrue(first is PathCmd.MoveTo)
        assertEquals(100f, (first as PathCmd.MoveTo).x)
        assertEquals(200f, first.y)
        assertEquals(4, cmds.count { it is PathCmd.LineTo })
        assertEquals(0, cubicCount(cmds))
        assertTrue(cmds.last() is PathCmd.Close)
    }

    @Test
    fun allTabSpecHasThreeCubicsPerSide() {
        val spec = buildJigsawPathSpec(cell, EdgeKind.TAB, emptyMap())
        val cmds = spec.commands
        // MoveTo(1) + 4 边 × (齿根 LineTo + 3 CubicTo + 终点 LineTo = 5) + Close(1) = 22。
        assertEquals(22, cmds.size)
        assertEquals(12, cubicCount(cmds))
        assertEquals(8, cmds.count { it is PathCmd.LineTo }) // 每齿边 2 条直线
        assertTrue(cmds.first() is PathCmd.MoveTo)
        assertTrue(cmds.last() is PathCmd.Close)
    }

    @Test
    fun allBlankSpecHasSameCommandCounts() {
        val spec = buildJigsawPathSpec(cell, EdgeKind.BLANK, emptyMap())
        assertEquals(22, spec.commands.size)
        assertEquals(12, cubicCount(spec.commands))
    }

    @Test
    fun tabBulgesOutwardAndBlankRecessesInwardOnTopSide() {
        val topTab = buildJigsawPathSpec(
            cell, EdgeKind.STRAIGHT, mapOf(Side.TOP to EdgeKind.TAB),
        )
        val topBlank = buildJigsawPathSpec(
            cell, EdgeKind.STRAIGHT, mapOf(Side.TOP to EdgeKind.BLANK),
        )
        // TOP 边外法线 = (0,-1)（屏幕 y 向上为负）：TAB 齿头控制点/终点 y < top(200)；
        // BLANK 反向凹入，齿头 y > top（进入片内）。
        val tabHeadYs = topTab.commands.filterIsInstance<PathCmd.CubicTo>()
            .flatMap { listOf(it.y1, it.y2, it.y3) }
        val blankHeadYs = topBlank.commands.filterIsInstance<PathCmd.CubicTo>()
            .flatMap { listOf(it.y1, it.y2, it.y3) }
        assertTrue("TAB top should bulge above y=200, min=${tabHeadYs.min()}", tabHeadYs.min() < 200f)
        assertTrue("BLANK top should recess below y=200, max=${blankHeadYs.max()}", blankHeadYs.max() > 200f)
    }

    @Test
    fun edgeTableComplementaryKindsOnSharedEdgesAndStraightBorders() {
        val table = JigsawEdgeTable(n = 3, seed = 88213L)
        // 外边界全部 STRAIGHT。
        for (c in 0..2) {
            assertEquals(EdgeKind.STRAIGHT, table.edge(0, c, Side.TOP))
            assertEquals(EdgeKind.STRAIGHT, table.edge(2, c, Side.BOTTOM))
        }
        for (r in 0..2) {
            assertEquals(EdgeKind.STRAIGHT, table.edge(r, 0, Side.LEFT))
            assertEquals(EdgeKind.STRAIGHT, table.edge(r, 2, Side.RIGHT))
        }
        // 每条内部横边：上片 BOTTOM 与下片 TOP 互补。
        for (r in 0 until 2) {
            for (c in 0..2) {
                val upper = table.edge(r, c, Side.BOTTOM)
                val lower = table.edge(r + 1, c, Side.TOP)
                assertTrue("hEdge r=$r c=$c: $upper vs $lower",
                    (upper == EdgeKind.TAB && lower == EdgeKind.BLANK) ||
                        (upper == EdgeKind.BLANK && lower == EdgeKind.TAB))
            }
        }
        // 每条内部竖边：左片 RIGHT 与右片 LEFT 互补。
        for (r in 0..2) {
            for (c in 0 until 2) {
                val left = table.edge(r, c, Side.RIGHT)
                val right = table.edge(r, c + 1, Side.LEFT)
                assertTrue("vEdge r=$r c=$c: $left vs $right",
                    (left == EdgeKind.TAB && right == EdgeKind.BLANK) ||
                        (left == EdgeKind.BLANK && right == EdgeKind.TAB))
            }
        }
    }

    @Test
    fun tablePathSpecCommandCountMatchesNonStraightSides() {
        val table = JigsawEdgeTable(n = 4, seed = 88213L)
        val cellPx = 320f
        val rect = DRect(0f, 0f, cellPx, cellPx)
        for (row in 0..3) {
            for (col in 0..3) {
                val spec = table.pathSpec(row, col, rect)
                val sides = listOf(
                    table.edge(row, col, Side.TOP),
                    table.edge(row, col, Side.RIGHT),
                    table.edge(row, col, Side.BOTTOM),
                    table.edge(row, col, Side.LEFT),
                )
                val nonStraight = sides.count { it != EdgeKind.STRAIGHT }
                // 每条非直边 3 个 CubicTo；总命令 = 1 MoveTo + 每边 1 LineTo 终点
                // （直边 1 条；齿边额外 1 条齿根 LineTo + 3 Cubic + 1 条终点 LineTo，
                //  即齿边贡献 2 LineTo + 3 Cubic）+ 1 Close。
                val expectedCubics = nonStraight * 3
                assertEquals("cubic count r=$row c=$col", expectedCubics, cubicCount(spec.commands))
                assertTrue(spec.commands.first() is PathCmd.MoveTo)
                assertTrue(spec.commands.last() is PathCmd.Close)
            }
        }
    }

    @Test
    fun sameSeedProducesSameTableAndDifferentSeedDiffers() {
        val a = JigsawEdgeTable(5, 123L)
        val b = JigsawEdgeTable(5, 123L)
        val c = JigsawEdgeTable(5, 456L)
        for (r in 0..4) for (col in 0..4) {
            assertEquals(a.edge(r, col, Side.RIGHT), b.edge(r, col, Side.RIGHT))
        }
        // 统计上不同种子不应整张表相同（固定边序随机流）。
        var differences = 0
        for (r in 0..4) for (col in 0..4) {
            if (a.edge(r, col, Side.BOTTOM) != c.edge(r, col, Side.BOTTOM)) differences++
            if (a.edge(r, col, Side.RIGHT) != c.edge(r, col, Side.RIGHT)) differences++
        }
        assertTrue("different seeds should yield different edge tables", differences > 0)
    }
}
