package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * 拼图状态机 reducer（SPEC §2.3）。纯 Kotlin、时钟注入、无 Android 依赖。
 *
 * 规则钉死（由 `PuzzleEngineTest` 不变量测试覆盖）：
 * - READY 下首次 [PuzzleIntent.Grab] 自动 Start 并起计时；
 * - 只有匹配当前抓取的 Release 才生效；吸附命中格 → Board，未命中 → 恢复原 placement；
 * - 每次有效 Release / KeyboardPlace 的 moves +1（纯点选不发 Grab，故不计数）；
 * - 吸附 ≠ 正确：任何格都发 [PuzzleEvent.SnapAligned]；仅对位派生 locked、
 *   发 [PuzzleEvent.PieceLocked]，并**清空 undoStack 中该 pieceId 的全部条目**
 *   （保证锁定单调：先错放入栈、后正确锁定、再 Undo 也不会解锁已锁片）；
 * - 只有「非锁定的位置变化」才压 [UndoEntry]，栈上限 [PuzzleTuning.UNDO_LIMIT]；
 * - 每次放置后 lockedCount == n² → COMPLETED、结算计时、发 [PuzzleEvent.PuzzleCompleted]；
 * - 任何 Release/KeyboardPlace 只改被操作的那一片，**不存在相邻合并/连锁路径**；
 * - 非法意图（PAUSED 下 Grab、COMPLETED 下 Release、抓已锁/未知片、并发 Grab 等）
 *   返回同一 state 与空事件；
 * - Pause 结算活跃计时并取消拖拽（不计步）；Resume 重置运行区间锚点，暂停缺口不计；
 * - Undo 只恢复当前未锁片的前序 placement，moves 只增不减。
 */
class PuzzleEngine(private val clock: Clock = SystemClock) {

    /** 构建 READY 新局（布局由调用方/WP3 PuzzleLayout 生成；本方法只包装初始状态）。 */
    fun newGame(
        config: PuzzleConfig,
        pieces: List<Piece>,
        trayOrder: List<String>,
        nowMs: Long,
    ): PuzzleState = PuzzleState(
        config = config,
        phase = Phase.READY,
        pieces = pieces,
        trayOrder = trayOrder,
    )

    /** 纯函数归约；[nowMs] 默认取注入时钟（测试显式传假时钟时间）。 */
    fun reduce(
        state: PuzzleState,
        intent: PuzzleIntent,
        nowMs: Long = clock.nowMs(),
    ): Reduction = when (intent) {
        is PuzzleIntent.Start -> reduceStart(state, nowMs)
        is PuzzleIntent.Grab -> reduceGrab(state, intent.pieceId, nowMs)
        is PuzzleIntent.Drag -> reduceDrag(state, intent.pieceId, intent.u, intent.v)
        is PuzzleIntent.Release -> reduceRelease(state, intent.pieceId, intent.u, intent.v, nowMs)
        is PuzzleIntent.CancelDrag -> reduceCancelDrag(state)
        is PuzzleIntent.KeyboardPlace -> reduceKeyboardPlace(state, intent.pieceId, intent.cell, nowMs)
        PuzzleIntent.Hint -> reduceHint(state, nowMs)
        PuzzleIntent.Undo -> reduceUndo(state)
        PuzzleIntent.Pause -> reducePause(state, nowMs)
        PuzzleIntent.Resume -> reduceResume(state, nowMs)
        is PuzzleIntent.Restart -> reduceRestart(state, intent.seed)
    }

    // ------------------------------------------------------------------ Start

    private fun reduceStart(state: PuzzleState, nowMs: Long): Reduction {
        if (state.phase != Phase.READY) return Reduction(state, emptyList())
        return Reduction(
            state.copy(
                phase = Phase.PLAYING,
                startedAtMs = nowMs,
                elapsedActiveMs = 0L,
                pausedAtEpochMs = null,
            ),
            emptyList(),
        )
    }

    // ------------------------------------------------------------------ Grab

    private fun reduceGrab(state: PuzzleState, pieceId: String, nowMs: Long): Reduction {
        // READY 首次 Grab 自动 Start 并起计时（SPEC §2.3）。
        val started = if (state.phase == Phase.READY) {
            state.copy(phase = Phase.PLAYING, startedAtMs = nowMs, elapsedActiveMs = 0L)
        } else {
            state
        }
        if (started.phase != Phase.PLAYING) return Reduction(state, emptyList())
        // 已有抓取（并发 Grab）→ 忽略。
        if (started.grabbedPieceId != null) return Reduction(state, emptyList())
        val piece = started.pieceById(pieceId) ?: return Reduction(state, emptyList())
        // 已锁定片不可抓。
        if (piece.locked) return Reduction(state, emptyList())

        return Reduction(
            started.copy(
                grabbedPieceId = pieceId,
                grabPreviousPlacement = piece.placement,
                dragU = null,
                dragV = null,
            ),
            emptyList(),
        )
    }

    // ------------------------------------------------------------------ Drag

    private fun reduceDrag(state: PuzzleState, pieceId: String, u: Double, v: Double): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        if (state.grabbedPieceId != pieceId) return Reduction(state, emptyList())
        return Reduction(state.copy(dragU = u, dragV = v), emptyList())
    }

    // --------------------------------------------------------------- Release

    private fun reduceRelease(
        state: PuzzleState,
        pieceId: String,
        u: Double,
        v: Double,
        nowMs: Long,
    ): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        // Release 必须匹配当前 Grab（UI 只在 slop 后发 Grab；纯点选不计数）。
        if (state.grabbedPieceId != pieceId) return Reduction(state, emptyList())
        val piece = state.pieceById(pieceId) ?: return Reduction(state, emptyList())

        // 一次完整 Grab→Release 周期计一步（无论命中与否）。
        val moves = state.moves + 1
        val cleared = state.copy(
            moves = moves,
            grabbedPieceId = null,
            grabPreviousPlacement = null,
            dragU = null,
            dragV = null,
        )

        val cell = SnapMath.snapCell(u, v, state.config.gridN)
        if (cell == null) {
            // 未命中棋盘：恢复抓取前 placement（Drag 从未改 placement，这里显式放回），
            // 位置未变化 → 不压撤销栈。
            val restored = cleared.withPiece(pieceId) { it.copy(placement = state.grabPreviousPlacement ?: it.placement) }
            return Reduction(restored, emptyList())
        }

        return placeOnCell(cleared, pieceId, cell, nowMs)
    }

    // --------------------------------------------------------- KeyboardPlace

    private fun reduceKeyboardPlace(
        state: PuzzleState,
        pieceId: String,
        cell: Cell,
        nowMs: Long,
    ): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        val piece = state.pieceById(pieceId) ?: return Reduction(state, emptyList())
        if (piece.locked) return Reduction(state, emptyList())

        val moved = state.copy(moves = state.moves + 1)
        return placeOnCell(moved, pieceId, cell, nowMs)
    }

    /**
     * 统一的「把片放到格」判定路径（Release 命中与 KeyboardPlace 共用）。
     * 调用方已完成 moves+1 与抓取态清理。
     */
    private fun placeOnCell(
        state: PuzzleState,
        pieceId: String,
        cell: Cell,
        nowMs: Long,
    ): Reduction {
        val piece = state.pieceById(pieceId) ?: return Reduction(state, emptyList())
        val correct = SnapMath.isCorrect(piece, cell)
        val events = mutableListOf<PuzzleEvent>(
            PuzzleEvent.SnapAligned(pieceId, cell, correct),
        )

        val newPlacement = Placement.Board(cell.row, cell.col)
        var next = state.withPiece(pieceId) { it.copy(placement = newPlacement) }

        if (correct) {
            // 对位锁定：发锁定事件，并清除该片全部撤销条目（锁定单调的关键）。
            events += PuzzleEvent.PieceLocked(pieceId, cell)
            next = next.copy(undoStack = next.undoStack.filterNot { it.pieceId == pieceId })
        } else {
            // 非锁定的位置变化才入栈（前序 placement），上限 50。
            val entry = UndoEntry(pieceId, piece.placement)
            next = next.copy(undoStack = (next.undoStack + entry).takeLast(PuzzleTuning.UNDO_LIMIT))
        }

        // 完成判定：全部 N² 锁定。
        if (next.lockedCount == next.config.gridN * next.config.gridN) {
            val settledElapsed = next.elapsedActiveMs +
                (nowMs - (next.startedAtMs ?: nowMs)).coerceAtLeast(0L)
            next = next.copy(
                phase = Phase.COMPLETED,
                elapsedActiveMs = settledElapsed,
                pausedAtEpochMs = null,
                grabbedPieceId = null,
                grabPreviousPlacement = null,
                dragU = null,
                dragV = null,
            )
            events += PuzzleEvent.PuzzleCompleted
        }

        return Reduction(next, events)
    }

    // ---------------------------------------------------------------- Hint

    private fun reduceHint(state: PuzzleState, nowMs: Long): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        // 确定性选择第一块未锁片（UI 也可在 WP6 传入选中片；WP2 契约无 pieceId）。
        val target = state.pieces.firstOrNull { !it.locked } ?: return Reduction(state, emptyList())
        val expiresAt = nowMs + PuzzleTuning.HINT_DURATION_MS
        val mark = HintMark(pieceId = target.id, target = target.target, expiresAtMs = expiresAt)
        return Reduction(
            state.copy(hintsUsed = state.hintsUsed + 1, hint = mark),
            listOf(PuzzleEvent.HintShown(target.id, target.target, expiresAt)),
        )
    }

    // ---------------------------------------------------------------- Undo

    private fun reduceUndo(state: PuzzleState): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        val entry = state.undoStack.lastOrNull() ?: return Reduction(state, emptyList())
        val piece = state.pieceById(entry.pieceId) ?: return Reduction(
            state.copy(undoStack = state.undoStack.dropLast(1)),
            emptyList(),
        )
        // 防御：已锁片绝不被撤销解锁（正常路径下锁定时其条目已被清空）。
        if (piece.locked) {
            return Reduction(state.copy(undoStack = state.undoStack.dropLast(1)), emptyList())
        }
        val restored = state.withPiece(entry.pieceId) { it.copy(placement = entry.previous) }
        return Reduction(restored.copy(undoStack = state.undoStack.dropLast(1)), emptyList())
    }

    // ---------------------------------------------------------------- Pause

    private fun reducePause(state: PuzzleState, nowMs: Long): Reduction {
        if (state.phase != Phase.PLAYING) return Reduction(state, emptyList())
        // 结算当前 RUNNING 区间；暂停缺口之后由 Resume 重置锚点排除。
        val settled = state.elapsedActiveMs +
            (nowMs - (state.startedAtMs ?: nowMs)).coerceAtLeast(0L)
        return Reduction(
            state.copy(
                phase = Phase.PAUSED,
                elapsedActiveMs = settled,
                pausedAtEpochMs = nowMs,
                // 取消进行中拖拽：placement 从未被 Drag 修改，这里清空瞬时抓取态，不计步。
                grabbedPieceId = null,
                grabPreviousPlacement = null,
                dragU = null,
                dragV = null,
            ),
            emptyList(),
        )
    }

    // ---------------------------------------------------------------- Resume

    private fun reduceResume(state: PuzzleState, nowMs: Long): Reduction {
        if (state.phase != Phase.PAUSED) return Reduction(state, emptyList())
        return Reduction(
            state.copy(
                phase = Phase.PLAYING,
                startedAtMs = nowMs,
                pausedAtEpochMs = null,
            ),
            emptyList(),
        )
    }

    // --------------------------------------------------------------- Restart

    private fun reduceRestart(state: PuzzleState, seed: Long?): Reduction {
        // 清空全部局内历史，回到 READY；片位复位到面板托盘槽位（trayOrder 下标）。
        // WP3 PuzzleLayout 落地后，这里改为按新种子重建 trayOrder 与 MR 散片 pose。
        val resetPieces = state.pieces.map { piece ->
            val slot = state.trayOrder.indexOf(piece.id).takeIf { it >= 0 } ?: piece.targetRow * state.config.gridN + piece.targetCol
            piece.copy(placement = Placement.Tray(slot = slot))
        }
        return Reduction(
            state.copy(
                config = if (seed != null) state.config.copy(seed = seed) else state.config,
                phase = Phase.READY,
                pieces = resetPieces,
                elapsedActiveMs = 0L,
                startedAtMs = null,
                pausedAtEpochMs = null,
                moves = 0,
                hintsUsed = 0,
                undoStack = emptyList(),
                hint = null,
                grabbedPieceId = null,
                grabPreviousPlacement = null,
                dragU = null,
                dragV = null,
            ),
            emptyList(),
        )
    }

    // ------------------------------------------------------------- CancelDrag

    private fun reduceCancelDrag(state: PuzzleState): Reduction {
        if (state.grabbedPieceId == null) return Reduction(state, emptyList())
        // 拖拽未改变 placement；清空瞬时态即可（原 placement 保留在 Piece 上）。
        return Reduction(
            state.copy(
                grabbedPieceId = null,
                grabPreviousPlacement = null,
                dragU = null,
                dragV = null,
            ),
            emptyList(),
        )
    }
}

/** 对指定片做不可变更新；未找到时返回原 state。 */
private inline fun PuzzleState.withPiece(pieceId: String, transform: (Piece) -> Piece): PuzzleState {
    if (pieces.none { it.id == pieceId }) return this
    return copy(pieces = pieces.map { if (it.id == pieceId) transform(it) else it })
}
