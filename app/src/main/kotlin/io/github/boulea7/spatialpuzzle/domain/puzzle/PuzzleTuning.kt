package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * 拼图调参常量（SPEC §2.2/§2.4/§2.3/§7.1）。
 *
 * 真机调参只改这里并回写 SPEC；状态机与测试引用同一组常量，避免魔法数字漂移。
 */
object PuzzleTuning {
    /**
     * 格位吸附半径（格宽倍数，Double 数学常量）。0.42 留 0.08 间隙，
     * 防止相邻格争抢；边界点 gx=1.42 命中、gx=1.43 不命中由 SnapMathTest 钉死。
     */
    const val SNAP_RADIUS_CELLS: Double = 0.42

    /** 齿深 = 片边长 × 0.18（视觉/齿形几何，状态机不使用）。 */
    const val JIGSAW_DEPTH_RATIO: Float = 0.18f

    /** 齿宽 ≈ 片边长 × 0.28。 */
    const val JIGSAW_TAB_WIDTH_RATIO: Float = 0.28f

    /** 撤销栈上限（只存非锁定位置变化的前序 placement）。 */
    const val UNDO_LIMIT: Int = 50

    /** 提示高亮时长（毫秒）。 */
    const val HINT_DURATION_MS: Long = 3_000L

    /** MR 散片最小中心距 = 片宽 × 1.15（拒绝采样目标）。 */
    const val SCATTER_MIN_GAP_FACTOR: Double = 1.15

    /** 拒绝采样 200 次失败后放宽到的间距系数。 */
    const val RELAXED: Double = 1.05

    /** 散片拒绝采样最大尝试次数。 */
    const val MAX_ATTEMPTS: Int = 200

    /** 所有散点必须在棋盘中心 1.2 m 半径内。 */
    const val MAX_RADIUS_M: Double = 1.2

    /** 散片与棋盘矩形之间的最小间隙（米）。 */
    const val BOARD_GAP_M: Double = 0.02

    /** 散片环带距棋盘边的最小/最大距离（米）。 */
    const val BAND_MIN_M: Double = 0.08
    const val BAND_MAX_M: Double = 0.55

    /** MR 棋盘/面板沿法线抬升防 z-fighting（米）。 */
    const val POSE_LIFT_M: Double = 0.001

    /** 存档合并写延迟（毫秒）。 */
    const val SAVE_COALESCE_MS: Long = 500L

    /** UI 计时刷新 tick（毫秒）；状态机时间用时间戳，tick 只驱动重绘。 */
    const val TICK_MS: Long = 250L
}
