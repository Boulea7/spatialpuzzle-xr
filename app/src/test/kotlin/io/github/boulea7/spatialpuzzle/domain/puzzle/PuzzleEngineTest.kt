package io.github.boulea7.spatialpuzzle.domain.puzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PuzzleEngine 状态机不变量测试（WP2 任务契约的 20 个方法名全覆盖）。
 * 全部用假时钟 + 固定夹具，JVM 秒级完成；不依赖 Android。
 */
class PuzzleEngineTest {

    private fun cu(col: Int, n: Int): Double = SnapMath.cellCenterU(col, n)
    private fun cv(row: Int, n: Int): Double = SnapMath.cellCenterV(row, n)

    // ------------------------------------------------------------------ 启动

    @Test
    fun readyFirstGrabAutoStarts() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        assertEquals(Phase.READY, s0.phase)

        val r = engine.reduce(s0, PuzzleIntent.Grab("p-0"), nowMs = 1_000L)

        assertEquals(Phase.PLAYING, r.state.phase)
        assertEquals("p-0", r.state.grabbedPieceId)
        assertEquals(1_000L, r.state.startedAtMs)
        assertEquals(0L, r.state.elapsedActiveMs)
        assertTrue(r.events.isEmpty())
    }

    // ------------------------------------------------- 三档网格完整通关

    @Test
    fun completeAllGridsByTargetRelease() {
        for (n in listOf(3, 4, 5)) {
            val (engine, s0) = PuzzleTestFixtures.initialState(n)
            var s = s0
            var sawCompletedEvent = false

            for (i in 0 until n * n) {
                val id = "p-$i"
                val row = i / n
                val col = i % n
                s = engine.reduce(s, PuzzleIntent.Grab(id), nowMs = 1_000L + i).state
                val release = engine.reduce(
                    s,
                    PuzzleIntent.Release(id, cu(col, n), cv(row, n)),
                    nowMs = 2_000L + i,
                )
                s = release.state
                assertTrue("n=$n piece $id should lock at target", s.pieceById(id)!!.locked)
                if (release.events.any { it is PuzzleEvent.PuzzleCompleted }) sawCompletedEvent = true
            }

            assertEquals("n=$n must reach COMPLETED", Phase.COMPLETED, s.phase)
            assertEquals("n=$n locked count", n * n, s.lockedCount)
            assertEquals("n=$n moves count", n * n, s.moves)
            assertTrue("n=$n must emit PuzzleCompleted", sawCompletedEvent)
            assertTrue(s.pieces.all { it.locked })
        }
    }

    // ------------------------------------------------------- 错误格不锁可重抓

    @Test
    fun wrongCellSnapDoesNotLockAndCanRegrab() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state

        // p-0 目标 (0,0)；放到 (2,2) 中心 → 吸附但错误。
        val wrong = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            100L,
        )
        s = wrong.state
        val aligned = wrong.events.filterIsInstance<PuzzleEvent.SnapAligned>().single()
        assertEquals(Cell(2, 2), aligned.cell)
        assertFalse(aligned.correct)
        assertEquals(Placement.Board(2, 2), s.pieceById("p-0")!!.placement)
        assertFalse(s.pieceById("p-0")!!.locked)

        // 重新抓起并放到目标格 → 锁定 + PieceLocked。
        s = engine.reduce(s, PuzzleIntent.Grab("p-0"), 200L).state
        val correct = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 0, n = 3), cv(row = 0, n = 3)),
            300L,
        )
        s = correct.state
        assertTrue(s.pieceById("p-0")!!.locked)
        assertTrue(correct.events.any { it is PuzzleEvent.PieceLocked })
    }

    @Test
    fun releaseOutsideBoardReturnsToPreviousPlacement() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state

        val r = engine.reduce(s, PuzzleIntent.Release("p-0", -0.5, -0.5), 100L)
        s = r.state

        assertEquals(Placement.Tray(0), s.pieceById("p-0")!!.placement)
        assertEquals(1, s.moves)
        assertTrue("miss is not a position change → no undo entry", s.undoStack.isEmpty())
        assertTrue(r.events.isEmpty())
        assertNull(s.grabbedPieceId)
    }

    // ------------------------------------------------------------- 锁定片

    @Test
    fun grabLockedPieceIgnored() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        val locked = PuzzleTestFixtures.placeAtTarget(engine, s0, "p-0", 0L)
        val s = locked.state
        assertTrue(s.pieceById("p-0")!!.locked)

        val r = engine.reduce(s, PuzzleIntent.Grab("p-0"), 100L)
        assertSame(s, r.state)
        assertTrue(r.events.isEmpty())
        assertNull(r.state.grabbedPieceId)
    }

    @Test
    fun unknownPieceIdAndConcurrentGrabNoChange() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        val s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        assertEquals("p-0", s.grabbedPieceId)

        val unknown = engine.reduce(s, PuzzleIntent.Grab("does-not-exist"), 10L)
        assertSame(s, unknown.state)
        assertTrue(unknown.events.isEmpty())

        val concurrent = engine.reduce(s, PuzzleIntent.Grab("p-1"), 20L)
        assertSame(s, concurrent.state)
        assertEquals("p-0", concurrent.state.grabbedPieceId)
        assertTrue(concurrent.events.isEmpty())
    }

    // ------------------------------------------------------------- 暂停/完成

    @Test
    fun pausedIgnoresGameplayIntents() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        s = engine.reduce(s, PuzzleIntent.Pause, 1_000L).state
        assertEquals(Phase.PAUSED, s.phase)
        assertNull("pause cancels the in-flight drag", s.grabbedPieceId)

        val intents = listOf<PuzzleIntent>(
            PuzzleIntent.Grab("p-1"),
            PuzzleIntent.Drag("p-0", 0.5, 0.5),
            PuzzleIntent.Release("p-0", 0.5, 0.5),
            PuzzleIntent.KeyboardPlace("p-1", Cell(0, 0)),
            PuzzleIntent.Hint,
            PuzzleIntent.Undo,
            PuzzleIntent.CancelDrag,
            PuzzleIntent.Start,
        )
        for (intent in intents) {
            val r = engine.reduce(s, intent, 2_000L)
            assertSame("intent $intent must be ignored while PAUSED", s, r.state)
            assertTrue("intent $intent must emit no events", r.events.isEmpty())
        }
        assertEquals(0, s.hintsUsed)
        assertEquals(0, s.moves)

        s = engine.reduce(s, PuzzleIntent.Resume, 3_000L).state
        assertEquals(Phase.PLAYING, s.phase)
    }

    @Test
    fun completedIgnoresRelease() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = s0
        for (i in 0 until 9) {
            s = PuzzleTestFixtures.placeAtTarget(engine, s, "p-$i", 1_000L + i).state
        }
        assertEquals(Phase.COMPLETED, s.phase)
        assertEquals(9, s.moves)

        val release = engine.reduce(s, PuzzleIntent.Release("p-0", 0.5, 0.5), 99_999L)
        assertSame(s, release.state)
        assertTrue(release.events.isEmpty())
        assertEquals(9, release.state.moves)

        val grab = engine.reduce(s, PuzzleIntent.Grab("p-1"), 99_999L)
        assertSame(s, grab.state)
    }

    // ------------------------------------------------------- 步数/键盘/撤销

    @Test
    fun movesIncreasePerReleaseAndKeyboardPlaceUndoKeepsMoves() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        // p-0 目标 (0,0)；错误放到 (2,2)。
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            100L,
        ).state
        assertEquals(1, s.moves)
        assertEquals(1, s.undoStack.size)

        // 键盘把 p-1（目标 (0,1)）放到错误格 (2,2)。
        s = engine.reduce(s, PuzzleIntent.KeyboardPlace("p-1", Cell(2, 2)), 200L).state
        assertEquals(2, s.moves)
        assertEquals(2, s.undoStack.size)

        // 撤销恢复 p-1 到托盘；moves 只增不减。
        s = engine.reduce(s, PuzzleIntent.Undo).state
        assertEquals(2, s.moves)
        assertEquals(1, s.undoStack.size)
        assertEquals(Placement.Tray(1), s.pieceById("p-1")!!.placement)

        // 键盘放到 p-1 目标格 → 锁定；moves=3。
        s = engine.reduce(s, PuzzleIntent.KeyboardPlace("p-1", Cell(0, 1)), 300L).state
        assertEquals(3, s.moves)
        assertTrue(s.pieceById("p-1")!!.locked)
    }

    @Test
    fun hintIncrementsAndEmitsEvent() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state

        val r1 = engine.reduce(s, PuzzleIntent.Hint, nowMs = 5_000L)
        s = r1.state
        assertEquals(1, s.hintsUsed)
        val ev1 = r1.events.filterIsInstance<PuzzleEvent.HintShown>().single()
        assertEquals("p-0", ev1.pieceId)
        assertEquals(Cell(0, 0), ev1.target)
        assertEquals(8_000L, ev1.expiresAtMs)
        assertEquals(HintMark("p-0", Cell(0, 0), 8_000L), s.hint)

        val r2 = engine.reduce(s, PuzzleIntent.Hint, nowMs = 9_000L)
        assertEquals(2, r2.state.hintsUsed)
        assertEquals(12_000L, r2.events.filterIsInstance<PuzzleEvent.HintShown>().single().expiresAtMs)
    }

    @Test
    fun undoRestoresPreviousPlacement() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            100L,
        ).state
        assertEquals(Placement.Board(2, 2), s.pieceById("p-0")!!.placement)

        s = engine.reduce(s, PuzzleIntent.Undo).state
        assertEquals(Placement.Tray(0), s.pieceById("p-0")!!.placement)
        assertTrue(s.undoStack.isEmpty())
        assertEquals(1, s.moves)
    }

    @Test
    fun lockedReleaseNotPushed() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = PuzzleTestFixtures.placeAtTarget(engine, s0, "p-0", 0L).state
        assertTrue(s.undoStack.isEmpty())

        // p-1 先错误放置（入栈），再正确锁定 → 其条目必须在锁定时清空。
        s = engine.reduce(s, PuzzleIntent.Grab("p-1"), 100L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-1", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            200L,
        ).state
        assertEquals(1, s.undoStack.size)

        s = engine.reduce(s, PuzzleIntent.Grab("p-1"), 300L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-1", cu(col = 1, n = 3), cv(row = 0, n = 3)),
            400L,
        ).state
        assertTrue(s.pieceById("p-1")!!.locked)
        assertTrue(s.undoStack.none { it.pieceId == "p-1" })
    }

    @Test
    fun undoAfterPieceLaterLockedDoesNotUnlock() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        // 先错放到 (2,2)：栈中留下 p-0 → Tray(0)。
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            100L,
        ).state
        assertEquals(1, s.undoStack.size)

        // 之后正确锁定 p-0：引擎清空该 pieceId 的全部撤销条目。
        s = engine.reduce(s, PuzzleIntent.Grab("p-0"), 200L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 0, n = 3), cv(row = 0, n = 3)),
            300L,
        ).state
        assertTrue(s.pieceById("p-0")!!.locked)
        assertTrue(s.undoStack.isEmpty())

        // 再 Undo 是空操作；已锁片保持锁定（locked 单调）。
        val r = engine.reduce(s, PuzzleIntent.Undo)
        assertSame(s, r.state)
        assertTrue(s.pieceById("p-0")!!.locked)
        assertEquals(Placement.Board(0, 0), s.pieceById("p-0")!!.placement)
    }

    @Test
    fun undoStackCapsAt50() {
        val n = 5
        val (engine, s0) = PuzzleTestFixtures.initialState(n)
        var s = s0
        val wrongCells = (0 until n).flatMap { r ->
            (0 until n).map { c -> Cell(r, c) }
        }.filter { it != Cell(0, 0) }

        repeat(51) { k ->
            val cell = wrongCells[k % wrongCells.size]
            s = engine.reduce(s, PuzzleIntent.Grab("p-0"), 1_000L + k).state
            s = engine.reduce(
                s,
                PuzzleIntent.Release(
                    "p-0",
                    SnapMath.cellCenterU(cell.col, n),
                    SnapMath.cellCenterV(cell.row, n),
                ),
                2_000L + k,
            ).state
        }

        assertEquals(PuzzleTuning.UNDO_LIMIT, s.undoStack.size)
        assertEquals(51, s.moves)
        assertFalse(s.pieceById("p-0")!!.locked)
    }

    // ------------------------------------------------------------- 计时

    @Test
    fun pauseFreezesAndResumeExcludesGap() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        s = engine.reduce(s, PuzzleIntent.Pause, 2_000L).state

        assertEquals(Phase.PAUSED, s.phase)
        assertEquals(2_000L, s.elapsedActiveMs)
        assertEquals(2_000L, s.pausedAtEpochMs)

        // 暂停期间墙钟走过 10 分钟，任何意图都不改状态/计时。
        val backgroundNow = 2_000L + 600_000L
        val ignored = engine.reduce(s, PuzzleIntent.Hint, backgroundNow)
        assertSame(s, ignored.state)

        s = engine.reduce(s, PuzzleIntent.Resume, backgroundNow).state
        assertEquals(Phase.PLAYING, s.phase)
        assertEquals(2_000L, s.elapsedActiveMs)
        assertEquals(backgroundNow, s.startedAtMs)
        assertEquals(2_000L, PuzzleTestFixtures.liveElapsed(s, backgroundNow))

        // 恢复后活跃 1s 再暂停：累计 3s，10 分钟缺口被排除。
        s = engine.reduce(s, PuzzleIntent.Pause, backgroundNow + 1_000L).state
        assertEquals(3_000L, s.elapsedActiveMs)
    }

    @Test
    fun backgroundTenMinuteTickNotCounted() {
        val clock = MutableClock(0L)
        val engine = PuzzleEngine(clock)
        val ids = (0 until 9).map { "p-$it" }
        val pieces = ids.mapIndexed { i, id ->
            Piece(id, i / 3, i % 3, Placement.Tray(slot = i))
        }
        var s = engine.newGame(PuzzleTestFixtures.config(3), pieces, ids, 0L)

        s = engine.reduce(s, PuzzleIntent.Grab("p-0"), 0L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            1_000L,
        ).state
        s = engine.reduce(s, PuzzleIntent.Pause, 2_000L).state
        assertEquals(2_000L, s.elapsedActiveMs)

        // 进程退后台 10 分钟（假时钟快进）；后台 tick/重复 Pause 不得改写暂停戳与累计。
        clock.advance(600_000L)
        val repeatPause = engine.reduce(s, PuzzleIntent.Pause, clock.nowMs())
        assertSame(s, repeatPause.state)
        assertEquals(2_000L, s.pausedAtEpochMs)
        assertEquals(2_000L, s.elapsedActiveMs)

        s = engine.reduce(s, PuzzleIntent.Resume, clock.nowMs()).state
        assertEquals(600_000L, s.startedAtMs)
        s = engine.reduce(s, PuzzleIntent.Pause, clock.nowMs() + 500L).state
        assertEquals(2_500L, s.elapsedActiveMs)
    }

    // ------------------------------------------------------------- 重开/单变

    @Test
    fun restartClearsState() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-0"), 0L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-0", cu(col = 2, n = 3), cv(row = 2, n = 3)),
            100L,
        ).state
        s = engine.reduce(s, PuzzleIntent.Hint, 200L).state
        s = engine.reduce(s, PuzzleIntent.Pause, 300L).state
        s = engine.reduce(s, PuzzleIntent.Resume, 400L).state

        s = engine.reduce(s, PuzzleIntent.Restart(seed = 777L), 500L).state

        assertEquals(Phase.READY, s.phase)
        assertEquals(777L, s.config.seed)
        assertEquals(0, s.moves)
        assertEquals(0, s.hintsUsed)
        assertTrue(s.undoStack.isEmpty())
        assertNull(s.hint)
        assertNull(s.grabbedPieceId)
        assertNull(s.startedAtMs)
        assertNull(s.pausedAtEpochMs)
        assertEquals(0L, s.elapsedActiveMs)
        assertTrue(s.pieces.all { it.placement is Placement.Tray })
        assertEquals(Placement.Tray(0), s.pieceById("p-0")!!.placement)
    }

    @Test
    fun singleReleaseChangesExactlyOnePiece() {
        val n = 4
        val (engine, s0) = PuzzleTestFixtures.initialState(n)
        val before = s0.pieces
        var s = engine.reduce(s0, PuzzleIntent.Grab("p-7"), 0L).state
        s = engine.reduce(
            s,
            PuzzleIntent.Release("p-7", cu(col = 0, n = n), cv(row = 0, n = n)),
            100L,
        ).state

        before.forEachIndexed { i, original ->
            val after = s.pieces[i]
            if (original.id == "p-7") {
                assertFalse(original.placement == after.placement)
            } else {
                assertEquals("only the released piece may change: ${original.id}", original, after)
            }
        }
        assertEquals(1, s.moves)
    }

    @Test
    fun completionIffAllLocked() {
        val (engine, s0) = PuzzleTestFixtures.initialState(3)
        var s = PuzzleTestFixtures.placeAtTarget(engine, s0, "p-0", 0L).state
        s = PuzzleTestFixtures.placeAtTarget(engine, s, "p-1", 100L).state
        assertEquals(2, s.lockedCount)
        assertEquals(Phase.PLAYING, s.phase)

        for (i in 2 until 9) {
            s = PuzzleTestFixtures.placeAtTarget(engine, s, "p-$i", 1_000L + i).state
        }
        assertEquals(Phase.COMPLETED, s.phase)
        assertEquals(9, s.lockedCount)
    }

    // ------------------------------------------------------------- 确定性

    @Test
    fun deterministicReduceSequence() {
        fun run(): Pair<PuzzleState, List<PuzzleEvent>> {
            val (engine, s0) = PuzzleTestFixtures.initialState(4, seed = 123L)
            var s = s0
            val events = mutableListOf<PuzzleEvent>()
            fun step(intent: PuzzleIntent, now: Long) {
                val r = engine.reduce(s, intent, now)
                s = r.state
                events.addAll(r.events)
            }

            step(PuzzleIntent.Grab("p-0"), 0L)
            step(PuzzleIntent.Drag("p-0", 0.12, 0.34), 5L)
            // p-0 目标 (0,0) → 错放到 (3,3)。
            step(PuzzleIntent.Release("p-0", cu(col = 3, n = 4), cv(row = 3, n = 4)), 10L)
            step(PuzzleIntent.Hint, 20L)
            step(PuzzleIntent.Grab("p-1"), 30L)
            // p-1 目标 (0,1) → 错放到 (0,0)。
            step(PuzzleIntent.Release("p-1", cu(col = 0, n = 4), cv(row = 0, n = 4)), 40L)
            step(PuzzleIntent.Undo, 50L)
            step(PuzzleIntent.Pause, 60L)
            step(PuzzleIntent.Hint, 70L) // PAUSED → 忽略
            step(PuzzleIntent.Resume, 100_000L)
            step(PuzzleIntent.Grab("p-2"), 100_100L)
            // p-2 目标 (0,2) → 错放到 (2,2)。
            step(PuzzleIntent.Release("p-2", cu(col = 2, n = 4), cv(row = 2, n = 4)), 100_200L)
            step(PuzzleIntent.Restart(seed = 999L), 100_300L)
            return s to events
        }

        val (state1, events1) = run()
        val (state2, events2) = run()
        assertEquals(state1, state2)
        assertEquals(events1, events2)
        assertEquals(Phase.READY, state1.phase)
        assertEquals(999L, state1.config.seed)
    }
}
