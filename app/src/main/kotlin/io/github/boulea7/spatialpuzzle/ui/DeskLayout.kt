package io.github.boulea7.spatialpuzzle.ui

import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * W1 对局台的纯 Float 像素布局（WP7，SPEC §5.1 表面清单、§5.3.4 窗口缩放）。
 *
 * 本文件零 Android import：[computeDeskLayout] 只吃 BoxWithConstraints 测得的
 * 边长像素与密度（`Density.density`，xhdpi=2），输出棋盘矩形、托盘矩形、
 * 每格像素边长与每个托盘槽位矩形；[hitTestPiece] / [pointerToNormalized]
 * 是同一坐标系下的命中与归一化换算，全部可在 JVM 单测中直接断言
 * （[DeskLayoutTest]）。
 *
 * 坐标约定：所有矩形都在 PuzzleSurface 的 Canvas 坐标系（左上原点、y 向下），
 * 与 `pointerInput` 收到的指针位置同一空间；[computeDeskLayout] 的输入是
 * 铺满整个 W1 窗口的 Surface 边长，函数内部为顶栏 / 底部控制条 / 窗口内边距
 * 预留铬件带（PuzzleDesk 的 TopBar / ControlBar 以 overlay 方式落在这些带内，
 * 不占用 Canvas 坐标原点）。
 *
 * 两种排布：
 * - [DeskLayoutMode.SIDE_RAIL]：宽窗（≥ [NARROW_WIDTH_DP]）棋盘正方形与右侧
 *   紧邻的 n×n 托盘网格（列数 = n，与棋盘同构）组成一个整体并在可用区域内
 *   水平居中，棋盘与托盘间距恒为 [GAP_DP]；1280×860dp @density2、n=4 时
 *   棋盘 640dp、托盘槽 110dp（4 列 × 4 行），n=5 时托盘槽约 104dp；
 * - [DeskLayoutMode.BOTTOM_WRAP]：960×640 最小宽等窄窗，托盘转到棋盘下方
 *   自动换行网格，控制条带始终在布局之外、可达。
 */
data class FloatRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun contains(x: Float, y: Float, slopPx: Float = 0f): Boolean =
        x >= left - slopPx && x <= right + slopPx &&
            y >= top - slopPx && y <= bottom + slopPx
}

/** 托盘排布模式。 */
enum class DeskLayoutMode { SIDE_RAIL, BOTTOM_WRAP }

/**
 * W1 对局台几何结果。
 *
 * @param boardRect 棋盘正方形（含格线区域），边长 = n × [boardCellPx]。
 * @param trayRect 托盘网格的外框（槽位居中其内）。
 * @param boardCellPx 棋盘单格边长（像素）；5×5 在默认窗下 ≥ 80dp。
 * @param traySlots 每个托盘槽位矩形，下标 = `Placement.Tray.slot`（0..trayCount-1）。
 * @param piecePx 托盘槽内切片缩略边长（像素），等于槽位边长。
 * @param mode 实际排布模式。
 */
data class DeskLayout(
    val boardRect: FloatRect,
    val trayRect: FloatRect,
    val boardCellPx: Float,
    val traySlots: List<FloatRect>,
    val piecePx: Float,
    val mode: DeskLayoutMode = DeskLayoutMode.SIDE_RAIL,
)

/** 棋盘格 (row,col) 在 [layout] 坐标系中的矩形。 */
fun boardCellRect(layout: DeskLayout, row: Int, col: Int): FloatRect {
    val cell = layout.boardCellPx
    val left = layout.boardRect.left + col * cell
    val top = layout.boardRect.top + row * cell
    return FloatRect(left, top, left + cell, top + cell)
}

/**
 * 计算 W1 对局台布局。纯函数、无 Android 依赖。
 *
 * @param wPx Surface 宽度像素（BoxWithConstraints `maxWidth.toPx()`）。
 * @param hPx Surface 高度像素。
 * @param density 像素 / dp 倍率（`LocalDensity.current.density`）。
 * @param n 网格边长（3/4/5）。
 * @param trayCount 托盘槽位数（面板模式恒为 n*n）。
 */
fun computeDeskLayout(
    wPx: Float,
    hPx: Float,
    density: Float,
    n: Int,
    trayCount: Int,
): DeskLayout {
    require(wPx > 0f && hPx > 0f) { "desk size must be positive: ${wPx}x$hPx" }
    require(density > 0f) { "density must be positive: $density" }
    require(n in 3..5) { "grid n must be 3..5, was $n" }
    require(trayCount > 0) { "trayCount must be positive, was $trayCount" }

    val d = density
    fun dp(value: Float): Float = value * d

    // 铬件 / 边距预留（dp）。与 PuzzleDesk 的 TopBar（60dp 控件 + 上下间距）、
    // ControlBar（60dp 控件 + 玻璃内边距）和 WindowPadding 对齐。
    val outerPad = dp(OUTER_PAD_DP)
    val topChrome = dp(TOP_CHROME_DP)
    val bottomChrome = dp(BOTTOM_CHROME_DP)
    val gap = dp(GAP_DP)
    val trayGap = dp(TRAY_GAP_DP)
    val trayPad = dp(TRAY_PAD_DP)
    val targetSlot = dp(TRAY_TARGET_SLOT_DP)
    val bottomTargetSlot = dp(BOTTOM_TARGET_SLOT_DP)
    val bottomBandMax = dp(BOTTOM_TRAY_BAND_MAX_DP)

    // 棋盘 + 托盘可用区域（全窗坐标）。
    val regionLeft = outerPad
    val regionTop = outerPad + topChrome
    val regionRight = wPx - outerPad
    val regionBottom = hPx - outerPad - bottomChrome
    val regionW = (regionRight - regionLeft).coerceAtLeast(1f)
    val regionH = (regionBottom - regionTop).coerceAtLeast(1f)

    val widthDp = wPx / d
    return if (widthDp >= NARROW_WIDTH_DP) {
        computeSideRail(
            regionLeft = regionLeft,
            regionTop = regionTop,
            regionRight = regionRight,
            regionBottom = regionBottom,
            regionW = regionW,
            regionH = regionH,
            n = n,
            trayCount = trayCount,
            gap = gap,
            trayGap = trayGap,
            trayPad = trayPad,
            targetSlot = targetSlot,
        )
    } else {
        computeBottomWrap(
            regionLeft = regionLeft,
            regionTop = regionTop,
            regionRight = regionRight,
            regionBottom = regionBottom,
            regionW = regionW,
            regionH = regionH,
            n = n,
            trayCount = trayCount,
            gap = gap,
            trayGap = trayGap,
            trayPad = trayPad,
            targetSlot = bottomTargetSlot,
            bandMaxPx = bottomBandMax,
        )
    }
}

/**
 * 宽窗：棋盘正方形 + 紧邻的托盘网格。托盘列数取 n（trayCount=n² 时形成与棋盘
 * 同构的 n×n 网格）；槽位先受目标 110dp 与托盘高度约束，再受「棋盘 + 间距 +
 * 托盘栏」总宽约束。棋盘取高度允许的最大正方形；棋盘与托盘作为一个整体在区域
 * 内水平居中，二者间距恒为 [gap]，消除旧版「棋盘居左、托盘远贴右缘、中间大片
 * 空当」的浪费。
 */
private fun computeSideRail(
    regionLeft: Float,
    regionTop: Float,
    regionRight: Float,
    regionBottom: Float,
    regionW: Float,
    regionH: Float,
    n: Int,
    trayCount: Int,
    gap: Float,
    trayGap: Float,
    trayPad: Float,
    targetSlot: Float,
): DeskLayout {
    val columns = sideTrayColumns(n, trayCount)
    val rows = ceil(trayCount / columns.toFloat()).toInt()

    fun railWidth(slot: Float): Float =
        columns * slot + (columns - 1) * trayGap + 2f * trayPad

    // 棋盘边长先取高度可用最大值（正方形）。
    var boardPx = regionH.coerceAtLeast(MIN_BOARD_PX)

    // 槽位：目标尺寸为上限；高度方向放得下 rows 行。
    val slotByHeight = (regionH - 2f * trayPad - (rows - 1) * trayGap) / rows
    var slot = minOf(targetSlot, slotByHeight).coerceAtLeast(MIN_SLOT_PX)

    // 宽度方向：棋盘右侧留给托盘栏 + 间距的宽度内放得下 columns 列。
    val railAvailableW = regionW - boardPx - gap
    val slotByWidth = (railAvailableW - 2f * trayPad - (columns - 1) * trayGap) / columns
    if (slotByWidth < slot) slot = slotByWidth.coerceAtLeast(MIN_SLOT_PX)
    var railW = railWidth(slot)

    // 极端窄宽兜底：最小槽位下集群仍超宽时，缩小棋盘保证整体在区域内。
    val minRailW = railWidth(MIN_SLOT_PX)
    if (boardPx + gap + minRailW > regionW) {
        boardPx = (regionW - gap - minRailW).coerceAtLeast(MIN_BOARD_PX)
        slot = MIN_SLOT_PX
        railW = minRailW
    }

    // 棋盘 + 间距 + 托盘栏组成的集群水平居中；棋盘垂直居中于区域高度。
    val clusterW = boardPx + gap + railW
    val clusterLeft = regionLeft + (regionW - clusterW) / 2f
    val boardLeft = clusterLeft
    val boardTop = regionTop + (regionH - boardPx) / 2f
    val boardRect = FloatRect(boardLeft, boardTop, boardLeft + boardPx, boardTop + boardPx)

    // 托盘紧贴棋盘右侧（间距 = gap），托盘外框占满区域高度供槽位垂直居中。
    val trayLeft = boardLeft + boardPx + gap
    val trayRect = FloatRect(trayLeft, regionTop, trayLeft + railW, regionBottom)

    val slots = gridSlots(
        trayRect = trayRect,
        count = trayCount,
        columns = columns,
        slot = slot,
        gap = trayGap,
        pad = trayPad,
    )
    return DeskLayout(
        boardRect = boardRect,
        trayRect = trayRect,
        boardCellPx = boardPx / n,
        traySlots = slots,
        piecePx = slot,
        mode = DeskLayoutMode.SIDE_RAIL,
    )
}

/**
 * 侧栏托盘列数：面板模式 [trayCount] = n² 时直接用 n 列（3×3→3、4×4→4、
 * 5×5→5），让托盘网格与棋盘同构、单片更大更可读；非方形计数退化为接近 sqrt
 * 的列数并钳在 [SIDE_TRAY_MIN_COLUMNS]..[SIDE_TRAY_MAX_COLUMNS]。
 */
fun sideTrayColumns(n: Int, trayCount: Int): Int {
    if (trayCount == n * n) return n.coerceIn(SIDE_TRAY_MIN_COLUMNS, SIDE_TRAY_MAX_COLUMNS)
    return ceil(sqrt(trayCount.toFloat())).toInt()
        .coerceIn(SIDE_TRAY_MIN_COLUMNS, SIDE_TRAY_MAX_COLUMNS)
}

/** 窄窗：托盘在棋盘下方按 sqrt(count) 列换行，棋盘在上、控制条带在更下方。 */
private fun computeBottomWrap(
    regionLeft: Float,
    regionTop: Float,
    regionRight: Float,
    regionBottom: Float,
    regionW: Float,
    regionH: Float,
    n: Int,
    trayCount: Int,
    gap: Float,
    trayGap: Float,
    trayPad: Float,
    targetSlot: Float,
    bandMaxPx: Float,
): DeskLayout {
    val columns = ceil(sqrt(trayCount.toFloat())).toInt().coerceIn(BOTTOM_MIN_COLUMNS, BOTTOM_MAX_COLUMNS)
    val rows = ceil(trayCount / columns.toFloat()).toInt()

    // 托盘带高度取区域高度的比例与绝对上限的较小值。
    val trayBandH = minOf(regionH * BOTTOM_TRAY_HEIGHT_RATIO, bandMaxPx).coerceAtLeast(MIN_SLOT_PX * rows)
    val slotByWidth = (regionW - 2f * trayPad - (columns - 1) * trayGap) / columns
    val slotByHeight = (trayBandH - 2f * trayPad - (rows - 1) * trayGap) / rows
    val slot = minOf(targetSlot, slotByWidth, slotByHeight).coerceAtLeast(MIN_SLOT_PX)

    val trayRect = FloatRect(
        left = regionLeft,
        top = regionBottom - trayBandH,
        right = regionRight,
        bottom = regionBottom,
    )
    val slots = gridSlots(
        trayRect = trayRect,
        count = trayCount,
        columns = columns,
        slot = slot,
        gap = trayGap,
        pad = trayPad,
    )

    val boardAreaBottom = trayRect.top - gap
    val boardPx = minOf(regionW, boardAreaBottom - regionTop).coerceAtLeast(MIN_BOARD_PX)
    val boardLeft = regionLeft + (regionW - boardPx) / 2f
    val boardTop = regionTop
    val boardRect = FloatRect(boardLeft, boardTop, boardLeft + boardPx, boardTop + boardPx)
    val boardCellPx = boardPx / n

    return DeskLayout(
        boardRect = boardRect,
        trayRect = trayRect,
        boardCellPx = boardCellPx,
        traySlots = slots,
        piecePx = slot,
        mode = DeskLayoutMode.BOTTOM_WRAP,
    )
}

/** 在 [trayRect] 内把 [count] 个槽位按 [columns] 列网格居中排布。 */
private fun gridSlots(
    trayRect: FloatRect,
    count: Int,
    columns: Int,
    slot: Float,
    gap: Float,
    pad: Float,
): List<FloatRect> {
    val rows = ceil(count / columns.toFloat()).toInt()
    val gridW = columns * slot + (columns - 1) * gap
    val gridH = rows * slot + (rows - 1) * gap
    val originX = trayRect.left + pad + ((trayRect.width - 2f * pad) - gridW) / 2f
    val originY = trayRect.top + pad + ((trayRect.height - 2f * pad) - gridH) / 2f
    return List(count) { index ->
        val r = index / columns
        val c = index % columns
        val left = originX + c * (slot + gap)
        val top = originY + r * (slot + gap)
        FloatRect(left, top, left + slot, top + slot)
    }
}

/**
 * 指针按下命中测试（WP7 拖拽入口）。优先级（任务契约）：
 * 1. 拖拽中（[PuzzleState.grabbedPieceId] 非空）直接返回被抓片；
 * 2. Board 上未锁定片（锁定片不响应）；
 * 3. Tray 槽位片。
 * 命中返回 pieceId，否则 null。
 */
fun hitTestPiece(layout: DeskLayout, x: Float, y: Float, state: PuzzleState?): String? {
    if (state == null) return null
    state.grabbedPieceId?.let { return it }

    val slop = maxOf(HIT_SLOP_PX, layout.boardCellPx * HIT_SLOP_RATIO)

    // Board 未锁片优先（棋盘格矩形 + 少量触摸容差）。
    for (piece in state.pieces) {
        if (piece.locked) continue
        val placement = piece.placement
        if (placement is Placement.Board) {
            val rect = boardCellRect(layout, placement.row, placement.col)
            if (rect.contains(x, y, slop)) return piece.id
        }
    }

    // Tray 槽位片（槽位号即 Placement.Tray.slot）。
    for (piece in state.pieces) {
        val placement = piece.placement
        if (placement is Placement.Tray) {
            val rect = layout.traySlots.getOrNull(placement.slot) ?: continue
            if (rect.contains(x, y, HIT_SLOP_PX)) return piece.id
        }
    }
    return null
}

/**
 * 指针像素 → 棋盘归一化坐标 `(u,v)`（u 沿列、v 沿行，∈[0,1] 为棋盘内；
 * 托盘/棋盘外可能越界，由 [io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath]
 * 的吸附半径判定）。与 [io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath]
 * 的格中心口径一致：格 (r,c) 中心 ≈ ((c+0.5)/n, (r+0.5)/n)。
 */
fun pointerToNormalized(layout: DeskLayout, x: Float, y: Float): Pair<Float, Float> {
    val u = (x - layout.boardRect.left) / layout.boardRect.width
    val v = (y - layout.boardRect.top) / layout.boardRect.height
    return u to v
}

/** 两点像素距离（测试/手势 slop 判定复用）。 */
fun pointerDistance(x1: Float, y1: Float, x2: Float, y2: Float): Float =
    hypot(x2 - x1, y2 - y1)

// ---- 布局常量（dp；纯函数测试以 density 折算像素） ----
const val OUTER_PAD_DP: Float = 20f
const val TOP_CHROME_DP: Float = 80f
const val BOTTOM_CHROME_DP: Float = 100f
const val GAP_DP: Float = 16f
const val TRAY_GAP_DP: Float = 12f
const val TRAY_PAD_DP: Float = 8f
const val TRAY_TARGET_SLOT_DP: Float = 110f
const val BOTTOM_TARGET_SLOT_DP: Float = 96f

/** 宽/窄窗分界（dp 宽）：低于此值托盘转底部 wrap。 */
const val NARROW_WIDTH_DP: Float = 1080f

/** 侧栏托盘列数钳制范围（面板模式实际取 n：3/4/5 列）。 */
const val SIDE_TRAY_MIN_COLUMNS: Int = 2
const val SIDE_TRAY_MAX_COLUMNS: Int = 5
const val BOTTOM_MIN_COLUMNS: Int = 2
const val BOTTOM_MAX_COLUMNS: Int = 6
const val BOTTOM_TRAY_HEIGHT_RATIO: Float = 0.5f
const val BOTTOM_TRAY_BAND_MAX_DP: Float = 240f

/** 极端尺寸下的最小槽位 / 棋盘像素兜底（避免除零与零面积）。 */
const val MIN_SLOT_PX: Float = 12f
const val MIN_BOARD_PX: Float = 64f

/** 命中容差：固定 6px 与格边长 3% 取大。 */
const val HIT_SLOP_PX: Float = 6f
const val HIT_SLOP_RATIO: Float = 0.03f
