package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlin.math.roundToInt

/**
 * 自绘无障碍滑块（WP7 裁剪 / WP8 设置音量等）：60dp 高热区、轨道 + 拇指、
 * 点按 / 拖拽改值、方向键 ±5% 等价；语义暴露 [ProgressBarRangeInfo] 与标签。
 * 不引入 Material Slider / 图标包。
 */
@Composable
fun PuzzleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    enabled: Boolean = true,
) {
    val colors = LocalPuzzleColors.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbRadius = 14.dp
    val trackHeight = 6.dp
    val thumbRpx = with(density) { thumbRadius.toPx() }
    val fraction = remember(value, valueRange) {
        ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    }

    fun updateFromX(xPx: Float, widthPx: Float) {
        val thumbR = thumbRpx
        val usable = (widthPx - 2f * thumbR).coerceAtLeast(1f)
        val frac = ((xPx - thumbR) / usable).coerceIn(0f, 1f)
        onValueChange(valueRange.start + frac * (valueRange.endInclusive - valueRange.start))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PuzzleTokens.HitTargetMin)
            .focusable()
            .semantics {
                // 自定义滑块暴露 ProgressBarRangeInfo（TalkBack 按滑块/进度播报）；
                // 当前 PICO 捆绑 Compose 的 Role 常量不含 Slider，故不设 Role。
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val step = (valueRange.endInclusive - valueRange.start) * KEY_STEP_FRACTION
                when (event.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT, android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                        onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(enabled, valueRange) {
                detectTapGestures { offset -> updateFromX(offset.x, size.width.toFloat()) }
            }
            .pointerInput(enabled, valueRange) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x, size.width.toFloat())
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(PuzzleTokens.HitTargetMin)) {
            val cy = size.height / 2f
            val thumbR = thumbRadius.toPx()
            val trackY = trackHeight.toPx() / 2f
            val trackLeft = thumbR
            val trackRight = size.width - thumbR
            // 轨道底。
            drawLine(
                color = colors.ink.copy(alpha = 0.16f),
                start = Offset(trackLeft, cy),
                end = Offset(trackRight, cy),
                strokeWidth = trackHeight.toPx(),
                cap = StrokeCap.Round,
            )
            // 已填轨道。
            val thumbX = trackLeft + fraction * (trackRight - trackLeft)
            drawLine(
                color = if (enabled) colors.primary else colors.primary.copy(alpha = 0.4f),
                start = Offset(trackLeft, cy),
                end = Offset(thumbX, cy),
                strokeWidth = trackHeight.toPx(),
                cap = StrokeCap.Round,
            )
            // 拇指（白心 + 主色环 + 暖影）。
            drawCircle(color = ColorShadow, radius = thumbR + 2f, center = Offset(thumbX, cy + 2f))
            drawCircle(color = if (enabled) colors.primary else colors.primary.copy(alpha = 0.4f), radius = thumbR, center = Offset(thumbX, cy))
            drawCircle(color = PuzzlePaper, radius = thumbR * 0.42f, center = Offset(thumbX, cy))
        }
    }
}

private val ColorShadow = androidx.compose.ui.graphics.Color(0x332B2620)
private val PuzzlePaper = androidx.compose.ui.graphics.Color(0xFFF7F2E7)

/** 供测试/外部读取的离散步数常量（音量等可按 0.05 步进）。 */
const val SLIDER_KEY_STEP_ROUNDED: Int = 20

private const val KEY_STEP_FRACTION: Float = 0.05f

/** 把 0..1 滑块值格式化为百分比（设置音量行用）。 */
fun sliderPercent(value: Float): Int = (value * 100).roundToInt()
