package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.UserImageEntry

/** W2 图库窗的顶部页签。 */
enum class GalleryTab { GALLERY, RECORDS }

/** 图库导入失败横幅种类（文案与重试动作由 GalleryWindow 接线）。 */
enum class ImportBannerKind { UNREADABLE, PICKER_UNAVAILABLE, GAZEDROP_EMPTY }

/** 四个本地导入通道（与 PuzzleActivity launcher / ImportService 来源常量对应）。 */
enum class ImportSource { PHOTO_PICKER, SAF_FILES, SHARE, GAZE_DROP }

/**
 * W2 图库选择 / 确认 / 删除 / 导入横幅的 UI 状态控制器（WP8）。
 *
 * 与 [PuzzleController] 的分工：对局真相、设置、战绩、用户索引仍在进程级
 * [PuzzleController]；本类只持有图库窗内的瞬时选择与弹窗相位（选中图、
 * 难度段、开局确认、删除确认、导入错误横幅、页签），并把真正的开局 /
 * 删除动作发回控制器。用 Compose state 支撑重组，同时是纯 JVM 可测的
 * 普通类（[GallerySelectionControllerTest]）。
 */
class GallerySelectionController(
    private val controller: PuzzleController,
) {
    var tab by mutableStateOf(GalleryTab.GALLERY)
        private set

    var selectedImage by mutableStateOf<SelectedImage?>(null)
        private set

    var selectedN by mutableStateOf(controller.uiState.value.settings.lastGridN.coerceIn(3, 5))
        private set

    /** 「开始新拼图？当前进度已自动保存」确认卡是否打开。 */
    var confirmingStart by mutableStateOf(false)
        private set

    /** 待删除的用户图片条目（非空时显示删除确认卡）。 */
    var deleteTarget by mutableStateOf<UserImageEntry?>(null)
        private set

    /** 导入失败横幅；null 表示无横幅。 */
    var importBanner by mutableStateOf<ImportBannerKind?>(null)
        private set

    fun switchTab(tab: GalleryTab) {
        this.tab = tab
    }

    /** 点选一张图：记录选择（不立即开局，先选难度再点开始）。 */
    fun selectImage(image: SelectedImage) {
        selectedImage = image
    }

    fun selectDifficulty(n: Int) {
        if (n in 3..5) selectedN = n
    }

    /** 点「开始拼图」：有未完成局先弹确认；否则直接开局。 */
    fun requestStart() {
        if (selectedImage == null) return
        if (controller.hasUnfinishedGame()) {
            confirmingStart = true
        } else {
            startSelected()
        }
    }

    /** 确认卡「开始新拼图」：用所选图与难度开新局。 */
    fun confirmStart() {
        confirmingStart = false
        startSelected()
    }

    fun cancelStart() {
        confirmingStart = false
    }

    private fun startSelected() {
        val image = selectedImage ?: return
        controller.startNewGame(image, selectedN)
    }

    fun requestDelete(entry: UserImageEntry) {
        deleteTarget = entry
    }

    fun confirmDelete(): Boolean {
        val entry = deleteTarget ?: return false
        val ok = controller.deleteUserImage(entry)
        deleteTarget = null
        if (selectedImage is SelectedImage.User &&
            (selectedImage as SelectedImage.User).entry.id == entry.id
        ) {
            selectedImage = null
        }
        return ok
    }

    fun cancelDelete() {
        deleteTarget = null
    }

    fun showImportBanner(kind: ImportBannerKind) {
        importBanner = kind
    }

    fun dismissImportBanner() {
        importBanner = null
    }
}
