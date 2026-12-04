package io.github.boulea7.spatialpuzzle.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect as AndroidRect
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.domain.puzzle.JigsawEdgeTable
import io.github.boulea7.spatialpuzzle.domain.puzzle.JigsawPathSpec
import io.github.boulea7.spatialpuzzle.domain.puzzle.PathCmd
import io.github.boulea7.spatialpuzzle.tokens.PuzzleColors
import io.github.boulea7.spatialpuzzle.domain.puzzle.FloatRect as DomainFloatRect

/**
 * 把纯命令 [JigsawPathSpec] 逐命令映射为 [android.graphics.Path]
 * （WP7 PiecePainter；几何本身由 [io.github.boulea7.spatialpuzzle.domain.puzzle]
 * 的 JigsawEdgeTable/buildJigsawPathSpec 在 JVM 全测，这里只做框架映射）。
 */
fun JigsawPathSpec.toAndroidPath(): AndroidPath {
    val path = AndroidPath()
    for (cmd in commands) {
        when (cmd) {
            is PathCmd.MoveTo -> path.moveTo(cmd.x, cmd.y)
            is PathCmd.LineTo -> path.lineTo(cmd.x, cmd.y)
            is PathCmd.CubicTo -> path.cubicTo(cmd.x1, cmd.y1, cmd.x2, cmd.y2, cmd.x3, cmd.y3)
            PathCmd.Close -> path.close()
        }
    }
    return path
}

/** 方片圆角裁剪路径（SQUARE 样式）。 */
fun squareClipPath(rect: FloatRect, radiusRatio: Float = 0.12f): AndroidPath = AndroidPath().apply {
    val radius = minOf(rect.width, rect.height) * radiusRatio
    addRoundRect(
        RectF(rect.left, rect.top, rect.right, rect.bottom),
        radius,
        radius,
        AndroidPath.Direction.CW,
    )
}

/**
 * 在单一 Compose Canvas 内绘制一片拼图：位图经齿形 / 圆角路径裁剪，
 * 叠暖棕齿边描线；[lockedRim] 非空时再描完成金粗边（锁定脉冲的静态基边，
 * 脉冲光晕由调用方按动画帧叠加）。[alpha] 用于拖拽时其余片降透明度。
 *
 * 位图为空（解码中 / 测试假源缺失）时绘制品牌色占位齿片，绝不留空白或崩溃。
 */
fun DrawScope.drawPuzzlePiece(
    bitmap: Bitmap?,
    rect: FloatRect,
    colors: PuzzleColors,
    edgeTable: JigsawEdgeTable?,
    targetRow: Int,
    targetCol: Int,
    edgeStyle: EdgeStyle,
    alpha: Float = 1f,
    lockedRim: Color? = null,
    lockedRimWidthPx: Float = 0f,
    dropShadow: Boolean = false,
) {
    if (rect.width <= 0f || rect.height <= 0f) return
    val path: AndroidPath = if (edgeStyle == EdgeStyle.JIGSAW && edgeTable != null) {
        val spec = edgeTable.pathSpec(
            row = targetRow,
            col = targetCol,
            cell = DomainFloatRect(rect.left, rect.top, rect.right, rect.bottom),
        )
        spec.toAndroidPath()
    } else {
        squareClipPath(rect)
    }

    val alphaInt = (alpha.coerceIn(0f, 1f) * 255).toInt()
    val native = drawContext.canvas.nativeCanvas

    if (dropShadow) {
        val shadowPath = AndroidPath(path)
        shadowPath.offset(0f, rect.height * 0.045f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color(0x472B2620).copy(alpha = 0.28f * alpha).toArgb()
        }
        native.drawPath(shadowPath, shadowPaint)
    }

    val saveCount = native.save()
    try {
        native.clipPath(path)
        if (bitmap != null && !bitmap.isRecycled) {
            val bounds = RectF()
            path.computeBounds(bounds, false)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = alphaInt
            }
            native.drawBitmap(
                bitmap,
                AndroidRect(0, 0, bitmap.width, bitmap.height),
                bounds,
                paint,
            )
        } else {
            val placeholder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = colors.primary.toArgb()
                this.alpha = (0.22f * alpha * 255).toInt().coerceIn(0, 255)
            }
            native.drawPath(path, placeholder)
        }
    } finally {
        native.restoreToCount(saveCount)
    }

    // 齿边 / 轮廓暖棕低透明描线（不用纯黑描边）。
    val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = maxOf(1.2f, rect.width * 0.012f)
        color = colors.ink.toArgb()
        this.alpha = (0.28f * alpha).coerceIn(0f, 1f).let { (it * 255).toInt() }
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    native.drawPath(path, edgePaint)

    if (lockedRim != null && lockedRimWidthPx > 0f) {
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = lockedRimWidthPx
            color = lockedRim.toArgb()
            this.alpha = alphaInt
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        native.drawPath(path, rimPaint)
    }
}

/** Compose [Color] → Android ARGB int（PiecePainter 走 native Canvas 绘制）。 */
fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt().coerceIn(0, 255),
    (red * 255).toInt().coerceIn(0, 255),
    (green * 255).toInt().coerceIn(0, 255),
    (blue * 255).toInt().coerceIn(0, 255),
)
