package io.github.boulea7.spatialpuzzle.domain.puzzle

import java.util.Random

/**
 * 齿边表与纯命令齿形路径规格（SPEC §2.2「齿边」）。
 *
 * 状态机与吸附只认网格格位，齿边是视觉/命中形状层：本类用对局种子
 * `Random(seed)` 按固定边序为**每条内部网格边**生成一个布尔，
 * 共享该边的两片方向互补（一片 [EdgeKind.TAB]，邻片必 [EdgeKind.BLANK]）；
 * 棋盘外边界全部 [EdgeKind.STRAIGHT]。同种子稳定、异种子统计上不同。
 *
 * [buildJigsawPathSpec] 产出与 Android 无关的命令列表（[PathCmd]），
 * WP7 的 `PiecePainter` 只做 `Path` 命令映射，因此齿形几何可在 JVM 全测。
 */
class JigsawEdgeTable(val n: Int, val seed: Long) {

    init {
        require(n >= 1) { "gridN must be >= 1, was $n" }
    }

    /**
     * 内部横边 `hEdge[r][c]`（r ∈ 0..n-2）：格 `(r,c)` 的**底边**齿向，
     * 同时是格 `(r+1,c)` 顶边的互补边。true = 上片底边 TAB（凸向下片）。
     */
    private val hEdge: Array<BooleanArray> = Array(n - 1) { BooleanArray(n) }

    /**
     * 内部竖边 `vEdge[r][c]`（c ∈ 0..n-2）：格 `(r,c)` 的**右边**齿向，
     * 同时是格 `(r,c+1)` 左边的互补边。true = 左片右边 TAB（凸向右片）。
     */
    private val vEdge: Array<BooleanArray> = Array(n) { BooleanArray(n - 1) }

    init {
        // 固定边序消耗随机流：先全部内部横边（r 外层、c 内层），
        // 再全部内部竖边（r 外层、c 内层）。顺序即种子契约，不得调整。
        val rng = Random(seed)
        for (r in 0 until n - 1) {
            for (c in 0 until n) {
                hEdge[r][c] = rng.nextBoolean()
            }
        }
        for (r in 0 until n) {
            for (c in 0 until n - 1) {
                vEdge[r][c] = rng.nextBoolean()
            }
        }
    }

    /** 取格 `(row,col)` 指定 [side] 的齿向；越界/外边界返回 [EdgeKind.STRAIGHT]。 */
    fun edge(row: Int, col: Int, side: Side): EdgeKind {
        require(row in 0 until n && col in 0 until n) {
            "cell ($row,$col) out of grid $n×$n"
        }
        return when (side) {
            Side.TOP ->
                if (row == 0) EdgeKind.STRAIGHT
                else kindOf(hEdge[row - 1][col], tabIsThisSide = false)
            Side.BOTTOM ->
                if (row == n - 1) EdgeKind.STRAIGHT
                else kindOf(hEdge[row][col], tabIsThisSide = true)
            Side.LEFT ->
                if (col == 0) EdgeKind.STRAIGHT
                else kindOf(vEdge[row][col - 1], tabIsThisSide = false)
            Side.RIGHT ->
                if (col == n - 1) EdgeKind.STRAIGHT
                else kindOf(vEdge[row][col], tabIsThisSide = true)
        }
    }

    /**
     * 共享边布尔 `tabOnFirstSide` 表示「遍历顺序中的第一片」（横边的上片、
     * 竖边的左片）是否为 TAB。当前查询侧是第一片时直接映射；
     * 是第二片（顶/左）时取互补。
     */
    private fun kindOf(tabOnFirstSide: Boolean, tabIsThisSide: Boolean): EdgeKind =
        if (tabIsThisSide) {
            if (tabOnFirstSide) EdgeKind.TAB else EdgeKind.BLANK
        } else {
            if (tabOnFirstSide) EdgeKind.BLANK else EdgeKind.TAB
        }

    /** 齿形尺寸（像素）：齿深 = 片边长 × 0.18，齿宽 = 片边长 × 0.28（SPEC §2.2）。 */
    fun metrics(cellSizePx: Float): JigsawMetrics {
        require(cellSizePx > 0f) { "cellSizePx must be positive, was $cellSizePx" }
        return JigsawMetrics(
            depth = cellSizePx * PuzzleTuning.JIGSAW_DEPTH_RATIO,
            tabWidth = cellSizePx * PuzzleTuning.JIGSAW_TAB_WIDTH_RATIO,
        )
    }

    /** 便捷入口：按本表四侧齿向为格 `(row,col)` 构建纯命令轮廓规格。 */
    fun pathSpec(row: Int, col: Int, cell: FloatRect): JigsawPathSpec =
        buildJigsawPathSpec(
            cell = cell,
            edge = EdgeKind.STRAIGHT,
            sides = mapOf(
                Side.TOP to edge(row, col, Side.TOP),
                Side.RIGHT to edge(row, col, Side.RIGHT),
                Side.BOTTOM to edge(row, col, Side.BOTTOM),
                Side.LEFT to edge(row, col, Side.LEFT),
            ),
        )
}

/** 棋盘/拼图片的四条边。 */
enum class Side { TOP, BOTTOM, LEFT, RIGHT }

/** 边的齿形：[STRAIGHT] 直边（外边界）、[TAB] 凸齿、[BLANK] 凹槽。 */
enum class EdgeKind { STRAIGHT, TAB, BLANK }

/** 齿形几何尺寸（像素）。 */
data class JigsawMetrics(val depth: Float, val tabWidth: Float)

/** 轴对齐矩形（像素或任意 Float 单位）；齿形路径以其四边为基准。 */
data class FloatRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * 与渲染框架无关的路径命令（WP7 的 Android Path 构建器逐命令映射：
 * [MoveTo]→`moveTo`、[LineTo]→`lineTo`、[CubicTo]→`cubicTo`、[Close]→`close`）。
 */
sealed class PathCmd {
    data class MoveTo(val x: Float, val y: Float) : PathCmd()
    data class LineTo(val x: Float, val y: Float) : PathCmd()
    data class CubicTo(
        val x1: Float, val y1: Float,
        val x2: Float, val y2: Float,
        val x3: Float, val y3: Float,
    ) : PathCmd()
    data object Close : PathCmd()
}

/** 一条完整闭合轮廓的命令序列。 */
data class JigsawPathSpec(val commands: List<PathCmd>)

/**
 * 构建单个正方形片的闭合齿形轮廓（固定贝塞尔/折线参数，SPEC §2.2）。
 *
 * 按固定顺序 TOP → RIGHT → BOTTOM → LEFT 顺时针遍历（屏幕坐标 y 向下）。
 * 每侧齿向取 [sides] 中该 [Side] 的 [EdgeKind]；map 缺键时回退到 [edge]
 * （因此也可用 `buildJigsawPathSpec(cell, EdgeKind.TAB, emptyMap())`
 * 构造四边同齿的测试/特殊规格）。
 *
 * 齿形参数与 [JigsawEdgeTable.metrics] 同一比例：齿深 = 边长 × 0.18、
 * 齿宽 = 边长 × 0.28；[EdgeKind.TAB] 沿该边外法线凸出，[EdgeKind.BLANK]
 * 沿外法线反方向凹入——共享边两侧用同一轮廓、相反符号，几何互补。
 */
fun buildJigsawPathSpec(
    cell: FloatRect,
    edge: EdgeKind,
    sides: Map<Side, EdgeKind>,
): JigsawPathSpec {
    require(cell.width > 0f && cell.height > 0f) { "cell rect must have positive size: $cell" }
    val cmds = ArrayList<PathCmd>(24)

    // 每侧：起点 A、遍历切向 t、外法线 out（屏幕坐标）、边长 L。
    val top = SideGeom(
        a = P2(cell.left, cell.top),
        t = P2(1f, 0f),
        out = P2(0f, -1f),
        len = cell.width,
        kind = sides[Side.TOP] ?: edge,
    )
    val right = SideGeom(
        a = P2(cell.right, cell.top),
        t = P2(0f, 1f),
        out = P2(1f, 0f),
        len = cell.height,
        kind = sides[Side.RIGHT] ?: edge,
    )
    val bottom = SideGeom(
        a = P2(cell.right, cell.bottom),
        t = P2(-1f, 0f),
        out = P2(0f, 1f),
        len = cell.width,
        kind = sides[Side.BOTTOM] ?: edge,
    )
    val left = SideGeom(
        a = P2(cell.left, cell.bottom),
        t = P2(0f, -1f),
        out = P2(-1f, 0f),
        len = cell.height,
        kind = sides[Side.LEFT] ?: edge,
    )

    cmds += PathCmd.MoveTo(top.a.x, top.a.y)
    appendSide(top, cmds)
    appendSide(right, cmds)
    appendSide(bottom, cmds)
    appendSide(left, cmds)
    cmds += PathCmd.Close
    return JigsawPathSpec(cmds)
}

private data class P2(val x: Float, val y: Float) {
    operator fun plus(o: P2): P2 = P2(x + o.x, y + o.y)
    operator fun times(k: Float): P2 = P2(x * k, y * k)
}

private data class SideGeom(
    val a: P2,
    val t: P2,
    val out: P2,
    val len: Float,
    val kind: EdgeKind,
)

/** 追加一条边的轮廓命令（从该边起点到终点角；起点 MoveTo 由调用方发一次）。 */
private fun appendSide(side: SideGeom, cmds: MutableList<PathCmd>) {
    val a = side.a
    val t = side.t
    val out = side.out
    val len = side.len
    val b = a + t * len

    if (side.kind == EdgeKind.STRAIGHT) {
        cmds += PathCmd.LineTo(b.x, b.y)
        return
    }

    // TAB 沿外法线 +depth；BLANK 反向凹入 -depth。
    val sign = if (side.kind == EdgeKind.TAB) 1f else -1f
    val depth = len * PuzzleTuning.JIGSAW_DEPTH_RATIO
    val tabWidth = len * PuzzleTuning.JIGSAW_TAB_WIDTH_RATIO
    val mid = len / 2f

    fun at(s: Float, d: Float): P2 = a + t * s + out * (sign * d)

    val baseL = mid - tabWidth / 2f
    val baseR = mid + tabWidth / 2f
    val headL = mid - tabWidth * 0.18f
    val headR = mid + tabWidth * 0.18f

    // 沿边直线到齿根左点。
    cmds += PathCmd.LineTo(at(baseL, 0f).x, at(baseL, 0f).y)
    // 左颈 → 齿头左缘（固定三次贝塞尔控制参数）。
    val c1 = at(baseL + tabWidth * 0.06f, depth * 0.30f)
    val c2 = at(mid - tabWidth * 0.40f, depth * 0.95f)
    val e1 = at(headL, depth)
    cmds += PathCmd.CubicTo(c1.x, c1.y, c2.x, c2.y, e1.x, e1.y)
    // 齿头圆顶 → 齿头右缘。
    val hc1 = at(mid - tabWidth * 0.50f, depth * 1.00f)
    val hc2 = at(mid + tabWidth * 0.50f, depth * 1.00f)
    val e2 = at(headR, depth)
    cmds += PathCmd.CubicTo(hc1.x, hc1.y, hc2.x, hc2.y, e2.x, e2.y)
    // 齿头右缘 → 齿根右点。
    val nc1 = at(mid + tabWidth * 0.40f, depth * 0.95f)
    val nc2 = at(baseR - tabWidth * 0.06f, depth * 0.30f)
    val e3 = at(baseR, 0f)
    cmds += PathCmd.CubicTo(nc1.x, nc1.y, nc2.x, nc2.y, e3.x, e3.y)
    // 沿边直线到该侧终点角。
    cmds += PathCmd.LineTo(b.x, b.y)
}
