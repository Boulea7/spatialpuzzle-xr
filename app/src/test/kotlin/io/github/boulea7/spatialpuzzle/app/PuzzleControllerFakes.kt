package io.github.boulea7.spatialpuzzle.app

import io.github.boulea7.spatialpuzzle.data.GalleryUserIndexStore
import io.github.boulea7.spatialpuzzle.data.PuzzleRecordsStore
import io.github.boulea7.spatialpuzzle.data.PuzzleSaveStore
import io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock
import org.junit.rules.TemporaryFolder
import java.io.File

/** 记录所有端口调用的假音效端口（WP6 控制器测试）。 */
class FakeSoundPort : PuzzleSoundPort {
    val clicks = mutableListOf<Unit>()
    val grabs = mutableListOf<Unit>()
    val snapsLocked = mutableListOf<Boolean>()
    val hints = mutableListOf<Unit>()
    val completes = mutableListOf<Unit>()
    val errors = mutableListOf<Unit>()

    val snapFalseCount: Int get() = snapsLocked.count { !it }
    val snapTrueCount: Int get() = snapsLocked.count { it }

    override fun click() { clicks += Unit }
    override fun grab() { grabs += Unit }
    override fun snap(locked: Boolean) { snapsLocked += locked }
    override fun hint() { hints += Unit }
    override fun complete() { completes += Unit }
    override fun error() { errors += Unit }
}

/** 记录触觉事件次数的假触觉端口。 */
class FakeHapticPort : PuzzleHapticPort {
    var grabs: Int = 0
        private set
    var snaps: Int = 0
        private set
    var locks: Int = 0
        private set
    var completes: Int = 0
        private set

    override fun grab() { grabs++ }
    override fun snap() { snaps++ }
    override fun lock() { locks++ }
    override fun complete() { completes++ }
}

/**
 * 用 TemporaryFolder 下的真实 JSON Store + 内存设置 + 直接执行器 +
 * 假端口构造控制器（纯 JVM，不碰 Android Handler/Looper）。
 */
object PuzzleControllerTestFactory {

    fun create(
        tempRoot: File,
        clock: MutableClock = MutableClock(START_MS),
        settings: PuzzleSettings = PuzzleSettings(),
        sound: FakeSoundPort = FakeSoundPort(),
        haptics: FakeHapticPort = FakeHapticPort(),
        seedSource: SeedSource = FixedSeedSource(FIXED_SEED),
        scheduler: RecordingMainScheduler = RecordingMainScheduler(),
    ): TestControllerBundle {
        val dir = File(tempRoot, "spatialpuzzle").apply { mkdirs() }
        val settingsStore = InMemorySettingsStore(settings)
        val saveStore = PuzzleSaveStore(File(dir, PuzzleController.SAVE_FILE_NAME))
        val recordsStore = PuzzleRecordsStore(File(dir, PuzzleController.RECORDS_FILE_NAME))
        val galleryIndexStore = GalleryUserIndexStore(File(dir, PuzzleController.GALLERY_USER_FILE_NAME))
        val controller = PuzzleController(
            settingsStore = settingsStore,
            saveStore = saveStore,
            recordsStore = recordsStore,
            galleryUserIndexStore = galleryIndexStore,
            dataDir = dir,
            clock = clock,
            seedSource = seedSource,
            io = DirectPuzzleIo(),
            sound = sound,
            haptics = haptics,
            mainScheduler = scheduler,
        )
        return TestControllerBundle(
            controller = controller,
            dir = dir,
            settingsStore = settingsStore,
            saveStore = saveStore,
            recordsStore = recordsStore,
            galleryIndexStore = galleryIndexStore,
            clock = clock,
            sound = sound,
            haptics = haptics,
            scheduler = scheduler,
        )
    }

    const val START_MS: Long = 10_000L
    const val FIXED_SEED: Long = 88213L
}

data class TestControllerBundle(
    val controller: PuzzleController,
    val dir: File,
    val settingsStore: InMemorySettingsStore,
    val saveStore: PuzzleSaveStore,
    val recordsStore: PuzzleRecordsStore,
    val galleryIndexStore: GalleryUserIndexStore,
    val clock: MutableClock,
    val sound: FakeSoundPort,
    val haptics: FakeHapticPort,
    val scheduler: RecordingMainScheduler,
)

/** 便于测试类以 @get:Rule TemporaryFolder 调用工厂。 */
fun TemporaryFolder.newControllerBundle(
    clock: MutableClock = MutableClock(PuzzleControllerTestFactory.START_MS),
    settings: PuzzleSettings = PuzzleSettings(),
    sound: FakeSoundPort = FakeSoundPort(),
    haptics: FakeHapticPort = FakeHapticPort(),
    seedSource: SeedSource = FixedSeedSource(PuzzleControllerTestFactory.FIXED_SEED),
): TestControllerBundle = PuzzleControllerTestFactory.create(
    tempRoot = root,
    clock = clock,
    settings = settings,
    sound = sound,
    haptics = haptics,
    seedSource = seedSource,
)
