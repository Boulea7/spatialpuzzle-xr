package io.github.boulea7.spatialpuzzle.ui

import android.view.KeyEvent

/**
 * W1 棋盘键盘等价路由（WP7，SPEC §5.3.3 / §5.5 输入等价映射表）。
 *
 * [mapKey] 是与 Android 无关的纯函数（JVM 单测 [BoardKeyRoutingTest] 全覆盖）：
 * Compose 的 `onKeyEvent` 先用 [androidKeyToBoardKey] / [androidActionToKind]
 * 把 `KeyEvent` 翻译成 [BoardKey] + [KeyEventKind]，再调 [mapKey] 得到
 * [BoardAction]，由 PuzzleDesk/PuzzleSurface 分派到控制器意图或本地两阶段
 * 键盘抓取状态。
 *
 * 焦点契约：方向键与 Enter/Space 的棋盘操作只在棋盘 Modifier.focusable()
 * 聚焦（[focused]=true）时映射；H/U/P/R/G/T/Esc 等全局快捷键无论焦点在
 * 棋盘还是控制条按钮上都可用（根 Box 的 onKeyEvent 以 focused=false 再路由一次）。
 * Tab 不拦截，走系统焦点遍历（控制条按钮 / 分段 / 顶栏按钮均可 Tab 到达）。
 */
enum class BoardAction {
    /** 方向键移动键盘光标（棋盘格或未锁片选择）。 */
    MOVE_CURSOR,
    /** Enter/Space 两阶段：第一次抓起选中片，第二次在光标格放置。 */
    SELECT_PLACE,
    HINT,
    UNDO,
    PAUSE,
    RESTART,
    OPEN_GALLERY,
    TOGGLE_REFERENCE,
    BACK,
}

/** 路由识别的物理键（与 [KeyEvent] keyCode 的映射见 [androidKeyToBoardKey]）。 */
enum class BoardKey {
    DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT,
    ENTER, SPACE,
    H, U, P, R, G, T, ESC,
}

enum class KeyEventKind { DOWN, UP }

/**
 * 纯键位映射。只处理按下沿（ACTION_DOWN），抬起沿返回 null 避免重复触发。
 *
 * @param focused 棋盘焦点是否在棋盘焦点节点上（决定方向/确认键是否归棋盘）。
 */
fun mapKey(key: BoardKey, eventType: KeyEventKind, focused: Boolean): BoardAction? {
    if (eventType != KeyEventKind.DOWN) return null
    return when (key) {
        BoardKey.DPAD_UP,
        BoardKey.DPAD_DOWN,
        BoardKey.DPAD_LEFT,
        BoardKey.DPAD_RIGHT,
        -> if (focused) BoardAction.MOVE_CURSOR else null

        BoardKey.ENTER, BoardKey.SPACE ->
            if (focused) BoardAction.SELECT_PLACE else null

        // 全局快捷键（SPEC §5.3.3：H 提示、U 撤销、P 暂停、R 重开、G 开图库、
        // Esc 返回优先级；T 循环参考图四态，控制条参考图按钮同样可 Tab+Enter）。
        BoardKey.H -> BoardAction.HINT
        BoardKey.U -> BoardAction.UNDO
        BoardKey.P -> BoardAction.PAUSE
        BoardKey.R -> BoardAction.RESTART
        BoardKey.G -> BoardAction.OPEN_GALLERY
        BoardKey.T -> BoardAction.TOGGLE_REFERENCE
        BoardKey.ESC -> BoardAction.BACK
    }
}

/** Android [KeyEvent.keyCode] → [BoardKey]；未识别键返回 null。 */
fun androidKeyToBoardKey(keyCode: Int): BoardKey? = when (keyCode) {
    KeyEvent.KEYCODE_DPAD_UP -> BoardKey.DPAD_UP
    KeyEvent.KEYCODE_DPAD_DOWN -> BoardKey.DPAD_DOWN
    KeyEvent.KEYCODE_DPAD_LEFT -> BoardKey.DPAD_LEFT
    KeyEvent.KEYCODE_DPAD_RIGHT -> BoardKey.DPAD_RIGHT
    KeyEvent.KEYCODE_ENTER -> BoardKey.ENTER
    KeyEvent.KEYCODE_SPACE -> BoardKey.SPACE
    KeyEvent.KEYCODE_H -> BoardKey.H
    KeyEvent.KEYCODE_U -> BoardKey.U
    KeyEvent.KEYCODE_P -> BoardKey.P
    KeyEvent.KEYCODE_R -> BoardKey.R
    KeyEvent.KEYCODE_G -> BoardKey.G
    KeyEvent.KEYCODE_T -> BoardKey.T
    KeyEvent.KEYCODE_ESCAPE -> BoardKey.ESC
    else -> null
}

/** Android KeyEvent action → [KeyEventKind]。 */
fun androidActionToKind(action: Int): KeyEventKind? = when (action) {
    KeyEvent.ACTION_DOWN -> KeyEventKind.DOWN
    KeyEvent.ACTION_UP -> KeyEventKind.UP
    else -> null
}

/**
 * Compose `onKeyEvent` 统一入口：把 Android 键事件翻译并映射为 [BoardAction]，
 * 命中时调 [dispatch] 并返回 true（消费事件）；未识别 / 抬起沿 / 焦点不匹配
 * 返回 false 让事件继续传播（Tab、按钮默认激活等）。
 */
fun dispatchBoardKeyEvent(
    keyCode: Int,
    action: Int,
    focused: Boolean,
    dispatch: (BoardAction, BoardKey) -> Unit,
): Boolean {
    val key = androidKeyToBoardKey(keyCode) ?: return false
    val kind = androidActionToKind(action) ?: return false
    val boardAction = mapKey(key, kind, focused) ?: return false
    dispatch(boardAction, key)
    return true
}
