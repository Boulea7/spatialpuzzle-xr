package io.github.boulea7.spatialpuzzle.domain.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP3 齿边表与路径规格测试（SPEC §2.2、§11.1 JigsawEdgeTableTest）：
 * n=3/4/5 × 20 种子每条内部边互补、外边界全直、同种子稳定、异种子有统计差异、
 * metrics 比值合法、PathSpec 非空且 TAB/BLANK/STRAIGHT 命令形态正确。
 */
class JigsawEdgeTableTest {

    @Test
    fun internalEdgesAreComplementaryAndOuterBoundaryStraightForAllSeeds() {
        for (n in listOf(3, 4, 5)) {
            for (seed in 0L until 20L) {
                val table = JigsawEdgeTable(n, seed)
                val tag = "n=$n seed=$seed"

                // 内部横边：(r,c) 底边 vs (r+1,c) 顶边 必须 TAB/BLANK 互补。
                for (r in 0 until n - 1) {
                    for (c in 0 until n) {
                        val upperBottom = table.edge(r, c, Side.BOTTOM)
                        val lowerTop = table.edge(r + 1, c, Side.TOP)
                        assertTrue("$tag h($r,$c) upperBottom=$upperBottom", upperBottom != EdgeKind.STRAIGHT)
                        assertTrue("$tag h($r,$c) lowerTop=$lowerTop", lowerTop != EdgeKind.STRAIGHT)
                        assertEquals(
                            "$tag horizontal shared edge must be complementary",
                            complement(upperBottom),
                            lowerTop,
                        )
                    }
                }

                // 内部竖边：(r,c) 右边 vs (r,c+1) 左边 互补。
                for (r in 0 until n) {
                    for (c in 0 until n - 1) {
                        val leftRight = table.edge(r, c, Side.RIGHT)
                        val rightLeft = table.edge(r, c + 1, Side.LEFT)
                        assertTrue("$tag v($r,$c) leftRight=$leftRight", leftRight != EdgeKind.STRAIGHT)
                        assertTrue("$tag v($r,$c) rightLeft=$rightLeft", rightLeft != EdgeKind.STRAIGHT)
                        assertEquals(
                            "$tag vertical shared edge must be complementary",
                            complement(leftRight),
                            rightLeft,
                        )
                    }
                }

                // 外边界全 STRAIGHT。
                for (c in 0 until n) {
                    assertEquals("$tag top outer ($c)", EdgeKind.STRAIGHT, table.edge(0, c, Side.TOP))
                    assertEquals("$tag bottom outer ($c)", EdgeKind.STRAIGHT, table.edge(n - 1, c, Side.BOTTOM))
                }
                for (r in 0 until n) {
                    assertEquals("$tag left outer ($r)", EdgeKind.STRAIGHT, table.edge(r, 0, Side.LEFT))
                    assertEquals("$tag right outer ($r)", EdgeKind.STRAIGHT, table.edge(r, n - 1, Side.RIGHT))
                }
            }
        }
    }

    @Test
    fun sameSeedTableIsStable() {
        val a = JigsawEdgeTable(4, 88213L)
        val b = JigsawEdgeTable(4, 88213L)
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                Side.entries.forEach { side ->
                    assertEquals(a.edge(r, c, side), b.edge(r, c, side))
                }
            }
        }
    }

    @Test
    fun differentSeedsProduceStatisticallyDifferentTables() {
        fun signature(seed: Long, n: Int = 5): String {
            val t = JigsawEdgeTable(n, seed)
            return buildString {
                for (r in 0 until n) for (c in 0 until n) Side.entries.forEach { s ->
                    append(t.edge(r, c, s).name.first())
                }
            }
        }
        val signatures = (1L..20L).map { signature(it) }.toSet()
        assertTrue("20 seeds should yield multiple edge tables, got ${signatures.size}", signatures.size > 1)

        // 统计差异：跨种子 TAB 总数不应全部相同（每条内部边一个布尔，约一半 TAB）。
        val tabCounts = (1L..20L).map { seed ->
            val t = JigsawEdgeTable(5, seed)
            var tabs = 0
            for (r in 0 until 5) for (c in 0 until 5) {
                if (t.edge(r, c, Side.BOTTOM) == EdgeKind.TAB) tabs++
                if (t.edge(r, c, Side.RIGHT) == EdgeKind.TAB) tabs++
            }
            tabs
        }
        assertTrue("tab counts across seeds should vary: $tabCounts", tabCounts.toSet().size > 1)
        // 5×5 内部边共 40 条（20 横 + 20 竖），TAB 数应在合理统计区间。
        tabCounts.forEach { count -> assertTrue("tab count $count within 0..40", count in 0..40) }
    }

    @Test
    fun metricsRatiosAreLegal() {
        val metrics = JigsawEdgeTable(4, 1L).metrics(cellSizePx = 100f)
        assertEquals(18f, metrics.depth, 1e-6f)
        assertEquals(28f, metrics.tabWidth, 1e-6f)
        assertTrue(metrics.depth > 0f && metrics.tabWidth > metrics.depth)

        val m640 = JigsawEdgeTable(4, 1L).metrics(640f)
        assertEquals(640f * 0.18f, m640.depth, 1e-4f)
        assertEquals(640f * 0.28f, m640.tabWidth, 1e-4f)
        // 比值合法区间：齿深 < 半边长（不吞掉相邻格），齿宽 < 边长。
        assertTrue(metrics.depth / 100f in 0f..0.5f)
        assertTrue(metrics.tabWidth / 100f in 0f..1f)
    }

    @Test
    fun pathSpecIsNonEmptyAndMapsEdgeKinds() {
        val cell = FloatRect(left = 0f, top = 0f, right = 100f, bottom = 100f)

        val straight = buildJigsawPathSpec(cell, EdgeKind.STRAIGHT, emptyMap())
        assertTrue(straight.commands.size >= 5) // MoveTo + 4 LineTo + Close
        assertEquals(PathCmd.MoveTo(0f, 0f), straight.commands.first())
        assertEquals(PathCmd.Close, straight.commands.last())
        assertFalse("straight outline has no cubics", straight.commands.any { it is PathCmd.CubicTo })

        val tab = buildJigsawPathSpec(cell, EdgeKind.TAB, emptyMap())
        assertTrue("tab spec non-empty", tab.commands.size > straight.commands.size)
        assertTrue("tab spec has cubic beziers", tab.commands.any { it is PathCmd.CubicTo })
        // 四边全 TAB：齿形凸出到 cell 外（TOP 边齿尖 y = -18）。
        val tabCoords = tab.commands.flatMap { cmd ->
            when (cmd) {
                is PathCmd.MoveTo -> listOf(cmd.x, cmd.y)
                is PathCmd.LineTo -> listOf(cmd.x, cmd.y)
                is PathCmd.CubicTo -> listOf(cmd.x1, cmd.y1, cmd.x2, cmd.y2, cmd.x3, cmd.y3)
                PathCmd.Close -> emptyList()
            }
        }
        assertTrue("TAB outline must extend outside the cell", tabCoords.any { it < -1e-3f || it > 100f + 1e-3f })

        val blank = buildJigsawPathSpec(cell, EdgeKind.BLANK, emptyMap())
        assertTrue("blank spec has cubics", blank.commands.any { it is PathCmd.CubicTo })
        // BLANK 凹入片内：所有坐标都在 cell 矩形内（含边界）。
        val blankCoords = blank.commands.flatMap { cmd ->
            when (cmd) {
                is PathCmd.MoveTo -> listOf(cmd.x, cmd.y)
                is PathCmd.LineTo -> listOf(cmd.x, cmd.y)
                is PathCmd.CubicTo -> listOf(cmd.x1, cmd.y1, cmd.x2, cmd.y2, cmd.x3, cmd.y3)
                PathCmd.Close -> emptyList()
            }
        }
        assertTrue("BLANK outline must stay inside the cell", blankCoords.all { it in -1e-3f..100f + 1e-3f })

        // TAB 与 BLANK 命令坐标逐点不同（符号互补）。
        assertFalse(tab.commands == blank.commands)
    }

    @Test
    fun tablePathSpecUsesComplementarySides() {
        val table = JigsawEdgeTable(3, 42L)
        val cell = FloatRect(0f, 0f, 200f, 200f)
        val spec = table.pathSpec(row = 1, col = 1, cell = cell)
        assertTrue(spec.commands.isNotEmpty())
        assertEquals(PathCmd.Close, spec.commands.last())
        // 中心片四侧都是内部边：必有齿形命令（cubic）。
        assertTrue(spec.commands.any { it is PathCmd.CubicTo })

        // 角片 (0,0)：TOP/LEFT 直边，BOTTOM/RIGHT 内部齿边。
        val corner = table.pathSpec(row = 0, col = 0, cell = cell)
        val lineCount = corner.commands.count { it is PathCmd.LineTo }
        val cubicCount = corner.commands.count { it is PathCmd.CubicTo }
        assertTrue("corner piece has two jigsaw sides -> 6 cubics (3 per side), got $cubicCount", cubicCount == 6)
        assertTrue("corner piece keeps straight segments", lineCount >= 4)
    }

    private fun complement(kind: EdgeKind): EdgeKind = when (kind) {
        EdgeKind.TAB -> EdgeKind.BLANK
        EdgeKind.BLANK -> EdgeKind.TAB
        EdgeKind.STRAIGHT -> EdgeKind.STRAIGHT
    }
}
