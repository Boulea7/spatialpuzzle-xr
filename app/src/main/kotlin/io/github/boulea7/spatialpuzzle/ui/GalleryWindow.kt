package io.github.boulea7.spatialpuzzle.ui

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.GalleryImage
import io.github.boulea7.spatialpuzzle.data.ImportOutcome
import io.github.boulea7.spatialpuzzle.data.ImportService
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.platform.GazeTreeGalleryOutcome
import io.github.boulea7.spatialpuzzle.platform.PuzzleActivity
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/** 从 Compose 的 LocalContext 解包到承载 Spatial 组合的 [PuzzleActivity]。 */
internal tailrec fun Context.findPuzzleActivity(): PuzzleActivity? = when (this) {
    is PuzzleActivity -> this
    is ContextWrapper -> baseContext.findPuzzleActivity()
    else -> null
}

/**
 * W2 图库战绩窗内容（WP8）：作为 `WindowContainer(id=puzzle_gallery, 760×880)`
 * 的内容与 W1 共用同一个进程级 [PuzzleController] 状态树。
 *
 * - 顶部：标题 / 副标题、图库·战绩页签、关闭钮（[onClose] 由 app 层接
 *   `LocalSpatialNavigator.closeWindowContainer(GALLERY,GALLERY)` +
 *   `controller.closeGallery()`；截图测试传空实现）；
 * - GALLERY 页：[GalleryGrid]（14 内置图 + 用户图 + 四导入入口）+
 *   底部选择条（选中图标题 + 3/4/5 难度分段 + 开始拼图）；
 * - RECORDS 页：[RecordsView]；
 * - 导入结果经 [PuzzleActivity.pickerBridge] 一次性回调回到本树，成功刷新
 *   用户索引并 Toast，失败显示可重试 [ErrorBanner]；
 * - 返回键按 开局确认 → 删除确认 → 错误横幅 → 战绩页 → 关窗 的优先级拦截
 *   （[enableBackHandler]=false 供 Robolectric 直接渲染本组件）。
 *
 * @param onLaunchImport 发起四个系统导入通道；返回 false 表示选择器未能打开
 *   （UI 显示 picker_unavailable 横幅）。SHARE 通道只给系统分享指引。
 * @param initialSelected 截图 / 测试确定性预选图片。
 */
@Composable
fun GalleryWindowContent(
    controller: PuzzleController,
    thumbSource: GalleryThumbSource,
    builtinImages: List<GalleryImage>,
    onClose: () -> Unit,
    onLaunchImport: (ImportSource) -> Boolean,
    modifier: Modifier = Modifier,
    enableBackHandler: Boolean = true,
    initialSelected: SelectedImage? = null,
) {
    val state by controller.uiState.collectAsState()
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val selection = remember(controller) {
        GallerySelectionController(controller).apply {
            initialSelected?.let { selectImage(it) }
        }
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findPuzzleActivity() }
    val importing = remember { mutableStateOf(false) }
    var lastSource by remember { mutableStateOf<ImportSource?>(null) }

    fun finishImportSuccess() {
        importing.value = false
        controller.refreshGalleryUser()
        controller.showToast(controller.uiState.value.strings.importDone)
        selection.dismissImportBanner()
    }

    fun finishImportFailure(source: ImportSource) {
        importing.value = false
        selection.showImportBanner(
            if (source == ImportSource.GAZE_DROP) {
                ImportBannerKind.GAZEDROP_EMPTY
            } else {
                ImportBannerKind.UNREADABLE
            },
        )
    }

    fun handlePickedUri(uri: Uri, source: ImportSource, sourceDescription: String) {
        val act = activity
        if (act == null) {
            importing.value = false
            return
        }
        act.importPickedForGallery(uri, sourceDescription) { outcome ->
            when (outcome) {
                is ImportOutcome.Success -> finishImportSuccess()
                is ImportOutcome.Failure -> finishImportFailure(source)
            }
        }
    }

    fun handleTreePicked(treeUri: Uri) {
        val act = activity
        if (act == null) {
            importing.value = false
            return
        }
        act.importGazeDropTreeForGallery(treeUri) { outcome ->
            importing.value = false
            when (outcome) {
                is GazeTreeGalleryOutcome.Imported -> finishImportSuccess()
                is GazeTreeGalleryOutcome.Empty ->
                    selection.showImportBanner(ImportBannerKind.GAZEDROP_EMPTY)
                is GazeTreeGalleryOutcome.Failed ->
                    selection.showImportBanner(ImportBannerKind.UNREADABLE)
            }
        }
    }

    // 注册三个系统选择器的一次性消费者；离开窗口时清空桥，恢复 Activity 默认导入流。
    DisposableEffect(activity) {
        val bridge = activity?.pickerBridge
        if (bridge != null) {
            bridge.onPhotoPicked = { uri ->
                if (uri != null) {
                    handlePickedUri(uri, ImportSource.PHOTO_PICKER, ImportService.SOURCE_PHOTO_PICKER)
                } else {
                    importing.value = false
                }
            }
            bridge.onDocumentPicked = { uri ->
                if (uri != null) {
                    handlePickedUri(uri, ImportSource.SAF_FILES, ImportService.SOURCE_SAF_DOCUMENT)
                } else {
                    importing.value = false
                }
            }
            bridge.onTreePicked = { treeUri ->
                if (treeUri != null) handleTreePicked(treeUri) else importing.value = false
            }
        }
        onDispose { bridge?.clear() }
    }

    fun onImportEntry(source: ImportSource) {
        lastSource = source
        selection.dismissImportBanner()
        if (source == ImportSource.SHARE) {
            // 分享入口没有应用内 launcher：指引用户走系统分享菜单（Intent 已由
            // PuzzleActivity intent-filter 接收并走同一导入管线）。
            onLaunchImport(source)
            controller.showToast(controller.uiState.value.strings.importShareHint)
            return
        }
        importing.value = true
        val launched = runCatching { onLaunchImport(source) }.getOrDefault(false)
        if (!launched) {
            importing.value = false
            selection.showImportBanner(ImportBannerKind.PICKER_UNAVAILABLE)
        }
    }

    fun retryLastImport() {
        lastSource?.let { onImportEntry(it) }
    }

    if (enableBackHandler) {
        BackHandler {
            when {
                selection.confirmingStart -> selection.cancelStart()
                selection.deleteTarget != null -> selection.cancelDelete()
                selection.importBanner != null -> selection.dismissImportBanner()
                selection.tab == GalleryTab.RECORDS -> selection.switchTab(GalleryTab.GALLERY)
                else -> onClose()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GalleryHeader(
                strings = strings,
                tab = selection.tab,
                onTab = selection::switchTab,
                onClose = onClose,
            )

            selection.importBanner?.let { kind ->
                val message = bannerMessage(kind, strings)
                ErrorBanner(
                    message = message,
                    retryLabel = strings.retry,
                    onRetry = ::retryLastImport,
                    onDismiss = selection::dismissImportBanner,
                    closeDescription = strings.a11yClose,
                    modifier = Modifier.padding(
                        start = PuzzleTokens.WindowPadding,
                        end = PuzzleTokens.WindowPadding,
                        bottom = 8.dp,
                    ),
                )
            }

            if (importing.value) {
                ImportProgressRow(
                    label = strings.importing,
                    modifier = Modifier.padding(
                        start = PuzzleTokens.WindowPadding,
                        end = PuzzleTokens.WindowPadding,
                        bottom = 4.dp,
                    ),
                )
            }

            when (selection.tab) {
                GalleryTab.GALLERY -> {
                    GalleryGrid(
                        state = state,
                        selection = selection,
                        thumbSource = thumbSource,
                        builtinImages = builtinImages,
                        onLaunchImport = ::onImportEntry,
                        modifier = Modifier.weight(1f),
                    )
                    GallerySelectionBar(
                        state = state,
                        selection = selection,
                        onStart = selection::requestStart,
                    )
                }
                GalleryTab.RECORDS -> RecordsView(
                    state = state,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 模态确认卡（后声明者在上）。
        if (selection.confirmingStart) {
            NewGameConfirmDialog(
                strings = strings,
                onCancel = selection::cancelStart,
                onConfirm = {
                    selection.confirmStart()
                    onClose()
                },
            )
        }

        selection.deleteTarget?.let { target ->
            ConfirmActionDialog(
                title = strings.galleryDeleteUser,
                body = strings.galleryDeleteConfirm,
                cancelLabel = strings.confirmCancel,
                confirmLabel = strings.confirmDelete,
                danger = true,
                onCancel = selection::cancelDelete,
                onConfirm = {
                    val ok = selection.confirmDelete()
                    if (ok) {
                        controller.showToast(controller.uiState.value.strings.galleryDeleteDone)
                    }
                },
            )
        }

        ToastHost(toast = state.toast, onDismiss = controller::dismissToast)
    }
}

/** 横幅种类 → 当前语言文案。 */
private fun bannerMessage(kind: ImportBannerKind, strings: PuzzleStrings): String = when (kind) {
    ImportBannerKind.UNREADABLE -> strings.imageUnreadable
    ImportBannerKind.PICKER_UNAVAILABLE -> strings.pickerUnavailable
    ImportBannerKind.GAZEDROP_EMPTY -> strings.gazedropEmpty
}

@Composable
private fun GalleryHeader(
    strings: PuzzleStrings,
    tab: GalleryTab,
    onTab: (GalleryTab) -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = PuzzleTokens.WindowPadding,
                end = PuzzleTokens.WindowPadding,
                top = PuzzleTokens.CardPadding,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        BrandPuzzleMark(size = 48.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.galleryTitle,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
                maxLines = 1,
            )
            Text(
                text = strings.gallerySubtitle,
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
                maxLines = 2,
            )
        }
        GalleryTabSwitch(tab = tab, strings = strings, onTab = onTab)
        PuzzleIconButton(
            glyph = PuzzleGlyph.CLOSE,
            contentDescription = strings.a11yClose,
            onClick = onClose,
        )
    }
}

@Composable
private fun GalleryTabSwitch(
    tab: GalleryTab,
    strings: PuzzleStrings,
    onTab: (GalleryTab) -> Unit,
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    Row(
        modifier = Modifier
            .height(PuzzleTokens.HitTargetMin)
            .clip(shape)
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, shape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabSegment(
            label = strings.gallerySectionBuiltin,
            selected = tab == GalleryTab.GALLERY,
            onClick = { onTab(GalleryTab.GALLERY) },
        )
        TabSegment(
            label = strings.galleryRecordsSection,
            selected = tab == GalleryTab.RECORDS,
            onClick = { onTab(GalleryTab.RECORDS) },
        )
    }
}

@Composable
private fun TabSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .height(PuzzleTokens.HitTargetMin - 8.dp)
            .defaultMinSize(minWidth = 72.dp)
            .clip(shape)
            .background(if (selected) colors.primary else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PuzzleTokens.Paper else colors.ink,
            maxLines = 1,
        )
    }
}

/** 底部选择条：选中图标题 + 难度分段 + 主开局钮（未选图时按钮不动作）。 */
@Composable
private fun GallerySelectionBar(
    state: io.github.boulea7.spatialpuzzle.app.PuzzleUiState,
    selection: GallerySelectionController,
    onStart: () -> Unit,
) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val selected = selection.selectedImage
    val title = when (selected) {
        null -> strings.galleryChooseDifficulty
        is SelectedImage.Builtin -> strings.galleryImageTitle(selected.id)
        is SelectedImage.User -> selected.entry.title.ifBlank { selected.entry.id }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = PuzzleTokens.WindowPadding,
                end = PuzzleTokens.WindowPadding,
                top = 8.dp,
                bottom = PuzzleTokens.CardPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.galleryChooseDifficulty,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.Normal,
                    color = colors.inkSoft,
                    maxLines = 1,
                )
                Text(
                    text = title,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                )
            }
            DifficultySegmented(
                strings = strings,
                n = selection.selectedN,
                onSelect = selection::selectDifficulty,
            )
        }
        DialogButton(
            label = strings.galleryStartPuzzle,
            glyph = PuzzleGlyph.PLAY,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            primary = true,
        )
    }
}

/** 导入进行中的轻量进度行：自绘旋转弧 + 本地化文案（不引 Material 进度组件）。 */
@Composable
private fun ImportProgressRow(label: String, modifier: Modifier = Modifier) {
    val colors = LocalPuzzleColors.current
    val transition = rememberInfiniteTransition(label = "gallery-import")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "import-sweep",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PuzzleTokens.RadiusPill))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusPill))
            .padding(horizontal = PuzzleTokens.CardPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            drawArc(
                color = colors.primary,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                ),
            )
        }
        Text(
            text = label,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
        )
    }
}
