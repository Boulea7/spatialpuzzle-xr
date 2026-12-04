package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * 通用空态（WP8）：原创品牌图形 + 标题/说明 + 可选行动按钮。
 * 用于战绩空表、用户图片空区等；所有文案由调用方传入双语表字符串。
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    glyph: PuzzleGlyph = PuzzleGlyph.RECORDS,
    actionLabel: String? = null,
    actionGlyph: PuzzleGlyph? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalPuzzleColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(PuzzleTokens.WindowPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .background(colors.board)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusWindow)),
            contentAlignment = Alignment.Center,
        ) {
            PuzzleIcon(glyph = glyph, tint = colors.primary, modifier = Modifier.size(48.dp))
        }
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
        if (actionLabel != null && onAction != null) {
            DialogButton(
                label = actionLabel,
                glyph = actionGlyph,
                onClick = onAction,
                modifier = Modifier.padding(top = 8.dp),
                primary = true,
            )
        }
    }
}

/**
 * 可重试错误横幅（WP8）：暖砖红低透明底 + 错误图标 + 文案 + 重试按钮。
 * 用于图库导入失败（image_unreadable / picker_unavailable / gazedrop_empty）
 * 等需要明确下一步的场景；重试由调用方重新发起同一操作。
 */
@Composable
fun ErrorBanner(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    closeDescription: String = "",
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusCard)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.danger.copy(alpha = 0.12f))
            .border(1.dp, colors.danger.copy(alpha = 0.55f), shape)
            .padding(horizontal = PuzzleTokens.CardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleIcon(glyph = PuzzleGlyph.INFO, tint = colors.danger, modifier = Modifier.size(24.dp))
        Text(
            text = message,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        DialogButton(
            label = retryLabel,
            glyph = PuzzleGlyph.RETRY,
            onClick = onRetry,
        )
        if (onDismiss != null) {
            PuzzleIconButton(
                glyph = PuzzleGlyph.CLOSE,
                contentDescription = closeDescription,
                onClick = onDismiss,
                background = androidx.compose.ui.graphics.Color.Transparent,
                showBorder = false,
            )
        }
    }
}
