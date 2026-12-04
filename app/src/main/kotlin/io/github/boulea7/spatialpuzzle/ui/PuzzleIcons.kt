package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlin.math.cos
import kotlin.math.sin

/**
 * SpatialPuzzle 原创自绘图标集（WP7）。全部为 Canvas/Path 矢量原语，
 * 不引入任何图标包或第三方 IP 图形；颜色取 [LocalPuzzleColors]，三主题通用。
 */
enum class PuzzleGlyph {
    GALLERY, SETTINGS, LANGUAGE, HINT, UNDO, PAUSE, PLAY, RESTART,
    REFERENCE, CLOSE, CHECK, SAVE, TRASH, BACK, SOUND, VIBRATE, THEME,
    TEXT_SIZE, MOTION, EDGE_JIGSAW, EDGE_SQUARE, GHOST, INFO, LEGAL,
    PRIVACY, CREDITS, RETRY, IMPORT, USER, RECORDS, CROP, PLUS, CHEVRON_RIGHT,
}

/** 以 [tint] 在 [Modifier.size] 方框内绘制原创图标；装饰用途不传 contentDescription。 */
@Composable
fun PuzzleIcon(
    glyph: PuzzleGlyph,
    modifier: Modifier = Modifier,
    tint: Color = LocalPuzzleColors.current.ink,
) {
    Canvas(modifier = modifier) { drawPuzzleGlyph(glyph, tint) }
}

/**
 * 60dp 热区的纯图标按钮（眼动/捏合/手柄/键盘等价）。图标本身为自绘 Canvas；
 * [contentDescription] 提供无障碍名称，[enabled]=false 时降透明度且不响应。
 */
@Composable
fun PuzzleIconButton(
    glyph: PuzzleGlyph,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalPuzzleColors.current.ink,
    background: Color = LocalPuzzleColors.current.glassSurface,
    showBorder: Boolean = true,
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    Box(
        modifier = modifier
            .height(PuzzleTokens.HitTargetMin)
            .defaultMinSize(minWidth = PuzzleTokens.HitTargetMin)
            .clip(shape)
            .background(if (enabled) background else background.copy(alpha = background.alpha * 0.5f))
            .then(
                if (showBorder) {
                    Modifier.border(width = 1.dp, color = colors.glassBorder, shape = shape)
                } else Modifier,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        PuzzleIcon(
            glyph = glyph,
            tint = if (enabled) tint else tint.copy(alpha = 0.45f),
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * 图标 + 文字的控制条按钮：整体 ≥60dp 高、圆角玻璃面、[contentDescription]
 * 作为无障碍名称（可见文字用更短的 [label]），键盘 Tab + Enter/Space 等价。
 */
@Composable
fun PuzzleControlButton(
    glyph: PuzzleGlyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = label,
    emphasized: Boolean = false,
    tint: Color = LocalPuzzleColors.current.ink,
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusControl)
    val container = if (emphasized) colors.primary else colors.glassSurface
    val content = if (emphasized) PuzzleTokens.Paper else tint
    Row(
        modifier = modifier
            .height(PuzzleTokens.HitTargetMin)
            .defaultMinSize(minWidth = PuzzleTokens.HitTargetMin)
            .clip(shape)
            .background(if (enabled) container else container.copy(alpha = container.alpha * 0.5f))
            .border(width = 1.dp, color = colors.glassBorder, shape = shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PuzzleIcon(
            glyph = glyph,
            tint = if (enabled) content else content.copy(alpha = 0.45f),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) content else content.copy(alpha = 0.45f),
            modifier = Modifier.semantics { this.contentDescription = contentDescription },
        )
    }
}

private fun DrawScope.drawPuzzleGlyph(glyph: PuzzleGlyph, tint: Color) {
    val u = minOf(size.width, size.height)
    val stroke = u * 0.085f
    val cap = StrokeCap.Round
    val join = StrokeJoin.Round
    fun strokePath(path: Path, width: Float = stroke, color: Color = tint) {
        drawPath(path = path, color = color, style = Stroke(width = width, cap = cap, join = join))
    }
    when (glyph) {
        PuzzleGlyph.GALLERY -> {
            // 相框 + 山 + 太阳。
            val l = u * 0.12f; val t = u * 0.20f; val r = u * 0.88f; val b = u * 0.80f
            drawRoundRect(
                color = tint,
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.08f, u * 0.08f),
                style = Stroke(width = stroke, cap = cap, join = join),
            )
            drawCircle(tint, radius = u * 0.075f, center = Offset(u * 0.68f, u * 0.38f))
            val mountain = Path().apply {
                moveTo(l + u * 0.06f, b - u * 0.10f)
                lineTo(u * 0.38f, u * 0.52f)
                lineTo(u * 0.52f, u * 0.66f)
                lineTo(u * 0.62f, u * 0.56f)
                lineTo(r - u * 0.06f, b - u * 0.10f)
            }
            strokePath(mountain, width = stroke * 0.9f)
        }
        PuzzleGlyph.SETTINGS -> drawGear(tint, u, stroke)
        PuzzleGlyph.LANGUAGE -> {
            // 地球仪：圆 + 经线 + 赤道线。
            val c = Offset(u / 2, u / 2)
            drawCircle(tint, radius = u * 0.36f, center = c, style = Stroke(width = stroke))
            drawLine(tint, Offset(u * 0.14f, u / 2), Offset(u * 0.86f, u / 2), strokeWidth = stroke * 0.8f, cap = cap)
            drawLine(tint, Offset(u / 2, u * 0.14f), Offset(u / 2, u * 0.86f), strokeWidth = stroke * 0.8f, cap = cap)
            // 两条经线弧（椭圆竖线感）。
            drawArc(
                color = tint, startAngle = -90f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(u * 0.30f, u * 0.14f), size = Size(u * 0.40f, u * 0.72f),
                style = Stroke(width = stroke * 0.7f, cap = cap),
            )
            drawArc(
                color = tint, startAngle = 90f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(u * 0.30f, u * 0.14f), size = Size(u * 0.40f, u * 0.72f),
                style = Stroke(width = stroke * 0.7f, cap = cap),
            )
        }
        PuzzleGlyph.HINT -> {
            // 灯泡。
            val bulb = Path().apply {
                moveTo(u * 0.5f, u * 0.12f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(u * 0.22f, u * 0.12f, u * 0.78f, u * 0.62f),
                    startAngleDegrees = -180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(u * 0.62f, u * 0.70f)
                lineTo(u * 0.38f, u * 0.70f)
                close()
            }
            strokePath(bulb)
            drawLine(tint, Offset(u * 0.38f, u * 0.78f), Offset(u * 0.62f, u * 0.78f), strokeWidth = stroke, cap = cap)
            drawLine(tint, Offset(u * 0.42f, u * 0.88f), Offset(u * 0.58f, u * 0.88f), strokeWidth = stroke, cap = cap)
            // 灯丝。
            drawLine(tint, Offset(u * 0.44f, u * 0.52f), Offset(u * 0.5f, u * 0.62f), strokeWidth = stroke * 0.7f, cap = cap)
            drawLine(tint, Offset(u * 0.56f, u * 0.52f), Offset(u * 0.5f, u * 0.62f), strokeWidth = stroke * 0.7f, cap = cap)
        }
        PuzzleGlyph.UNDO -> {
            // 向左回转箭头。
            val p = Path().apply {
                moveTo(u * 0.82f, u * 0.30f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(u * 0.20f, u * 0.18f, u * 0.82f, u * 0.80f),
                    startAngleDegrees = -20f,
                    sweepAngleDegrees = -220f,
                    forceMoveTo = false,
                )
            }
            strokePath(p)
            val head = Path().apply {
                moveTo(u * 0.20f, u * 0.42f)
                lineTo(u * 0.16f, u * 0.66f)
                lineTo(u * 0.40f, u * 0.62f)
            }
            strokePath(head)
        }
        PuzzleGlyph.PAUSE -> {
            drawRoundRect(tint, Offset(u * 0.28f, u * 0.22f), Size(u * 0.15f, u * 0.56f), Corner(u * 0.05f))
            drawRoundRect(tint, Offset(u * 0.57f, u * 0.22f), Size(u * 0.15f, u * 0.56f), Corner(u * 0.05f))
        }
        PuzzleGlyph.PLAY -> {
            val p = Path().apply {
                moveTo(u * 0.32f, u * 0.20f)
                lineTo(u * 0.80f, u * 0.50f)
                lineTo(u * 0.32f, u * 0.80f)
                close()
            }
            drawPath(p, tint)
        }
        PuzzleGlyph.RESTART -> {
            val p = Path().apply {
                moveTo(u * 0.80f, u * 0.30f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(u * 0.20f, u * 0.20f, u * 0.80f, u * 0.80f),
                    startAngleDegrees = -40f,
                    sweepAngleDegrees = 260f,
                    forceMoveTo = false,
                )
            }
            strokePath(p)
            val head = Path().apply {
                moveTo(u * 0.82f, u * 0.14f)
                lineTo(u * 0.84f, u * 0.38f)
                lineTo(u * 0.60f, u * 0.34f)
            }
            strokePath(head)
        }
        PuzzleGlyph.REFERENCE -> {
            // 叠放图片：后框 + 前框（山/日）。
            drawRoundRect(
                tint.copy(alpha = 0.55f), Offset(u * 0.10f, u * 0.14f), Size(u * 0.56f, u * 0.50f),
                Corner(u * 0.07f), style = Stroke(width = stroke * 0.8f, cap = cap, join = join),
            )
            val l = u * 0.26f; val t = u * 0.30f; val r = u * 0.90f; val b = u * 0.86f
            drawRoundRect(
                tint, Offset(l, t), Size(r - l, b - t), Corner(u * 0.07f),
                style = Stroke(width = stroke, cap = cap, join = join),
            )
            drawCircle(tint, radius = u * 0.06f, center = Offset(u * 0.72f, u * 0.46f))
            val m = Path().apply {
                moveTo(l + u * 0.05f, b - u * 0.08f)
                lineTo(u * 0.50f, u * 0.58f)
                lineTo(u * 0.62f, u * 0.70f)
                lineTo(u * 0.70f, u * 0.62f)
                lineTo(r - u * 0.05f, b - u * 0.08f)
            }
            strokePath(m, width = stroke * 0.85f)
        }
        PuzzleGlyph.CLOSE -> {
            drawLine(tint, Offset(u * 0.24f, u * 0.24f), Offset(u * 0.76f, u * 0.76f), strokeWidth = stroke, cap = cap)
            drawLine(tint, Offset(u * 0.76f, u * 0.24f), Offset(u * 0.24f, u * 0.76f), strokeWidth = stroke, cap = cap)
        }
        PuzzleGlyph.CHECK -> {
            val p = Path().apply {
                moveTo(u * 0.20f, u * 0.52f)
                lineTo(u * 0.42f, u * 0.74f)
                lineTo(u * 0.82f, u * 0.28f)
            }
            strokePath(p, width = stroke * 1.15f)
        }
        PuzzleGlyph.SAVE -> {
            // 下载到托盘。
            val arrow = Path().apply {
                moveTo(u * 0.5f, u * 0.16f); lineTo(u * 0.5f, u * 0.62f)
                moveTo(u * 0.32f, u * 0.46f); lineTo(u * 0.5f, u * 0.66f); lineTo(u * 0.68f, u * 0.46f)
            }
            strokePath(arrow)
            drawLine(tint, Offset(u * 0.20f, u * 0.82f), Offset(u * 0.80f, u * 0.82f), strokeWidth = stroke, cap = cap)
            drawLine(tint, Offset(u * 0.20f, u * 0.70f), Offset(u * 0.20f, u * 0.82f), strokeWidth = stroke * 0.8f, cap = cap)
            drawLine(tint, Offset(u * 0.80f, u * 0.70f), Offset(u * 0.80f, u * 0.82f), strokeWidth = stroke * 0.8f, cap = cap)
        }
        PuzzleGlyph.TRASH -> {
            drawLine(tint, Offset(u * 0.24f, u * 0.30f), Offset(u * 0.76f, u * 0.30f), strokeWidth = stroke, cap = cap)
            drawLine(tint, Offset(u * 0.38f, u * 0.20f), Offset(u * 0.62f, u * 0.20f), strokeWidth = stroke, cap = cap)
            val body = Path().apply {
                moveTo(u * 0.30f, u * 0.30f); lineTo(u * 0.34f, u * 0.82f)
                lineTo(u * 0.66f, u * 0.82f); lineTo(u * 0.70f, u * 0.30f)
            }
            strokePath(body)
            drawLine(tint, Offset(u * 0.44f, u * 0.42f), Offset(u * 0.45f, u * 0.72f), strokeWidth = stroke * 0.7f, cap = cap)
            drawLine(tint, Offset(u * 0.56f, u * 0.42f), Offset(u * 0.55f, u * 0.72f), strokeWidth = stroke * 0.7f, cap = cap)
        }
        PuzzleGlyph.BACK -> {
            val p = Path().apply {
                moveTo(u * 0.62f, u * 0.20f); lineTo(u * 0.30f, u * 0.50f); lineTo(u * 0.62f, u * 0.80f)
            }
            strokePath(p, width = stroke * 1.1f)
        }
        PuzzleGlyph.CHEVRON_RIGHT -> {
            val p = Path().apply {
                moveTo(u * 0.38f, u * 0.20f); lineTo(u * 0.70f, u * 0.50f); lineTo(u * 0.38f, u * 0.80f)
            }
            strokePath(p, width = stroke * 1.1f)
        }
        PuzzleGlyph.SOUND -> drawSpeaker(tint, u, stroke, waves = true)
        PuzzleGlyph.VIBRATE -> {
            // 手机 + 两侧振动线。
            drawRoundRect(
                tint, Offset(u * 0.34f, u * 0.18f), Size(u * 0.32f, u * 0.64f), Corner(u * 0.08f),
                style = Stroke(width = stroke, cap = cap, join = join),
            )
            drawLine(tint, Offset(u * 0.44f, u * 0.72f), Offset(u * 0.56f, u * 0.72f), strokeWidth = stroke * 0.8f, cap = cap)
            listOf(0.16f, 0.84f).forEach { x ->
                val w = Path().apply {
                    moveTo(u * x, u * 0.36f)
                    lineTo(u * (x + if (x < 0.5f) -0.05f else 0.05f), u * 0.50f)
                    lineTo(u * x, u * 0.64f)
                }
                strokePath(w, width = stroke * 0.8f)
            }
        }
        PuzzleGlyph.THEME -> {
            // 调色板：圆 + 三个色点（用 tint 透明度区分）。
            drawCircle(tint, radius = u * 0.38f, center = Offset(u / 2, u / 2), style = Stroke(width = stroke))
            listOf(
                Offset(u * 0.36f, u * 0.40f) to 1f,
                Offset(u * 0.62f, u * 0.38f) to 0.7f,
                Offset(u * 0.60f, u * 0.62f) to 0.45f,
            ).forEach { (c, a) -> drawCircle(tint.copy(alpha = a), radius = u * 0.07f, center = c) }
        }
        PuzzleGlyph.TEXT_SIZE -> {
            TextGlyph(tint, u, stroke, big = true)
        }
        PuzzleGlyph.MOTION -> {
            // 风线 + 小齿片（减少动效）。
            listOf(0.30f, 0.50f, 0.70f).forEachIndexed { i, y ->
                drawLine(
                    tint, Offset(u * 0.16f, u * y), Offset(u * (0.62f + i * 0.08f), u * y),
                    strokeWidth = stroke * (1f - i * 0.15f), cap = cap,
                )
            }
            val p = Path().apply {
                moveTo(u * 0.70f, u * 0.30f); lineTo(u * 0.86f, u * 0.50f); lineTo(u * 0.70f, u * 0.70f)
            }
            strokePath(p, width = stroke * 0.9f)
        }
        PuzzleGlyph.EDGE_JIGSAW -> drawJigsawGlyph(tint, u, stroke)
        PuzzleGlyph.EDGE_SQUARE -> {
            drawRoundRect(
                tint, Offset(u * 0.20f, u * 0.20f), Size(u * 0.60f, u * 0.60f), Corner(u * 0.10f),
                style = Stroke(width = stroke, cap = cap, join = join),
            )
        }
        PuzzleGlyph.GHOST -> {
            // 三层错位方框表示透明度档位。
            listOf(0.18f to 0.35f, 0.30f to 0.6f, 0.42f to 1f).forEach { (off, a) ->
                drawRoundRect(
                    tint.copy(alpha = a), Offset(u * off, u * off), Size(u * 0.52f, u * 0.52f), Corner(u * 0.08f),
                    style = Stroke(width = stroke * 0.8f, cap = cap, join = join),
                )
            }
        }
        PuzzleGlyph.INFO -> {
            drawCircle(tint, radius = u * 0.38f, center = Offset(u / 2, u / 2), style = Stroke(width = stroke))
            drawLine(tint, Offset(u / 2, u * 0.46f), Offset(u / 2, u * 0.70f), strokeWidth = stroke * 1.1f, cap = cap)
            drawCircle(tint, radius = u * 0.055f, center = Offset(u / 2, u * 0.32f))
        }
        PuzzleGlyph.LEGAL -> {
            val doc = Path().apply {
                moveTo(u * 0.28f, u * 0.14f); lineTo(u * 0.66f, u * 0.14f)
                lineTo(u * 0.80f, u * 0.28f); lineTo(u * 0.80f, u * 0.86f)
                lineTo(u * 0.28f, u * 0.86f); close()
            }
            strokePath(doc)
            drawLine(tint, Offset(u * 0.40f, u * 0.44f), Offset(u * 0.68f, u * 0.44f), strokeWidth = stroke * 0.8f, cap = cap)
            drawLine(tint, Offset(u * 0.40f, u * 0.58f), Offset(u * 0.68f, u * 0.58f), strokeWidth = stroke * 0.8f, cap = cap)
            drawLine(tint, Offset(u * 0.40f, u * 0.72f), Offset(u * 0.60f, u * 0.72f), strokeWidth = stroke * 0.8f, cap = cap)
        }
        PuzzleGlyph.PRIVACY -> drawShield(tint, u, stroke)
        PuzzleGlyph.CREDITS -> {
            // 星 + 台账线。
            val star = Path().apply {
                val cx = u * 0.5f; val cy = u * 0.36f; val outer = u * 0.22f; val inner = outer * 0.45f
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) outer else inner
                    val ang = -Math.PI / 2 + i * Math.PI / 5
                    val x = cx + rad * cos(ang).toFloat()
                    val y = cy + rad * sin(ang).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(star, tint)
            drawLine(tint, Offset(u * 0.30f, u * 0.72f), Offset(u * 0.70f, u * 0.72f), strokeWidth = stroke * 0.85f, cap = cap)
            drawLine(tint, Offset(u * 0.36f, u * 0.84f), Offset(u * 0.64f, u * 0.84f), strokeWidth = stroke * 0.85f, cap = cap)
        }
        PuzzleGlyph.RETRY -> {
            val p = Path().apply {
                moveTo(u * 0.78f, u * 0.34f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(u * 0.22f, u * 0.22f, u * 0.78f, u * 0.78f),
                    startAngleDegrees = 30f,
                    sweepAngleDegrees = 280f,
                    forceMoveTo = false,
                )
            }
            strokePath(p)
            val head = Path().apply {
                moveTo(u * 0.80f, u * 0.16f); lineTo(u * 0.82f, u * 0.40f); lineTo(u * 0.58f, u * 0.36f)
            }
            strokePath(head)
        }
        PuzzleGlyph.IMPORT -> {
            // 向下箭头 + 托盘。
            val a = Path().apply {
                moveTo(u * 0.5f, u * 0.14f); lineTo(u * 0.5f, u * 0.60f)
                moveTo(u * 0.30f, u * 0.42f); lineTo(u * 0.5f, u * 0.64f); lineTo(u * 0.70f, u * 0.42f)
            }
            strokePath(a)
            drawLine(tint, Offset(u * 0.22f, u * 0.84f), Offset(u * 0.78f, u * 0.84f), strokeWidth = stroke, cap = cap)
            drawLine(tint, Offset(u * 0.22f, u * 0.70f), Offset(u * 0.22f, u * 0.84f), strokeWidth = stroke * 0.8f, cap = cap)
            drawLine(tint, Offset(u * 0.78f, u * 0.70f), Offset(u * 0.78f, u * 0.84f), strokeWidth = stroke * 0.8f, cap = cap)
        }
        PuzzleGlyph.USER -> {
            drawCircle(tint, radius = u * 0.17f, center = Offset(u / 2, u * 0.36f))
            val body = Path().apply {
                moveTo(u * 0.20f, u * 0.84f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(u * 0.20f, u * 0.52f, u * 0.80f, u * 1.12f),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false,
                )
            }
            strokePath(body)
        }
        PuzzleGlyph.RECORDS -> {
            // 三根递增柱 + 顶星。
            val baseY = u * 0.82f
            listOf(0.26f to 0.30f, 0.44f to 0.46f, 0.62f to 0.62f).forEach { (x, h) ->
                drawRoundRect(
                    tint, Offset(u * x, baseY - u * h), Size(u * 0.14f, u * h), Corner(u * 0.04f),
                )
            }
            drawCircle(tint, radius = u * 0.07f, center = Offset(u * 0.70f, u * 0.20f))
        }
        PuzzleGlyph.CROP -> {
            // 裁剪角标。
            val w = stroke * 1.2f
            drawLine(tint, Offset(u * 0.16f, u * 0.34f), Offset(u * 0.16f, u * 0.16f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.16f, u * 0.16f), Offset(u * 0.34f, u * 0.16f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.66f, u * 0.16f), Offset(u * 0.84f, u * 0.16f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.84f, u * 0.16f), Offset(u * 0.84f, u * 0.34f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.84f, u * 0.66f), Offset(u * 0.84f, u * 0.84f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.84f, u * 0.84f), Offset(u * 0.66f, u * 0.84f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.34f, u * 0.84f), Offset(u * 0.16f, u * 0.84f), strokeWidth = w, cap = cap)
            drawLine(tint, Offset(u * 0.16f, u * 0.84f), Offset(u * 0.16f, u * 0.66f), strokeWidth = w, cap = cap)
        }
        PuzzleGlyph.PLUS -> {
            drawLine(tint, Offset(u * 0.5f, u * 0.22f), Offset(u * 0.5f, u * 0.78f), strokeWidth = stroke * 1.2f, cap = cap)
            drawLine(tint, Offset(u * 0.22f, u * 0.5f), Offset(u * 0.78f, u * 0.5f), strokeWidth = stroke * 1.2f, cap = cap)
        }
    }
}

private fun Corner(radius: Float) = androidx.compose.ui.geometry.CornerRadius(radius, radius)

private fun DrawScope.drawGear(tint: Color, u: Float, stroke: Float) {
    val c = Offset(u / 2, u / 2)
    // 8 个齿（径向粗线）+ 外齿根圆 + 中心孔圆，全部描边，三主题通用。
    repeat(8) { i ->
        val ang = Math.toRadians((i * 45).toDouble())
        val r0 = u * 0.26f
        val r1 = u * 0.40f
        drawLine(
            color = tint,
            start = Offset(c.x + (r0 * cos(ang)).toFloat(), c.y + (r0 * sin(ang)).toFloat()),
            end = Offset(c.x + (r1 * cos(ang)).toFloat(), c.y + (r1 * sin(ang)).toFloat()),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(tint, radius = u * 0.27f, center = c, style = Stroke(width = stroke))
    drawCircle(tint, radius = u * 0.10f, center = c, style = Stroke(width = stroke * 0.9f))
}

private fun DrawScope.drawSpeaker(tint: Color, u: Float, stroke: Float, waves: Boolean) {
    val body = Path().apply {
        moveTo(u * 0.18f, u * 0.40f)
        lineTo(u * 0.34f, u * 0.40f)
        lineTo(u * 0.56f, u * 0.22f)
        lineTo(u * 0.56f, u * 0.78f)
        lineTo(u * 0.34f, u * 0.60f)
        lineTo(u * 0.18f, u * 0.60f)
        close()
    }
    drawPath(body, tint)
    if (waves) {
        val cx = u * 0.56f
        val cy = u * 0.5f
        listOf(u * 0.12f, u * 0.22f).forEach { r ->
            drawArc(
                color = tint,
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(2 * r, 2 * r),
                style = Stroke(width = stroke * 0.8f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun DrawScope.drawShield(tint: Color, u: Float, stroke: Float) {
    val p = Path().apply {
        moveTo(u * 0.5f, u * 0.12f)
        lineTo(u * 0.82f, u * 0.26f)
        lineTo(u * 0.80f, u * 0.56f)
        cubicTo(u * 0.78f, u * 0.74f, u * 0.64f, u * 0.84f, u * 0.5f, u * 0.90f)
        cubicTo(u * 0.36f, u * 0.84f, u * 0.22f, u * 0.74f, u * 0.20f, u * 0.56f)
        lineTo(u * 0.18f, u * 0.26f)
        close()
    }
    drawPath(p, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round), color = tint)
    val check = Path().apply {
        moveTo(u * 0.34f, u * 0.52f)
        lineTo(u * 0.46f, u * 0.64f)
        lineTo(u * 0.68f, u * 0.40f)
    }
    drawPath(check, color = tint, style = Stroke(width = stroke * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawJigsawGlyph(tint: Color, u: Float, stroke: Float) {
    // 简化齿片轮廓：圆角方块 + 顶部齿钮 + 右侧齿槽（描边语言，三主题通用）。
    drawRoundRect(
        tint, Offset(u * 0.16f, u * 0.28f), Size(u * 0.54f, u * 0.50f), Corner(u * 0.10f),
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawCircle(tint, radius = u * 0.12f, center = Offset(u * 0.43f, u * 0.28f), style = Stroke(width = stroke))
    drawCircle(tint, radius = u * 0.09f, center = Offset(u * 0.70f, u * 0.53f), style = Stroke(width = stroke * 0.85f))
}

private fun DrawScope.TextGlyph(tint: Color, u: Float, stroke: Float, big: Boolean) {
    // 大写 A 与大小字号线。
    val a = Path().apply {
        moveTo(u * 0.30f, u * 0.78f)
        lineTo(u * 0.46f, u * 0.24f)
        lineTo(u * 0.62f, u * 0.78f)
        moveTo(u * 0.36f, u * 0.58f)
        lineTo(u * 0.56f, u * 0.58f)
    }
    drawPath(a, color = tint, style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (big) {
        drawLine(tint, Offset(u * 0.70f, u * 0.30f), Offset(u * 0.86f, u * 0.30f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
        drawLine(tint, Offset(u * 0.78f, u * 0.22f), Offset(u * 0.78f, u * 0.38f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
    }
}

/** 供需要固定尺寸图标的调用方使用的 Dp 常量（避免各处硬编码）。 */
val PuzzleIconSizeSmall: Dp = 22.dp
val PuzzleIconSizeMedium: Dp = 26.dp
