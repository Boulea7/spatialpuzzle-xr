package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import io.github.boulea7.spatialpuzzle.tokens.liquidGlass
import kotlin.math.abs

/**
 * W1 底部控制条（WP7）：计时 / 步数 / n/N 三个统计 + 参考图四态循环、
 * 提示、撤销（栈空禁用）、暂停/继续、重开（走确认卡）。
 * 所有按钮 ≥60dp、组内间距 16dp；窄窗下按钮组可横向滚动兜底，控制条始终可达。
 */
@Composable
fun ControlBar(
    state: PuzzleUiState,
    onCycleReference: () -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onPauseToggle: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val game = state.game
    val phase = game?.phase
    val playing = phase == Phase.PLAYING
    val paused = phase == Phase.PAUSED
    val locked = game?.lockedCount ?: 0
    val total = (game?.config?.gridN ?: state.settings.lastGridN).let { it * it }
    val refLabel = referenceLevelLabel(state.settings.ghostOpacity, state)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(shape = androidx.compose.foundation.shape.RoundedCornerShape(PuzzleTokens.RadiusWindow))
            .padding(horizontal = PuzzleTokens.CardPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        StatBlock(label = strings.timerLabel, value = formatMmSs(state.elapsedMs), a11y = strings.a11yTimer)
        StatBlock(label = strings.movesLabel, value = "${game?.moves ?: 0}", a11y = strings.movesLabel)
        StatBlock(
            label = strings.gridLabel,
            value = strings.piecesProgress(locked, total),
            a11y = strings.a11yProgress,
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            PuzzleControlButton(
                glyph = PuzzleGlyph.REFERENCE,
                label = refLabel,
                onClick = onCycleReference,
                contentDescription = strings.referenceA11y,
            )
            PuzzleControlButton(
                glyph = PuzzleGlyph.HINT,
                label = strings.hintButton,
                onClick = onHint,
                enabled = playing,
                contentDescription = strings.hintA11y,
            )
            PuzzleControlButton(
                glyph = PuzzleGlyph.UNDO,
                label = strings.undoButton,
                onClick = onUndo,
                enabled = playing && (game?.undoStack?.isNotEmpty() == true),
                contentDescription = strings.undoA11y,
            )
            PuzzleControlButton(
                glyph = if (paused) PuzzleGlyph.PLAY else PuzzleGlyph.PAUSE,
                label = if (paused) strings.resumeButton else strings.pauseButton,
                onClick = onPauseToggle,
                enabled = playing || paused,
                contentDescription = if (paused) strings.resumeA11y else strings.pauseA11y,
                emphasized = paused,
            )
            PuzzleControlButton(
                glyph = PuzzleGlyph.RESTART,
                label = strings.restartButton,
                onClick = onRestart,
                enabled = game != null,
                contentDescription = strings.restartA11y,
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, a11y: String) {
    val colors = LocalPuzzleColors.current
    Column(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$a11y $value"
            },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Normal,
            color = colors.inkSoft,
        )
        Text(
            text = value,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
        )
    }
}

/** 把 ghostOpacity 就近映射到四态文案（与 PuzzleSettings.GHOST_OPACITY_STEPS 同档）。 */
fun referenceLevelLabel(opacity: Float, state: PuzzleUiState): String {
    val labels = listOf(
        state.strings.referenceOff,
        state.strings.referenceLow,
        state.strings.referenceMid,
        state.strings.referenceHigh,
    )
    val steps = PuzzleSettings.GHOST_OPACITY_STEPS
    val index = steps.indexOfFirst { abs(it - opacity) < 0.001f }
    val resolved = if (index >= 0) {
        index
    } else {
        steps.minByOrNull { abs(it - opacity) }?.let { steps.indexOf(it) } ?: 2
    }
    return labels[resolved]
}
