package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * 底部 Augment 状态胶囊的纯 Compose 内容（WP8）：难度 · mm:ss · n/N，
 * 暂停时追加暂停图标。不依赖任何 Spatial 宿主 API（Augment / navigator），
 * 生产由 PuzzleDesk 根的 `Augment(anchor=Bottom, ...)` 托管，JVM 截图直接
 * 渲染本组件（real-capsule-zh.png）。
 */
@Composable
fun StatusCapsuleContent(
    state: PuzzleUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    val game = state.game
    val n = game?.config?.gridN ?: state.settings.lastGridN
    val total = n * n
    val locked = game?.lockedCount ?: 0
    val paused = game?.phase == Phase.PAUSED
    val shape = RoundedCornerShape(PuzzleTokens.RadiusPill)

    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, shape)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PuzzleIcon(
            glyph = if (paused) PuzzleGlyph.PAUSE else PuzzleGlyph.REFERENCE,
            tint = if (paused) colors.hintOrange else colors.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = capsuleText(state),
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
        )
        if (paused) {
            PuzzleIcon(
                glyph = PuzzleGlyph.PAUSE,
                tint = colors.hintOrange,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * 胶囊纯文本：`4×4 · 04:12 · 3/16`（数字与分隔符跨语言通用，无需文案表）。
 * 无对局时回退到设置里的上次难度与 0/0。
 */
fun capsuleText(state: PuzzleUiState): String {
    val game = state.game
    val n = game?.config?.gridN ?: state.settings.lastGridN
    val total = n * n
    val locked = game?.lockedCount ?: 0
    return "$n×$n · ${formatMmSs(state.elapsedMs)} · $locked/$total"
}
