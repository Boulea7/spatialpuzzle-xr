package io.github.boulea7.spatialpuzzle.ui

import io.github.boulea7.spatialpuzzle.app.FixedSeedSource
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleControllerTestFactory
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.UserImageEntry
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
 * WP8 [GallerySelectionController] 纯 JVM 测试：图库窗内瞬时选择 / 难度 /
 * 开局确认 / 用户图删除 / 导入横幅相位，全部经真实 [PuzzleController]
 * （TemporaryFolder + 真实 JSON Store + DirectPuzzleIo）落地。
 */
class GallerySelectionControllerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun bundle(settings: PuzzleSettings = PuzzleSettings(locale = LocaleTag.ZH_CN, lastGridN = 4)) =
        PuzzleControllerTestFactory.create(
            tempRoot = tempFolder.root,
            settings = settings,
            seedSource = FixedSeedSource(88213L),
        )

    @Test
    fun defaultsFollowSettingsLastGridNAndEmptyPhases() {
        val selection = GallerySelectionController(bundle().controller)
        assertEquals(GalleryTab.GALLERY, selection.tab)
        assertEquals(4, selection.selectedN)
        assertNull(selection.selectedImage)
        assertFalse(selection.confirmingStart)
        assertNull(selection.deleteTarget)
        assertNull(selection.importBanner)

        selection.switchTab(GalleryTab.RECORDS)
        assertEquals(GalleryTab.RECORDS, selection.tab)
    }

    @Test
    fun selectImageAndDifficultyCoercesToThreeFive() {
        val selection = GallerySelectionController(bundle().controller)
        selection.selectImage(SelectedImage.Builtin("sunset-mountains"))
        assertEquals(SelectedImage.Builtin("sunset-mountains"), selection.selectedImage)

        selection.selectDifficulty(5)
        assertEquals(5, selection.selectedN)
        // 越界难度被忽略（分段控件只发 3..5，控制器仍防御）。
        selection.selectDifficulty(9)
        selection.selectDifficulty(2)
        assertEquals(5, selection.selectedN)
    }

    @Test
    fun requestStartWithoutSelectionDoesNothing() {
        val b = bundle()
        val selection = GallerySelectionController(b.controller)
        selection.requestStart()
        assertNull(b.controller.uiState.value.game)
        assertFalse(selection.confirmingStart)
    }

    @Test
    fun requestStartWithNoUnfinishedGameStartsImmediately() {
        val b = bundle()
        val selection = GallerySelectionController(b.controller)
        selection.selectImage(SelectedImage.Builtin("sunset-mountains"))
        selection.selectDifficulty(3)
        selection.requestStart()

        assertFalse(selection.confirmingStart)
        val game = b.controller.uiState.value.game
        assertNotNull(game)
        assertEquals(3, game!!.config.gridN)
        assertEquals(SelectedImage.Builtin("sunset-mountains"), b.controller.uiState.value.image)
        assertEquals(3, b.controller.uiState.value.settings.lastGridN)
    }

    @Test
    fun unfinishedGameOpensConfirmAndConfirmStartsNewSelection() {
        val b = bundle()
        // 先有一局未完成（READY 也算未完成）。
        b.controller.startNewGame(SelectedImage.Builtin("sunset-mountains"), n = 4, seed = 1L)

        val selection = GallerySelectionController(b.controller)
        selection.selectImage(SelectedImage.Builtin("space-planets"))
        selection.selectDifficulty(5)
        selection.requestStart()

        assertTrue(selection.confirmingStart)
        // 确认前旧局不变。
        assertEquals(4, b.controller.uiState.value.game!!.config.gridN)
        assertEquals(SelectedImage.Builtin("sunset-mountains"), b.controller.uiState.value.image)

        selection.confirmStart()
        assertFalse(selection.confirmingStart)
        val state = b.controller.uiState.value
        assertEquals(5, state.game!!.config.gridN)
        assertEquals(SelectedImage.Builtin("space-planets"), state.image)
    }

    @Test
    fun cancelStartKeepsCurrentGame() {
        val b = bundle()
        b.controller.startNewGame(SelectedImage.Builtin("sunset-mountains"), n = 4, seed = 1L)
        val selection = GallerySelectionController(b.controller)
        selection.selectImage(SelectedImage.Builtin("space-planets"))
        selection.requestStart()
        assertTrue(selection.confirmingStart)

        selection.cancelStart()
        assertFalse(selection.confirmingStart)
        assertEquals(4, b.controller.uiState.value.game!!.config.gridN)
        assertEquals(SelectedImage.Builtin("sunset-mountains"), b.controller.uiState.value.image)
    }

    @Test
    fun deleteUserImageRemovesEntryAndPrivateFileAndClearsSelection() {
        val b = bundle()
        val imageDir = File(b.dir, "images/user-shot-1").apply { mkdirs() }
        val privateFile = File(imageDir, "source.jpg")
        privateFile.writeBytes(ByteArray(16) { it.toByte() })
        val entry = UserImageEntry(
            id = "user-shot-1",
            title = "我的照片 A",
            privatePath = privateFile.absolutePath,
            sourceUriDescription = "photo-picker",
            importedAtEpochMs = 123L,
        )
        b.galleryIndexStore.upsert(entry)
        b.controller.refreshGalleryUser()
        assertEquals(1, b.controller.uiState.value.galleryUser.size)

        val selection = GallerySelectionController(b.controller)
        selection.selectImage(SelectedImage.User(entry))
        selection.requestDelete(entry)
        assertEquals(entry, selection.deleteTarget)

        val removed = selection.confirmDelete()
        assertTrue(removed)
        assertNull(selection.deleteTarget)
        // 被删图正是当前选中 → 选择清空。
        assertNull(selection.selectedImage)
        assertTrue(b.controller.uiState.value.galleryUser.isEmpty())
        assertFalse("private copy must be deleted", privateFile.exists())
        assertFalse("empty image dir must be removed", imageDir.exists())

        // 取消删除路径不删数据。
        val entry2 = UserImageEntry(
            id = "user-shot-2",
            title = "我的照片 B",
            privatePath = File(b.dir, "images/user-shot-2/source.jpg").also {
                it.parentFile!!.mkdirs()
                it.writeBytes(ByteArray(8))
            }.absolutePath,
            sourceUriDescription = "saf-document",
            importedAtEpochMs = 124L,
        )
        b.galleryIndexStore.upsert(entry2)
        b.controller.refreshGalleryUser()
        val selection2 = GallerySelectionController(b.controller)
        selection2.requestDelete(entry2)
        selection2.cancelDelete()
        assertNull(selection2.deleteTarget)
        assertEquals(1, b.controller.uiState.value.galleryUser.size)
    }

    @Test
    fun importBannerPhases() {
        val selection = GallerySelectionController(bundle().controller)
        assertNull(selection.importBanner)
        selection.showImportBanner(ImportBannerKind.GAZEDROP_EMPTY)
        assertEquals(ImportBannerKind.GAZEDROP_EMPTY, selection.importBanner)
        selection.dismissImportBanner()
        assertNull(selection.importBanner)
    }
}
