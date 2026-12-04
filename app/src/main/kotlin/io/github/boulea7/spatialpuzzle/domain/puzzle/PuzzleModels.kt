package io.github.boulea7.spatialpuzzle.domain.puzzle

/**
 * SpatialPuzzle 领域模型（SPEC §2.2/§2.3/§8.3）。
 *
 * 本包是纯 Kotlin 领域层：零 Android import，只允许 `kotlin.math`、
 * `java.util` 与 `java.lang.System`；时钟与随机源注入，JVM 可测。
 * UI（Compose / MR Stage）只发 [PuzzleIntent]、收集 [PuzzleState]，
 * 不持有第二份对局状态。
 */

/** 对局相位（SPEC §2.3）：READY → PLAYING ⇄ PAUSED → COMPLETED。 */
enum class Phase { READY, PLAYING, PAUSED, COMPLETED }

/** 棋盘格坐标：[row] 行（v 方向）、[col] 列（u 方向），均从 0 起。 */
data class Cell(val row: Int, val col: Int)

/**
 * 单片的位置形态：
 * - [Tray]：面板托盘槽位（面板模式初始/未上板）；
 * - [Board]：已吸附到棋盘某格（可能正确也可能错误）；
 * - [Scatter]：MR 房间模式中散在真实平面上的世界位姿（米）。
 */
sealed class Placement {
    data class Tray(val slot: Int) : Placement()
    data class Board(val row: Int, val col: Int) : Placement()
    data class Scatter(val pose: ScatterPose) : Placement()
}

/** 三维向量（米）。 */
data class Vec3(val x: Double, val y: Double, val z: Double)

/** MR 散片位姿：平面上的位置、平面法向与绕法向的朝向角（弧度）。 */
data class ScatterPose(val position: Vec3, val normal: Vec3, val yawRad: Double)

/**
 * 棋盘平面坐标系（SPEC §2.4）：中心 [center] 与正交基 [right]/[up]/[normal]，
 * 棋盘边长 [widthM]/[heightM]（米）。面板模式不使用，MR 模式由平面跟踪结果构造。
 */
data class BoardFrame(
    val center: Vec3,
    val right: Vec3,
    val up: Vec3,
    val normal: Vec3,
    val widthM: Double,
    val heightM: Double,
)

/** 齿边样式：[JIGSAW] 经典齿边（视觉/几何层），[SQUARE] 经典方片；状态机只认格位。 */
enum class EdgeStyle { JIGSAW, SQUARE }

/** 对局配置：图片键（`builtin:<id>` 或 `user:<imageId>`）、网格 n、种子、齿边样式。 */
data class PuzzleConfig(
    val imageKey: String,
    val gridN: Int,
    val seed: Long,
    val edgeStyle: EdgeStyle = EdgeStyle.JIGSAW,
)

/**
 * 拼图片。[targetRow]/[targetCol] 是该片唯一目标格；
 * [target] 派生目标 [Cell]；[locked] 派生锁定状态——
 * 仅当 placement 为 [Placement.Board] 且格位等于目标时锁定（单调，不可撤销）。
 */
data class Piece(
    val id: String,
    val targetRow: Int,
    val targetCol: Int,
    val placement: Placement,
) {
    val target: Cell get() = Cell(targetRow, targetCol)

    val locked: Boolean
        get() = placement is Placement.Board &&
            placement.row == targetRow &&
            placement.col == targetCol
}

/** 撤销栈条目：把 [pieceId] 的 placement 恢复为 [previous]。 */
data class UndoEntry(val pieceId: String, val previous: Placement)

/** 提示标记：高亮 [pieceId] 的目标格 [target]，[expiresAtMs] 为过期时间戳。 */
data class HintMark(val pieceId: String, val target: Cell, val expiresAtMs: Long)

/**
 * 对局完整状态（reducer 的唯一状态）。
 *
 * 计时采用「已结算活跃时长 [elapsedActiveMs] + 当前 RUNNING 区间锚点
 * [startedAtMs]」模型（SPEC §7.3）：Pause 时把当前区间结算进
 * [elapsedActiveMs] 并记 [pausedAtEpochMs]；Resume 把 [startedAtMs]
 * 重置为恢复时刻，暂停缺口永不计入。
 *
 * [grabbedPieceId]/[grabPreviousPlacement]/[dragU]/[dragV] 是拖拽瞬时态，
 * 不进入 WP4 存档（SPEC §7.2：存档只含持久对局状态）。
 */
data class PuzzleState(
    val config: PuzzleConfig,
    val phase: Phase,
    val pieces: List<Piece>,
    /** 托盘顺序（pieceId 列表）；槽位号即其在该列表中的下标。 */
    val trayOrder: List<String>,
    val elapsedActiveMs: Long = 0L,
    val startedAtMs: Long? = null,
    val pausedAtEpochMs: Long? = null,
    val moves: Int = 0,
    val hintsUsed: Int = 0,
    val undoStack: List<UndoEntry> = emptyList(),
    val hint: HintMark? = null,
    val grabbedPieceId: String? = null,
    val grabPreviousPlacement: Placement? = null,
    val dragU: Double? = null,
    val dragV: Double? = null,
) {
    /** 当前已锁定片数（不变量：COMPLETED 当且仅当 == config.gridN²）。 */
    val lockedCount: Int get() = pieces.count { it.locked }

    fun pieceById(id: String): Piece? = pieces.firstOrNull { it.id == id }
}
