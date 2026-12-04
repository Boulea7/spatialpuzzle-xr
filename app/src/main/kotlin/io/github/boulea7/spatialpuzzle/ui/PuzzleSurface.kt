package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.domain.puzzle.Cell
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath
import kotlin.math.roundToInt

/**
 * W1 对局表面（WP7）：用 [BoxWithConstraints] 测得真实边长 → [computeDeskLayout]
 * 纯几何 → 单个 [PuzzleBoardCanvas] 绘制；叠加每片同 rect 的不可见 semantics Box
 * （描述含目标行列 / 当前位置 / 状态），并承载棋盘焦点与键盘两阶段抓取。
 *
 * 指针拖拽逻辑在 [PuzzleBoardCanvas] 内（touch slop 后才 Grab）；键盘在这里
 * 维护「选中片 → 光标格 → 放置」的本地相位，动作仍走控制器唯一意图通道。
 */
@Composable
fun PuzzleSurface(
    state: PuzzleUiState,
    artSource: PieceArtSource?,
    interactions: PuzzleDeskInteractions,
    screenshotSettled: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val strings = state.strings
    val game = state.game
    val n = game?.config?.gridN ?: state.settings.lastGridN
    val trayCount = n * n

    // ---- 键盘两阶段相位（纯 UI 本地状态；对局真相在 controller） ----
    var boardFocused by remember { mutableStateOf(false) }
    var kbPieceIndex by remember { mutableStateOf(0) }
    var kbArmedId by remember { mutableStateOf<String?>(null) }
    var kbCell by remember { mutableStateOf(Cell(0, 0)) }

    val unlockedPieces = remember(game?.pieces) {
        game?.pieces?.filter { !it.locked } ?: emptyList()
    }
    val safePieceIndex = kbPieceIndex.coerceIn(0, (unlockedPieces.size - 1).coerceAtLeast(0))

    LaunchedEffect(game?.config?.seed, n) {
        kbArmedId = null
        kbPieceIndex = 0
        kbCell = Cell(0, 0)
    }
    LaunchedEffect(game?.phase) {
        if (game?.phase != Phase.PLAYING) kbArmedId = null
    }

    fun moveKeyboardCursor(key: BoardKey) {
        if (kbArmedId != null) {
            val (dr, dc) = when (key) {
                BoardKey.DPAD_UP -> -1 to 0
                BoardKey.DPAD_DOWN -> 1 to 0
                BoardKey.DPAD_LEFT -> 0 to -1
                BoardKey.DPAD_RIGHT -> 0 to 1
                else -> 0 to 0
            }
            kbCell = Cell(
                row = (kbCell.row + dr).coerceIn(0, n - 1),
                col = (kbCell.col + dc).coerceIn(0, n - 1),
            )
        } else {
            val delta = when (key) {
                BoardKey.DPAD_LEFT -> -1
                BoardKey.DPAD_RIGHT -> 1
                BoardKey.DPAD_UP -> -n
                BoardKey.DPAD_DOWN -> n
                else -> 0
            }
            val maxIndex = (unlockedPieces.size - 1).coerceAtLeast(0)
            kbPieceIndex = (safePieceIndex + delta).coerceIn(0, maxIndex)
        }
    }

    fun keyboardSelectOrPlace() {
        val armed = kbArmedId
        if (armed == null) {
            val piece = unlockedPieces.getOrNull(safePieceIndex) ?: return
            kbArmedId = piece.id
            kbCell = piece.target
            interactions.onGrabPiece(piece.id)
        } else {
            val u = SnapMath.cellCenterU(kbCell.col, n).toFloat()
            val v = SnapMath.cellCenterV(kbCell.row, n).toFloat()
            interactions.onReleasePiece(armed, u, v)
            kbArmedId = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusable()
            .onFocusChanged { focusState -> boardFocused = focusState.isFocused }
            .onKeyEvent { event ->
                // 用原生 android.view.KeyEvent 的 Int keyCode（Compose Key.keyCode
                // 在当前 Compose 版本是 Long，直接传 Int 映射会类型不匹配）。
                val native = event.nativeKeyEvent
                val boardKey = androidKeyToBoardKey(native.keyCode) ?: return@onKeyEvent false
                val kind = if (event.type == KeyEventType.KeyDown) KeyEventKind.DOWN else KeyEventKind.UP
                val action = mapKey(boardKey, kind, focused = true) ?: return@onKeyEvent false
                when (action) {
                    BoardAction.MOVE_CURSOR -> {
                        moveKeyboardCursor(boardKey)
                        true
                    }
                    BoardAction.SELECT_PLACE -> {
                        keyboardSelectOrPlace()
                        true
                    }
                    BoardAction.BACK -> {
                        // 键盘抓取中 Esc 先取消拖拽相位；否则交给根返回路由。
                        if (kbArmedId != null) {
                            interactions.onCancelDrag()
                            kbArmedId = null
                            true
                        } else {
                            interactions.onKeyAction(action, boardKey)
                            true
                        }
                    }
                    else -> {
                        interactions.onKeyAction(action, boardKey)
                        true
                    }
                }
            },
    ) {
        val layout = remember(maxWidth, maxHeight, density.density, n, trayCount) {
            computeDeskLayout(
                wPx = with(density) { maxWidth.toPx() },
                hPx = with(density) { maxHeight.toPx() },
                density = density.density,
                n = n,
                trayCount = trayCount,
            )
        }

        val slices = remember(state.image, n, artSource) {
            artSource?.slicesFor(state.image, n)
        }
        val sourceBitmap = remember(state.image, n, artSource) {
            artSource?.sourceFor(state.image, n)
        }

        val cursorHighlight: KeyboardCursorHighlight? = if (boardFocused || kbArmedId != null) {
            if (kbArmedId != null) {
                KeyboardCursorHighlight(boardCellRect(layout, kbCell.row, kbCell.col), armed = true)
            } else {
                unlockedPieces.getOrNull(safePieceIndex)?.let { piece ->
                    val rect = when (val p = piece.placement) {
                        is Placement.Board -> boardCellRect(layout, p.row, p.col)
                        is Placement.Tray -> layout.traySlots.getOrNull(p.slot)
                        else -> null
                    }
                    rect?.let { KeyboardCursorHighlight(it, armed = false) }
                }
            }
        } else {
            null
        }

        PuzzleBoardCanvas(
            layout = layout,
            state = state,
            slices = slices,
            sourceBitmap = sourceBitmap,
            keyboardCursor = cursorHighlight,
            screenshotSettled = screenshotSettled,
            modifier = Modifier.fillMaxSize(),
            onGrabPiece = interactions.onGrabPiece,
            onDragPiece = interactions.onDragPiece,
            onReleasePiece = interactions.onReleasePiece,
            onCancelDrag = interactions.onCancelDrag,
            onTapPiece = interactions.onTapPiece,
        )

        // 每片同 rect 的不可见语义盒：contentDescription 走双语表 pieceDesc。
        game?.pieces?.forEach { piece ->
            val rect = when (val p = piece.placement) {
                is Placement.Board -> boardCellRect(layout, p.row, p.col)
                is Placement.Tray -> layout.traySlots.getOrNull(p.slot)
                else -> null
            } ?: return@forEach
            val currentRow = (piece.placement as? Placement.Board)?.row ?: -1
            val currentCol = (piece.placement as? Placement.Board)?.col ?: -1
            val status = when {
                piece.locked -> strings.pieceStatusLocked
                piece.placement is Placement.Board -> strings.pieceStatusWrong
                else -> strings.pieceStatusTray
            }
            val widthDp = with(density) { rect.width.toDp() }
            val heightDp = with(density) { rect.height.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(widthDp, heightDp)
                    .semantics {
                        contentDescription = strings.pieceDesc(
                            piece.targetRow,
                            piece.targetCol,
                            currentRow,
                            currentCol,
                            status,
                        )
                    },
            )
        }
    }
}

/** PuzzleDesk 向 PuzzleSurface / 控制条分派的全部对局交互（生产接 controller）。 */
data class PuzzleDeskInteractions(
    val onGrabPiece: (String) -> Unit,
    val onDragPiece: (String, Float, Float) -> Unit,
    val onReleasePiece: (String, Float, Float) -> Unit,
    val onCancelDrag: () -> Unit,
    val onTapPiece: (String) -> Unit = {},
    /** 全局键盘动作（H/U/P/R/G/T/Esc 与棋盘转发的其余动作）。 */
    val onKeyAction: (BoardAction, BoardKey) -> Unit,
)
