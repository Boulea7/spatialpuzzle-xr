package io.github.boulea7.spatialpuzzle.sim

import io.github.boulea7.spatialpuzzle.app.InMemorySettingsStore
import io.github.boulea7.spatialpuzzle.app.SettingsStore
import io.github.boulea7.spatialpuzzle.data.PuzzleCodec
import io.github.boulea7.spatialpuzzle.data.PuzzleRecordsStore
import io.github.boulea7.spatialpuzzle.data.PuzzleSaveDto
import io.github.boulea7.spatialpuzzle.data.PuzzleSaveStore
import io.github.boulea7.spatialpuzzle.data.SaveRecovery
import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.Clock
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleConfig
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEngine
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import java.io.File
import java.util.Random
import kotlin.math.hypot

/**
 * 确定性假时钟（WP10 soak）：时间只由模拟驱动显式推进，不读墙钟。
 * 与生产 [io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock] 同构，
 * 但按任务契约命名为 [SimClock] 并放在测试辅助包 `sim`（不进 APK）。
 */
class SimClock(var now: Long) : Clock {
    override fun nowMs(): Long = now
}

/** 一次 45 分钟种子浸泡的结果摘要（供测试断言与 docs/SOAK_CHECKLIST §5 粘贴）。 */
data class SoakReport(
    val seed: Long,
    val durationSimMs: Long,
    val elapsedSimMs: Long,
    val intentCount: Int,
    val macroCount: Int,
    val gamesStarted: Int,
    val completedTotal: Int,
    val completedByN: Map<Int, Int>,
    val restartInterruptions: Int,
    val pausePairs: Int,
    val effectiveUndos: Int,
    val effectiveHints: Int,
    val roundTrips: Int,
    val corruptionInjections: Int,
    val recoveryEvents: List<SaveRecovery>,
    val recordsPersisted: Int,
    val settingsChanges: Int,
    val maxUndoStack: Int,
    val maxRecords: Int,
    val finalHash: Long,
    val wallMs: Long,
    val intentSummary: List<String>,
)

/**
 * 种子化自动玩家 + 浸泡驱动器（WP10，不进 APK）。
 *
 * 直接驱动**生产** [PuzzleEngine] reducer 与**真实** [PuzzleCodec] /
 * [PuzzleSaveStore] / [PuzzleRecordsStore]（临时目录文件），设置走生产
 * [PuzzleSettings] + [InMemorySettingsStore]。两条策略：
 *  1. 已知正确：读目标格，对未锁片 Grab→Drag→Release 到目标归一化中心
 *     加种子抖动（±0.3 格或 0.36–0.41 格吸附半径边缘混合），必然对位锁定；
 *  2. 随机扰动：随机片/落点（棋盘外、相邻错误格、吸附半径外），并随机
 *     Hint/Undo/Pause-Resume/ Restart（n 3/4/5 轮转 + 显式种子重建布局）
 *     与中英语言/设置切换。
 *
 * 配额由调度器确定性保证（前 6 局按 3/4/5/3/4/5 保护通关，之后自由扰动），
 * 随机参数全部来自注入的 [Random]；同种子两遍的意图摘要与最终状态哈希一致。
 */
class AutoPlayer(
    private val seed: Long,
    val clock: SimClock,
    private val saveStore: PuzzleSaveStore,
    private val recordsStore: PuzzleRecordsStore,
    private val settingsStore: SettingsStore = InMemorySettingsStore(),
    private val recoveryEvents: MutableList<SaveRecovery> = mutableListOf(),
    private val rng: Random = Random(seed),
) {
    private val engine = PuzzleEngine(clock)

    lateinit var state: PuzzleState
        private set

    private val intentSummary = ArrayList<String>(1600)
    private val lockedEver = HashSet<String>()
    private val recentRecords = ArrayDeque<PuzzleRecord>()

    // ---- counters ----
    private var intentCount = 0
    private var macroCount = 0
    private var gamesStarted = 0
    private val completedByN = HashMap<Int, Int>()
    private var completedTotal = 0
    private var restartInterruptions = 0
    private var pausePairs = 0
    private var effectiveUndos = 0
    private var effectiveHints = 0
    private var roundTrips = 0
    private var corruptionInjections = 0
    private var recordsPersisted = 0
    private var settingsChanges = 0
    private var maxUndoStack = 0
    private var maxRecords = 0
    private var sincePauseMacro = 0
    private var corruptionStage = 0
    private var activeCycle: Cycle? = null

    private data class Cycle(val pieceId: String, val u: Double, val v: Double)

    /** 运行 45 虚拟分钟（2,700,000ms，强于 SPEC 1800s）的浸泡。 */
    fun runSoak(durationMs: Long = SOAK_DURATION_MS, t0: Long = clock.now): SoakReport {
        val wallStart = System.nanoTime()
        startEpisode(n = 3, seed = seed, marker = "EP-FIRST")

        while (clock.now < t0 + durationMs) {
            // 进行中的 Grab→Drag→Release 周期继续走完。
            if (state.grabbedPieceId != null) {
                continueGrabCycle()
                continue
            }
            if (state.phase == Phase.COMPLETED) {
                completeEpisode()
                continue
            }

            maybeInjectCorruption()

            // 每 12 个宏插入一个暂停/恢复对（配额 ≥30 的确定性来源）。
            if (sincePauseMacro >= PAUSE_EVERY_MACROS && pausePairs < MAX_FORCED_PAUSES) {
                runPauseCycle()
                sincePauseMacro = 0
                macroCount++
                continue
            }

            val macro = chooseMacro()
            executeMacro(macro)
            macroCount++
            sincePauseMacro++
        }

        // 收尾：若时间截止时正处在 Grab→Drag→Release 周期中途，先走完该周期，
        // 保证最终状态稳定、非法探针面对无抓取态。
        while (state.grabbedPieceId != null) {
            continueGrabCycle()
        }
        // 收尾：存档往返 + 非法意图探针 + 最终不变量。
        roundTripCheck("final")
        probeIllegalIntents()
        PuzzleInvariants.checkState(state, "final")

        val wallMs = (System.nanoTime() - wallStart) / 1_000_000L
        return SoakReport(
            seed = seed,
            durationSimMs = durationMs,
            elapsedSimMs = clock.now - t0,
            intentCount = intentCount,
            macroCount = macroCount,
            gamesStarted = gamesStarted,
            completedTotal = completedTotal,
            completedByN = completedByN.toMap(),
            restartInterruptions = restartInterruptions,
            pausePairs = pausePairs,
            effectiveUndos = effectiveUndos,
            effectiveHints = effectiveHints,
            roundTrips = roundTrips,
            corruptionInjections = corruptionInjections,
            recoveryEvents = recoveryEvents.toList(),
            recordsPersisted = recordsPersisted,
            settingsChanges = settingsChanges,
            maxUndoStack = maxUndoStack,
            maxRecords = maxRecords,
            finalHash = PuzzleInvariants.stateHash(state),
            wallMs = wallMs,
            intentSummary = intentSummary.toList(),
        )
    }

    // ------------------------------------------------------------- episodes

    private fun startEpisode(n: Int, seed: Long, marker: String = "EP") {
        require(n in 3..5)
        val config = PuzzleConfig(
            imageKey = IMAGE_KEY,
            gridN = n,
            seed = seed,
            edgeStyle = EdgeStyle.JIGSAW,
        )
        val pieces = PuzzleLayout.buildPieces(n, seed)
        val order = PuzzleLayout.trayOrder(pieces.map { it.id }, seed)
        state = engine.newGame(config, pieces, order, clock.now)
        lockedEver.clear()
        activeCycle = null
        gamesStarted++
        intentSummary += "$marker:n=$n:seed=$seed"
        // 显式 Start：后续 Hint/控制宏在 PLAYING 下有效（READY 首次 Grab 也会自动 Start）。
        applyIntent(PuzzleIntent.Start, "START")
    }

    private fun completeEpisode() {
        // 完成事件已在 applyIntent 中落战绩；这里做存档往返并开下一局。
        roundTripCheck("complete-n${state.config.gridN}")
        val n = state.config.gridN
        val nextN = PROTECTED_PLAN.getOrNull(completedTotal) ?: ROTATION[(restartInterruptions + completedTotal) % 3]
        val nextSeed = rng.nextLong()
        startEpisode(n = nextN, seed = nextSeed, marker = "EP-NEXT")
    }

    // ------------------------------------------------------------- macros

    private enum class Macro { CORRECT_PLACE, RANDOM_PLACE, HINT, UNDO, LANGUAGE, RESTART }

    private fun chooseMacro(): Macro {
        // 配额下限由调度器强制（确定性），其余用种子随机混合两策略。
        if (effectiveHints < MIN_HINTS) return Macro.HINT
        if (effectiveUndos < MIN_UNDOS && state.undoStack.isNotEmpty()) return Macro.UNDO
        val r = rng.nextDouble()
        return when {
            r < 0.52 -> Macro.CORRECT_PLACE
            r < 0.70 -> Macro.RANDOM_PLACE
            r < 0.80 -> Macro.HINT
            r < 0.88 -> Macro.UNDO
            r < 0.94 -> Macro.LANGUAGE
            else -> Macro.RESTART
        }
    }

    private fun executeMacro(macro: Macro) {
        when (macro) {
            Macro.CORRECT_PLACE -> beginCorrectCycle()
            Macro.RANDOM_PLACE -> beginRandomCycle()
            Macro.HINT -> applyIntent(PuzzleIntent.Hint, "HINT")
            Macro.UNDO -> {
                val before = state.undoStack.size
                val reduction = applyIntent(PuzzleIntent.Undo, "UNDO")
                if (reduction.state.undoStack.size < before) effectiveUndos++
            }
            Macro.LANGUAGE -> toggleLanguage()
            Macro.RESTART -> {
                // 前 6 个保护局必须正常通关，不允许 Restart 打断；之后自由轮转 n。
                if (completedTotal < PROTECTED_PLAN.size) {
                    beginCorrectCycle()
                } else {
                    val n = ROTATION[restartInterruptions % ROTATION.size]
                    val newSeed = rng.nextLong()
                    restartInterruptions++
                    intentSummary += "RESTART:n=$n:seed=$newSeed"
                    startEpisode(n = n, seed = newSeed, marker = "EP-RESTART")
                }
            }
        }
        maxUndoStack = maxOf(maxUndoStack, state.undoStack.size)
    }

    /** 策略①：选第一块未锁片，目标格中心 + 种子抖动，走 Grab→Drag→Release。 */
    private fun beginCorrectCycle() {
        val n = state.config.gridN
        val piece = state.pieces.firstOrNull { !it.locked } ?: return
        val target = piece.target
        val (jx, jy) = seededCellJitter()
        val u = SnapMath.cellCenterU(target.col, n) + jx / n
        val v = SnapMath.cellCenterV(target.row, n) + jy / n
        activeCycle = Cycle(piece.id, u, v)
        applyIntent(PuzzleIntent.Grab(piece.id), "GRAB:${piece.id}")
    }

    /** 策略②：随机未锁片 + 三种坏落点之一。 */
    private fun beginRandomCycle() {
        val n = state.config.gridN
        val unlocked = state.pieces.filter { !it.locked }
        if (unlocked.isEmpty()) return
        val piece = unlocked[rng.nextInt(unlocked.size)]
        val target = piece.target
        val mode = rng.nextInt(3)
        val u: Double
        val v: Double
        when (mode) {
            0 -> {
                // 棋盘外：至少一个归一化坐标落在 [0,1] 之外足够远。
                if (rng.nextBoolean()) {
                    u = -0.15 - rng.nextDouble() * 0.5
                    v = rng.nextDouble()
                } else {
                    u = 1.15 + rng.nextDouble() * 0.5
                    v = rng.nextDouble()
                }
            }
            1 -> {
                // 相邻错误格中心（±0.05 抖动），吸附到邻格 → 错误放置入栈。
                val dr = if (rng.nextBoolean()) 1 else -1
                val dc = if (rng.nextBoolean()) 1 else -1
                val nr = (target.row + dr).coerceIn(0, n - 1)
                val nc = (target.col + dc).coerceIn(0, n - 1)
                u = SnapMath.cellCenterU(nc, n) + (rng.nextDouble() - 0.5) * 0.1 / n
                v = SnapMath.cellCenterV(nr, n) + (rng.nextDouble() - 0.5) * 0.1 / n
            }
            else -> {
                // 吸附半径外：相对目标格中心径向偏移 0.5–0.9 格。
                val mag = 0.5 + rng.nextDouble() * 0.4
                val angle = rng.nextDouble() * Math.PI * 2
                u = SnapMath.cellCenterU(target.col, n) + (mag * kotlin.math.cos(angle)) / n
                v = SnapMath.cellCenterV(target.row, n) + (mag * kotlin.math.sin(angle)) / n
            }
        }
        activeCycle = Cycle(piece.id, u, v)
        applyIntent(PuzzleIntent.Grab(piece.id), "GRAB-R:${piece.id}:m$mode")
    }

    /** Grab 之后的 Drag（一次）与 Release（同坐标），由当前瞬时态驱动。 */
    private fun continueGrabCycle() {
        val grabbedId = state.grabbedPieceId ?: return
        val cycle = activeCycle
        if (cycle == null || cycle.pieceId != grabbedId) {
            // 防御：找不到周期参数时用当前 drag 坐标或目标中心收尾，避免卡死。
            applyIntent(PuzzleIntent.CancelDrag, "CANCEL:$grabbedId")
            activeCycle = null
            return
        }
        if (state.dragU == null) {
            applyIntent(PuzzleIntent.Drag(grabbedId, cycle.u, cycle.v), "DRAG:$grabbedId")
        } else {
            val reduction = applyIntent(
                PuzzleIntent.Release(grabbedId, cycle.u, cycle.v),
                "RELEASE:$grabbedId",
            )
            activeCycle = null
            // 完成事件计数在 applyIntent 内处理；这里刷新有界峰值。
            maxUndoStack = maxOf(maxUndoStack, reduction.state.undoStack.size)
        }
    }

    /** 暂停周期：Pause → 暂停中推进若干虚拟秒（不计意图）→ Resume。 */
    private fun runPauseCycle() {
        applyIntent(PuzzleIntent.Pause, "PAUSE")
        // 暂停缺口：时钟前进但状态 elapsed 不增（不变量逐意图校验覆盖）。
        repeat(2) { clock.now += rng.nextInt(1_000, 4_001).toLong() }
        applyIntent(PuzzleIntent.Resume, "RESUME")
        pausePairs++
    }

    private fun toggleLanguage() {
        val current = settingsStore.load().locale
        val next = if (current == LocaleTag.ZH_CN) LocaleTag.EN_US else LocaleTag.ZH_CN
        settingsStore.save(settingsStore.load().copy(locale = next))
        settingsChanges++
        intentSummary += "LANG:${next.name}"
    }

    // ------------------------------------------------------------- intents

    private fun applyIntent(intent: PuzzleIntent, tag: String): io.github.boulea7.spatialpuzzle.domain.puzzle.Reduction {
        // 每意图耗 1–4 虚拟秒（先推进时钟再归约，时间戳确定性）。
        clock.now += rng.nextInt(1_000, 4_001).toLong()
        val prev = state
        val reduction = try {
            engine.reduce(state, intent, clock.now)
        } catch (t: Throwable) {
            throw AssertionError("soak intent $tag ($intent) threw: ${t.message}", t)
        }
        state = reduction.state
        intentCount++
        intentSummary += tag

        PuzzleInvariants.checkState(state, tag)
        PuzzleInvariants.checkTransition(prev, state, tag)

        reduction.events.forEach { event ->
            when (event) {
                is io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEvent.HintShown -> effectiveHints++
                is io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEvent.PuzzleCompleted -> onCompleted()
                else -> Unit
            }
        }
        return reduction
    }

    private fun onCompleted() {
        completedTotal++
        val n = state.config.gridN
        completedByN[n] = (completedByN[n] ?: 0) + 1
        val record = PuzzleRecord(
            puzzleId = "builtin-sunset-mountains-$n-seed-${state.config.seed}",
            imageKey = IMAGE_KEY,
            gridN = n,
            seed = state.config.seed,
            elapsedMs = state.elapsedActiveMs,
            moves = state.moves,
            hintsUsed = state.hintsUsed,
            completedAtEpochMs = clock.now,
            titleZh = "日落群山",
            titleEn = "Sunset Mountains",
        )
        val persisted = recordsStore.appendRecord(record)
        recordsPersisted = persisted.size
        maxRecords = maxOf(maxRecords, persisted.size)
        recentRecords.addLast(record)
        while (recentRecords.size > RECENT_LIMIT) recentRecords.removeFirst()
    }

    // ------------------------------------------------------------- persistence

    /** encode→decode 映射相等 + 真实 Store save→load 往返。 */
    private fun roundTripCheck(label: String) {
        val dto = buildSaveDto()
        val json = PuzzleCodec.encodeSave(dto)
        val decoded = PuzzleCodec.decodeSave(json)
        assertEquals(dto, decoded, "codec round-trip mismatch at $label")

        saveStore.save(dto)
        val loaded = saveStore.load()
        if (loaded == null) {
            throw AssertionError("saveStore.load() returned null at $label")
        }
        assertEquals(dto, loaded, "store round-trip mismatch at $label")
        roundTrips++
    }

    private fun persistCurrentSave() {
        saveStore.save(buildSaveDto())
    }

    private fun buildSaveDto(): PuzzleSaveDto {
        val g = state
        return PuzzleSaveDto(
            updatedAtEpochMs = clock.now,
            puzzleId = "builtin-sunset-mountains-${g.config.gridN}-seed-${g.config.seed}",
            imageKind = "builtin",
            imageId = "sunset-mountains",
            titleZh = "日落群山",
            titleEn = "Sunset Mountains",
            crop = listOf(0.0, 0.0, 1.0, 1.0),
            gridN = g.config.gridN,
            seed = g.config.seed,
            phase = g.phase.name,
            elapsedActiveMs = g.elapsedActiveMs,
            pausedAtEpochMs = g.pausedAtEpochMs,
            moves = g.moves,
            hintsUsed = g.hintsUsed,
            edgeStyle = g.config.edgeStyle.name.lowercase(),
            pieces = PuzzleCodec.piecesToDtos(g.pieces, g.trayOrder),
            undoStack = PuzzleCodec.undoToDtos(g.undoStack, g.trayOrder),
        )
    }

    /**
     * 确定性损坏注入（按意图计数阈值触发 3 次）：前两次只坏主档（.bak 好 →
     * RESTORED_FROM_BACKUP），第三次主备皆坏（隔离 → RESET_CORRUPT）。
     */
    private fun maybeInjectCorruption() {
        val thresholds = listOf(CORRUPT_AT_INTENT_1, CORRUPT_AT_INTENT_2, CORRUPT_AT_INTENT_3)
        if (corruptionStage >= thresholds.size) return
        if (intentCount < thresholds[corruptionStage]) return
        corruptionStage++
        corruptionInjections++
        val atomic = saveStore.atomicStore()
        when (corruptionStage) {
            1, 2 -> {
                // 两次好写入保证 .bak 是上一版合法存档。
                persistCurrentSave()
                persistCurrentSave()
                atomic.file.writeText("{{this-is-not-json-corruption}}")
                val loaded = saveStore.load()
                if (loaded == null) throw AssertionError("corruption injection #$corruptionStage should restore from bak")
                if (!recoveryEvents.contains(SaveRecovery.RESTORED_FROM_BACKUP)) {
                    throw AssertionError("expected RESTORED_FROM_BACKUP after injection #$corruptionStage, got $recoveryEvents")
                }
                intentSummary += "CORRUPT-MAIN-$corruptionStage"
            }
            else -> {
                persistCurrentSave()
                atomic.file.writeText("{{corrupt-main}}")
                atomic.backupFile.writeText("{{corrupt-backup}}")
                val loaded = saveStore.load()
                if (loaded != null) throw AssertionError("main+bak corruption must quarantine and return null")
                if (!recoveryEvents.contains(SaveRecovery.RESET_CORRUPT)) {
                    throw AssertionError("expected RESET_CORRUPT after injection #$corruptionStage, got $recoveryEvents")
                }
                val quarantined = atomic.file.parentFile?.listFiles { f -> f.name.contains(".corrupt-") }?.size ?: 0
                if (quarantined < 2) throw AssertionError("expected >=2 quarantine files, found $quarantined")
                intentSummary += "CORRUPT-BOTH-$corruptionStage"
            }
        }
    }

    /** 非法意图探针：在当前状态上必须不抛且返回同一 state 实例。 */
    private fun probeIllegalIntents() {
        val now = clock.now
        val probes = listOf(
            PuzzleIntent.Release("no-such-piece", 0.5, 0.5),
            PuzzleIntent.Grab("no-such-piece"),
            PuzzleIntent.KeyboardPlace("no-such-piece", Cell(0, 0)),
            PuzzleIntent.CancelDrag,
            // Resume 在非 PAUSED 态必须 no-op（收尾态为 PLAYING/COMPLETED）。
            PuzzleIntent.Resume,
            // 并发抓取：已有抓取态时再 Grab 另一片必须忽略（drain 后无抓取态，
            // 这里用未知 id 的 Grab 已覆盖未知片路径）。
        )
        probes.forEachIndexed { i, intent ->
            val reduction = engine.reduce(state, intent, now)
            if (reduction.state !== state) {
                throw AssertionError("illegal probe #$i ($intent) must return the same state instance")
            }
            PuzzleInvariants.checkState(reduction.state, "illegal-probe-$i")
        }
        // 抓已锁定片必须被忽略（若当前有锁定片）。
        state.pieces.firstOrNull { it.locked }?.let { locked ->
            val reduction = engine.reduce(state, PuzzleIntent.Grab(locked.id), now)
            if (reduction.state !== state) {
                throw AssertionError("Grab of locked piece ${locked.id} must be ignored")
            }
        }
    }

    /** 种子抖动：单格坐标偏移，合成半径 ≤ 0.40 格（吸附半径 0.42 内）。 */
    private fun seededCellJitter(): Pair<Double, Double> {
        return if (rng.nextDouble() < 0.5) {
            var jx = (rng.nextDouble() * 2.0 - 1.0) * 0.30
            var jy = (rng.nextDouble() * 2.0 - 1.0) * 0.30
            val radius = hypot(jx, jy)
            if (radius > JITTER_MAX_RADIUS_CELLS) {
                val scale = JITTER_MAX_RADIUS_CELLS / radius
                jx *= scale
                jy *= scale
            }
            jx to jy
        } else {
            // 半径边缘混合：0.36–0.41 格，仍在 0.42 吸附半径内。
            val mag = 0.36 + rng.nextDouble() * 0.05
            val angle = rng.nextDouble() * Math.PI * 2.0
            mag * kotlin.math.cos(angle) to mag * kotlin.math.sin(angle)
        }
    }

    companion object {
        const val SOAK_SEED: Long = 20261204L
        const val T0: Long = 1_733_300_000_000L
        const val SIM_MINUTES: Int = 45
        const val SOAK_DURATION_MS: Long = SIM_MINUTES * 60_000L
        const val WALL_LIMIT_MS: Long = 60_000L

        const val IMAGE_KEY: String = "builtin:sunset-mountains"
        val ROTATION: List<Int> = listOf(3, 4, 5)
        /** 前 6 局保护计划：3/4/5 各两次正常通关，保证配额与覆盖。 */
        val PROTECTED_PLAN: List<Int> = listOf(3, 4, 5, 3, 4, 5)

        const val MIN_HINTS: Int = 10
        const val MIN_UNDOS: Int = 20
        const val MIN_PAUSE_PAIRS: Int = 30
        const val MIN_COMPLETED: Int = 6
        const val MIN_ROUND_TRIPS: Int = 5
        const val MIN_CORRUPTIONS: Int = 3
        const val RECENT_LIMIT: Int = 20

        private const val PAUSE_EVERY_MACROS: Int = 12
        private const val MAX_FORCED_PAUSES: Int = 40
        private const val JITTER_MAX_RADIUS_CELLS: Double = 0.40

        private const val CORRUPT_AT_INTENT_1: Int = 120
        private const val CORRUPT_AT_INTENT_2: Int = 320
        private const val CORRUPT_AT_INTENT_3: Int = 560

        /** 用临时目录下的真实 Store 构造一个浸泡驱动器。 */
        fun createIn(dir: File, seed: Long = SOAK_SEED): AutoPlayer {
            dir.mkdirs()
            val recoveryEvents = mutableListOf<SaveRecovery>()
            val saveStore = PuzzleSaveStore(File(dir, "puzzle-save.json")) { recovery ->
                recoveryEvents.add(recovery)
            }
            val recordsStore = PuzzleRecordsStore(File(dir, "puzzle-records.json"))
            return AutoPlayer(
                seed = seed,
                clock = SimClock(T0),
                saveStore = saveStore,
                recordsStore = recordsStore,
                settingsStore = InMemorySettingsStore(PuzzleSettings(locale = LocaleTag.ZH_CN)),
                recoveryEvents = recoveryEvents,
            )
        }
    }
}

/** 断言辅助（避免测试文件重复 import）。 */
private fun assertEquals(expected: Any?, actual: Any?, message: String) {
    org.junit.Assert.assertEquals(message, expected, actual)
}
