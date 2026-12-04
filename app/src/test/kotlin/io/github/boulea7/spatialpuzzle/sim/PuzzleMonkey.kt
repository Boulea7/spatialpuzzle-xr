package io.github.boulea7.spatialpuzzle.sim

import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleConfig
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEngine
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import java.util.Random

/** 猴子测试结果摘要。 */
data class MonkeyReport(
    val seed: Long,
    val intentCount: Int,
    val rebuilds: Int,
    val completions: Int,
    val maxLocked: Int,
    val maxUndoStack: Int,
    val wallMs: Long,
    val finalHash: Long,
    val finalPhase: String,
)

/**
 * 20 万随机意图压力驱动（WP10）：固定种子、纯 JVM、无 Store/IO。
 *
 * 每个意图从当前状态随机生成（Grab/Drag/Release/KeyboardPlace/Hint/Undo/
 * Pause/Resume/Restart/CancelDrag/Start，坐标覆盖棋盘内外、相邻格、半径外与
 * 极端值），并以固定概率用随机 n（3/4/5）+ 显式种子重建整局布局。
 * 每次归约后跑 [PuzzleInvariants] 状态/转换检查；任何异常或不变量破坏都
 * 带意图序号与意图内容抛出。
 */
object PuzzleMonkey {

    const val MONKEY_SEED: Long = 20261204L
    const val MONKEY_INTENTS: Int = 200_000
    private const val REBUILD_EVERY: Int = 1_700

    fun run(
        seed: Long = MONKEY_SEED,
        intentCount: Int = MONKEY_INTENTS,
        startNow: Long = AutoPlayer.T0,
    ): MonkeyReport {
        val wallStart = System.nanoTime()
        val rng = Random(seed)
        val clock = SimClock(startNow)
        val engine = PuzzleEngine(clock)

        var n = 3 + rng.nextInt(3)
        var gameSeed = rng.nextLong()
        var state = newGame(engine, n, gameSeed, clock.now)
        val lockedEver = HashSet<String>()

        var rebuilds = 0
        var completions = 0
        var maxLocked = 0
        var maxUndo = 0

        repeat(intentCount) { index ->
            clock.now += rng.nextInt(1, 50).toLong()

            // 周期性随机 n 重建（含显式种子 + 重建布局）。
            if (index > 0 && index % REBUILD_EVERY == 0) {
                n = 3 + rng.nextInt(3)
                gameSeed = rng.nextLong()
                state = newGame(engine, n, gameSeed, clock.now)
                lockedEver.clear()
                rebuilds++
            }

            val intent = randomIntent(state, rng, index)
            val prev = state
            val reduction = try {
                engine.reduce(state, intent, clock.now)
            } catch (t: Throwable) {
                throw AssertionError("monkey intent #$index ($intent) threw: ${t.message}", t)
            }
            state = reduction.state

            try {
                PuzzleInvariants.checkState(state, "monkey-$index")
                // Restart 是设计内的局代重置（moves/锁定/placement 复位），
                // 不适用跨意图单调检查；其余意图校验 locked/moves/单片变更/暂停冻结。
                if (intent !is PuzzleIntent.Restart) {
                    PuzzleInvariants.checkTransition(prev, state, "monkey-$index")
                }
                state.pieces.filter { it.locked }.forEach { lockedEver.add(it.id) }
                maxLocked = maxOf(maxLocked, state.lockedCount)
                maxUndo = maxOf(maxUndo, state.undoStack.size)
                if (state.phase.name == "COMPLETED" && prev.phase.name != "COMPLETED") {
                    completions++
                }
            } catch (e: AssertionError) {
                throw AssertionError(
                    "monkey invariant failed at #$index intent=$intent state=${state.debugSummary()}: ${e.message}",
                    e,
                )
            }
        }

        val wallMs = (System.nanoTime() - wallStart) / 1_000_000L
        return MonkeyReport(
            seed = seed,
            intentCount = intentCount,
            rebuilds = rebuilds,
            completions = completions,
            maxLocked = maxLocked,
            maxUndoStack = maxUndo,
            wallMs = wallMs,
            finalHash = PuzzleInvariants.stateHash(state),
            finalPhase = state.phase.name,
        )
    }

    private fun newGame(engine: PuzzleEngine, n: Int, seed: Long, now: Long): PuzzleState {
        val config = PuzzleConfig(imageKey = AutoPlayer.IMAGE_KEY, gridN = n, seed = seed)
        val pieces = PuzzleLayout.buildPieces(n, seed)
        val order = PuzzleLayout.trayOrder(pieces.map { it.id }, seed)
        return engine.newGame(config, pieces, order, now)
    }

    private fun randomIntent(state: PuzzleState, rng: Random, index: Int): PuzzleIntent {
        val n = state.config.gridN
        val pieceIds = state.pieces.map { it.id }
        val randomPiece = pieceIds[rng.nextInt(pieceIds.size)]

        // 若已有抓取周期，优先用随机落点收尾（保证 Grab/Release 配对压力）。
        state.grabbedPieceId?.let { grabbed ->
            return PuzzleIntent.Release(grabbed, randomCoordinate(rng), randomCoordinate(rng))
        }

        return when (rng.nextInt(12)) {
            0 -> PuzzleIntent.Start
            1 -> PuzzleIntent.Grab(randomPiece)
            2 -> PuzzleIntent.Drag(randomPiece, randomCoordinate(rng), randomCoordinate(rng))
            3 -> PuzzleIntent.Release(randomPiece, randomCoordinate(rng), randomCoordinate(rng))
            4 -> PuzzleIntent.CancelDrag
            5 -> PuzzleIntent.KeyboardPlace(
                pieceIds[rng.nextInt(pieceIds.size)],
                Cell(rng.nextInt(n), rng.nextInt(n)),
            )
            6 -> PuzzleIntent.Hint
            7 -> PuzzleIntent.Undo
            8 -> PuzzleIntent.Pause
            9 -> PuzzleIntent.Resume
            10 -> PuzzleIntent.Restart(if (rng.nextBoolean()) null else rng.nextLong())
            else -> {
                // 极端坐标压力（大值/负值），snapCell 必须不抛且安全返回 null/格。
                val extreme = when (rng.nextInt(4)) {
                    0 -> 1e9
                    1 -> -1e9
                    2 -> 1e18
                    else -> -1e18
                }
                PuzzleIntent.Release(randomPiece, extreme * (rng.nextDouble() - 0.5), extreme * (rng.nextDouble() - 0.5))
            }
        }
    }

    /** 有限但覆盖棋盘内外的归一化坐标；少量极端值由调用方单独构造。 */
    private fun randomCoordinate(rng: Random): Double = when (rng.nextInt(5)) {
        0 -> -0.5 - rng.nextDouble() * 1.5   // 棋盘外负
        1 -> 1.5 + rng.nextDouble() * 1.5    // 棋盘外正
        2 -> rng.nextDouble()               // [0,1]
        3 -> 0.05 + rng.nextDouble() * 0.9   // 棋盘内
        else -> (rng.nextDouble() * 2.0 - 0.5) // 跨边界
    }

    private fun PuzzleState.debugSummary(): String =
        "phase=$phase n=${config.gridN} moves=$moves locked=$lockedCount " +
            "undo=${undoStack.size} grabbed=$grabbedPieceId"
}
