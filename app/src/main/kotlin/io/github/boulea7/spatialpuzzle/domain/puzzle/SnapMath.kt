package io.github.boulea7.spatialpuzzle.domain.puzzle

import kotlin.math.round

/**
 * 吸附与坐标换算数学（SPEC §2.4）。纯函数、零 Android 依赖。
 *
 * 棋盘归一化坐标 `(u,v) ∈ [0,1]²`：格 `(r,c)` 中心为
 * `((c+0.5)/n, (r+0.5)/n)`（u 沿列、v 沿行）。面板拖拽与 MR 射线求交
 * 都先换算到同一 `(u,v)`，再走 [snapCell]，保证两种渲染共用判定。
 */
object SnapMath {

    /**
     * 把落点归一化坐标吸附到最近格。
     *
     * 连续格坐标 `gx = dropU*n - 0.5`、`gy = dropV*n - 0.5`；
     * 最近格 `c = round(gx)`、`r = round(gy)`；当
     * `(gx-c)² + (gy-r)² <= radiusCells²` 且 `r,c ∈ [0,n-1]` 时返回 [Cell]，
     * 否则 null。边界格保留向外的吸附带（半径判定先于越界过滤）。
     *
     * @param radiusCells 吸附半径（格宽倍数），默认 [PuzzleTuning.SNAP_RADIUS_CELLS] = 0.42。
     */
    fun snapCell(
        dropU: Double,
        dropV: Double,
        n: Int,
        radiusCells: Double = PuzzleTuning.SNAP_RADIUS_CELLS,
    ): Cell? {
        require(n > 0) { "gridN must be positive, was $n" }
        val gx = dropU * n - 0.5
        val gy = dropV * n - 0.5
        val c = round(gx).toInt()
        val r = round(gy).toInt()
        val dx = gx - c
        val dy = gy - r
        if (dx * dx + dy * dy > radiusCells * radiusCells) return null
        // 边界格允许向外 radius 的吸附带：半径命中后再做格索引范围过滤。
        if (r !in 0 until n || c !in 0 until n) return null
        return Cell(row = r, col = c)
    }

    /** 第 [col] 列格中心的归一化 u。 */
    fun cellCenterU(col: Int, n: Int): Double = (col + 0.5) / n

    /** 第 [row] 行格中心的归一化 v。 */
    fun cellCenterV(row: Int, n: Int): Double = (row + 0.5) / n

    /** 片的目标格是否等于候选格（吸附 ≠ 正确；只有对位才锁定）。 */
    fun isCorrect(piece: Piece, cell: Cell): Boolean =
        piece.targetRow == cell.row && piece.targetCol == cell.col

    /**
     * 世界点 [p] → 棋盘归一化 `(u,v)`：
     * `u = dot(P-C, right)/widthM + 0.5`，`v = dot(P-C, up)/heightM + 0.5`。
     */
    fun frameToNormalized(p: Vec3, frame: BoardFrame): Pair<Double, Double> {
        val dx = p.x - frame.center.x
        val dy = p.y - frame.center.y
        val dz = p.z - frame.center.z
        val u = dot(dx, dy, dz, frame.right) / frame.widthM + 0.5
        val v = dot(dx, dy, dz, frame.up) / frame.heightM + 0.5
        return u to v
    }

    /**
     * 棋盘归一化 `(u,v)` → 棋盘平面上的世界点（[BoardFrame] 正交基）。
     * 往返 [frameToNormalized] 误差应 < 1e-6（正交基）。
     */
    fun normalizedToFrame(u: Double, v: Double, frame: BoardFrame): Vec3 {
        val du = (u - 0.5) * frame.widthM
        val dv = (v - 0.5) * frame.heightM
        return Vec3(
            x = frame.center.x + frame.right.x * du + frame.up.x * dv,
            y = frame.center.y + frame.right.y * du + frame.up.y * dv,
            z = frame.center.z + frame.right.z * du + frame.up.z * dv,
        )
    }

    private fun dot(dx: Double, dy: Double, dz: Double, v: Vec3): Double =
        dx * v.x + dy * v.y + dz * v.z
}
