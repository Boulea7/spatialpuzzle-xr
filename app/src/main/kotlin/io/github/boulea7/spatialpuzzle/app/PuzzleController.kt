package io.github.boulea7.spatialpuzzle.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import io.github.boulea7.spatialpuzzle.data.GalleryUserIndexStore
import io.github.boulea7.spatialpuzzle.data.PuzzleCodec
import io.github.boulea7.spatialpuzzle.data.PuzzleRecordsStore
import io.github.boulea7.spatialpuzzle.data.PuzzleSaveDto
import io.github.boulea7.spatialpuzzle.data.PuzzleSaveStore
import io.github.boulea7.spatialpuzzle.data.SaveRecovery
import io.github.boulea7.spatialpuzzle.data.UserImageEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.Clock
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.Piece
import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleConfig
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEngine
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleEvent
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleTuning
import io.github.boulea7.spatialpuzzle.domain.puzzle.SystemClock
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.domain.records.BestEntry
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import io.github.boulea7.spatialpuzzle.domain.records.RecordsSnapshot
import io.github.boulea7.spatialpuzzle.domain.records.aggregate
import io.github.boulea7.spatialpuzzle.domain.records.recordKey
import io.github.boulea7.spatialpuzzle.i18n.PuzzleLocale
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import io.github.boulea7.spatialpuzzle.platform.SettingsPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------
// Ports (WP9 Android implementations; this package ships NoOp defaults and
// JVM tests supply recording fakes).
// ---------------------------------------------------------------------------

/** 音效端口：UI/控制器事件 → SoundPool/播放器（WP9 接 Kenney CC0 资产）。 */
interface PuzzleSoundPort {
    fun click()
    fun grab()
    /** 松手吸附到格（无论对错）；[locked]=true 表示对位锁定的锁定音叠加。 */
    fun snap(locked: Boolean)
    fun hint()
    fun complete()
    fun error()

    /**
     * 暂停/重开专用反馈（WP9 资产表 click_003，0.3）。默认回退普通点击音，
     * 使既有测试假件与其他实现无需改动；生产 [io.github.boulea7.spatialpuzzle.audio.SoundPuzzlePort]
     * 覆盖为 click_003。
     */
    fun pauseRestart() {
        click()
    }
}

/** 触觉端口：抓起/吸附/锁定/完成（WP9 接 SpatialHapticFeedback）。 */
interface PuzzleHapticPort {
    fun grab()
    fun snap()
    fun lock()
    fun complete()
}

object NoOpPuzzleSoundPort : PuzzleSoundPort {
    override fun click() = Unit
    override fun grab() = Unit
    override fun snap(locked: Boolean) = Unit
    override fun hint() = Unit
    override fun complete() = Unit
    override fun error() = Unit
}

object NoOpPuzzleHapticPort : PuzzleHapticPort {
    override fun grab() = Unit
    override fun snap() = Unit
    override fun lock() = Unit
    override fun complete() = Unit
}

/** 种子来源：startNewGame(seed=null) 时取推荐/随机种子。 */
interface SeedSource {
    fun nextSeed(): Long
}

/** 生产种子源：`java.util.Random` 64 位种子（领域层允许 java.util）。 */
class RandomSeedSource(private val random: Random = Random()) : SeedSource {
    override fun nextSeed(): Long = random.nextLong()
}

/** 测试用固定种子源。 */
class FixedSeedSource(private val seed: Long) : SeedSource {
    override fun nextSeed(): Long = seed
}

// ---------------------------------------------------------------------------
// Schedulers
// ---------------------------------------------------------------------------

/** IO 调度抽象：存档/战绩落盘走单线程；[flush] 供 onActivityStopped 带超时等待。 */
interface PuzzleIo {
    fun post(block: () -> Unit)
    fun flush(block: () -> Unit, timeoutMs: Long): Boolean
}

/** 测试/无并发环境：立即在调用线程执行。 */
class DirectPuzzleIo : PuzzleIo {
    override fun post(block: () -> Unit) = block()
    override fun flush(block: () -> Unit, timeoutMs: Long): Boolean {
        block()
        return true
    }
}

/** 生产 IO：单线程守护执行器（存档合并写），flush 提交并带超时 get。 */
class SingleThreadPuzzleIo(name: String = "sp-puzzle-save") : PuzzleIo, AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, name).apply { isDaemon = true }
    }

    override fun post(block: () -> Unit) {
        executor.execute(block)
    }

    override fun flush(block: () -> Unit, timeoutMs: Long): Boolean {
        val future = executor.submit(Callable { block() })
        return try {
            future.get(timeoutMs, TimeUnit.MILLISECONDS)
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun close() {
        executor.shutdown()
    }
}

/** 主线程调度抽象：生产包 [HandlerMainScheduler]（250ms tick / 500ms 合并存档）。 */
interface MainScheduler {
    fun postDelayed(runnable: Runnable, delayMs: Long)
    fun removeCallbacks(runnable: Runnable)
}

/** Android 主线程 Handler 调度（SPEC §8.3）。 */
class HandlerMainScheduler(
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : MainScheduler {
    override fun postDelayed(runnable: Runnable, delayMs: Long) {
        handler.postDelayed(runnable, delayMs)
    }

    override fun removeCallbacks(runnable: Runnable) {
        handler.removeCallbacks(runnable)
    }
}

/** 测试用主线程调度：记录回调但不自动执行（测试直接调 controller.tick/flushNow）。 */
class RecordingMainScheduler : MainScheduler {
    val posted = mutableListOf<Pair<Runnable, Long>>()
    private val removed = mutableSetOf<Runnable>()

    override fun postDelayed(runnable: Runnable, delayMs: Long) {
        posted += runnable to delayMs
        removed.remove(runnable)
    }

    override fun removeCallbacks(runnable: Runnable) {
        removed += runnable
        posted.removeAll { it.first === runnable }
    }

    fun hasPending(runnable: Runnable): Boolean = posted.any { it.first === runnable }
}

// ---------------------------------------------------------------------------
// Controller
// ---------------------------------------------------------------------------

/**
 * SpatialPuzzle 进程级单一控制器（WP6，SPEC §4 第 2 项、§8.3）。
 *
 * 核心不持 Context：设置/存档/战绩/图库索引四个 Store、[Clock]、IO 调度器与
 * 音效/触觉端口全部构造注入；生产入口 [start] 用 Application 的 filesDir
 * 组装 Android 实现并创建进程单例 [shared]。所有公开方法在主线程（测试线程）
 * 调用；状态经 [uiState] StateFlow 发布。
 *
 * 线程与计时：
 * - 主线程 [HandlerMainScheduler] 每 [PuzzleTuning.TICK_MS]（250ms）调 [tick]，
 *   只重算 hintRemainingMs 并发布（状态机时间用时间戳，tick 不推进计时）；
 * - 每次对局意图后 [scheduleSave] 移除旧回调、500ms 合并写盘；
 * - Application onActivityStopped 调 [flushNow] 同步落盘（带超时）。
 */
class PuzzleController(
    private val settingsStore: SettingsStore,
    private val saveStore: PuzzleSaveStore,
    private val recordsStore: PuzzleRecordsStore,
    private val galleryUserIndexStore: GalleryUserIndexStore,
    private val dataDir: File,
    private val clock: Clock = SystemClock,
    private val seedSource: SeedSource = RandomSeedSource(),
    private val io: PuzzleIo = SingleThreadPuzzleIo(),
    private val sound: PuzzleSoundPort = NoOpPuzzleSoundPort,
    /**
     * 触觉端口公开给窗口图：WP9 生产实现 [io.github.boulea7.spatialpuzzle.spatial.HapticPuzzlePort]
     * 的平台 helper 由 Compose 组合（`rememberSpatialHapticFeedback()`）注入后
     * `attach`；JVM 测试经构造参数传 [FakeHapticPort]。
     */
    val haptics: PuzzleHapticPort = NoOpPuzzleHapticPort,
    private val mainScheduler: MainScheduler? = null,
) {

    @Volatile
    private var settings: PuzzleSettings = settingsStore.load()

    @Volatile
    private var recordList: List<PuzzleRecord> = recordsStore.load()

    @Volatile
    private var records: RecordsSnapshot = aggregate(recordList)

    @Volatile
    private var galleryUser: List<UserImageEntry> = galleryUserIndexStore.list()

    private var game: PuzzleState? = null
    private var image: SelectedImage? = null
    private var completion: CompletionInfo? = null
    private var toast: ToastMessage? = null
    private var toastSeq: Long = 0L
    private var overlay: BackOverlay = if (settings.onboardingSeen) BackOverlay.NONE else BackOverlay.ONBOARDING
    private var galleryOpen: Boolean = false

    private val engine = PuzzleEngine(clock)

    /** W1 注册的 W2 窗口关闭动作（LocalSpatialNavigator.closeWindow 等）；返回路由调用。 */
    @Volatile
    var galleryCloseAction: (() -> Unit)? = null

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<PuzzleUiState> = _uiState.asStateFlow()

    // 用匿名 object 而非 SAM lambda 自引用属性（Kotlin 对 `val r = Runnable { r }`
    // 会报 recursive type inference；focusspace FocusController 同款写法）。
    private val tickRunnable: Runnable = object : Runnable {
        override fun run() {
            tick()
            mainScheduler?.postDelayed(this, PuzzleTuning.TICK_MS)
        }
    }

    private val saveRunnable: Runnable = object : Runnable {
        override fun run() {
            persistSave()
        }
    }

    // ------------------------------------------------------------- lifecycle

    /** 启动 250ms 渲染 tick（PuzzleApplication.onCreate 调用一次）。 */
    fun startTicking() {
        mainScheduler?.removeCallbacks(tickRunnable)
        mainScheduler?.postDelayed(tickRunnable, PuzzleTuning.TICK_MS)
    }

    /** 停止 tick（测试/极端生命周期）。 */
    fun stopTicking() {
        mainScheduler?.removeCallbacks(tickRunnable)
    }

    /**
     * 250ms tick 体：重算提示剩余并发布。不修改对局状态、不推进计时
     * （计时由引擎时间戳模型结算，SPEC §7.3）。测试可直接调用。
     */
    fun tick() {
        publish()
    }

    /** 退后台强制落盘（Application.onActivityStopped）；带超时等待 IO。 */
    fun flushNow(timeoutMs: Long = SAVE_FLUSH_TIMEOUT_MS) {
        mainScheduler?.removeCallbacks(saveRunnable)
        val dto = buildSaveDto(clock.nowMs()) ?: return
        io.flush({ runCatching { saveStore.save(dto) } }, timeoutMs)
    }

    // ------------------------------------------------------------- settings/i18n

    /** 以变换函数更新设置：coerce → 持久化 → 立即发布（语言即时换 strings）。 */
    fun updateSettings(transform: (PuzzleSettings) -> PuzzleSettings) {
        settings = transform(settings).coerced()
        settingsStore.save(settings)
        publish()
    }

    /** 切换语言（zh-CN/en-US）；不重建 Activity，下一帧 state.strings 即新银行。 */
    fun setLocale(locale: LocaleTag) {
        updateSettings { it.copy(locale = locale) }
    }

    fun markOnboardingSeen() {
        updateSettings { it.copy(onboardingSeen = true) }
    }

    fun setReferenceOpacity(opacity: Float) {
        updateSettings { it.copy(ghostOpacity = opacity) }
    }

    fun setEdgeStyle(edgeStyle: EdgeStyle) {
        updateSettings { it.copy(edgeStyle = edgeStyle) }
    }

    // ------------------------------------------------------------- gallery/navigation

    fun openGallery() {
        galleryOpen = true
        publish()
    }

    fun closeGallery() {
        galleryOpen = false
        publish()
    }

    /** 重新读取用户图片索引（导入完成 / 另一入口写入同一索引文件后刷新 W2）。 */
    fun refreshGalleryUser() {
        galleryUser = galleryUserIndexStore.list()
        publish()
    }

    /**
     * 删除一张用户导入图片（W2 图库用户区删除确认后调用）：先删私有副本
     * （source.jpg 及其 images/<id> 目录，逐文件 delete，不用递归强制删除），
     * 再从 gallery-user.json 移除条目并发布。若当前对局正使用该图，不强制
     * 中断对局（棋盘位图已在内存）；下次选图不再出现该条目。
     */
    fun deleteUserImage(entry: UserImageEntry): Boolean {
        val removed = galleryUserIndexStore.remove(entry.id)
        if (!removed) return false
        runCatching {
            val sourceFile = File(entry.privatePath)
            if (sourceFile.isFile) sourceFile.delete()
            val imageDir = sourceFile.parentFile
            if (imageDir != null && imageDir.isDirectory &&
                imageDir.name == entry.id && imageDir.listFiles()?.isEmpty() == true
            ) {
                imageDir.delete()
            }
        }
        galleryUser = galleryUserIndexStore.list()
        publish()
        return true
    }

    fun setOverlay(overlay: BackOverlay) {
        this.overlay = overlay
        publish()
    }

    fun showToast(text: String) {
        toastSeq += 1L
        toast = ToastMessage(seq = toastSeq, text = text)
        publish()
    }

    fun dismissToast(seq: Long) {
        if (toast?.seq == seq) {
            toast = null
            publish()
        }
    }

    /**
     * 清除全部用户数据（SPEC §7.3）：逐文件删除 spatialpuzzle/ 下
     * save/records/gallery-user 与 images/cache 目录（File.delete 递归，
     * 不用 rm -rf），保留 SharedPreferences 设置；内存状态复位。
     */
    fun requestClearAllData() {
        mainScheduler?.removeCallbacks(saveRunnable)
        deleteDataFiles(dataDir)

        game = null
        image = null
        completion = null
        toast = null
        overlay = BackOverlay.NONE
        galleryOpen = false
        recordList = emptyList()
        galleryUser = emptyList()
        publish()
    }

    /**
     * 返回路由（SPEC §5.5 优先级）：COMPLETE → CONFIRM → SETTINGS →
     * ONBOARDING → GALLERY（UI 注册的 navigator 关闭回调）→ 根层 false
     * 让 Activity finish。返回 true 表示已消费。
     */
    fun handleBack(): Boolean {
        return when (overlay) {
            BackOverlay.COMPLETE,
            BackOverlay.CONFIRM,
            BackOverlay.SETTINGS -> {
                overlay = BackOverlay.NONE
                publish()
                true
            }
            BackOverlay.ONBOARDING -> {
                markOnboardingSeen()
                overlay = BackOverlay.NONE
                publish()
                true
            }
            BackOverlay.NONE -> {
                if (galleryOpen) {
                    runCatching { galleryCloseAction?.invoke() }
                    galleryOpen = false
                    publish()
                    true
                } else {
                    false
                }
            }
        }
    }

    // ------------------------------------------------------------- game lifecycle

    /** 当前是否有未完成对局（UI 在 startNewGame 前据此弹确认卡）。 */
    fun hasUnfinishedGame(): Boolean =
        game != null && game?.phase != Phase.COMPLETED

    /**
     * 选图并开新局（SPEC §2.5 S1）。[seed] 为 null 时用注入 [seedSource]；
     * 布局由 [PuzzleLayout.buildPieces] 确定性生成（固定种子可复现）。
     */
    fun startNewGame(image: SelectedImage, n: Int, seed: Long? = null) {
        val effectiveSeed = seed ?: seedSource.nextSeed()
        this.image = image
        val imageKey = imageKeyOf(image)
        val config = PuzzleConfig(
            imageKey = imageKey,
            gridN = n,
            seed = effectiveSeed,
            edgeStyle = settings.edgeStyle,
        )
        val pieces = PuzzleLayout.buildPieces(n, effectiveSeed)
        val trayOrder = PuzzleLayout.trayOrder(pieces.map { it.id }, effectiveSeed)
        game = engine.newGame(config, pieces, trayOrder, clock.nowMs())
        completion = null
        overlay = BackOverlay.NONE
        updateSettings { it.copy(lastImageId = imageKey, lastGridN = n) }
        publish()
        scheduleSave()
    }

    /**
     * 从 puzzle-save.json 续局（SPEC §7.2/§7.3）。DTO→PuzzleState；
     * 若存档 phase=PLAYING 且无 pausedAtEpochMs（进程被杀时正在玩），
     * 按 SPEC 7.3 转为 PAUSED 待玩家继续，离线时间不计入。
     * @return 是否成功加载（无存档/损坏隔离返回 false）。
     */
    fun continueSavedGame(): Boolean {
        val dto = saveStore.load() ?: return false
        val pieces = PuzzleCodec.dtosToPieces(dto.pieces)
        val trayOrder = reconstructTrayOrder(dto.gridN, pieces)
        val mappedPhase = when (dto.phase) {
            Phase.COMPLETED.name -> Phase.COMPLETED
            Phase.PAUSED.name -> Phase.PAUSED
            Phase.READY.name -> Phase.READY
            else -> Phase.PLAYING
        }
        val restoredPhase = if (mappedPhase == Phase.PLAYING && dto.pausedAtEpochMs == null) {
            Phase.PAUSED
        } else {
            mappedPhase
        }
        val config = PuzzleConfig(
            imageKey = "${dto.imageKind}:${dto.imageId}",
            gridN = dto.gridN,
            seed = dto.seed,
            edgeStyle = parseEdgeStyle(dto.edgeStyle),
        )
        game = PuzzleState(
            config = config,
            phase = restoredPhase,
            pieces = pieces,
            trayOrder = trayOrder,
            elapsedActiveMs = dto.elapsedActiveMs,
            startedAtMs = null,
            pausedAtEpochMs = if (restoredPhase == Phase.PAUSED) {
                dto.pausedAtEpochMs ?: clock.nowMs()
            } else {
                dto.pausedAtEpochMs
            },
            moves = dto.moves,
            hintsUsed = dto.hintsUsed,
            undoStack = PuzzleCodec.dtosToUndo(dto.undoStack),
        )
        image = resolveSelectedImage(dto.imageKind, dto.imageId, dto.titleZh)
        completion = null
        overlay = if (settings.onboardingSeen) BackOverlay.NONE else BackOverlay.ONBOARDING
        publish()
        return true
    }

    // ------------------------------------------------------------- intents

    /** 唯一意图入口：reducer 归约 → 事件驱动端口 → 发布 → 合并存档。 */
    fun handleIntent(intent: PuzzleIntent) {
        val current = game ?: return
        val now = clock.nowMs()
        val reduction = engine.reduce(current, intent, now)
        game = reduction.state
        reduction.events.forEach { event -> handleEvent(event, now) }
        publish()
        scheduleSave()
    }

    fun onGrab(pieceId: String) = handleIntent(PuzzleIntent.Grab(pieceId))

    fun onDrag(pieceId: String, u: Double, v: Double) =
        handleIntent(PuzzleIntent.Drag(pieceId, u, v))

    fun onRelease(pieceId: String, u: Double, v: Double) =
        handleIntent(PuzzleIntent.Release(pieceId, u, v))

    /** 键盘等价放置（选中片 + 方向键光标格 + Enter）。 */
    fun onKeyboardPlace(pieceId: String, cell: Cell) =
        handleIntent(PuzzleIntent.KeyboardPlace(pieceId, cell))

    fun hint() = handleIntent(PuzzleIntent.Hint)
    fun undo() = handleIntent(PuzzleIntent.Undo)

    /** 暂停：状态机结算 + click_003 暂停音（WP9 SPEC §6.1）。 */
    fun pauseGame() {
        handleIntent(PuzzleIntent.Pause)
        sound.pauseRestart()
    }

    /** 恢复：普通 UI 点击音 click_001。 */
    fun resumeGame() {
        handleIntent(PuzzleIntent.Resume)
        sound.click()
    }

    /** 重开（含同种子/换种子入口）：click_003 重开音。 */
    fun restart(seed: Long? = null) {
        handleIntent(PuzzleIntent.Restart(seed))
        sound.pauseRestart()
    }

    /** 通用 UI 按钮点击音（图库/设置/参考图等不产生领域事件的按钮）。 */
    fun uiClick() = sound.click()

    /** 重开确认卡「同种子重拼」：保留当前种子与齿边表，只复位局内状态。 */
    fun restartSameSeed() {
        val seed = game?.config?.seed
        restart(seed)
    }

    /** 重开确认卡「换个散法」：用注入种子源取新种子重建洗牌/齿边。 */
    fun restartNewSeed() {
        restart(seedSource.nextSeed())
    }

    /**
     * 指针越过 touch slop 后才调用的抓起入口（SPEC §5.3.2）：走唯一意图通道；
     * 仅当 reducer 真正接受 Grab（PLAYING/READY、未并发抓取、片未锁定）时
     * 触发抓起音效/触觉端口。纯点击不调用本方法，因此不计数、不反馈。
     */
    fun onPointerGrab(pieceId: String) {
        handleIntent(PuzzleIntent.Grab(pieceId))
        if (uiState.value.game?.grabbedPieceId == pieceId) {
            sound.grab()
            haptics.grab()
        }
    }

    /**
     * 完成卡「再拼一张」：同一图片、同一难度，用注入种子源取新种子重开
     * （完成层与 completion 由 [startNewGame] 清空）。
     */
    fun playAgainNewSeed() {
        val img = image ?: return
        val n = game?.config?.gridN ?: settings.lastGridN
        startNewGame(img, n, seed = seedSource.nextSeed())
    }

    /**
     * 完成卡「换张图 / 查看战绩」：收起完成卡与 COMPLETE 返回层，回到已完成的
     * 对局台（整盘锁定态保留在画布上）；随后 UI 打开 W2 图库窗。
     */
    fun dismissCompletion() {
        if (completion == null && overlay != BackOverlay.COMPLETE) return
        completion = null
        overlay = BackOverlay.NONE
        publish()
    }

    // ------------------------------------------------------------- events

    private fun handleEvent(event: PuzzleEvent, nowMs: Long) {
        when (event) {
            is PuzzleEvent.PieceLocked -> {
                haptics.lock()
                sound.snap(locked = true)
            }
            is PuzzleEvent.SnapAligned -> {
                // 吸附≠锁定：任何格都有磁吸反馈；对位锁定另有 PieceLocked 事件。
                sound.snap(locked = false)
                haptics.snap()
            }
            is PuzzleEvent.HintShown -> sound.hint()
            PuzzleEvent.PuzzleCompleted -> onCompleted(nowMs)
            is PuzzleEvent.Rejected -> sound.error()
        }
    }

    private fun onCompleted(nowMs: Long) {
        val g = game ?: return
        val img = image ?: return
        val key = imageKeyOf(img)
        val titleZh: String
        val titleEn: String
        when (img) {
            is SelectedImage.Builtin -> {
                titleZh = PuzzleStringsBank.ZH_CN.galleryImageTitle(img.id)
                titleEn = PuzzleStringsBank.EN_US.galleryImageTitle(img.id)
            }
            is SelectedImage.User -> {
                titleZh = img.entry.title
                titleEn = img.entry.title
            }
        }
        val record = PuzzleRecord(
            puzzleId = puzzleIdOf(key, g.config.gridN, g.config.seed),
            imageKey = key,
            gridN = g.config.gridN,
            seed = g.config.seed,
            elapsedMs = g.elapsedActiveMs,
            moves = g.moves,
            hintsUsed = g.hintsUsed,
            completedAtEpochMs = nowMs,
            titleZh = titleZh,
            titleEn = titleEn,
        )
        val oldBest: BestEntry? = records.best[recordKey(key, g.config.gridN)]
        val isNewTime = oldBest == null || record.elapsedMs < oldBest.bestTimeMs
        val isNewMoves = oldBest == null || record.moves < oldBest.bestMoves

        recordList = recordList + record
        records = aggregate(recordList)
        completion = CompletionInfo(record = record, isNewTime = isNewTime, isNewMoves = isNewMoves)
        overlay = BackOverlay.COMPLETE

        sound.complete()
        haptics.complete()

        // 战绩落盘走 IO（DirectPuzzleIo 测试中同步执行）；appendRecord 以文件全量为准。
        io.post {
            val persisted = recordsStore.appendRecord(record)
            recordList = persisted
            records = aggregate(persisted)
            publish()
        }
    }

    // ------------------------------------------------------------- state build

    private fun stringsFor(locale: LocaleTag): PuzzleStrings =
        PuzzleStringsBank.forLocale(if (locale == LocaleTag.EN_US) PuzzleLocale.EN_US else PuzzleLocale.ZH_CN)

    private fun buildState(): PuzzleUiState {
        val now = clock.nowMs()
        val hintRemaining = game?.hint?.let { (it.expiresAtMs - now).coerceAtLeast(0L) } ?: 0L
        return PuzzleUiState(
            locale = settings.locale,
            strings = stringsFor(settings.locale),
            settings = settings,
            game = game,
            image = image,
            records = records,
            galleryUser = galleryUser,
            completion = completion,
            toast = toast,
            overlay = overlay,
            onboardingSeen = settings.onboardingSeen,
            galleryOpen = galleryOpen,
            hintRemainingMs = hintRemaining,
            elapsedMs = game?.let { currentElapsedMs(it, now) } ?: 0L,
        )
    }

    /**
     * 实时活跃计时：PLAYING 把当前 RUNNING 区间（[PuzzleState.startedAtMs] 起）
     * 结算进 [PuzzleState.elapsedActiveMs]；其余相位直接取已结算值
     * （PAUSED 已在 Pause 意图结算，COMPLETED 在完成时结算）。
     */
    private fun currentElapsedMs(g: PuzzleState, nowMs: Long): Long = when (g.phase) {
        Phase.PLAYING -> g.elapsedActiveMs +
            (nowMs - (g.startedAtMs ?: nowMs)).coerceAtLeast(0L)
        else -> g.elapsedActiveMs
    }

    private fun publish() {
        _uiState.value = buildState()
    }

    // ------------------------------------------------------------- save coalescing

    private fun scheduleSave() {
        mainScheduler?.removeCallbacks(saveRunnable)
        mainScheduler?.postDelayed(saveRunnable, PuzzleTuning.SAVE_COALESCE_MS)
    }

    private fun persistSave() {
        val dto = buildSaveDto(clock.nowMs()) ?: return
        io.post { runCatching { saveStore.save(dto) } }
    }

    private fun buildSaveDto(nowMs: Long): PuzzleSaveDto? {
        val g = game ?: return null
        val img = image ?: return null
        val key = imageKeyOf(img)
        val imageKind: String
        val imageId: String
        val titleZh: String
        val titleEn: String
        when (img) {
            is SelectedImage.Builtin -> {
                imageKind = "builtin"
                imageId = img.id
                titleZh = PuzzleStringsBank.ZH_CN.galleryImageTitle(img.id)
                titleEn = PuzzleStringsBank.EN_US.galleryImageTitle(img.id)
            }
            is SelectedImage.User -> {
                imageKind = "user"
                imageId = img.entry.id
                titleZh = img.entry.title
                titleEn = img.entry.title
            }
        }
        // 存档时刻把当前 RUNNING 区间结算进 elapsedActiveMs，保证续局（按 SPEC 7.3
        // 转 PAUSED）不丢失最近一段活跃时间；暂停/完成态的 elapsed 已结算。
        val persistedElapsed = when (g.phase) {
            Phase.PLAYING -> g.elapsedActiveMs +
                (nowMs - (g.startedAtMs ?: nowMs)).coerceAtLeast(0L)
            else -> g.elapsedActiveMs
        }
        return PuzzleSaveDto(
            updatedAtEpochMs = nowMs,
            puzzleId = puzzleIdOf(key, g.config.gridN, g.config.seed),
            imageKind = imageKind,
            imageId = imageId,
            titleZh = titleZh,
            titleEn = titleEn,
            crop = listOf(0.0, 0.0, 1.0, 1.0),
            gridN = g.config.gridN,
            seed = g.config.seed,
            phase = g.phase.name,
            elapsedActiveMs = persistedElapsed,
            pausedAtEpochMs = g.pausedAtEpochMs,
            moves = g.moves,
            hintsUsed = g.hintsUsed,
            edgeStyle = g.config.edgeStyle.name.lowercase(),
            pieces = PuzzleCodec.piecesToDtos(g.pieces, g.trayOrder),
            undoStack = PuzzleCodec.undoToDtos(g.undoStack, g.trayOrder),
        )
    }

    // ------------------------------------------------------------- helpers

    private fun imageKeyOf(image: SelectedImage): String = when (image) {
        is SelectedImage.Builtin -> "builtin:${image.id}"
        is SelectedImage.User -> "user:${image.entry.id}"
    }

    private fun resolveSelectedImage(kind: String, id: String, titleZh: String): SelectedImage =
        if (kind == "user") {
            val entry = galleryUser.firstOrNull { it.id == id }
                ?: UserImageEntry(
                    id = id,
                    title = titleZh.ifBlank { id },
                    privatePath = File(dataDir, "images/$id/source.jpg").absolutePath,
                    sourceUriDescription = "restored-save",
                    importedAtEpochMs = 0L,
                )
            SelectedImage.User(entry)
        } else {
            SelectedImage.Builtin(id)
        }

    /**
     * 从 DTO 重建 trayOrder：Tray 片保留其槽位（= 原 trayOrder 下标），
     * Board 片的原槽位未持久化，按 id 行优先填充剩余槽位，得到合法排列；
     * 面板托盘只渲染未上板片，空槽即已上板位置。
     */
    private fun reconstructTrayOrder(
        n: Int,
        pieces: List<Piece>,
    ): List<String> {
        val total = n * n
        val slots = arrayOfNulls<String>(total)
        pieces.forEach { p ->
            val placement = p.placement
            if (placement is Placement.Tray && placement.slot in 0 until total) {
                slots[placement.slot] = p.id
            }
        }
        val boardIds = pieces.filter { it.placement is Placement.Board }.map { it.id }.sorted()
        var boardIndex = 0
        for (i in 0 until total) {
            if (slots[i] == null) {
                slots[i] = boardIds.getOrNull(boardIndex) ?: pieces.getOrNull(i)?.id ?: "piece-$i"
                boardIndex++
            }
        }
        return slots.filterNotNull()
    }

    private fun parseEdgeStyle(value: String): EdgeStyle =
        runCatching { EdgeStyle.valueOf(value.uppercase()) }
            .getOrDefault(EdgeStyle.JIGSAW)

    /** 逐文件/递归删除 spatialpuzzle 数据目录内容（保留目录本身与设置）。 */
    private fun deleteDataFiles(root: File) {
        if (!root.exists()) return
        root.listFiles()?.forEach { child ->
            val name = child.name
            val isDataFile = name.startsWith("puzzle-save") ||
                name.startsWith("puzzle-records") ||
                name.startsWith("gallery-user")
            val isDataDir = name == "images" || name == "cache"
            if (isDataFile) {
                child.delete()
            } else if (isDataDir) {
                deleteRecursively(child)
            }
        }
    }

    private fun deleteRecursively(file: File) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteRecursively(it) }
        }
        file.delete()
    }

    companion object {
        private const val SAVE_FLUSH_TIMEOUT_MS: Long = 2_000L

        @Volatile
        lateinit var shared: PuzzleController

        /** Application.onCreate 是否已创建进程单例（Activity 返回桥据此安全访问）。 */
        val isSharedInitialized: Boolean get() = ::shared.isInitialized

        /**
         * 进程级入口（仿 focusspace FocusController.start(this)）：用
         * Application filesDir 组装四个 Store 与 Android 主线程调度；WP9 起
         * 注入真实 [io.github.boulea7.spatialpuzzle.audio.SoundPuzzlePort]
         * （SoundPool + CC0/原创资产）与
         * [io.github.boulea7.spatialpuzzle.spatial.HapticPuzzlePort]
         * （平台 helper 由窗口组合层 attach）。JVM 测试仍经构造参数传 Fake 端口。
         */
        fun start(app: Application): PuzzleController {
            val dir = File(app.filesDir, DATA_DIR_NAME).apply { mkdirs() }
            val settingsStore = SettingsPrefs(app)

            var controllerRef: PuzzleController? = null
            val saveStore = PuzzleSaveStore(File(dir, SAVE_FILE_NAME)) { recovery ->
                if (recovery != SaveRecovery.EMPTY && recovery != SaveRecovery.LOADED_MAIN) {
                    controllerRef?.let { c ->
                        c.showToast(c.uiState.value.strings.saveCorrupt)
                    }
                }
            }
            val recordsStore = PuzzleRecordsStore(File(dir, RECORDS_FILE_NAME))
            val galleryIndexStore = GalleryUserIndexStore(File(dir, GALLERY_USER_FILE_NAME))

            // WP9 真实反馈端口：SoundPool 应用级播放器（Kenney CC0 OGG +
            // tools/gen_puzzle_audio.py 合成的完成琶音），开关/音量实时读设置；
            // 触觉端口的平台 SpatialHapticFeedback 由 SpatialPuzzleApp 组合注入。
            val soundPlayer =
                io.github.boulea7.spatialpuzzle.audio.PuzzleSoundPlayer(app)
            val soundPort = io.github.boulea7.spatialpuzzle.audio.SoundPuzzlePort(
                player = soundPlayer,
                settingsStore = settingsStore,
            )
            val hapticPort =
                io.github.boulea7.spatialpuzzle.spatial.HapticPuzzlePort(settingsStore)

            val controller = PuzzleController(
                settingsStore = settingsStore,
                saveStore = saveStore,
                recordsStore = recordsStore,
                galleryUserIndexStore = galleryIndexStore,
                dataDir = dir,
                clock = SystemClock,
                seedSource = RandomSeedSource(),
                io = SingleThreadPuzzleIo(),
                sound = soundPort,
                haptics = hapticPort,
                mainScheduler = HandlerMainScheduler(),
            )
            controllerRef = controller
            shared = controller
            controller.startTicking()
            return controller
        }

        /** 图片键 + 网格 + 种子 → 稳定 puzzleId（SPEC §2.2/§7.2 示例）。 */
        fun puzzleIdOf(imageKey: String, n: Int, seed: Long): String {
            val prefix = when {
                imageKey.startsWith("builtin:") -> "builtin-${imageKey.removePrefix("builtin:")}"
                imageKey.startsWith("user:") -> "user-${imageKey.removePrefix("user:")}"
                else -> imageKey.replace(':', '-')
            }
            return "$prefix-$n-seed-$seed"
        }

        const val DATA_DIR_NAME: String = "spatialpuzzle"
        const val SAVE_FILE_NAME: String = "puzzle-save.json"
        const val RECORDS_FILE_NAME: String = "puzzle-records.json"
        const val GALLERY_USER_FILE_NAME: String = "gallery-user.json"
    }
}

/** 测试/调试辅助：mm:ss 重导出供 UI 与测试复用（领域已有 formatMmSs）。 */
@Suppress("unused")
fun puzzleTimerText(elapsedMs: Long): String = formatMmSs(elapsedMs)

/** 测试常用假时钟别名复用领域 [MutableClock]。 */
typealias PuzzleTestClock = MutableClock
