package io.github.boulea7.spatialpuzzle.mr

/**
 * MR 平面跟踪恢复状态机（WP9 纯 Kotlin 内核，SPEC §2.4/§12、任务 WP9 契约）。
 *
 * 真机 PlaneTracking 运行时（deferred Stage 包）把锚点更新/移除/位姿过期事件
 * 喂给本 reducer；它只维护状态与截止时间，不持有 BoardFrame——RECOVERING 期间
 * Stage 继续使用上一帧 [PlaneCandidate]/[io.github.boulea7.spatialpuzzle.domain.puzzle.BoardFrame]
 * （「保留最后 frame」），因此棋盘与散片不消失、不跳变。
 *
 * 时间规则（虚拟毫秒时钟注入，JVM 可确定性测试）：
 * - 锚点位姿超过 [STALE_TIMEOUT_MS] = 300 ms 未刷新，或选中锚点被移除
 *   → [PlaneTrackingStatus.RECOVERING]，保留 selectedId 与最后新鲜时间，
 *   恢复截止 = now + [RECOVERY_GRACE_MS] = 5000 ms；
 * - 宽限期内收到任意有效 [PlaneRecoveryReducer.onAnchorUpdate]
 *   → [PlaneTrackingStatus.TRACKING]，清除截止；
 * - 超过恢复截止仍未刷新 → [PlaneTrackingStatus.FAILED]（Stage 提示
 *   plane_lost/plane_none 并引导返回面板模式）；
 * - 初始 [PlaneTrackingStatus.SEARCHING]：[SEARCH_TIMEOUT_MS] = 3500 ms
 *   内无锚点 → FAILED（或运行时直接调 [searchTimedOut]）。
 *
 * FAILED 是终态；重新进入房间/重新搜索由 Stage 创建新的 reducer 实例。
 */
enum class PlaneTrackingStatus { SEARCHING, TRACKING, RECOVERING, FAILED }

/**
 * 平面运行时状态快照。
 *
 * @param status 当前状态。
 * @param selectedId 选中的平面/锚点 id（RECOVERING 保留，供恢复匹配与日志）。
 * @param lastFreshAtMs 最后一次收到该平面新鲜锚点更新的时间戳；无则 null。
 * @param recoveryDeadlineMs RECOVERING 的恢复截止时间戳；其余状态 null。
 */
data class PlaneRuntimeState(
    val status: PlaneTrackingStatus,
    val selectedId: String?,
    val lastFreshAtMs: Long?,
    val recoveryDeadlineMs: Long?,
)

class PlaneRecoveryReducer(
    private val staleTimeoutMs: Long = STALE_TIMEOUT_MS,
    private val recoveryGraceMs: Long = RECOVERY_GRACE_MS,
    private val searchTimeoutMs: Long = SEARCH_TIMEOUT_MS,
) {
    var state: PlaneRuntimeState = PlaneRuntimeState(
        status = PlaneTrackingStatus.SEARCHING,
        selectedId = null,
        lastFreshAtMs = null,
        recoveryDeadlineMs = null,
    )
        private set

    /** SEARCHING 起点（首次 tick/事件时钟）；用于 3.5s 搜索超时。 */
    private var searchStartedAtMs: Long? = null

    /**
     * 收到平面锚点新鲜更新。
     * - SEARCHING → TRACKING 并选中 [id]；
     * - TRACKING → 刷新 lastFreshAtMs/selectedId；
     * - RECOVERING → 宽限内恢复成功 → TRACKING（若 id 变化则改选新平面）；
     * - FAILED → 终态忽略。
     */
    fun onAnchorUpdate(now: Long, id: String) {
        if (id.isBlank()) return
        when (state.status) {
            PlaneTrackingStatus.SEARCHING,
            PlaneTrackingStatus.RECOVERING -> {
                state = PlaneRuntimeState(
                    status = PlaneTrackingStatus.TRACKING,
                    selectedId = id,
                    lastFreshAtMs = now,
                    recoveryDeadlineMs = null,
                )
            }
            PlaneTrackingStatus.TRACKING -> {
                state = state.copy(selectedId = id, lastFreshAtMs = now)
            }
            PlaneTrackingStatus.FAILED -> Unit
        }
    }

    /**
     * 选中锚点被跟踪系统移除：TRACKING → RECOVERING（保留最后 frame 所需的
     * selectedId/lastFreshAtMs）；RECOVERING 中再次移除则把宽限截止顺延。
     * 非选中 id 的移除事件忽略。
     */
    fun onAnchorRemoved(now: Long, id: String) {
        if (id.isBlank() || state.selectedId != id) return
        when (state.status) {
            PlaneTrackingStatus.TRACKING -> enterRecovering(now)
            PlaneTrackingStatus.RECOVERING ->
                state = state.copy(recoveryDeadlineMs = now + recoveryGraceMs)
            else -> Unit
        }
    }

    /**
     * 运行时报告位姿过期（超过跟踪系统的新鲜度阈值）：TRACKING → RECOVERING。
     * 幂等：已在 RECOVERING/其他状态不重置截止（避免过期回调反复续命）。
     */
    fun onPoseStale(now: Long) {
        if (state.status == PlaneTrackingStatus.TRACKING) enterRecovering(now)
    }

    /**
     * 时钟推进：
     * - SEARCHING：首次调用记录搜索起点，超过 [searchTimeoutMs] → FAILED；
     * - TRACKING：若 lastFreshAtMs 距今超过 [staleTimeoutMs]，自动进入 RECOVERING
     *   （与 [onPoseStale] 同一 300ms 规则的内核兜底）；
     * - RECOVERING：到达/超过 recoveryDeadlineMs → FAILED。
     */
    fun tick(now: Long) {
        when (state.status) {
            PlaneTrackingStatus.SEARCHING -> {
                val start = searchStartedAtMs ?: now.also { searchStartedAtMs = it }
                if (now - start >= searchTimeoutMs) {
                    state = state.copy(status = PlaneTrackingStatus.FAILED)
                }
            }
            PlaneTrackingStatus.TRACKING -> {
                val lastFresh = state.lastFreshAtMs
                if (lastFresh != null && now - lastFresh > staleTimeoutMs) {
                    enterRecovering(now)
                }
            }
            PlaneTrackingStatus.RECOVERING -> {
                val deadline = state.recoveryDeadlineMs
                if (deadline != null && now >= deadline) {
                    state = state.copy(status = PlaneTrackingStatus.FAILED, recoveryDeadlineMs = null)
                }
            }
            PlaneTrackingStatus.FAILED -> Unit
        }
    }

    /** 运行时搜索阶段主动超时（如平面检测会话结束仍无候选）：SEARCHING → FAILED。 */
    fun searchTimedOut(now: Long) {
        if (state.status == PlaneTrackingStatus.SEARCHING) {
            searchStartedAtMs = searchStartedAtMs ?: now
            state = state.copy(status = PlaneTrackingStatus.FAILED)
        }
    }

    private fun enterRecovering(now: Long) {
        state = PlaneRuntimeState(
            status = PlaneTrackingStatus.RECOVERING,
            selectedId = state.selectedId,
            lastFreshAtMs = state.lastFreshAtMs,
            recoveryDeadlineMs = now + recoveryGraceMs,
        )
    }

    companion object {
        /** 位姿/锚点新鲜度超时（毫秒）：300ms。 */
        const val STALE_TIMEOUT_MS: Long = 300L

        /** 恢复宽限（毫秒）：5000ms。 */
        const val RECOVERY_GRACE_MS: Long = 5_000L

        /** 首次搜索超时（毫秒）：3500ms。 */
        const val SEARCH_TIMEOUT_MS: Long = 3_500L
    }
}
