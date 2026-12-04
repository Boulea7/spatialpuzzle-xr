package io.github.boulea7.spatialpuzzle.mr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * WP9 [PlaneRecoveryReducer] 状态转换与超时契约（任务验收）：
 * SEARCHING→TRACKING、3.5s 搜索超时；TRACKING→RECOVERING（300ms stale/
 * 锚点移除）并保留 selectedId；5s 宽限内刷新→TRACKING；宽限超时→FAILED；
 * FAILED 终态；RECOVERING 中重复移除顺延截止。
 */
class PlaneRecoveryTest {

    private fun reducer() = PlaneRecoveryReducer()

    @Test
    fun startsSearchingWithNoSelection() {
        val r = reducer()
        assertEquals(PlaneTrackingStatus.SEARCHING, r.state.status)
        assertNull(r.state.selectedId)
        assertNull(r.state.lastFreshAtMs)
        assertNull(r.state.recoveryDeadlineMs)
    }

    @Test
    fun anchorUpdateMovesSearchingToTracking() {
        val r = reducer()
        r.onAnchorUpdate(now = 1_000L, id = "desk-42")
        assertEquals(PlaneTrackingStatus.TRACKING, r.state.status)
        assertEquals("desk-42", r.state.selectedId)
        assertEquals(1_000L, r.state.lastFreshAtMs)
        assertNull(r.state.recoveryDeadlineMs)

        // 后续更新刷新新鲜时间与 id。
        r.onAnchorUpdate(now = 1_300L, id = "desk-42")
        assertEquals(1_300L, r.state.lastFreshAtMs)
    }

    @Test
    fun searchTimesOutAfter3500MsOfTicks() {
        val r = reducer()
        r.tick(0L) // 记录搜索起点 0。
        r.tick(3_499L)
        assertEquals(PlaneTrackingStatus.SEARCHING, r.state.status)
        r.tick(3_500L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
    }

    @Test
    fun searchTimedOutTransitionsImmediatelyFromSearching() {
        val r = reducer()
        r.searchTimedOut(now = 2_000L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
    }

    @Test
    fun poseStaleEntersRecoveringAndKeepsSelectionUntilGraceDeadline() {
        val r = reducer()
        r.onAnchorUpdate(now = 1_000L, id = "desk-1")
        r.onPoseStale(now = 1_301L)

        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)
        // 保留最后 frame 所需的选中 id 与最后新鲜时间。
        assertEquals("desk-1", r.state.selectedId)
        assertEquals(1_000L, r.state.lastFreshAtMs)
        // 宽限 5000ms：截止 6301。
        assertEquals(6_301L, r.state.recoveryDeadlineMs)

        r.tick(6_300L)
        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)
        r.tick(6_301L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
        assertNull(r.state.recoveryDeadlineMs)
    }

    @Test
    fun anchorRemovalOfSelectedPlaneEntersRecoveringButUnrelatedRemovalIgnored() {
        val r = reducer()
        r.onAnchorUpdate(now = 0L, id = "desk-1")
        r.onAnchorRemoved(now = 100L, id = "wall-9")
        assertEquals(PlaneTrackingStatus.TRACKING, r.state.status)

        r.onAnchorRemoved(now = 200L, id = "desk-1")
        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)
        assertEquals("desk-1", r.state.selectedId)
        assertEquals(5_200L, r.state.recoveryDeadlineMs)
    }

    @Test
    fun freshAnchorDuringGraceRecoversToTracking() {
        val r = reducer()
        r.onAnchorUpdate(now = 0L, id = "desk-1")
        r.onPoseStale(now = 300L)
        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)

        r.onAnchorUpdate(now = 2_000L, id = "desk-1")
        assertEquals(PlaneTrackingStatus.TRACKING, r.state.status)
        assertEquals("desk-1", r.state.selectedId)
        assertEquals(2_000L, r.state.lastFreshAtMs)
        assertNull(r.state.recoveryDeadlineMs)

        // 200ms 后 tick 仍新鲜（300ms stale 阈值内）。
        r.tick(2_200L)
        assertEquals(PlaneTrackingStatus.TRACKING, r.state.status)
    }

    @Test
    fun tickAutoEntersRecoveringAfter300MsWithoutFreshUpdate() {
        val r = reducer()
        r.onAnchorUpdate(now = 0L, id = "desk-1")
        r.tick(300L) // 恰好 300ms：条件是 > 300，仍 TRACKING。
        assertEquals(PlaneTrackingStatus.TRACKING, r.state.status)
        r.tick(301L)
        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)
        assertEquals(5_301L, r.state.recoveryDeadlineMs)
    }

    @Test
    fun repeatedRemovalDuringRecoveryExtendsGraceDeadline() {
        val r = reducer()
        r.onAnchorUpdate(now = 0L, id = "desk-1")
        r.onPoseStale(now = 100L) // deadline 5100。
        r.onAnchorRemoved(now = 200L, id = "desk-1") // 顺延到 5200。
        assertEquals(5_200L, r.state.recoveryDeadlineMs)

        r.tick(5_150L) // 旧截止 5100 已过，但顺延窗口仍在。
        assertEquals(PlaneTrackingStatus.RECOVERING, r.state.status)
        r.tick(5_200L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
    }

    @Test
    fun failedIsTerminalAndIgnoresLaterUpdates() {
        val r = reducer()
        r.searchTimedOut(now = 1L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)

        r.onAnchorUpdate(now = 5_000L, id = "desk-1")
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
        r.onPoseStale(now = 5_100L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
        r.onAnchorRemoved(now = 5_200L, id = "desk-1")
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
        r.tick(9_999L)
        assertEquals(PlaneTrackingStatus.FAILED, r.state.status)
    }

    @Test
    fun blankAnchorIdsAreIgnored() {
        val r = reducer()
        r.onAnchorUpdate(now = 1L, id = "  ")
        assertEquals(PlaneTrackingStatus.SEARCHING, r.state.status)
        r.onAnchorRemoved(now = 2L, id = "")
        assertEquals(PlaneTrackingStatus.SEARCHING, r.state.status)
    }
}
