package io.github.boulea7.spatialpuzzle.domain.records

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP4 战绩聚合测试（SPEC §7.3、§11.1 BestStatsTest）：
 * 时间/步数独立 min、完成计数、recent 截断 20、跨 imageKey/gridN 隔离、
 * 空列表安全、坏记录跳过。
 */
class BestStatsTest {

    private fun record(
        imageKey: String = "builtin:bricks",
        gridN: Int = 4,
        elapsedMs: Long = 100_000L,
        moves: Int = 20,
        completedAt: Long = 1_700_000_000_000L,
        seed: Long = 1L,
        hints: Int = 0,
        puzzleId: String = "$imageKey-$gridN-$seed",
    ) = PuzzleRecord(
        puzzleId = puzzleId,
        imageKey = imageKey,
        gridN = gridN,
        seed = seed,
        elapsedMs = elapsedMs,
        moves = moves,
        hintsUsed = hints,
        completedAtEpochMs = completedAt,
        titleZh = "日落群山",
        titleEn = "Sunset Mountains",
    )

    @Test
    fun emptyRecordsProducesEmptySnapshot() {
        val snap = aggregate(emptyList())
        assertTrue(snap.best.isEmpty())
        assertEquals(0, snap.completedCount)
        assertTrue(snap.recent.isEmpty())
    }

    @Test
    fun bestTimeAndBestMovesTakeIndependentMin() {
        // 第一局：时间短但步数多；第二局：时间长但步数少 → 两项分别来自不同局。
        val records = listOf(
            record(elapsedMs = 60_000L, moves = 40, completedAt = 100L),
            record(elapsedMs = 120_000L, moves = 12, completedAt = 200L),
            record(elapsedMs = 90_000L, moves = 30, completedAt = 300L),
        )
        val snap = aggregate(records)
        val best = snap.best[recordKey("builtin:bricks", 4)]!!
        assertEquals(60_000L, best.bestTimeMs)
        assertEquals(12, best.bestMoves)
        assertEquals(3, snap.completedCount)
    }

    @Test
    fun keysAreIsolatedByImageKeyAndGridN() {
        val records = listOf(
            record(imageKey = "builtin:bricks", gridN = 3, elapsedMs = 10_000L, moves = 9),
            record(imageKey = "builtin:bricks", gridN = 4, elapsedMs = 20_000L, moves = 16),
            record(imageKey = "builtin:bricks", gridN = 5, elapsedMs = 30_000L, moves = 25),
            record(imageKey = "user:photo-1", gridN = 4, elapsedMs = 5_000L, moves = 8),
        )
        val snap = aggregate(records)
        assertEquals(4, snap.best.size)
        assertEquals(BestEntry(10_000L, 9), snap.best[recordKey("builtin:bricks", 3)])
        assertEquals(BestEntry(20_000L, 16), snap.best[recordKey("builtin:bricks", 4)])
        assertEquals(BestEntry(30_000L, 25), snap.best[recordKey("builtin:bricks", 5)])
        assertEquals(BestEntry(5_000L, 8), snap.best[recordKey("user:photo-1", 4)])
        assertEquals(4, snap.completedCount)
    }

    @Test
    fun recentIsSortedDescendingAndCappedAt20() {
        val records = (1..25).map { i ->
            record(
                seed = i.toLong(),
                completedAt = i * 1_000L,
                elapsedMs = i.toLong() * 1000L,
                moves = i,
                puzzleId = "p-$i",
            )
        }
        val snap = aggregate(records)
        assertEquals(20, snap.recent.size)
        // 最新完成的 20 条：时间戳 25000  down to 6000。
        assertEquals(25_000L, snap.recent.first().completedAtEpochMs)
        assertEquals(6_000L, snap.recent.last().completedAtEpochMs)
        assertEquals(25, snap.completedCount)
        // best 仍聚合全部 25 条（不受 recent 截断影响）。
        val best = snap.best[recordKey("builtin:bricks", 4)]!!
        assertEquals(1_000L, best.bestTimeMs)
        assertEquals(1, best.bestMoves)
    }

    @Test
    fun recentKeepsStableOrderForEqualTimestamps() {
        val records = listOf(
            record(seed = 1, completedAt = 500L, puzzleId = "a"),
            record(seed = 2, completedAt = 500L, puzzleId = "b"),
            record(seed = 3, completedAt = 900L, puzzleId = "c"),
        )
        val snap = aggregate(records)
        assertEquals(listOf("c", "a", "b"), snap.recent.map { it.puzzleId })
    }

    @Test
    fun corruptRecordsAreSkipped() {
        val good = record(completedAt = 1_000L)
        val badBlankKey = record(imageKey = "  ", completedAt = 2_000L)
        val badGrid = record(gridN = 99, completedAt = 3_000L)
        val badNegativeTime = record(elapsedMs = -1L, completedAt = 4_000L)
        val badZeroTimestamp = record(completedAt = 0L)
        val snap = aggregate(listOf(good, badBlankKey, badGrid, badNegativeTime, badZeroTimestamp))
        assertEquals(1, snap.completedCount)
        assertEquals(1, snap.recent.size)
        assertEquals("builtin:bricks#4", snap.best.keys.single())
        assertEquals(good, snap.recent.single())
        // recordKey 格式钉死。
        assertEquals("user:x#5", recordKey("user:x", 5))
        assertNull(snap.best["  #4"])
    }
}
