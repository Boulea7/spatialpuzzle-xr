package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * 对局意图（SPEC §2.3 状态机输入表）。UI 与 MR 渲染只发意图，不直接改状态。
 *
 * 拖拽通道约定（SPEC §5.3.2）：UI 仅在指针越过拖拽 slop 后才发 [Grab]，
 * 纯单击选中不产生 Grab→Release 周期，因此不计数；引擎对每个匹配的
 * Grab→[Release] / [KeyboardPlace] 计一次 moves（操作量），与该约定对齐。
 */
sealed class PuzzleIntent {
    /** READY → PLAYING，记录 startedAtMs。 */
    data object Start : PuzzleIntent()

    /** 抓起一片（READY 下首次 Grab 自动 Start 并起计时）。 */
    data class Grab(val pieceId: String) : PuzzleIntent()

    /** 拖拽中更新被抓片的归一化逻辑坐标（只改瞬时 dragU/dragV，不改 placement）。 */
    data class Drag(val pieceId: String, val u: Double, val v: Double) : PuzzleIntent()

    /** 松手：按 [SnapMath.snapCell] 判定格位并走吸附/锁定/撤销路径。 */
    data class Release(val pieceId: String, val u: Double, val v: Double) : PuzzleIntent()

    /** 取消拖拽（指针中断/系统取消）：原 placement 放回，不计步。 */
    data object CancelDrag : PuzzleIntent()

    /** 键盘等价放置：选中片 + 方向键光标格 + Enter，直接以 [cell] 走同一判定路径。 */
    data class KeyboardPlace(val pieceId: String, val cell: Cell) : PuzzleIntent()

    /** 提示：计数 + 置 3s HintMark + HintShown 事件。 */
    data object Hint : PuzzleIntent()

    /** 撤销最近一个属于当前未锁片的非锁定放置。 */
    data object Undo : PuzzleIntent()

    /** 暂停：冻结计时并取消进行中拖拽。 */
    data object Pause : PuzzleIntent()

    /** 恢复：暂停缺口从计时中扣除。 */
    data object Resume : PuzzleIntent()

    /**
     * 重开：清空全部局内历史回到 READY。[seed] 非空时更新配置种子；
     * WP3 的 PuzzleLayout 将按种子重建托盘顺序/MR 散片（WP2 先复位到托盘槽位）。
     */
    data class Restart(val seed: Long? = null) : PuzzleIntent()
}
