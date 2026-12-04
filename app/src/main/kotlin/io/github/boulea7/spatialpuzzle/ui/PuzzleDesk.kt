package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.BackOverlay
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.platform.MediaStoreSaver
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme
import io.github.boulea7.spatialpuzzle.tokens.liquidGlass
import kotlin.math.abs

/** 本地确认卡种类（控制器只有一个 CONFIRM 返回层，用本地种类区分重开/新局）。 */
private enum class ConfirmKind { RESTART, NEW_GAME }

/**
 * W1 对局台（WP7 总装）：收集进程级 [PuzzleController] 唯一 StateFlow，
 * 套 [PuzzleTheme]（三主题 + 字号 + 减动效），把 [PuzzleSurface] 棋盘、
 * [TopBar]、[ControlBar] 以全窗坐标叠放（[DeskLayout] 内部预留铬件带，
 * 与这里的对齐边距一致），并挂载 S0 首启提示条、空对局卡、重开/新局确认、
 * 暂停层、完成卡、Toast 与 WP8 将填充的设置槽位。
 *
 * 导航回调 [onOpenGallery]/[onOpenSettings] 由 app 层注入
 * （生产接 LocalSpatialNavigator；截图测试传空实现）。
 * [screenshotSettled] 是 Roborazzi 确定性接缝：冻结有限动画脉冲/淡入。
 */
@Composable
fun PuzzleDesk(
    controller: PuzzleController,
    artSource: PieceArtSource?,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    screenshotSettled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val state by controller.uiState.collectAsState()
    PuzzleTheme(settings = state.settings) {
        PuzzleDeskContent(
            controller = controller,
            artSource = artSource,
            onOpenGallery = onOpenGallery,
            onOpenSettings = onOpenSettings,
            screenshotSettled = screenshotSettled,
            modifier = modifier,
        )
    }
}

@Composable
private fun PuzzleDeskContent(
    controller: PuzzleController,
    artSource: PieceArtSource?,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    screenshotSettled: Boolean,
    modifier: Modifier,
) {
    // 订阅控制器唯一 StateFlow；外层 PuzzleDesk 也 collect 以在语言/主题
    // 变化时重组 PuzzleTheme，这里取同一份状态驱动内容。
    val s by controller.uiState.collectAsState()
    val strings = s.strings
    val colors = LocalPuzzleColors.current
    val context = LocalContext.current

    var confirmKind by remember { mutableStateOf<ConfirmKind?>(null) }
    var pendingDifficulty by remember { mutableStateOf<Int?>(null) }

    // 系统返回（PuzzleActivity OnBackInvokedCallback → controller.handleBack）
    // 把 CONFIRM/SETTINGS/COMPLETE 层清掉时，同步关闭本地弹窗状态。
    LaunchedEffect(s.overlay, s.completion) {
        if (s.overlay != BackOverlay.CONFIRM && confirmKind != null) {
            confirmKind = null
            pendingDifficulty = null
        }
        // 系统返回对 COMPLETE 只清 overlay（WP6 BackRouting 契约保留 completion）；
        // 这里把完成卡一并收起，使系统返回与卡内「换张图」行为一致。
        if (s.overlay == BackOverlay.NONE && s.completion != null) {
            controller.dismissCompletion()
        }
    }

    fun closeConfirm() {
        confirmKind = null
        pendingDifficulty = null
        controller.setOverlay(BackOverlay.NONE)
    }

    fun openRestartConfirm() {
        if (s.game == null) return
        confirmKind = ConfirmKind.RESTART
        controller.setOverlay(BackOverlay.CONFIRM)
    }

    fun selectDifficulty(n: Int) {
        val currentN = s.game?.config?.gridN ?: s.settings.lastGridN
        if (n == currentN) return
        if (controller.hasUnfinishedGame()) {
            pendingDifficulty = n
            confirmKind = ConfirmKind.NEW_GAME
            controller.setOverlay(BackOverlay.CONFIRM)
        } else {
            val image = s.image
            if (image != null) {
                controller.startNewGame(image, n)
            } else {
                // 尚无选中图片：先开 W2 图库选图（WP8 图库窗承载完整选图流）。
                onOpenGallery()
            }
        }
    }

    fun cycleReference() {
        val steps = PuzzleSettings.GHOST_OPACITY_STEPS
        val current = s.settings.ghostOpacity
        val exact = steps.indexOfFirst { abs(it - current) < 0.001f }
        val index = if (exact >= 0) {
            exact
        } else {
            steps.indexOf(steps.minByOrNull { abs(it - current) } ?: steps[2])
        }
        controller.setReferenceOpacity(steps[(index + 1) % steps.size])
    }

    fun togglePause() {
        when (s.game?.phase) {
            Phase.PLAYING -> controller.pauseGame()
            Phase.PAUSED -> controller.resumeGame()
            else -> Unit
        }
    }

    fun saveCompletedImage() {
        val n = s.completion?.record?.gridN ?: s.game?.config?.gridN ?: s.settings.lastGridN
        val bitmap = artSource?.sourceFor(s.image, n)
        val uri = if (bitmap != null && !bitmap.isRecycled) {
            runCatching { MediaStoreSaver.saveCompletedJpeg(context.applicationContext, bitmap) }.getOrNull()
        } else {
            null
        }
        controller.showToast(if (uri != null) strings.completeSaveOk else strings.completeSaveFailed)
    }

    // 全局键盘动作分派（棋盘焦点内的方向/确认两阶段在 PuzzleSurface 本地处理；
    // H/U/P/R/G/T/Esc 与根层 focused=false 路由都进这里）。
    fun handleBoardAction(action: BoardAction) {
        when (action) {
            BoardAction.HINT -> {
                controller.hint()
                controller.showToast(strings.hintUsed)
            }
            BoardAction.UNDO -> controller.undo()
            BoardAction.PAUSE -> togglePause()
            BoardAction.RESTART -> openRestartConfirm()
            BoardAction.OPEN_GALLERY -> onOpenGallery()
            BoardAction.TOGGLE_REFERENCE -> cycleReference()
            BoardAction.BACK -> {
                when {
                    confirmKind != null -> closeConfirm()
                    s.overlay == BackOverlay.SETTINGS -> controller.setOverlay(BackOverlay.NONE)
                    s.completion != null -> controller.dismissCompletion()
                    s.game?.phase == Phase.PAUSED -> controller.resumeGame()
                    else -> controller.handleBack()
                }
            }
            BoardAction.MOVE_CURSOR, BoardAction.SELECT_PLACE -> Unit
        }
    }

    val interactions = PuzzleDeskInteractions(
        onGrabPiece = { id -> controller.onPointerGrab(id) },
        onDragPiece = { id, u, v -> controller.onDrag(id, u.toDouble(), v.toDouble()) },
        onReleasePiece = { id, u, v -> controller.onRelease(id, u.toDouble(), v.toDouble()) },
        onCancelDrag = { controller.handleIntent(PuzzleIntent.CancelDrag) },
        onTapPiece = { },
        onKeyAction = { action, _ -> handleBoardAction(action) },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .onKeyEvent { event ->
                // 根层路由：焦点不在棋盘时（如焦点在控制条/顶栏按钮），
                // 全局快捷键仍可用；方向/确认键因 focused=false 不拦截。
                val native = event.nativeKeyEvent
                dispatchBoardKeyEvent(
                    keyCode = native.keyCode,
                    action = native.action,
                    focused = false,
                ) { action, _ -> handleBoardAction(action) }
            },
    ) {
        // 棋盘表面占满全窗；DeskLayout 内部按全窗 px 预留顶/底铬件带，
        // 与下面 TopBar/ControlBar 的对齐边距同一坐标空间。
        PuzzleSurface(
            state = s,
            artSource = artSource,
            interactions = interactions,
            screenshotSettled = screenshotSettled,
            modifier = Modifier.fillMaxSize(),
        )

        TopBar(
            state = s,
            onSelectDifficulty = ::selectDifficulty,
            onToggleLocale = {
                controller.setLocale(
                    if (s.locale == LocaleTag.ZH_CN) LocaleTag.EN_US else LocaleTag.ZH_CN,
                )
            },
            onOpenGallery = onOpenGallery,
            onOpenSettings = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = PuzzleTokens.WindowPadding, vertical = PuzzleTokens.CardPadding),
        )

        // S0 首启一行可关闭提示条（WP8 由三步 OnboardingOverlay 替换）。
        if (!s.onboardingSeen && s.completion == null && confirmKind == null &&
            s.overlay != BackOverlay.SETTINGS
        ) {
            S0OnboardingBar(
                text = strings.onboardingHint,
                closeDescription = strings.a11yClose,
                onClose = { controller.markOnboardingSeen() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = S0_BAR_TOP_DP.dp),
            )
        }

        ControlBar(
            state = s,
            onCycleReference = ::cycleReference,
            onHint = {
                controller.hint()
                controller.showToast(strings.hintUsed)
            },
            onUndo = controller::undo,
            onPauseToggle = ::togglePause,
            onRestart = ::openRestartConfirm,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = PuzzleTokens.WindowPadding, vertical = PuzzleTokens.CardPadding),
        )

        // 无对局空态卡（首次启动未选图 / 清除数据后）。
        if (s.game == null && s.completion == null && confirmKind == null &&
            s.overlay != BackOverlay.SETTINGS
        ) {
            EmptyDeskCard(
                title = strings.deskNoGameTitle,
                body = strings.deskNoGameBody,
                galleryLabel = strings.galleryButton,
                galleryDescription = strings.galleryButtonA11y,
                onOpenGallery = onOpenGallery,
                modifier = Modifier.align(Alignment.Center),
            )        }

        // WP7 设置槽位（空壳）：WP8 替换为 PuzzleDesk 内右侧 360dp Subwindow
        // （SettingsSubwindow + LegalScreen）。
        if (s.overlay == BackOverlay.SETTINGS) {
            SettingsSlotPlaceholder(
                title = strings.settingsTitle,
                closeLabel = strings.settingsClose,
                closeDescription = strings.a11yClose,
                onClose = { controller.setOverlay(BackOverlay.NONE) },
            )
        }

        // 模态层（后声明者在上）。
        when (confirmKind) {
            ConfirmKind.RESTART -> RestartConfirmDialog(
                strings = strings,
                onCancel = ::closeConfirm,
                onSameSeed = {
                    closeConfirm()
                    controller.restartSameSeed()
                },
                onNewSeed = {
                    closeConfirm()
                    controller.restartNewSeed()
                },
            )
            ConfirmKind.NEW_GAME -> NewGameConfirmDialog(
                strings = strings,
                onCancel = ::closeConfirm,
                onConfirm = {
                    val n = pendingDifficulty
                    closeConfirm()
                    val image = s.image
                    if (n != null && image != null) controller.startNewGame(image, n)
                },
            )
            null -> Unit
        }

        if (s.game?.phase == Phase.PAUSED && s.completion == null && confirmKind == null) {
            PauseOverlay(strings = strings, onResume = { controller.resumeGame() })
        }

        if (s.completion != null) {
            CompleteCard(
                state = s,
                artSource = artSource,
                screenshotSettled = screenshotSettled,
                onSaveImage = ::saveCompletedImage,
                onPlayAgain = { controller.playAgainNewSeed() },
                onChangeImage = {
                    controller.dismissCompletion()
                    onOpenGallery()
                },
                onViewRecords = {
                    controller.dismissCompletion()
                    onOpenGallery()
                },
            )
        }

        ToastHost(toast = s.toast, onDismiss = controller::dismissToast)
    }
}

/** S0 首启一行提示条：玻璃胶囊 + 信息图标 + 文案 + 60dp 关闭钮。 */
@Composable
private fun S0OnboardingBar(
    text: String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    Row(
        modifier = modifier
            .widthIn(max = S0_BAR_MAX_WIDTH_DP.dp)
            .clip(RoundedCornerShape(PuzzleTokens.RadiusPill))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusPill))
            .padding(start = PuzzleTokens.CardPadding, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleIcon(glyph = PuzzleGlyph.INFO, tint = colors.primary, modifier = Modifier.size(22.dp))
        Text(
            text = text,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        PuzzleIconButton(
            glyph = PuzzleGlyph.CLOSE,
            contentDescription = closeDescription,
            onClick = onClose,
            background = androidx.compose.ui.graphics.Color.Transparent,
            showBorder = false,
        )
    }
}

/** 无对局空态：品牌齿片 + 标题/说明 + 打开图库主钮。 */
@Composable
private fun EmptyDeskCard(
    title: String,
    body: String,
    galleryLabel: String,
    galleryDescription: String,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(0.8f)
            .liquidGlass(shape = RoundedCornerShape(PuzzleTokens.RadiusWindow))
            .padding(PuzzleTokens.WindowPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        BrandPuzzleMark(size = 96.dp)
        Text(
            text = title,
            fontSize = PuzzleTokens.TextTitleSize,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
        )
        Text(
            text = body,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.Normal,
            color = colors.inkSoft,
        )
        DialogButton(
            label = galleryLabel,
            glyph = PuzzleGlyph.GALLERY,
            onClick = onOpenGallery,
            modifier = Modifier.fillMaxWidth(),
            primary = true,
            contentDescription = galleryDescription,
        )
    }
}

/** WP7 设置槽位空壳：标题 + 图标 + 关闭；WP8 替换为完整 SettingsSubwindow。 */
@Composable
private fun SettingsSlotPlaceholder(
    title: String,
    closeLabel: String,
    closeDescription: String,
    onClose: () -> Unit,
) {
    val colors = LocalPuzzleColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = SCRIM_ALPHA))
            .padding(PuzzleTokens.WindowPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .background(colors.glassSurface)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .padding(PuzzleTokens.WindowPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            PuzzleIcon(glyph = PuzzleGlyph.SETTINGS, tint = colors.primary, modifier = Modifier.size(56.dp))
            Text(
                text = title,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
            DialogButton(
                label = closeLabel,
                glyph = PuzzleGlyph.CLOSE,
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )
        }
    }
}

private const val S0_BAR_TOP_DP: Int = 88
private const val S0_BAR_MAX_WIDTH_DP: Int = 760
private const val SCRIM_ALPHA: Float = 0.38f
