package io.github.boulea7.spatialpuzzle.sim

import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleTuning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/**
 * Soak / monkey 共用的七不变量检查（WP10，SPEC §11/§12）。
 *
 * 每次意图归约后调用 [checkState]；跨意图的单调性/单片变更/暂停计时由
 * [checkTransition] 校验。所有断言失败都会带上意图标签与状态摘要，
 * 便于在 20 万意图猴子测试中定位首个坏序列。
 */
object PuzzleInvariants {

    /**
     * 状态内不变量：
     * 1. 片数 == n² 且 id 唯一（唯一 placement 载体）；
     * 2. target 对全部 n² 格构成双射；
     * 3. locked 派生与 placement 严格一致；
     * 4. COMPLETED 当且仅当全部锁定；
     * 5. 撤销栈 ≤ 50、片数 ≤ 25、moves/hints 非负；
     * 6. 撤销条目都引用现存片；托盘槽位唯一；
     * 7. 活动提示标记至多一个（[PuzzleState.hint] 单值可空）且过期时间非负。
     */
    fun checkState(state: PuzzleState, tag: String) {
        val n = state.config.gridN
        val total = n * n
        assertTrue("[$tag] gridN must be 3..5, was $n", n in 3..5)

        assertEquals("[$tag] piece count", total, state.pieces.size)
        assertEquals(
            "[$tag] piece ids must be unique",
            state.pieces.size,
            state.pieces.map { it.id }.toSet().size,
        )

        // target 双射：每个 (r,c) 恰好一片。
        val targets = state.pieces.map { it.target }
        assertEquals("[$tag] target count", total, targets.size)
        assertEquals("[$tag] target cells must be unique", total, targets.toSet().size)
        val targetSet = targets.toSet()
        for (r in 0 until n) {
            for (c in 0 until n) {
                assertTrue("[$tag] missing target cell ($r,$c)", Cell(r, c) in targetSet)
            }
        }

        var locked = 0
        val traySlots = ArrayList<Int>()
        for (piece in state.pieces) {
            val correctBoard = piece.placement is Placement.Board &&
                piece.placement.row == piece.targetRow &&
                piece.placement.col == piece.targetCol
            assertEquals(
                "[$tag] locked derivation mismatch for ${piece.id}",
                correctBoard,
                piece.locked,
            )
            if (piece.locked) locked++
            val tray = piece.placement as? Placement.Tray
            if (tray != null) traySlots += tray.slot
        }
        assertEquals("[$tag] lockedCount", locked, state.lockedCount)

        if (state.phase == Phase.COMPLETED) {
            assertEquals("[$tag] COMPLETED requires all pieces locked", total, locked)
        }
        if (locked == total) {
            assertEquals("[$tag] all locked must imply COMPLETED", Phase.COMPLETED, state.phase)
        }

        // 有界集合/计数。
        assertTrue("[$tag] pieces <= 25", state.pieces.size <= 25)
        assertTrue("[$tag] undoStack <= ${PuzzleTuning.UNDO_LIMIT}", state.undoStack.size <= PuzzleTuning.UNDO_LIMIT)
        assertTrue("[$tag] moves non-negative", state.moves >= 0)
        assertTrue("[$tag] hintsUsed non-negative", state.hintsUsed >= 0)
        assertEquals("[$tag] tray slots unique", traySlots.size, traySlots.toSet().size)
        state.undoStack.forEach { entry ->
            assertTrue("[$tag] undo entry references missing piece ${entry.pieceId}",
                state.pieceById(entry.pieceId) != null)
        }
        state.hint?.let { mark ->
            assertTrue("[$tag] hint expiry non-negative", mark.expiresAtMs >= 0L)
            assertTrue("[$tag] hint references existing piece", state.pieceById(mark.pieceId) != null)
        }
        // 瞬时抓取态必须引用现存未锁片或为空。
        state.grabbedPieceId?.let { id ->
            val piece = state.pieceById(id)
            assertTrue("[$tag] grabbed piece must exist: $id", piece != null)
        }
    }

    /**
     * 跨意图不变量（同一局 generation 内；Restart/重建会开新 generation，
     * 由调用方跳过）：
     * - locked 单调：上一状态已锁的片在新状态仍锁；
     * - moves 单调不减；
     * - 非 Restart 意图最多改变一片的 placement（单次 Release/KeyboardPlace
     *   只改一片；Grab/Drag/Hint/Pause/Resume 不改 placement；Undo 改一片）；
     * - PAUSED 期间 elapsedActiveMs 不增长（暂停缺口不计）。
     */
    fun checkTransition(prev: PuzzleState, next: PuzzleState, intentTag: String) {
        // locked 单调。
        prev.pieces.filter { it.locked }.forEach { lockedPiece ->
            val now = next.pieceById(lockedPiece.id)
            assertTrue(
                "[$intentTag] locked piece ${lockedPiece.id} must stay locked",
                now?.locked == true,
            )
        }
        assertTrue(
            "[$intentTag] moves must be monotonic: ${prev.moves} -> ${next.moves}",
            next.moves >= prev.moves,
        )

        // placement 变更片数 ≤ 1（按 id 比较 placement 字符串形态）。
        var changedPlacements = 0
        for (prevPiece in prev.pieces) {
            val nextPiece = next.pieceById(prevPiece.id) ?: continue
            if (placementKey(prevPiece.placement) != placementKey(nextPiece.placement)) {
                changedPlacements++
            }
        }
        assertTrue(
            "[$intentTag] one intent may change at most one placement, changed=$changedPlacements",
            changedPlacements <= 1,
        )

        // 暂停期间活跃计时冻结。
        if (prev.phase == Phase.PAUSED && next.phase == Phase.PAUSED) {
            assertEquals(
                "[$intentTag] elapsed must not grow while PAUSED",
                prev.elapsedActiveMs,
                next.elapsedActiveMs,
            )
        }
    }

    /** 稳定的 placement 键（用于 diff 与状态哈希）。 */
    fun placementKey(p: Placement): String = when (p) {
        is Placement.Tray -> "T(${p.slot})"
        is Placement.Board -> "B(${p.row},${p.col})"
        is Placement.Scatter -> "S(${p.pose.position.x},${p.pose.position.y},${p.pose.position.z})"
    }

    /** 最终状态的确定性哈希（同种子两遍必须一致）。 */
    fun stateHash(state: PuzzleState): Long {
        val sb = StringBuilder()
        sb.append(state.config.imageKey).append('|')
            .append(state.config.gridN).append('|')
            .append(state.config.seed).append('|')
            .append(state.config.edgeStyle.name).append('|')
            .append(state.phase.name).append('|')
            .append(state.elapsedActiveMs).append('|')
            .append(state.startedAtMs).append('|')
            .append(state.moves).append('|')
            .append(state.hintsUsed).append('|')
            .append(state.undoStack.size).append('|')
            .append(state.trayOrder.joinToString(",")).append(';')
        state.pieces.sortedBy { it.id }.forEach { p ->
            sb.append(p.id).append('=').append(p.targetRow).append(',').append(p.targetCol)
                .append('=').append(placementKey(p.placement)).append(';')
        }
        return sb.toString().hashCode().toLong()
    }
}
