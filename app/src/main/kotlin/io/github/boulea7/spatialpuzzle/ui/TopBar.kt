package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * W1 顶栏（WP7）：原创品牌齿片 + 应用名 / tagline、3/4/5 难度分段
 * （有未完成局时由 PuzzleDesk 弹确认）、中/EN 语言钮、图库主钮
 * （生产接 LocalSpatialNavigator.openWindowContainer(GALLERY,GALLERY)）、
 * 设置图标钮（置 overlay=SETTINGS，WP8 的 SettingsSubwindow 填充）。
 * 所有控件 ≥60dp 热区、间距 ≥16dp、图标带文字或 contentDescription。
 */
@Composable
fun TopBar(
    state: PuzzleUiState,
    onSelectDifficulty: (Int) -> Unit,
    onToggleLocale: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = state.strings
    val n = state.game?.config?.gridN ?: state.settings.lastGridN

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        BrandPuzzleMark(size = 56.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.appName,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
            )
            Text(
                text = strings.tagline,
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
            )
        }
        DifficultySegmented(strings = strings, n = n, onSelect = onSelectDifficulty)

        PuzzleControlButton(
            glyph = PuzzleGlyph.LANGUAGE,
            label = strings.languageToggleLabel,
            onClick = onToggleLocale,
            contentDescription = strings.languageToggleA11y,
        )
        PuzzleControlButton(
            glyph = PuzzleGlyph.GALLERY,
            label = strings.galleryButton,
            onClick = onOpenGallery,
            contentDescription = strings.galleryButtonA11y,
            emphasized = true,
        )
        PuzzleIconButton(
            glyph = PuzzleGlyph.SETTINGS,
            contentDescription = strings.a11yOpenSettings,
            onClick = onOpenSettings,
        )
    }
}

/** 3×3 / 4×4 / 5×5 难度分段；选中段为拼图蓝实底，每段带本地化 contentDescription。 */
@Composable
fun DifficultySegmented(
    strings: PuzzleStrings,
    n: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val containerShape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    Row(
        modifier = modifier
            .height(PuzzleTokens.HitTargetMin)
            .clip(containerShape)
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, containerShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(3, 4, 5).forEach { grid ->
            val selected = grid == n
            val label = when (grid) {
                3 -> strings.difficultyEasy
                4 -> strings.difficultyNormal
                else -> strings.difficultyHard
            }
            val segmentShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .height(PuzzleTokens.HitTargetMin - 8.dp)
                    .defaultMinSize(minWidth = 64.dp)
                    .clip(segmentShape)
                    .background(if (selected) colors.primary else Color.Transparent)
                    .clickable(role = Role.Button, onClickLabel = label, onClick = { onSelect(grid) })
                    .semantics { contentDescription = label }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "$grid×$grid",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) PuzzleTokens.Paper else colors.ink,
                )
            }
        }
    }
}
