package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlin.math.min

/**
 * SpatialPuzzle 原创品牌图形（WP1 骨架内的 Canvas 版本；商店/R1001 位图由
 * `tools/make_icon.py` 用 Pillow 生成同一套「暖纸底 + 拼图蓝齿片 + 松绿对位角标
 * + 完成金」语言）。不使用任何第三方图标包或 IP 形象。
 *
 * 图形构成（与 make_icon.py 同源）：
 * 1. 暖纸底上的拼图蓝齿片（主体圆角矩形 + 顶部齿钮 + 右侧齿槽）；
 * 2. 右上角松绿对位角标 + 暖纸对勾（正确格语义，不仅靠颜色）；
 * 3. 左下完成金小点；
 * 4. 半透明棕投影（[PuzzleTokens.PieceShadow]），无纯黑描边。
 */
@Composable
fun BrandPuzzleMark(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        drawBrandPuzzleMark(this)
    }
}

/**
 * 占位卡中的「棋盘预览」：3×3 棋盘底 + 格线 + 若干蓝色待拼齿片 + 一块松绿
 * 已锁定片（带对勾角标）+ 完成金高光。WP6 的真实 [PuzzleSurface] 会替换为
 * 位图切片与完整拖拽；这里只做品牌化骨架视觉，保证截图与首屏不空。
 */
@Composable
fun PuzzleBoardPreview(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawBoardPreview(this)
    }
}

private fun drawBrandPuzzleMark(draw: DrawScope) = with(draw) {
    val w = size.width
    val h = size.height
    val u = min(w, h)

    // 柔和暖棕投影（齿片整体下移 3%）。
    drawRoundRect(
        color = PuzzleTokens.PieceShadow,
        topLeft = Offset(u * 0.13f, u * 0.24f + u * 0.035f),
        size = Size(u * 0.66f, u * 0.60f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.12f, u * 0.12f),
    )

    // 齿片主体（拼图蓝）。
    val bodyLeft = u * 0.12f
    val bodyTop = u * 0.26f
    val bodyW = u * 0.62f
    val bodyH = u * 0.58f
    val radius = u * 0.11f
    drawRoundRect(
        color = PuzzleTokens.PuzzleBlue,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
    )
    // 顶部齿钮（与主体同色圆，压在顶边上形成 tab）。
    drawCircle(
        color = PuzzleTokens.PuzzleBlue,
        radius = u * 0.135f,
        center = Offset(bodyLeft + bodyW * 0.42f, bodyTop),
    )
    // 右侧齿槽：用底色圆在右边缘「咬」出 blank（品牌标记位于暖纸底上）。
    drawCircle(
        color = PuzzleTokens.Paper,
        radius = u * 0.115f,
        center = Offset(bodyLeft + bodyW, bodyTop + bodyH * 0.52f),
    )
    // 齿片上的暖纸高光（左上柔光，真实打光感）。
    drawRoundRect(
        color = Color(0x2EFFFFFF),
        topLeft = Offset(bodyLeft + u * 0.06f, bodyTop + u * 0.05f),
        size = Size(bodyW * 0.55f, u * 0.10f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.05f, u * 0.05f),
    )

    // 松绿对位角标（右上）。
    val badge = u * 0.30f
    val badgeLeft = u * 0.66f
    val badgeTop = u * 0.05f
    drawRoundRect(
        color = PuzzleTokens.PineGreen,
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(badge, badge),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.08f, u * 0.08f),
    )
    // 对勾（暖纸色路径，线宽随尺寸）。
    val check = Path().apply {
        val x0 = badgeLeft + badge * 0.20f
        val y0 = badgeTop + badge * 0.52f
        moveTo(x0, y0)
        lineTo(badgeLeft + badge * 0.42f, badgeTop + badge * 0.72f)
        lineTo(badgeLeft + badge * 0.82f, badgeTop + badge * 0.28f)
    }
    drawPath(
        path = check,
        color = PuzzleTokens.Paper,
        style = Stroke(width = u * 0.055f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round),
    )

    // 完成金小点（左下）。
    drawCircle(
        color = PuzzleTokens.CompleteGold,
        radius = u * 0.075f,
        center = Offset(u * 0.17f, u * 0.88f),
    )
}

private fun drawBoardPreview(draw: DrawScope) = with(draw) {
    val w = size.width
    val h = size.height
    val board = min(w, h)
    val left = (w - board) / 2f
    val top = (h - board) / 2f
    val cell = board / 3f

    // 棋盘底（暖棋盘色 + 圆角 + 暖棕投影）。
    drawRoundRect(
        color = PuzzleTokens.PieceShadow,
        topLeft = Offset(left + 3f, top + 5f),
        size = Size(board, board),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(board * 0.04f, board * 0.04f),
    )
    drawRoundRect(
        color = PuzzleTokens.Board,
        topLeft = Offset(left, top),
        size = Size(board, board),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(board * 0.04f, board * 0.04f),
    )

    // 3×3 格线（暖棕低透明）。
    val gridColor = PuzzleTokens.Ink.copy(alpha = 0.18f)
    for (i in 1..2) {
        val p = i * cell
        drawLine(gridColor, Offset(left + p, top), Offset(left + p, top + board), strokeWidth = 2f)
        drawLine(gridColor, Offset(left, top + p), Offset(left + board, top + p), strokeWidth = 2f)
    }

    // 蓝色待拼齿片：(0,0) 顶部齿与 (2,2) 底部齿两个示意片；片体在格内留边，
    // 齿钮不越出棋盘（与 tools/make_icon.py 的 detail 品牌帧同源几何）。
    val inset = cell * 0.14f
    val pieceSize = cell * 0.72f
    drawPreviewPiece(left + inset, top + inset, pieceSize, PuzzleTokens.PuzzleBlue, tabTop = true)
    drawPreviewPiece(
        left + cell * 2f + inset,
        top + cell * 2f + inset,
        pieceSize,
        PuzzleTokens.PuzzleBlue,
        tabTop = false,
    )

    // 松绿已锁定片：中心格 (1,1)，带金粗描边与对勾。
    val lockedLeft = left + cell + inset
    val lockedTop = top + cell + inset
    val lockedSize = pieceSize
    drawRoundRect(
        color = PuzzleTokens.PineGreen,
        topLeft = Offset(lockedLeft, lockedTop),
        size = Size(lockedSize, lockedSize),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.10f, cell * 0.10f),
    )
    drawRoundRect(
        color = PuzzleTokens.CompleteGold,
        topLeft = Offset(lockedLeft - 3f, lockedTop - 3f),
        size = Size(lockedSize + 6f, lockedSize + 6f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.12f, cell * 0.12f),
        style = Stroke(width = 5f),
    )
    val check = Path().apply {
        moveTo(lockedLeft + lockedSize * 0.24f, lockedTop + lockedSize * 0.52f)
        lineTo(lockedLeft + lockedSize * 0.44f, lockedTop + lockedSize * 0.72f)
        lineTo(lockedLeft + lockedSize * 0.78f, lockedTop + lockedSize * 0.30f)
    }
    drawPath(
        path = check,
        color = PuzzleTokens.Paper,
        style = Stroke(width = cell * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round),
    )

    // 完成金高光点（右上格内）。
    drawCircle(PuzzleTokens.CompleteGold, radius = cell * 0.07f, center = Offset(left + cell * 2.72f, top + cell * 0.28f))
}

private fun DrawScope.drawPreviewPiece(
    left: Float,
    top: Float,
    size: Float,
    color: Color,
    tabTop: Boolean,
) {
    val radius = size * 0.14f
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(size, size),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
    )
    val tabRadius = size * 0.17f
    if (tabTop) {
        drawCircle(color, radius = tabRadius, center = Offset(left + size * 0.42f, top))
    } else {
        drawCircle(color, radius = tabRadius, center = Offset(left + size * 0.58f, top + size))
    }
    drawRoundRect(
        color = Color(0x2EFFFFFF),
        topLeft = Offset(left + size * 0.10f, top + size * 0.08f),
        size = Size(size * 0.5f, size * 0.10f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size * 0.05f, size * 0.05f),
    )
}
