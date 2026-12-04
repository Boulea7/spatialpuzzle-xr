package io.github.boulea7.spatialpuzzle.state

import io.github.boulea7.spatialpuzzle.sim.AutoPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * WP10 45 分钟种子 Soak 模拟（任务契约，仿 wordspace SoakSimulationTest）。
 *
 * 纯 JUnit + 确定性假时钟 + 固定种子 [AutoPlayer.SOAK_SEED]（20261204）：
 * 虚拟推进 45 分钟（2,700,000ms，强于 SPEC §12 的 1800s 准入），驱动真实
 * PuzzleEngine reducer + 真实 PuzzleCodec/PuzzleSaveStore/PuzzleRecordsStore
 * （TemporaryFolder 临时目录），约 700–1400 个意图，覆盖：
 *
 * - 前 6 局按 3×3/4×4/5×5/3×3/4×4/5×5 保护通关（每档 ≥1 次正常 COMPLETED），
 *   之后随机 Restart 以 n 轮转 + 显式种子重建布局打断；
 * - 已知正确策略（目标中心 ±0.3 格 / 0.36–0.41 半径边缘抖动）与随机扰动
 *   策略（棋盘外/相邻错格/半径外落点、随机 Hint/Undo/Pause/Resume、语言切换）；
 * - ≥30 暂停恢复、≥20 有效撤销、≥10 有效提示、≥5 存档 encode→decode→
 *   Store 往返相等、≥3 次主档损坏注入（bak 恢复 ×2、主备皆坏隔离 ×1）；
 * - 每意图后七不变量 + 跨意图单调性/单片变更/暂停计时冻结；
 * - 同种子两遍的意图摘要与最终状态哈希完全一致（确定性）。
 *
 * 本测试墙钟必须 < [AutoPlayer.WALL_LIMIT_MS]（60s）。真机 30 分钟协议见
 * docs/SOAK_CHECKLIST.md；JVM 模拟不覆盖真实线程/IO 时序、Compose 帧、
 * SoundPool/触觉运行时与内存温控。
 */
class SoakSimulationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun fortyFiveMinuteSeededSoakStaysConsistentBoundedAndRoundTrips() {
        val wallStartNanos = System.nanoTime()

        val run1Dir = tempFolder.newFolder("soak-run-1")
        val report1 = AutoPlayer.createIn(run1Dir, AutoPlayer.SOAK_SEED).runSoak()

        val run2Dir = tempFolder.newFolder("soak-run-2")
        val report2 = AutoPlayer.createIn(run2Dir, AutoPlayer.SOAK_SEED).runSoak()

        // ---- 确定性：同种子两遍意图摘要 + 最终状态哈希一致 ----
        assertEquals(
            "intent summary must be deterministic for seed ${AutoPlayer.SOAK_SEED}",
            report1.intentSummary,
            report2.intentSummary,
        )
        assertEquals(
            "final state hash must be deterministic",
            report1.finalHash,
            report2.finalHash,
        )

        // ---- 配额断言（第一遍报告）----
        val r = report1
        assertTrue("completed games >= 6, got ${r.completedTotal}", r.completedTotal >= AutoPlayer.MIN_COMPLETED)
        assertTrue("3x3 must complete at least once, got ${r.completedByN[3]}", (r.completedByN[3] ?: 0) >= 1)
        assertTrue("4x4 must complete at least once, got ${r.completedByN[4]}", (r.completedByN[4] ?: 0) >= 1)
        assertTrue("5x5 must complete at least once, got ${r.completedByN[5]}", (r.completedByN[5] ?: 0) >= 1)
        assertTrue("restart interruptions should be driven, got ${r.restartInterruptions}", r.restartInterruptions >= 5)
        assertTrue("pause/resume pairs >= 30, got ${r.pausePairs}", r.pausePairs >= AutoPlayer.MIN_PAUSE_PAIRS)
        assertTrue("effective undos >= 20, got ${r.effectiveUndos}", r.effectiveUndos >= AutoPlayer.MIN_UNDOS)
        assertTrue("effective hints >= 10, got ${r.effectiveHints}", r.effectiveHints >= AutoPlayer.MIN_HINTS)
        assertTrue("save round trips >= 5, got ${r.roundTrips}", r.roundTrips >= AutoPlayer.MIN_ROUND_TRIPS)
        assertTrue("corruption injections >= 3, got ${r.corruptionInjections}", r.corruptionInjections >= AutoPlayer.MIN_CORRUPTIONS)
        assertTrue(
            "recovery chain must include backup restore and quarantine, got ${r.recoveryEvents}",
            r.recoveryEvents.contains(io.github.boulea7.spatialpuzzle.data.SaveRecovery.RESTORED_FROM_BACKUP) &&
                r.recoveryEvents.contains(io.github.boulea7.spatialpuzzle.data.SaveRecovery.RESET_CORRUPT),
        )
        assertTrue("settings/language switches should occur, got ${r.settingsChanges}", r.settingsChanges >= 4)

        // ---- 规模/有界断言 ----
        assertTrue("intent count should be in the 700..1400 band, got ${r.intentCount}", r.intentCount in 700..1400)
        assertTrue("undo stack peak <= 50, got ${r.maxUndoStack}", r.maxUndoStack <= 50)
        assertTrue("records persisted cap <= 500, got ${r.maxRecords}", r.maxRecords <= 500)
        assertEquals(AutoPlayer.SOAK_DURATION_MS, r.durationSimMs)
        assertTrue("simulated elapsed must cover 45 minutes, got ${r.elapsedSimMs}", r.elapsedSimMs >= AutoPlayer.SOAK_DURATION_MS)

        val wallElapsedMs = (System.nanoTime() - wallStartNanos) / 1_000_000L
        println(
            "SOAK_SUMMARY seed=${r.seed} simMinutes=${AutoPlayer.SIM_MINUTES} " +
                "elapsedSimMs=${r.elapsedSimMs} intents=${r.intentCount} macros=${r.macroCount} " +
                "gamesStarted=${r.gamesStarted} completed=${r.completedTotal} " +
                "completedByN=${r.completedByN} restarts=${r.restartInterruptions} " +
                "pausePairs=${r.pausePairs} undos=${r.effectiveUndos} hints=${r.effectiveHints} " +
                "roundTrips=${r.roundTrips} corruptions=${r.corruptionInjections} " +
                "recovery=${r.recoveryEvents} recordsMax=${r.maxRecords} undoMax=${r.maxUndoStack} " +
                "settingsChanges=${r.settingsChanges} hash=${r.finalHash} " +
                "runWallMs=${r.wallMs} testWallMs=$wallElapsedMs",
        )

        assertTrue("soak test (two deterministic runs) must finish under ${AutoPlayer.WALL_LIMIT_MS}ms, was ${wallElapsedMs}ms",
            wallElapsedMs < AutoPlayer.WALL_LIMIT_MS)
    }
}
