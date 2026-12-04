package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.ToastMessage
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlinx.coroutines.delay

/** 重开确认卡（WP7）：取消 / 同种子重拼 / 换个散法。 */
@Composable
fun RestartConfirmDialog(
    strings: PuzzleStrings,
    onCancel: () -> Unit,
    onSameSeed: () -> Unit,
    onNewSeed: () -> Unit,
) {
    DialogScrim(onDismiss = onCancel) {
        DialogCard {
            Text(
                text = strings.confirmRestartTitle,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
            )
            Text(
                text = strings.confirmRestartBody,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = strings.confirmCancel,
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    primary = false,
                )
                DialogButton(
                    label = strings.confirmSameSeed,
                    onClick = onSameSeed,
                    modifier = Modifier.weight(1f),
                    primary = false,
                )
                DialogButton(
                    label = strings.confirmNewSeed,
                    onClick = onNewSeed,
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
            }
        }
    }
}

/** 开始新拼图确认卡（顶栏切难度 / W2 选图开局共用）：当前进度已自动保存。 */
@Composable
fun NewGameConfirmDialog(
    strings: PuzzleStrings,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    DialogScrim(onDismiss = onCancel) {
        DialogCard {
            Text(
                text = strings.confirmNewGameTitle,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
            )
            Text(
                text = strings.confirmNewGameBody,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = strings.confirmCancel,
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    primary = false,
                )
                DialogButton(
                    label = strings.confirmConfirm,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    primary = true,
                )
            }
        }
    }
}

/**
 * 通用确认卡（WP8）：删除用户图片 / 清除全部数据等危险操作共用。
 * [danger]=true 时确认钮走暖砖红实底 + TRASH 图形；取消与确认均为 ≥60dp 热区。
 */
@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    cancelLabel: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    danger: Boolean = false,
) {
    DialogScrim(onDismiss = onCancel) {
        DialogCard {
            Text(
                text = title,
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
            )
            Text(
                text = body,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = cancelLabel,
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    primary = false,
                )
                DialogButton(
                    label = confirmLabel,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    primary = !danger,
                    danger = danger,
                    glyph = if (danger) PuzzleGlyph.TRASH else null,
                )
            }
        }
    }
}

/** 暂停覆盖层：暖半透明压暗 + 玻璃卡 + 继续按钮（计时冻结、碎片不可拖）。 */
@Composable
fun PauseOverlay(strings: PuzzleStrings, onResume: () -> Unit) {
    DialogScrim(onDismiss = onResume, dismissOnScrim = false) {
        DialogCard(cardWidth = 480.dp) {
            Text(
                text = strings.pauseTitle,
                fontSize = PuzzleTokens.TextHeroSize,
                fontWeight = FontWeight.SemiBold,
                color = LocalPuzzleColors.current.ink,
            )
            Text(
                text = strings.pausedHint,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = LocalPuzzleColors.current.inkSoft,
            )
            DialogButton(
                label = strings.resumeButton,
                glyph = PuzzleGlyph.PLAY,
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )
        }
    }
}

/** 一次性 Toast 宿主（seq 去重；2.6s 后回调 dismiss）。 */
@Composable
fun ToastHost(toast: ToastMessage?, onDismiss: (Long) -> Unit) {
    if (toast == null) return
    LaunchedEffect(toast.seq) {
        delay(TOAST_DURATION_MS)
        onDismiss(toast.seq)
    }
    val colors = LocalPuzzleColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 96.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(PuzzleTokens.RadiusPill))
                .background(colors.ink.copy(alpha = 0.92f))
                .padding(horizontal = PuzzleTokens.WindowPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = toast.text,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Medium,
                color = PuzzleTokens.Paper,
            )
        }
    }
}

@Composable
private fun DialogScrim(
    onDismiss: () -> Unit,
    dismissOnScrim: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalPuzzleColors.current.ink.copy(alpha = SCRIM_ALPHA))
            .clickable(
                enabled = dismissOnScrim,
                role = Role.Button,
                onClickLabel = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun DialogCard(
    cardWidth: androidx.compose.ui.unit.Dp = 620.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalPuzzleColors.current
    Column(
        modifier = Modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusWindow))
            .padding(PuzzleTokens.WindowPadding),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        horizontalAlignment = Alignment.Start,
        content = content,
    )
}

/** 对话框统一按钮：≥60dp 高、圆角玻璃 / 主色实底 / 危险砖红实底、Role.Button + 语义标签。 */
@Composable
fun DialogButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    glyph: PuzzleGlyph? = null,
    contentDescription: String = label,
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    val container = when {
        danger -> colors.danger
        primary -> colors.primary
        else -> colors.glassSurface
    }
    val contentColor = if (primary || danger) PuzzleTokens.Paper else colors.ink
    Row(
        modifier = modifier
            .height(PuzzleTokens.HitTargetMin)
            .clip(shape)
            .background(container)
            .border(1.dp, colors.glassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (glyph != null) {
            PuzzleIcon(glyph = glyph, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
        )
    }
}

private const val TOAST_DURATION_MS: Long = 2_600L
private const val SCRIM_ALPHA: Float = 0.38f
