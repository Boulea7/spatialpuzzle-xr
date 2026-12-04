package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleReduceMotion
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * 完成卡（WP7）：600ms 整图淡入 + 完成金边框、图名、completeStats
 * （用时 · 步数 · 提示）、时间/步数新纪录徽章；保存完成图走 MediaStoreSaver
 * （PuzzleDesk 接线 + toast），再拼一张用新 seed 重开，换张图开 W2。
 * [screenshotSettled] 是 JVM 截图确定性接缝：跳过入场淡入初始帧。
 */
@Composable
fun CompleteCard(
    state: PuzzleUiState,
    artSource: PieceArtSource?,
    screenshotSettled: Boolean,
    onSaveImage: () -> Unit,
    onPlayAgain: () -> Unit,
    onChangeImage: () -> Unit,
    onViewRecords: () -> Unit,
) {
    val info = state.completion ?: return
    val record = info.record
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val reduceMotion = LocalPuzzleReduceMotion.current || screenshotSettled

    val imageAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) imageAlpha.animateTo(1f, animationSpec = tween(COMPLETE_FADE_MS))
    }

    val title = if (state.locale == LocaleTag.EN_US) record.titleEn else record.titleZh
    val completedBitmap = remember(state.image, artSource) {
        artSource?.sourceFor(state.image, record.gridN)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = SCRIM_ALPHA))
            .padding(PuzzleTokens.WindowPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .background(colors.glassSurface)
                .border(
                    width = 2.dp,
                    color = colors.gold.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(PuzzleTokens.RadiusWindow),
                )
                .padding(PuzzleTokens.WindowPadding),
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Text(
                text = strings.completeCardTitle,
                fontSize = PuzzleTokens.TextHeroSize,
                fontWeight = FontWeight.Bold,
                color = colors.gold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.WindowPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 整图 + 金边 + 淡入。
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(RoundedCornerShape(PuzzleTokens.RadiusCard))
                        .background(colors.board)
                        .border(3.dp, colors.gold, RoundedCornerShape(PuzzleTokens.RadiusCard)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (completedBitmap != null && !completedBitmap.isRecycled) {
                        Image(
                            bitmap = completedBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(imageAlpha.value)
                                .clip(RoundedCornerShape(PuzzleTokens.RadiusCard)),
                        )
                    } else {
                        BrandPuzzleMark(size = 120.dp)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = PuzzleTokens.TextTitleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                    )
                    Text(
                        text = strings.completeStats(
                            formatMmSs(record.elapsedMs),
                            record.moves,
                            record.hintsUsed,
                        ),
                        fontSize = PuzzleTokens.TextBodySize,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkSoft,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RecordBadge(text = strings.completeNewRecord, gold = true)
                        if (info.isNewTime) RecordBadge(text = strings.newRecordTime, gold = false)
                        if (info.isNewMoves) RecordBadge(text = strings.newRecordMoves, gold = false)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = strings.completeSaveImage,
                    glyph = PuzzleGlyph.SAVE,
                    onClick = onSaveImage,
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
                DialogButton(
                    label = strings.completePlayAgain,
                    glyph = PuzzleGlyph.RESTART,
                    onClick = onPlayAgain,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = strings.completeChangeImage,
                    glyph = PuzzleGlyph.GALLERY,
                    onClick = onChangeImage,
                    modifier = Modifier.weight(1f),
                )
                DialogButton(
                    label = strings.completeViewRecords,
                    glyph = PuzzleGlyph.RECORDS,
                    onClick = onViewRecords,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RecordBadge(text: String, gold: Boolean) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusPill)
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(shape)
            .background(if (gold) colors.gold else colors.lockGreen.copy(alpha = 0.16f))
            .border(1.dp, if (gold) colors.gold else colors.lockGreen, shape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.SemiBold,
            color = if (gold) PuzzleTokens.Paper else colors.lockGreen,
        )
    }
}

private const val COMPLETE_FADE_MS: Int = 600
private const val SCRIM_ALPHA: Float = 0.42f
