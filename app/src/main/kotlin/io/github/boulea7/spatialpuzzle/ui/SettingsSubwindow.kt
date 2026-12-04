package io.github.boulea7.spatialpuzzle.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.Subwindow
import com.pico.spatial.ui.design.windows.SubwindowPlacement
import com.pico.spatial.ui.platform.ViewPoint
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.app.ThemeMode
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * W1 对局台右侧设置 Subwindow（WP8）：仿 wordspace WordDetailSubwindow，
 * `placement=Right`、`focusable=true`、跟随 Front/Left 视点；内容根固定
 * [PuzzleTokens.SettingsSubwindowWidth]（360dp）。所有设置即时经
 * [PuzzleController.updateSettings] 落盘并发布，语言/主题/字号下一帧生效。
 */
@Composable
fun SettingsSubwindow(
    controller: PuzzleController,
    onClose: () -> Unit,
    followPoints: Set<ViewPoint>,
) {
    val state by controller.uiState.collectAsState()
    Subwindow(
        followViewpoints = followPoints,
        placement = SubwindowPlacement.Right,
        focusable = true,
    ) {
        SettingsContent(
            state = state,
            controller = controller,
            onClose = onClose,
            modifier = Modifier.width(PuzzleTokens.SettingsSubwindowWidth),
        )
    }
}

/**
 * 设置内容（纯 Compose，不依赖 Spatial 宿主；截图 real-settings-zh 直接渲染本组件）。
 * 含语言 / 外观 / 字号 / 减动效 / 音效音量 / 触觉 / 齿边 / 参考透明度 /
 * 四份法律台账入口 / 清除全部数据。
 */
@Composable
fun SettingsContent(
    state: PuzzleUiState,
    controller: PuzzleController,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    var legalDoc by remember { mutableStateOf<LegalDoc?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    // 法律屏 / 清除确认打开时，返回键先退这两层（晚于 PuzzleDesk 的 SETTINGS
    // 返回处理器注册，OnBackPressedDispatcher 优先派发给后注册的回调）。
    if (legalDoc != null || confirmClear) {
        BackHandler {
            when {
                confirmClear -> confirmClear = false
                legalDoc != null -> legalDoc = null
            }
        }
    }

    legalDoc?.let { doc ->
        LegalScreen(
            doc = doc,
            strings = strings,
            onBack = { legalDoc = null },
            modifier = modifier,
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = PuzzleTokens.WindowPadding,
                    end = PuzzleTokens.WindowPadding,
                    top = PuzzleTokens.CardPadding,
                    bottom = PuzzleTokens.WindowPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings.settingsTitle,
                    fontSize = PuzzleTokens.TextTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                PuzzleIconButton(
                    glyph = PuzzleGlyph.CLOSE,
                    contentDescription = strings.settingsClose,
                    onClick = onClose,
                )
            }

            SettingsSectionTitle(strings.settingsSectionLanguage)
            ChoiceSegmented(
                options = listOf(
                    ChoiceOption(label = strings.languageNameZh, key = LocaleTag.ZH_CN),
                    ChoiceOption(label = strings.languageNameEn, key = LocaleTag.EN_US),
                ),
                selectedKey = state.locale,
                onSelect = controller::setLocale,
            )

            SettingsSectionTitle(strings.settingsSectionAppearance)
            ChoiceSegmented(
                options = listOf(
                    ChoiceOption(label = strings.settingsThemeLight, key = ThemeMode.LIGHT),
                    ChoiceOption(label = strings.settingsThemeDark, key = ThemeMode.DARK),
                    ChoiceOption(label = strings.settingsThemeHighContrast, key = ThemeMode.HIGH_CONTRAST),
                ),
                selectedKey = state.settings.theme,
                onSelect = { mode -> controller.updateSettings { it.copy(theme = mode) } },
            )
            SettingsLabel(strings.settingsTextScale)
            ChoiceSegmented(
                options = listOf(
                    ChoiceOption(label = strings.settingsTextScaleStandard, key = 1.0f),
                    ChoiceOption(label = strings.settingsTextScaleLarge, key = 1.15f),
                    ChoiceOption(label = strings.settingsTextScaleXLarge, key = 1.3f),
                ),
                selectedKey = state.settings.textScale,
                onSelect = { scale -> controller.updateSettings { it.copy(textScale = scale) } },
            )
            SettingsSwitchRow(
                label = strings.settingsReduceMotion,
                checked = state.settings.reduceMotion,
                stateOn = strings.settingsOn,
                stateOff = strings.settingsOff,
                glyph = PuzzleGlyph.MOTION,
                onCheckedChange = { enabled ->
                    controller.updateSettings { it.copy(reduceMotion = enabled) }
                },
            )

            SettingsSectionTitle(strings.settingsSectionFeedback)
            SettingsSwitchRow(
                label = strings.settingsSound,
                checked = state.settings.soundEnabled,
                stateOn = strings.settingsOn,
                stateOff = strings.settingsOff,
                glyph = PuzzleGlyph.SOUND,
                onCheckedChange = { enabled ->
                    controller.updateSettings { it.copy(soundEnabled = enabled) }
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                PuzzleIcon(
                    glyph = PuzzleGlyph.SOUND,
                    tint = if (state.settings.soundEnabled) colors.primary else colors.inkSoft,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = strings.settingsVolume,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                    modifier = Modifier.width(72.dp),
                )
                PuzzleSlider(
                    value = state.settings.soundVolume,
                    onValueChange = { volume ->
                        controller.updateSettings { it.copy(soundVolume = volume) }
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f),
                    contentDescription = strings.settingsVolume,
                    enabled = state.settings.soundEnabled,
                )
            }
            SettingsSwitchRow(
                label = strings.settingsHaptics,
                checked = state.settings.hapticsEnabled,
                stateOn = strings.settingsOn,
                stateOff = strings.settingsOff,
                glyph = PuzzleGlyph.VIBRATE,
                onCheckedChange = { enabled ->
                    controller.updateSettings { it.copy(hapticsEnabled = enabled) }
                },
            )

            SettingsSectionTitle(strings.settingsSectionGameplay)
            ChoiceSegmented(
                options = listOf(
                    ChoiceOption(label = strings.edgeJigsaw, key = EdgeStyle.JIGSAW),
                    ChoiceOption(label = strings.edgeSquare, key = EdgeStyle.SQUARE),
                ),
                selectedKey = state.settings.edgeStyle,
                onSelect = controller::setEdgeStyle,
            )
            SettingsLabel(strings.settingsGhostOpacity)
            ChoiceSegmented(
                options = PuzzleSettings.GHOST_OPACITY_STEPS.mapIndexed { index, opacity ->
                    val full = when (index) {
                        0 -> strings.referenceOff
                        1 -> strings.referenceLow
                        2 -> strings.referenceMid
                        else -> strings.referenceHigh
                    }
                    // 分段宽度有限：可见短标签取空格后部分（关/淡/中/浓、off/low/...），
                    // 无障碍 contentDescription 保留完整「参考图 关 / Reference off」。
                    ChoiceOption(
                        label = full.substringAfter(' '),
                        key = opacity,
                        a11yLabel = full,
                    )
                },
                selectedKey = state.settings.ghostOpacity,
                onSelect = controller::setReferenceOpacity,
            )

            SettingsSectionTitle(strings.settingsSectionAbout)
            AboutRow(
                glyph = PuzzleGlyph.PRIVACY,
                label = strings.settingsPrivacy,
                onClick = { legalDoc = LegalDoc.PRIVACY },
            )
            AboutRow(
                glyph = PuzzleGlyph.LEGAL,
                label = strings.settingsLicense,
                onClick = { legalDoc = LegalDoc.LICENSE },
            )
            AboutRow(
                glyph = PuzzleGlyph.CREDITS,
                label = strings.settingsCredits,
                onClick = { legalDoc = LegalDoc.CREDITS },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.settingsVersion,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.Normal,
                    color = colors.inkSoft,
                )
                Text(
                    text = APP_VERSION,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkSoft,
                )
            }

            // 数据区：危险操作组与上一节保持 24dp 破坏性间距。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = PuzzleTokens.DestructiveGap - PuzzleTokens.GapMin),
                verticalArrangement = Arrangement.spacedBy(PuzzleTokens.DestructiveGap),
            ) {
                SettingsSectionTitle(strings.settingsSectionData)
                DialogButton(
                    label = strings.clearData,
                    glyph = PuzzleGlyph.TRASH,
                    danger = true,
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (confirmClear) {
            ConfirmActionDialog(
                title = strings.clearData,
                body = strings.clearDataConfirm,
                cancelLabel = strings.confirmCancel,
                confirmLabel = strings.confirmDelete,
                danger = true,
                onCancel = { confirmClear = false },
                onConfirm = {
                    confirmClear = false
                    controller.requestClearAllData()
                    controller.showToast(strings.clearDataDone)
                    onClose()
                },
            )
        }
    }
}

private const val APP_VERSION: String = "0.1.0"

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = PuzzleTokens.TextMetaSize,
        fontWeight = FontWeight.SemiBold,
        color = LocalPuzzleColors.current.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SettingsLabel(text: String) {
    Text(
        text = text,
        fontSize = PuzzleTokens.TextMetaSize,
        fontWeight = FontWeight.Medium,
        color = LocalPuzzleColors.current.inkSoft,
    )
}

/** 设置行开关：自绘轨道 + 拇指，Role.Switch + stateDescription（开/关），整行 60dp 热区。 */
@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    stateOn: String,
    stateOff: String,
    glyph: PuzzleGlyph,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalPuzzleColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(PuzzleTokens.HitTargetMin)
            .clickable(role = Role.Switch, onClick = { onCheckedChange(!checked) })
            .semantics { stateDescription = if (checked) stateOn else stateOff }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleIcon(glyph = glyph, tint = colors.primary, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        SwitchTrack(checked = checked)
    }
}

@Composable
private fun SwitchTrack(checked: Boolean) {
    val colors = LocalPuzzleColors.current
    Box(
        modifier = Modifier
            .width(SWITCH_TRACK_WIDTH_DP.dp)
            .height(SWITCH_TRACK_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) colors.primary else colors.ink.copy(alpha = 0.22f)),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(3.dp)
                .size(SWITCH_THUMB_DP.dp)
                .clip(CircleShape)
                .background(PuzzleTokens.Paper),
        )
    }
}

/** 关于区文档入口行：图标 + 标题，整行可点（Role.Button + 语义标签）。 */
@Composable
private fun AboutRow(glyph: PuzzleGlyph, label: String, onClick: () -> Unit) {
    val colors = LocalPuzzleColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(PuzzleTokens.HitTargetMin)
            .clip(RoundedCornerShape(PuzzleTokens.RadiusControl))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleIcon(glyph = glyph, tint = colors.primary, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        PuzzleIcon(glyph = PuzzleGlyph.CHEVRON_RIGHT, tint = colors.inkSoft, modifier = Modifier.size(20.dp))
    }
}

/** 通用分段选择项；[a11yLabel] 缺省等于可见 [label]。 */
private data class ChoiceOption<T>(
    val label: String,
    val key: T,
    val a11yLabel: String = label,
)

/** 等宽分段控件：容器 60dp 高，选中段主色实底；每段 Role.Button + 语义标签。 */
@Composable
private fun <T> ChoiceSegmented(
    options: List<ChoiceOption<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val containerShape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PuzzleTokens.HitTargetMin)
            .clip(containerShape)
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, containerShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val selected = option.key == selectedKey
            val segmentShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(PuzzleTokens.HitTargetMin - 8.dp)
                    .clip(segmentShape)
                    .background(if (selected) colors.primary else Color.Transparent)
                    .clickable(role = Role.Button, onClickLabel = option.a11yLabel, onClick = { onSelect(option.key) })
                    .semantics { contentDescription = option.a11yLabel }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = option.label,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) PuzzleTokens.Paper else colors.ink,
                    maxLines = 1,
                )
            }
        }
    }
}

private const val SWITCH_TRACK_WIDTH_DP: Int = 52
private const val SWITCH_TRACK_HEIGHT_DP: Int = 30
private const val SWITCH_THUMB_DP: Int = 24
