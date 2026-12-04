package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * WP2 领域测试夹具：构造 n×n 初始局——piece `p-i` 的目标格为
 * `(i / n, i % n)`（目标格双射覆盖全部 n² 格），初始全部在托盘槽位 `i`，
 * trayOrder 与 id 顺序一致。
 */
object PuzzleTestFixtures {
    const val IMAGE_KEY = "builtin:test-bricks"

    fun config(n: Int, seed: Long = 42L, edgeStyle: EdgeStyle = EdgeStyle.SQUARE): PuzzleConfig =
        PuzzleConfig(imageKey = IMAGE_KEY, gridN = n, seed = seed, edgeStyle = edgeStyle)

    /** 返回 (engine, READY 初始 state)；engine 内置 [MutableClock]（测试显式传 nowMs）。 */
    fun initialState(n: Int, seed: Long = 42L, now: Long = 0L): Pair<PuzzleEngine, PuzzleState> {
        val engine = PuzzleEngine(MutableClock(now))
        val ids = (0 until n * n).map { "p-$it" }
        val pieces = ids.mapIndexed { i, id ->
            Piece(
                id = id,
                targetRow = i / n,
                targetCol = i % n,
                placement = Placement.Tray(slot = i),
            )
        }
        val state = engine.newGame(config(n, seed), pieces, ids, now)
        return engine to state
    }

    /** 驱动 Grab → 在该片**目标格中心** Release；返回 Release 的 Reduction。 */
    fun placeAtTarget(
        engine: PuzzleEngine,
        state: PuzzleState,
        pieceId: String,
        nowMs: Long,
    ): Reduction {
        val n = state.config.gridN
        val piece = state.pieceById(pieceId) ?: error("unknown piece $pieceId")
        val grabbed = engine.reduce(state, PuzzleIntent.Grab(pieceId), nowMs)
        val u = SnapMath.cellCenterU(piece.targetCol, n)
        val v = SnapMath.cellCenterV(piece.targetRow, n)
        return engine.reduce(grabbed.state, PuzzleIntent.Release(pieceId, u, v), nowMs + 50L)
    }

    /** 计算截至 [nowMs] 的活跃时长（已结算 + 当前 RUNNING 区间）。 */
    fun liveElapsed(state: PuzzleState, nowMs: Long): Long =
        state.elapsedActiveMs + (state.startedAtMs?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L)
}
