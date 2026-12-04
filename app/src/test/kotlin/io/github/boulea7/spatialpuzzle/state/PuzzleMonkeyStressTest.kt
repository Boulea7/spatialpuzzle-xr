package io.github.boulea7.spatialpuzzle.state

import io.github.boulea7.spatialpuzzle.sim.PuzzleMonkey
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP10 20 万意图猴子压力测试（任务契约）：固定种子
 * [PuzzleMonkey.MONKEY_SEED]，驱动真实 PuzzleEngine reducer 200,000 个随机
 * 意图（含随机 n=3/4/5 重建布局、棋盘内外/相邻/半径外/极端坐标、全部控制
 * 意图），每步校验七不变量与跨意图单调性；无异常、不变量不破坏，墙钟 < 120s。
 *
 * 与 [SoakSimulationTest] 的区别：猴子不做持久化/虚拟时间配额，专注高频
 * 非法/随机输入下状态机的健壮性与有界性。
 */
class PuzzleMonkeyStressTest {

    @Test
    fun twoHundredThousandSeededRandomIntentsStayConsistent() {
        val report = PuzzleMonkey.run(
            seed = PuzzleMonkey.MONKEY_SEED,
            intentCount = PuzzleMonkey.MONKEY_INTENTS,
        )

        println(
            "MONKEY_SUMMARY seed=${report.seed} intents=${report.intentCount} " +
                "rebuilds=${report.rebuilds} completions=${report.completions} " +
                "maxLocked=${report.maxLocked} maxUndo=${report.maxUndoStack} " +
                "finalPhase=${report.finalPhase} hash=${report.finalHash} wallMs=${report.wallMs}",
        )

        assertTrue("must drive 200000 intents, got ${report.intentCount}", report.intentCount == 200_000)
        assertTrue("random n rebuilds must occur, got ${report.rebuilds}", report.rebuilds >= 50)
        assertTrue("undo stack must stay bounded at 50, got ${report.maxUndoStack}", report.maxUndoStack <= 50)
        assertTrue("locked pieces must not exceed 25, got ${report.maxLocked}", report.maxLocked <= 25)
        assertTrue("monkey run must finish under 120s wall, was ${report.wallMs}ms", report.wallMs < 120_000)
    }
}
