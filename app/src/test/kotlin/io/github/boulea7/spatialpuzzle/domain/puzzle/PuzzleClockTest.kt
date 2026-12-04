package io.github.boulea7.spatialpuzzle.domain.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ActiveTimer] / [MutableClock] / [formatMmSs] 契约测试（WP2）：
 * 只累加 RUNNING 区间，暂停缺口排除，端点格式化钉死。
 */
class PuzzleClockTest {

    @Test
    fun accumulates() {
        val timer = ActiveTimer()
        assertFalse(timer.isRunning)

        timer.start(0L)
        assertTrue(timer.isRunning)
        assertEquals(1_500L, timer.elapsed(1_500L))
        assertEquals(3_250L, timer.elapsed(3_250L))

        timer.pause(4_000L)
        assertFalse(timer.isRunning)
        // 暂停后再看任意墙钟时刻，累计值冻结在结算点 4000。
        assertEquals(4_000L, timer.elapsed(99_999L))
    }

    @Test
    fun pauseFreezes() {
        val timer = ActiveTimer()
        timer.start(100L)
        timer.pause(500L)
        assertEquals(400L, timer.elapsed(10_000L))

        // 未 start 就 pause 是幂等 no-op。
        val idle = ActiveTimer()
        idle.pause(1_000L)
        assertEquals(0L, idle.elapsed(2_000L))
    }

    @Test
    fun multiPause() {
        val timer = ActiveTimer()
        timer.start(0L)
        timer.pause(1_000L) // 第一段 1000
        assertEquals(1_000L, timer.elapsed(5_000L))

        timer.resume(5_000L) // 暂停缺口 4000 不计
        timer.pause(6_000L) // 第二段 1000
        assertEquals(2_000L, timer.elapsed(99_999L))

        timer.resume(100_000L)
        assertEquals(2_000L, timer.elapsed(100_000L))
        assertEquals(2_500L, timer.elapsed(100_500L))
        timer.pause(100_500L)
        assertEquals(2_500L, timer.elapsed(200_000L))

        timer.reset()
        assertEquals(0L, timer.elapsed(123L))
        assertFalse(timer.isRunning)
    }

    @Test
    fun mutableClockAdvances() {
        val clock = MutableClock(10L)
        assertEquals(10L, clock.nowMs())
        assertEquals(25L, clock.advance(15L))
        assertEquals(25L, clock.nowMs())
        assertEquals(0L, MutableClock().nowMs())
    }

    @Test
    fun formatMmSsEndpoints() {
        assertEquals("00:00", formatMmSs(0L))
        assertEquals("00:59", formatMmSs(59_000L))
        assertEquals("01:00", formatMmSs(60_000L))
        assertEquals("59:59", formatMmSs(3_599_000L))
        assertEquals("45:00", formatMmSs(2_700_000L))
        // 分钟不封顶：超过 59 分钟继续进位。
        assertEquals("60:00", formatMmSs(3_600_000L))
        // 负时长防御性归零。
        assertEquals("00:00", formatMmSs(-1L))
    }
}
