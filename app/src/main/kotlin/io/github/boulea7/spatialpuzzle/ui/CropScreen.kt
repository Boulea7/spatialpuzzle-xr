package io.github.boulea7.spatialpuzzle.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.data.CropFrame
import io.github.boulea7.spatialpuzzle.data.clampCrop
import io.github.boulea7.spatialpuzzle.data.defaultSquareCrop
import io.github.boulea7.spatialpuzzle.data.toSourcePixels
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlin.math.roundToInt

/** 裁剪滑块下限（相对源图短边）；默认 1.0 取短边全长居中正方形。 */
const val CROP_SIDE_MIN: Float = 0.45f

/**
 * 用户图片裁剪覆盖屏（WP7，SPEC §3.2）：位图按 ContentScale.Fit 展示，
 * 其上叠加可拖动的 1:1 正方形裁剪框（[CropGeometry] 纯几何钳制/映射）、
 * 三分构图线、压暗遮罩与四角手柄；底部滑块在 [CROP_SIDE_MIN]..1 间调边长。
 *
 * 确认回调回传已钳制的 [CropFrame]，由宿主（WP8 图库导入流）执行
 * `confirmCrop + startNewGame`；取消回到图库。按钮均 ≥60dp、间距 ≥16dp，
 * 裁剪框带 [PuzzleStrings.cropFrameA11y] 语义，滑块带
 * [PuzzleStrings.cropSliderA11y] 与 ProgressBarRangeInfo。
 *
 * 本组件不持有控制器：截图测试直接传入确定性位图渲染 `real-crop-zh.png`。
 */
@Composable
fun CropScreen(
    sourceBitmap: Bitmap,
    strings: PuzzleStrings,
    onConfirm: (CropFrame) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialFrame: CropFrame? = null,
) {
    val colors = LocalPuzzleColors.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val srcW = sourceBitmap.width.coerceAtLeast(1)
    val srcH = sourceBitmap.height.coerceAtLeast(1)

    var frame by remember(sourceBitmap) {
        mutableStateOf(initialFrame ?: defaultSquareCrop(srcW, srcH))
    }
    val clamped = remember(frame, srcW, srcH) { clampCrop(frame, srcW, srcH) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(colors.background, colors.board),
                ),
            )
            .padding(PuzzleTokens.WindowPadding),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        // 标题 + 提示 + 关闭（CE-011：模态必须有关闭/取消出口）。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.cropTitle,
                    fontSize = PuzzleTokens.TextTitleSize,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                )
                Text(
                    text = strings.cropHint,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.Normal,
                    color = colors.inkSoft,
                )
            }
            PuzzleIconButton(
                glyph = PuzzleGlyph.CLOSE,
                contentDescription = strings.a11yClose,
                onClick = onCancel,
            )
        }

        // 裁剪舞台：BoxWithConstraints 测得舞台 px，按 ContentScale.Fit 反算
        // 位图实际显示矩形与统一缩放，再把源像素裁剪矩形映射到舞台坐标。
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .background(colors.board),
            contentAlignment = Alignment.Center,
        ) {
            val stageW = with(density) { maxWidth.toPx() }
            val stageH = with(density) { maxHeight.toPx() }
            val fitScale = minOf(stageW / srcW, stageH / srcH)
            val displayedW = srcW * fitScale
            val displayedH = srcH * fitScale
            val imageOffsetX = (stageW - displayedW) / 2f
            val imageOffsetY = (stageH - displayedH) / 2f

            val sourceRect = toSourcePixels(clamped, srcW, srcH)
            val frameLeft = imageOffsetX + sourceRect.left * fitScale
            val frameTop = imageOffsetY + sourceRect.top * fitScale
            val frameW = sourceRect.width * fitScale
            val frameH = sourceRect.height * fitScale

            Image(
                bitmap = sourceBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            // 压暗遮罩（框外）+ 三分线 + 主色描边 + 四角手柄。
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scrimPath = Path().apply {
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRect(Rect(frameLeft, frameTop, frameLeft + frameW, frameTop + frameH))
                    fillType = PathFillType.EvenOdd
                }
                drawPath(scrimPath, color = SCRIM_COLOR)

                val ruleColor = PuzzleTokens.Paper.copy(alpha = 0.55f)
                for (i in 1..2) {
                    val gx = frameLeft + frameW * i / 3f
                    drawLine(
                        color = ruleColor,
                        start = Offset(gx, frameTop),
                        end = Offset(gx, frameTop + frameH),
                        strokeWidth = RULE_STROKE_PX,
                    )
                    val gy = frameTop + frameH * i / 3f
                    drawLine(
                        color = ruleColor,
                        start = Offset(frameLeft, gy),
                        end = Offset(frameLeft + frameW, gy),
                        strokeWidth = RULE_STROKE_PX,
                    )
                }

                drawRect(
                    color = colors.primary,
                    topLeft = Offset(frameLeft, frameTop),
                    size = Size(frameW, frameH),
                    style = Stroke(width = FRAME_STROKE_PX),
                )

                // 四角加粗手柄（暖纸色，三主题与压暗图上均可见；不仅靠颜色）。
                val cornerLen = CORNER_LEN_DP * density.density
                val cornerW = CORNER_STROKE_DP * density.density
                val corners = listOf(
                    Offset(frameLeft, frameTop) to Offset(1f, 1f),
                    Offset(frameLeft + frameW, frameTop) to Offset(-1f, 1f),
                    Offset(frameLeft, frameTop + frameH) to Offset(1f, -1f),
                    Offset(frameLeft + frameW, frameTop + frameH) to Offset(-1f, -1f),
                )
                corners.forEach { (origin, dir) ->
                    drawLine(
                        color = PuzzleTokens.Paper,
                        start = origin,
                        end = Offset(origin.x + dir.x * cornerLen, origin.y),
                        strokeWidth = cornerW,
                    )
                    drawLine(
                        color = PuzzleTokens.Paper,
                        start = origin,
                        end = Offset(origin.x, origin.y + dir.y * cornerLen),
                        strokeWidth = cornerW,
                    )
                }
            }

            // 可拖动裁剪框热区（与绘制框同 rect；拖拽增量按显示尺寸换算回
            // 源图归一化坐标，再走 clampCrop 保证不越界）。
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(frameLeft.roundToInt(), frameTop.roundToInt())
                    }
                    .size(
                        with(density) { frameW.toDp() },
                        with(density) { frameH.toDp() },
                    )
                    .semantics { contentDescription = strings.cropFrameA11y }
                    .pointerInput(srcW, srcH, displayedW, displayedH) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaU = dragAmount.x / displayedW
                            val deltaV = dragAmount.y / displayedH
                            frame = clampCrop(
                                frame.copy(
                                    centerU = frame.centerU + deltaU.toDouble(),
                                    centerV = frame.centerV + deltaV.toDouble(),
                                ),
                                srcW,
                                srcH,
                            )
                        }
                    },
            )
        }

        // 边长滑块行：图标 + 自绘滑块（语义/键盘等价）+ 百分比数值。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            PuzzleIcon(
                glyph = PuzzleGlyph.CROP,
                tint = colors.inkSoft,
                modifier = Modifier.size(24.dp),
            )
            PuzzleSlider(
                value = clamped.side.toFloat(),
                onValueChange = { value ->
                    frame = clampCrop(frame.copy(side = value.toDouble()), srcW, srcH)
                },
                valueRange = CROP_SIDE_MIN..1f,
                contentDescription = strings.cropSliderA11y,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${sliderPercent(clamped.side.toFloat())}%",
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        // 操作按钮：取消 / 开始拼图（确认回传钳制后的框）。
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            DialogButton(
                label = strings.confirmCancel,
                glyph = PuzzleGlyph.CLOSE,
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            )
            DialogButton(
                label = strings.cropConfirm,
                glyph = PuzzleGlyph.CHECK,
                onClick = { onConfirm(clamped) },
                modifier = Modifier.weight(1f),
                primary = true,
            )
        }
    }
}

private val SCRIM_COLOR: Color = Color(0x732B2620)
private const val RULE_STROKE_PX: Float = 1.5f
private const val FRAME_STROKE_PX: Float = 3f
private const val CORNER_LEN_DP: Float = 26f
private const val CORNER_STROKE_DP: Float = 6f
