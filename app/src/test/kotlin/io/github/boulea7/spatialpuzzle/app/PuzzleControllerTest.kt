package io.github.boulea7.spatialpuzzle.app

import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.domain.records.BestEntry
import io.github.boulea7.spatialpuzzle.domain.records.recordKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * WP6 单一控制器测试（任务契约）：TemporaryFolder + MutableClock +
 * InMemorySettingsStore + Fake 端口 + 直接执行器。覆盖：
 * - sunset-mountains / 4×4 / 固定 seed 完整通关 → COMPLETED、records 1 条、best 正确、
 *   FakeHaptic 收 16 次 lock + 1 次 complete、FakeSound 锁定/吸附计数；
 * - 错误格只 snap 不 lock，再放正确格锁定；
 * - Pause 后大 tick 不增 elapsed；
 * - 切 EN 即时换 strings 且设置落盘；设置持久化；
 * - clearAllData 删除数据文件但保留 settings；
 * - 续局把 PLAYING+无暂停戳转为 PAUSED；
 * - startNewGame(seed=null) 使用注入 SeedSource。
 * 返回优先级完整序列在 [BackRoutingTest]。
 */
class PuzzleControllerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun fullSunsetMountainsGrid4FixedSeedCompletesAndRecords() {
        val bundle = tempFolder.newControllerBundle()
        val c = bundle.controller
        val clock = bundle.clock

        c.startNewGame(SelectedImage.Builtin("sunset-mountains"), n = 4, seed = PuzzleControllerTestFactory.FIXED_SEED)
        var state = c.uiState.value
        assertEquals(LocaleTag.ZH_CN, state.locale)
        assertEquals("空间拼图", state.strings.appName)
        val game0 = state.game
        assertNotNull(game0)
        assertEquals(Phase.READY, game0!!.phase)
        assertEquals(16, game0.pieces.size)
        assertEquals(88213L, game0.config.seed)
        assertEquals(SelectedImage.Builtin("sunset-mountains"), state.image)

        // t=11000 显式 Start（READY 首次 Grab 也会自动 Start，这里走 Start 契约）。
        clock.advance(1_000L)
        c.handleIntent(PuzzleIntent.Start)

        // 按每片目标格用键盘等价通道逐片放对；每片推进 1s。
        val targets = game0.pieces.map { it.id to Cell(it.targetRow, it.targetCol) }
        targets.forEach { (pieceId, cell) ->
            clock.advance(1_000L)
            c.onKeyboardPlace(pieceId, cell)
        }

        state = c.uiState.value
        val finalGame = state.game!!
        assertEquals(Phase.COMPLETED, finalGame.phase)
        assertEquals(16, finalGame.lockedCount)
        assertEquals(16, finalGame.moves)
        assertEquals(16, finalGame.pieces.count { it.locked })

        // 完成结算信息与新纪录标记。
        val completion = state.completion
        assertNotNull(completion)
        assertTrue(completion!!.isNewTime)
        assertTrue(completion.isNewMoves)
        val record = completion.record
        assertEquals("builtin-sunset-mountains-4-seed-88213", record.puzzleId)
        assertEquals("builtin:sunset-mountains", record.imageKey)
        assertEquals(4, record.gridN)
        assertEquals(88213L, record.seed)
        // Start@11000，第 16 片@27000 → 活跃 16000ms。
        assertEquals(16_000L, record.elapsedMs)
        assertEquals(16, record.moves)
        assertEquals("日落群山", record.titleZh)
        assertEquals("Sunset Mountains", record.titleEn)
        assertEquals(27_000L, record.completedAtEpochMs)

        // 战绩仓库 1 条 + 聚合 best（时间/步数）。
        val stored = bundle.recordsStore.load()
        assertEquals(1, stored.size)
        val key = recordKey("builtin:sunset-mountains", 4)
        assertEquals(BestEntry(bestTimeMs = 16_000L, bestMoves = 16), state.records.best[key])
        assertEquals(1, state.records.completedCount)

        // 端口假件：16 次锁定触觉 + 1 次完成触觉；每次正确放置先 Snap(false) 再 Lock(true)。
        assertEquals(16, bundle.haptics.locks)
        assertEquals(16, bundle.haptics.snaps)
        assertEquals(1, bundle.haptics.completes)
        assertEquals(16, bundle.sound.snapTrueCount)
        assertEquals(16, bundle.sound.snapFalseCount)
        assertEquals(1, bundle.sound.completes.size)

        // 合并存档尚未经 Handler 触发；flushNow 同步落盘后可重新加载为 COMPLETED。
        c.flushNow()
        val reloaded = bundle.saveStore.load()
        assertNotNull(reloaded)
        assertEquals("COMPLETED", reloaded!!.phase)
        assertEquals(16, reloaded.pieces.size)
        assertEquals("builtin-sunset-mountains-4-seed-88213", reloaded.puzzleId)
    }

    @Test
    fun fullGrid3ClosedLoopLocksAllNineAndCompletes() {
        // WP7 验收明确要求的 3×3 控制器闭环：与 4×4 主序列同一通道
        // （startNewGame → Start → 逐片 onKeyboardPlace 目标格），
        // 验证 9 片全部锁定、相位 COMPLETED、完成结算与战绩落盘。
        val bundle = tempFolder.newControllerBundle(
            clock = MutableClock(20_000L),
            seedSource = FixedSeedSource(777L),
        )
        val c = bundle.controller
        val clock = bundle.clock

        c.startNewGame(SelectedImage.Builtin("forest-fox"), n = 3, seed = 777L)
        assertEquals(3, c.uiState.value.game!!.config.gridN)

        clock.advance(500L)
        c.handleIntent(PuzzleIntent.Start)

        val targets = c.uiState.value.game!!.pieces.map { it.id to Cell(it.targetRow, it.targetCol) }
        assertEquals(9, targets.size)
        targets.forEach { (pieceId, cell) ->
            clock.advance(700L)
            c.onKeyboardPlace(pieceId, cell)
        }

        val state = c.uiState.value
        val game = state.game!!
        assertEquals(Phase.COMPLETED, game.phase)
        assertEquals(9, game.lockedCount)
        assertEquals(9, game.pieces.count { it.locked })
        assertEquals(9, game.moves)
        assertNotNull(state.completion)
        assertEquals(3, state.completion!!.record.gridN)
        assertEquals(777L, state.completion.record.seed)
        // Start@20500，第 9 片放置于 20500 + 9*700 = 26800 → 活跃 6300ms。
        assertEquals(6_300L, state.completion.record.elapsedMs)
        assertEquals(1, state.records.completedCount)
        assertEquals(9, bundle.haptics.locks)
        assertEquals(1, bundle.haptics.completes)

        c.flushNow()
        val reloaded = bundle.saveStore.load()
        assertNotNull(reloaded)
        assertEquals("COMPLETED", reloaded!!.phase)
        assertEquals(3, reloaded.gridN)
    }

    @Test
    fun wrongCellOnlySnapsWithoutLockThenCorrectLocks() {
        val bundle = tempFolder.newControllerBundle(clock = MutableClock(0L))
        val c = bundle.controller
        c.startNewGame(SelectedImage.Builtin("space-planets"), n = 3, seed = 1L)
        c.handleIntent(PuzzleIntent.Start)

        // 片 0-0 的目标是 (0,0)；放到错误格 (1,1)：吸附但不锁定。
        c.onKeyboardPlace("0-0", Cell(1, 1))
        var game = c.uiState.value.game!!
        val piece = game.pieceById("0-0")!!
        assertEquals(io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Board(1, 1), piece.placement)
        assertFalse(piece.locked)
        assertEquals(1, game.moves)
        assertEquals(0, bundle.haptics.locks)
        assertEquals(1, bundle.haptics.snaps)
        assertEquals(1, bundle.sound.snapFalseCount)
        assertEquals(0, bundle.sound.snapTrueCount)
        assertNull(c.uiState.value.completion)

        // 再放到正确格 (0,0)：锁定。
        c.onKeyboardPlace("0-0", Cell(0, 0))
        game = c.uiState.value.game!!
        assertTrue(game.pieceById("0-0")!!.locked)
        assertEquals(1, bundle.haptics.locks)
        assertEquals(2, bundle.haptics.snaps)
        assertEquals(1, bundle.sound.snapTrueCount)
        assertEquals(2, game.moves)
    }

    @Test
    fun pauseTickDoesNotAdvanceElapsed() {
        val bundle = tempFolder.newControllerBundle(clock = MutableClock(0L))
        val c = bundle.controller
        val clock = bundle.clock
        c.startNewGame(SelectedImage.Builtin("sunset-mountains"), n = 3, seed = 2L)
        c.handleIntent(PuzzleIntent.Start)

        clock.advance(5_000L)
        c.pauseGame()
        var game = c.uiState.value.game!!
        assertEquals(Phase.PAUSED, game.phase)
        assertEquals(5_000L, game.elapsedActiveMs)

        // 模拟后台 20 分钟 + 多次 250ms tick：暂停期间 elapsed 不增长。
        clock.advance(1_200_000L)
        repeat(8) { c.tick() }
        game = c.uiState.value.game!!
        assertEquals(Phase.PAUSED, game.phase)
        assertEquals(5_000L, game.elapsedActiveMs)
        assertEquals(0L, c.uiState.value.hintRemainingMs)

        // 恢复后新运行区间从 1_205_000 起；再走 1s + tick，已结算值仍是 5000。
        c.resumeGame()
        clock.advance(1_000L)
        c.tick()
        game = c.uiState.value.game!!
        assertEquals(Phase.PLAYING, game.phase)
        assertEquals(5_000L, game.elapsedActiveMs)
    }

    @Test
    fun localeSwitchIsImmediateAndPersisted() {
        val bundle = tempFolder.newControllerBundle()
        val c = bundle.controller
        assertEquals("空间拼图", c.uiState.value.strings.appName)

        c.setLocale(LocaleTag.EN_US)
        val state = c.uiState.value
        assertEquals(LocaleTag.EN_US, state.locale)
        assertEquals("SpatialPuzzle", state.strings.appName)
        assertEquals("Choose from photos", state.strings.importFromPhotos)
        // 设置经 SettingsStore 持久化（InMemory 即落盘替身）。
        assertEquals(LocaleTag.EN_US, bundle.settingsStore.load().locale)

        c.updateSettings { it.copy(textScale = 1.3f, reduceMotion = true) }
        val saved = bundle.settingsStore.load()
        assertEquals(1.3f, saved.textScale, 0.001f)
        assertTrue(saved.reduceMotion)
        // coerced 把非法字号吸附到档位。
        c.updateSettings { it.copy(textScale = 0.7f) }
        assertEquals(1.0f, bundle.settingsStore.load().textScale, 0.001f)
    }

    @Test
    fun clearAllDataDeletesDataFilesButKeepsSettings() {
        val bundle = tempFolder.newControllerBundle(settings = PuzzleSettings(locale = LocaleTag.EN_US))
        val c = bundle.controller
        val dir = bundle.dir

        // 造齐 SPEC §7.1 的数据文件/目录。
        File(dir, "puzzle-save.json").writeText("{}")
        File(dir, "puzzle-save.json.bak").writeText("{}")
        File(dir, "puzzle-records.json").writeText("[]")
        File(dir, "gallery-user.json").writeText("[]")
        File(dir, "images/user-abc/source.jpg").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(16)) }
        File(dir, "cache/builtin-sunset-mountains-4-88213/0-0.png").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(16)) }
        // 设置在 SettingsStore（生产为 shared_prefs/spatialpuzzle_settings.xml，不在 spatialpuzzle/ 下）。
        c.setLocale(LocaleTag.EN_US)

        c.requestClearAllData()

        assertFalse(File(dir, "puzzle-save.json").exists())
        assertFalse(File(dir, "puzzle-save.json.bak").exists())
        assertFalse(File(dir, "puzzle-records.json").exists())
        assertFalse(File(dir, "gallery-user.json").exists())
        assertFalse(File(dir, "images").exists())
        assertFalse(File(dir, "cache").exists())
        // 目录本身保留。
        assertTrue(dir.exists())
        // 设置保留。
        assertEquals(LocaleTag.EN_US, bundle.settingsStore.load().locale)
        // 内存状态复位。
        assertNull(c.uiState.value.game)
        assertTrue(c.uiState.value.galleryUser.isEmpty())
        assertEquals(0, c.uiState.value.records.completedCount)
        assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
    }

    @Test
    fun continueSavedGameConvertsPlayingWithoutPauseStampToPaused() {
        val bundle = tempFolder.newControllerBundle(clock = MutableClock(5_000L))
        val dir = bundle.dir
        // 直接写一份 PLAYING 且 pausedAtEpochMs=null 的存档（SPEC 7.3 场景）。
        val pieces = io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout.buildPieces(3, 5L)
        val order = io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout.trayOrder(
            pieces.map { it.id }, 5L,
        )
        val dto = io.github.boulea7.spatialpuzzle.data.PuzzleSaveDto(
            puzzleId = "builtin-sunset-mountains-3-seed-5",
            imageKind = "builtin",
            imageId = "sunset-mountains",
            titleZh = "日落群山",
            titleEn = "Sunset Mountains",
            gridN = 3,
            seed = 5L,
            phase = "PLAYING",
            elapsedActiveMs = 12_345L,
            pausedAtEpochMs = null,
            moves = 7,
            hintsUsed = 1,
            edgeStyle = "jigsaw",
            pieces = io.github.boulea7.spatialpuzzle.data.PuzzleCodec.piecesToDtos(pieces, order),
        )
        bundle.saveStore.save(dto)

        // 新控制器实例指向同一目录（模拟进程重启）。
        val reopened = tempFolder.newControllerBundle(clock = MutableClock(9_999L))
        // 注意：newControllerBundle 用同一个 tempRoot，目录相同但 Store 是新实例。
        assertTrue(reopened.controller.continueSavedGame())
        val state = reopened.controller.uiState.value
        assertEquals(Phase.PAUSED, state.game!!.phase)
        assertEquals(12_345L, state.game.elapsedActiveMs)
        assertEquals(3, state.game.config.gridN)
        assertEquals(5L, state.game.config.seed)
        assertEquals(7, state.game.moves)
        assertEquals(SelectedImage.Builtin("sunset-mountains"), state.image)
        // 暂停戳被补为当前时钟，恢复时不会把离线时间计入。
        assertEquals(9_999L, state.game.pausedAtEpochMs)
    }

    @Test
    fun startNewGameWithNullSeedUsesInjectedSeedSource() {
        val bundle = tempFolder.newControllerBundle(seedSource = FixedSeedSource(4242L))
        bundle.controller.startNewGame(SelectedImage.Builtin("forest-fox"), n = 3)
        assertEquals(4242L, bundle.controller.uiState.value.game!!.config.seed)
    }

    @Test
    fun backAtRootReturnsFalseAndDoesNotFinishState() {
        // 已看过引导的标准用户：初始 overlay=NONE，根返回 false。
        val bundle = tempFolder.newControllerBundle(settings = PuzzleSettings(onboardingSeen = true))
        assertFalse(bundle.controller.handleBack())
        assertEquals(BackOverlay.NONE, bundle.controller.uiState.value.overlay)
    }

    @Test
    fun toastSeqAndDismiss() {
        val bundle = tempFolder.newControllerBundle()
        bundle.controller.showToast("hello")
        val toast = bundle.controller.uiState.value.toast
        assertNotNull(toast)
        assertEquals(1L, toast!!.seq)
        assertEquals("hello", toast.text)
        bundle.controller.dismissToast(999L)
        assertNotNull(bundle.controller.uiState.value.toast)
        bundle.controller.dismissToast(1L)
        assertNull(bundle.controller.uiState.value.toast)
    }
}
