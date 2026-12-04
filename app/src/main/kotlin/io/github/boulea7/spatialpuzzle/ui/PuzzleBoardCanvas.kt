package io.github.boulea7.spatialpuzzle.ui

import android.os.SystemClock
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.domain.puzzle.JigsawEdgeTable
import io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleReduceMotion
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import kotlin.math.roundToInt

/**
 * 键盘光标高亮（由 PuzzleSurface 的两阶段键盘状态计算）。
 * [rect] 是要画焦点环的矩形（当前选中片所在槽/格，或放置阶段的目标格）；
 * [armed]=true 表示已抓起、正在选放置格。
 */
data class KeyboardCursorHighlight(val rect: FloatRect, val armed: Boolean)

/**
 * W1 唯一棋盘 Canvas（WP7）：ghost 源图、格线、吸附候选、Hint 脉冲、
 * 齿边/方片切片、锁定金边、拖拽放大置顶与自定义 touch-slop 拖拽。
 *
 * 所有对局状态来自 [state]（PuzzleController 唯一 StateFlow）；本组件不持有
 * 第二份对局状态，只持有纯视觉动画时钟。指针手势在越过 slop 后才发 Grab，
 * 纯点击只回调 [onTapPiece]（不产生 Grab→Release 周期、不计步）。
 */
@Composable
fun PuzzleBoardCanvas(
    layout: DeskLayout,
    state: PuzzleUiState,
    slices: List<android.graphics.Bitmap>?,
    sourceBitmap: android.graphics.Bitmap?,
    keyboardCursor: KeyboardCursorHighlight?,
    screenshotSettled: Boolean,
    modifier: Modifier = Modifier,
    onGrabPiece: (String) -> Unit,
    onDragPiece: (String, Float, Float) -> Unit,
    onReleasePiece: (String, Float, Float) -> Unit,
    onCancelDrag: () -> Unit,
    onTapPiece: (String) -> Unit = {},
) {
    val colors = LocalPuzzleColors.current
    val reduceMotion = LocalPuzzleReduceMotion.current || screenshotSettled
    val game = state.game
    val n = game?.config?.gridN ?: state.settings.lastGridN
    val edgeStyle: EdgeStyle = game?.config?.edgeStyle ?: state.settings.edgeStyle
    val seed = game?.config?.seed ?: 0L
    val edgeTable = remember(n, seed) { JigsawEdgeTable(n, seed) }

    // 有限锁定反馈：记录最近新锁定片与时刻（纯视觉；状态以 controller 为准）。
    val seenLocked = remember { mutableSetOf<String>() }
    val latestLock = remember { arrayOfNulls<Any>(2) } // [pieceId:String, atMs:Long]
    androidx.compose.runtime.LaunchedEffect(game?.lockedCount) {
        val g = game ?: return@LaunchedEffect
        g.pieces.filter { it.locked && seenLocked.add(it.id) }.maxByOrNull { it.targetRow * n + it.targetCol }
            ?.let { latestLock[0] = it.id; latestLock[1] = SystemClock.uptimeMillis() }
    }

    // 脉冲相位（Hint 橙脉冲 / 锁定金边呼吸 / 拖拽候选高亮）。截图确定性帧
    // （screenshotSettled）不创建常驻 InfiniteTransition：Robolectric 暂停 Looper
    // 的 idle() 会持续泵帧，无限动画会让商店截图捕获长时间空转；静态 0.5 与
    // drawHintMark(staticOnly) 的确定性帧一致。生产路径（screenshotSettled=false）
    // 行为不变。
    val pulse: Float = if (screenshotSettled) {
        0.5f
    } else {
        val pulseTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "puzzle-pulse")
        val animatedPulse by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "pulse",
        )
        animatedPulse
    }

    val latestState by rememberUpdatedState(state)
    val latestGrab by rememberUpdatedState(onGrabPiece)
    val latestDrag by rememberUpdatedState(onDragPiece)
    val latestRelease by rememberUpdatedState(onReleasePiece)
    val latestCancel by rememberUpdatedState(onCancelDrag)
    val latestTap by rememberUpdatedState(onTapPiece)

    Canvas(
        modifier = modifier
            .pointerInput(layout) {
                // 纯点击（未越过 touch slop 即抬手）：命中片只回调 onTap，
                // 绝不发送 Grab / 不计步（任务契约：pure click never Grabs）。
                detectTapGestures { offset ->
                    val id = hitTestPiece(layout, offset.x, offset.y, latestState.game)
                    if (id != null) latestTap(id)
                }
            }
            .pointerInput(layout) {
                // 自定义拖拽：detectDragGestures 在越过系统 touch slop 后才
                // 回调 onDragStart —— 此刻才做 down 命中并发送 Grab + 反馈；
                // move 转棋盘归一化 Drag；up（onDragEnd）以最后位置 Release；
                // 取消（onDragCancel）发 CancelDrag。
                var activeId: String? = null
                var lastX = 0f
                var lastY = 0f
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val id = hitTestPiece(
                            layout,
                            startOffset.x,
                            startOffset.y,
                            latestState.game,
                        )
                        activeId = id
                        if (id != null) latestGrab(id)
                    },
                    onDragEnd = {
                        val id = activeId
                        if (id != null) {
                            val (u, v) = pointerToNormalized(layout, lastX, lastY)
                            latestRelease(id, u, v)
                        }
                        activeId = null
                    },
                    onDragCancel = {
                        if (activeId != null) latestCancel()
                        activeId = null
                    },
                    onDrag = { change, _ ->
                        val id = activeId ?: return@detectDragGestures
                        change.consume()
                        lastX = change.position.x
                        lastY = change.position.y
                        val (u, v) = pointerToNormalized(layout, lastX, lastY)
                        latestDrag(id, u, v)
                    },
                )
            },
    ) {
        val g = state.game
        drawDeskBackground(layout)
        drawBoardBase(layout, colors, sourceBitmap, state.settings.ghostOpacity)

        if (g != null) {
            val draggingId = g.grabbedPieceId
            val dragging = draggingId != null

            // 空托盘槽位底纹。
            drawEmptyTraySlots(layout, state, colors)

            // 棋盘上的片（含已锁定 / 错误吸附）。
            for (piece in g.pieces) {
                if (piece.id == draggingId) continue
                val placement = piece.placement
                if (placement is io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Board) {
                    val rect = boardCellRect(layout, placement.row, placement.col)
                    val isLatestLock = latestLock[0] == piece.id
                    val popScale = lockPopScale(
                        lockAtMs = latestLock[1] as? Long,
                        nowMs = SystemClock.uptimeMillis(),
                        reduceMotion = reduceMotion,
                        isLatest = isLatestLock,
                    )
                    val drawRect = scaleRectAroundCenter(rect, popScale)
                    val rim = if (piece.locked) colors.gold else null
                    val rimWidth = if (piece.locked) {
                        // 所有锁定片保留静态金边；最新锁定片额外播放一次有限
                        // 金色脉冲（900ms 衰减）；减动效 / 非最新片无脉冲。
                        val goldEnv = goldLockPulseEnvelope(
                            lockAtMs = latestLock[1] as? Long,
                            nowMs = SystemClock.uptimeMillis(),
                            reduceMotion = reduceMotion,
                            isLatest = isLatestLock,
                        )
                        layout.boardCellPx * (LOCK_RIM_BASE_RATIO + LOCK_RIM_PULSE_RATIO * goldEnv)
                    } else {
                        0f
                    }
                    drawPuzzlePiece(
                        bitmap = slices?.getOrNull(piece.targetRow * n + piece.targetCol),
                        rect = drawRect,
                        colors = colors,
                        edgeTable = edgeTable,
                        targetRow = piece.targetRow,
                        targetCol = piece.targetCol,
                        edgeStyle = edgeStyle,
                        alpha = if (dragging) 0.72f else 1f,
                        lockedRim = rim,
                        lockedRimWidthPx = rimWidth,
                    )
                }
            }

            // 托盘片。
            for (piece in g.pieces) {
                if (piece.id == draggingId) continue
                val placement = piece.placement
                if (placement is io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Tray) {
                    val rect = layout.traySlots.getOrNull(placement.slot) ?: continue
                    drawPuzzlePiece(
                        bitmap = slices?.getOrNull(piece.targetRow * n + piece.targetCol),
                        rect = rect,
                        colors = colors,
                        edgeTable = edgeTable,
                        targetRow = piece.targetRow,
                        targetCol = piece.targetCol,
                        edgeStyle = edgeStyle,
                        alpha = if (dragging) 0.72f else 1f,
                    )
                }
            }

            // 拖拽候选格高亮（指针归一化 → snapCell）。
            val draggedPiece = draggingId?.let { g.pieceById(it) }
            val pointerCandidate: Cell? = if (draggingId != null && g.dragU != null && g.dragV != null) {
                SnapMath.snapCell(g.dragU!!.toDouble(), g.dragV!!.toDouble(), n)
            } else null
            pointerCandidate?.let { cell ->
                val rect = boardCellRect(layout, cell.row, cell.col)
                val correct = draggedPiece != null &&
                    draggedPiece.targetRow == cell.row && draggedPiece.targetCol == cell.col
                drawCandidateHighlight(rect, correct, colors, pulse)
            }

            // Hint 橙脉冲标记（目标格 + 被提示片当前位置）。
            val hint = g.hint
            if (hint != null && state.hintRemainingMs > 0L && !screenshotSettled) {
                val targetRect = boardCellRect(layout, hint.target.row, hint.target.col)
                drawHintMark(targetRect, colors, pulse)
                g.pieceById(hint.pieceId)?.let { hinted ->
                    val hr = when (val p = hinted.placement) {
                        is io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Board ->
                            boardCellRect(layout, p.row, p.col)
                        is io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Tray ->
                            layout.traySlots.getOrNull(p.slot)
                        else -> null
                    }
                    hr?.let { drawHintMark(it, colors, pulse, thinner = true) }
                }
            } else if (hint != null && screenshotSettled) {
                // 截图确定性帧：静态橙色标记（无脉冲依赖）。
                drawHintMark(boardCellRect(layout, hint.target.row, hint.target.col), colors, pulse = 0.5f, staticOnly = true)
            }

            // 被拖拽片：放大到 boardCellPx*1.18 + 阴影 + 置顶。
            if (draggingId != null && draggedPiece != null) {
                val center = dragCenter(layout, g.dragU, g.dragV, keyboardCursor)
                val size = layout.boardCellPx * DRAG_SCALE
                val rect = FloatRect(center.x - size / 2f, center.y - size / 2f, center.x + size / 2f, center.y + size / 2f)
                drawPuzzlePiece(
                    bitmap = slices?.getOrNull(draggedPiece.targetRow * n + draggedPiece.targetCol),
                    rect = rect,
                    colors = colors,
                    edgeTable = edgeTable,
                    targetRow = draggedPiece.targetRow,
                    targetCol = draggedPiece.targetCol,
                    edgeStyle = edgeStyle,
                    alpha = 1f,
                    dropShadow = true,
                )
            }
        }

        // 键盘焦点环（最上层）。
        keyboardCursor?.let { kc ->
            drawKeyboardRing(kc.rect, colors, kc.armed)
        }
    }
}

/** 自定义手势说明：拖拽/点击由 Canvas 上两个 pointerInput 检测器承担
 *  （detectTapGestures 处理纯点击；detectDragGestures 在 touch slop 后
 *  才 onDragStart 发 Grab，见 Canvas modifier）。 */

private fun DrawScope.drawDeskBackground(layout: DeskLayout) {
    // Canvas 根已由 PuzzleDesk 铺暖纸底 + 打光渐变；这里只给棋盘/托盘区域一点桌面层次。
    drawRoundRect(
        color = Color(0x142B2620),
        topLeft = Offset(layout.boardRect.left + 4f, layout.boardRect.top + 7f),
        size = Size(layout.boardRect.width, layout.boardRect.height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(layout.boardCellPx * 0.08f, layout.boardCellPx * 0.08f),
    )
}

private fun DrawScope.drawBoardBase(
    layout: DeskLayout,
    colors: io.github.boulea7.spatialpuzzle.tokens.PuzzleColors,
    sourceBitmap: android.graphics.Bitmap?,
    ghostOpacity: Float,
) {
    val r = layout.boardCellPx * 0.07f
    val boardPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                layout.boardRect.left, layout.boardRect.top,
                layout.boardRect.right, layout.boardRect.bottom,
                androidx.compose.ui.geometry.CornerRadius(r, r),
            ),
        )
    }
    drawPath(boardPath, color = colors.board)

    // ghost 源图（alpha=设置透明度；0=关不画）+ 格线，裁剪在棋盘圆角内。
    if (ghostOpacity > 0f && sourceBitmap != null && !sourceBitmap.isRecycled) {
        clipPath(boardPath) {
            drawImage(
                image = sourceBitmap.asImageBitmap(),
                dstOffset = IntOffset(
                    layout.boardRect.left.roundToInt(),
                    layout.boardRect.top.roundToInt(),
                ),
                dstSize = IntSize(layout.boardRect.width.roundToInt(), layout.boardRect.height.roundToInt()),
                alpha = ghostOpacity.coerceIn(0f, 1f),
            )
            val gridColor = colors.ink.copy(alpha = 0.16f)
            val lineW = maxOf(1.5f, layout.boardCellPx * 0.012f)
            for (i in 1 until gridNFromLayout(layout)) {
                val p = layout.boardRect.left + i * layout.boardCellPx
                drawLine(gridColor, Offset(p, layout.boardRect.top), Offset(p, layout.boardRect.bottom), strokeWidth = lineW)
                val q = layout.boardRect.top + i * layout.boardCellPx
                drawLine(gridColor, Offset(layout.boardRect.left, q), Offset(layout.boardRect.right, q), strokeWidth = lineW)
            }
        }
    } else {
        val gridColor = colors.ink.copy(alpha = 0.16f)
        val lineW = maxOf(1.5f, layout.boardCellPx * 0.012f)
        for (i in 1 until gridNFromLayout(layout)) {
            val p = layout.boardRect.left + i * layout.boardCellPx
            drawLine(gridColor, Offset(p, layout.boardRect.top), Offset(p, layout.boardRect.bottom), strokeWidth = lineW)
            val q = layout.boardRect.top + i * layout.boardCellPx
            drawLine(gridColor, Offset(layout.boardRect.left, q), Offset(layout.boardRect.right, q), strokeWidth = lineW)
        }
    }
}

/** 从棋盘边长 / 格边长反推 n（布局契约 boardRect.width = n*boardCellPx）。 */
private fun gridNFromLayout(layout: DeskLayout): Int =
    (layout.boardRect.width / layout.boardCellPx).roundToInt().coerceAtLeast(1)

private fun DrawScope.drawEmptyTraySlots(
    layout: DeskLayout,
    g: PuzzleUiState,
    colors: io.github.boulea7.spatialpuzzle.tokens.PuzzleColors,
) {
    val occupiedSlots = g.game?.pieces
        ?.mapNotNull { (it.placement as? io.github.boulea7.spatialpuzzle.domain.puzzle.Placement.Tray)?.slot }
        ?.toSet() ?: emptySet()
    layout.traySlots.forEachIndexed { index, rect ->
        if (index in occupiedSlots) return@forEachIndexed
        val radius = rect.width * 0.16f
        drawRoundRect(
            color = colors.ink.copy(alpha = 0.05f),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
        )
        drawRoundRect(
            color = colors.glassBorder,
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            style = Stroke(width = 1.2f),
        )
    }
}

private fun DrawScope.drawCandidateHighlight(
    rect: FloatRect,
    correct: Boolean,
    colors: io.github.boulea7.spatialpuzzle.tokens.PuzzleColors,
    pulse: Float,
) {
    val w = rect.width
    val expand = w * 0.02f
    val expanded = FloatRect(rect.left - expand, rect.top - expand, rect.right + expand, rect.bottom + expand)
    val radius = w * 0.09f
    if (correct) {
        // 对位候选：LockGreen 粗描边 + 对勾角标（不仅靠颜色）。
        drawRoundRect(
            color = colors.lockGreen,
            topLeft = Offset(expanded.left, expanded.top),
            size = Size(expanded.width, expanded.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val badgeR = w * 0.17f
        val cx = rect.right - badgeR * 0.1f
        val cy = rect.top + badgeR * 0.1f
        drawCircle(colors.lockGreen, radius = badgeR, center = Offset(cx, cy))
        val check = Path().apply {
            moveTo(cx - badgeR * 0.45f, cy + badgeR * 0.02f)
            lineTo(cx - badgeR * 0.10f, cy + badgeR * 0.38f)
            lineTo(cx + badgeR * 0.48f, cy - badgeR * 0.34f)
        }
        drawPath(
            path = check,
            color = Color(0xFFF7F2E7),
            style = Stroke(width = w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    } else {
        // 错误候选：CandidateCyan 粗描边 + 四角括号（形状与绿色对勾角标区分）。
        drawRoundRect(
            color = colors.candidateCyan,
            topLeft = Offset(expanded.left, expanded.top),
            size = Size(expanded.width, expanded.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val bracket = w * 0.22f
        val bw = w * 0.05f
        val corners = listOf(
            Offset(rect.left, rect.top) to intArrayOf(1, 1),
            Offset(rect.right, rect.top) to intArrayOf(-1, 1),
            Offset(rect.left, rect.bottom) to intArrayOf(1, -1),
            Offset(rect.right, rect.bottom) to intArrayOf(-1, -1),
        )
        corners.forEach { (o, dir) ->
            val dx = dir[0].toFloat(); val dy = dir[1].toFloat()
            drawLine(
                colors.candidateCyan,
                Offset(o.x + dx * bracket, o.y), Offset(o.x, o.y),
                strokeWidth = bw, cap = StrokeCap.Round,
            )
            drawLine(
                colors.candidateCyan,
                Offset(o.x, o.y), Offset(o.x, o.y + dy * bracket),
                strokeWidth = bw, cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawHintMark(
    rect: FloatRect,
    colors: io.github.boulea7.spatialpuzzle.tokens.PuzzleColors,
    pulse: Float,
    thinner: Boolean = false,
    staticOnly: Boolean = false,
) {
    val w = rect.width
    val alpha = if (staticOnly) 0.95f else 0.55f + 0.45f * pulse
    val strokeW = if (thinner) w * 0.035f else w * 0.06f
    drawRoundRect(
        color = colors.hintOrange.copy(alpha = alpha),
        topLeft = Offset(rect.left - w * 0.03f, rect.top - w * 0.03f),
        size = Size(rect.width + w * 0.06f, rect.height + w * 0.06f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f, w * 0.10f),
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawKeyboardRing(
    rect: FloatRect,
    colors: io.github.boulea7.spatialpuzzle.tokens.PuzzleColors,
    armed: Boolean,
) {
    val w = maxOf(3f, rect.width * 0.035f)
    drawRoundRect(
        color = if (armed) colors.gold else colors.primary,
        topLeft = Offset(rect.left - 3f, rect.top - 3f),
        size = Size(rect.width + 6f, rect.height + 6f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(rect.width * 0.10f, rect.width * 0.10f),
        style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** 拖拽片中心：优先状态里的归一化拖拽坐标；键盘两阶段（无 Drag）回退到键盘光标中心。 */
private fun dragCenter(
    layout: DeskLayout,
    dragU: Double?,
    dragV: Double?,
    keyboardCursor: KeyboardCursorHighlight?,
): Offset {
    if (dragU != null && dragV != null) {
        return Offset(
            layout.boardRect.left + dragU.toFloat() * layout.boardRect.width,
            layout.boardRect.top + dragV.toFloat() * layout.boardRect.height,
        )
    }
    val r = keyboardCursor?.rect
    return if (r != null) Offset(r.centerX(), r.centerY())
    else Offset(layout.boardRect.centerX(), layout.boardRect.centerY())
}

private fun FloatRect.centerX(): Float = (left + right) / 2f
private fun FloatRect.centerY(): Float = (top + bottom) / 2f
private fun DeskLayout.centerX(): Float = boardRect.centerX()
private fun DeskLayout.centerY(): Float = boardRect.centerY()

/**
 * 锁定 180ms 弹簧缩放包络：t∈[0,180ms] 给出从 1 轻微过冲再回 1 的 scale；
 * reduceMotion 时返回 1（80ms 线性归位由调用方的静态金边表达，无脉冲）。
 */
internal fun lockPopScale(lockAtMs: Long?, nowMs: Long, reduceMotion: Boolean, isLatest: Boolean): Float {
    if (reduceMotion || !isLatest || lockAtMs == null) return 1f
    val elapsed = nowMs - lockAtMs
    if (elapsed < 0L || elapsed > LOCK_POP_MS) return 1f
    val t = elapsed.toFloat() / LOCK_POP_MS
    // 半波正弦过冲：t=0→1，中段最大 ~1.06，t=1→1。
    return 1f + LOCK_POP_OVERSHOOT * kotlin.math.sin(Math.PI * t).toFloat()
}

/**
 * 新锁定片的有限金边脉冲包络：[GOLD_PULSE_MS] 内从 1 线性衰减到 0；
 * reduceMotion、非最新锁定片或超时后返回 0（金边保持静态基础宽度，无脉冲）。
 */
internal fun goldLockPulseEnvelope(
    lockAtMs: Long?,
    nowMs: Long,
    reduceMotion: Boolean,
    isLatest: Boolean,
): Float {
    if (reduceMotion || !isLatest || lockAtMs == null) return 0f
    val elapsed = nowMs - lockAtMs
    if (elapsed < 0L || elapsed > GOLD_PULSE_MS) return 0f
    return 1f - elapsed.toFloat() / GOLD_PULSE_MS
}

private fun scaleRectAroundCenter(rect: FloatRect, scale: Float): FloatRect {
    if (scale == 1f) return rect
    val cx = (rect.left + rect.right) / 2f
    val cy = (rect.top + rect.bottom) / 2f
    val hw = rect.width / 2f * scale
    val hh = rect.height / 2f * scale
    return FloatRect(cx - hw, cy - hh, cx + hw, cy + hh)
}

private const val DRAG_SCALE = 1.18f
private const val LOCK_POP_MS = 180L
private const val LOCK_POP_OVERSHOOT = 0.06f
private const val LOCK_RIM_BASE_RATIO = 0.026f
private const val LOCK_RIM_PULSE_RATIO = 0.022f
private const val GOLD_PULSE_MS: Long = 900L
