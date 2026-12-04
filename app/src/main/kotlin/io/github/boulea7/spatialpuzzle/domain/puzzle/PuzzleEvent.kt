package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * reducer 产出的领域事件（UI 据此播放音效/触觉/高亮/完成演出，SPEC §6）。
 * 非法意图按任务契约返回同一 state 与空事件，不发 [Rejected]；
 * [Rejected] 预留给后续 UI 显式反馈通道（如不可用操作的可执行提示）。
 */
sealed class PuzzleEvent {
    /** 片对位锁定（单调；随后该 pieceId 的撤销条目被清空）。 */
    data class PieceLocked(val pieceId: String, val cell: Cell) : PuzzleEvent()

    /** 松手吸附到格（无论对错都有磁吸反馈）；[correct] 表示是否对位。 */
    data class SnapAligned(val pieceId: String, val cell: Cell, val correct: Boolean) : PuzzleEvent()

    /** 提示展示：高亮 [pieceId] 的目标 [target] 至 [expiresAtMs]。 */
    data class HintShown(val pieceId: String, val target: Cell, val expiresAtMs: Long) : PuzzleEvent()

    /** 全部 N² 片锁定，对局完成（计时结算、战绩落账、完成演出）。 */
    data object PuzzleCompleted : PuzzleEvent()

    /** 预留：操作被拒绝的可解释原因（WP6 UI 文案通道使用）。 */
    data class Rejected(val reason: String) : PuzzleEvent()
}

/** reducer 结果：新状态 + 本次意图产生的事件（事件顺序即发生顺序）。 */
data class Reduction(val state: PuzzleState, val events: List<PuzzleEvent>)
