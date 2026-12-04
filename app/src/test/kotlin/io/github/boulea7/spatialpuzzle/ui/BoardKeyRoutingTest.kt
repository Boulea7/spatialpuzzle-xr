package io.github.boulea7.spatialpuzzle.ui

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP7 [mapKey] / [androidKeyToBoardKey] / [dispatchBoardKeyEvent] 键位契约测试
 * （SPEC §5.3.3 / §5.5）：
 * - 只认按下沿；抬起沿全部 null（避免重复触发）；
 * - 方向键 / Enter / Space 仅在棋盘焦点 [focused]=true 时归棋盘；
 * - H/U/P/R/G/T/Esc 全局快捷键无论焦点都映射；
 * - Android keyCode / action 翻译与 dispatch 消费语义正确。
 */
class BoardKeyRoutingTest {

    @Test
    fun arrowsMoveCursorOnlyWhenBoardFocused() {
        BoardKey.entries.filter {
            it == BoardKey.DPAD_UP || it == BoardKey.DPAD_DOWN ||
                it == BoardKey.DPAD_LEFT || it == BoardKey.DPAD_RIGHT
        }.forEach { key ->
            assertEquals(BoardAction.MOVE_CURSOR, mapKey(key, KeyEventKind.DOWN, focused = true))
            assertNull("arrow $key must not route without board focus",
                mapKey(key, KeyEventKind.DOWN, focused = false))
            assertNull("arrow $key up event must not route",
                mapKey(key, KeyEventKind.UP, focused = true))
        }
    }

    @Test
    fun enterAndSpaceAreTwoPhaseSelectPlaceOnlyWhenFocused() {
        listOf(BoardKey.ENTER, BoardKey.SPACE).forEach { key ->
            assertEquals(BoardAction.SELECT_PLACE, mapKey(key, KeyEventKind.DOWN, focused = true))
            assertNull(mapKey(key, KeyEventKind.DOWN, focused = false))
            assertNull(mapKey(key, KeyEventKind.UP, focused = true))
        }
    }

    @Test
    fun globalShortcutsMapRegardlessOfFocus() {
        val expected = mapOf(
            BoardKey.H to BoardAction.HINT,
            BoardKey.U to BoardAction.UNDO,
            BoardKey.P to BoardAction.PAUSE,
            BoardKey.R to BoardAction.RESTART,
            BoardKey.G to BoardAction.OPEN_GALLERY,
            BoardKey.T to BoardAction.TOGGLE_REFERENCE,
            BoardKey.ESC to BoardAction.BACK,
        )
        expected.forEach { (key, action) ->
            assertEquals(action, mapKey(key, KeyEventKind.DOWN, focused = true))
            assertEquals("global $key must work with focus elsewhere",
                action, mapKey(key, KeyEventKind.DOWN, focused = false))
            assertNull("global $key up must be ignored", mapKey(key, KeyEventKind.UP, focused = false))
        }
    }

    @Test
    fun androidKeyCodesTranslateToBoardKeys() {
        assertEquals(BoardKey.DPAD_UP, androidKeyToBoardKey(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(BoardKey.DPAD_DOWN, androidKeyToBoardKey(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(BoardKey.DPAD_LEFT, androidKeyToBoardKey(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(BoardKey.DPAD_RIGHT, androidKeyToBoardKey(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(BoardKey.ENTER, androidKeyToBoardKey(KeyEvent.KEYCODE_ENTER))
        assertEquals(BoardKey.SPACE, androidKeyToBoardKey(KeyEvent.KEYCODE_SPACE))
        assertEquals(BoardKey.H, androidKeyToBoardKey(KeyEvent.KEYCODE_H))
        assertEquals(BoardKey.U, androidKeyToBoardKey(KeyEvent.KEYCODE_U))
        assertEquals(BoardKey.P, androidKeyToBoardKey(KeyEvent.KEYCODE_P))
        assertEquals(BoardKey.R, androidKeyToBoardKey(KeyEvent.KEYCODE_R))
        assertEquals(BoardKey.G, androidKeyToBoardKey(KeyEvent.KEYCODE_G))
        assertEquals(BoardKey.T, androidKeyToBoardKey(KeyEvent.KEYCODE_T))
        assertEquals(BoardKey.ESC, androidKeyToBoardKey(KeyEvent.KEYCODE_ESCAPE))
        // Tab 刻意不映射：走系统焦点遍历。
        assertNull(androidKeyToBoardKey(KeyEvent.KEYCODE_TAB))
        // 未识别键（字母 A、音量等）返回 null。
        assertNull(androidKeyToBoardKey(KeyEvent.KEYCODE_A))
        assertNull(androidKeyToBoardKey(KeyEvent.KEYCODE_VOLUME_UP))
    }

    @Test
    fun androidActionKindTranslation() {
        assertEquals(KeyEventKind.DOWN, androidActionToKind(KeyEvent.ACTION_DOWN))
        assertEquals(KeyEventKind.UP, androidActionToKind(KeyEvent.ACTION_UP))
        assertNull(androidActionToKind(KeyEvent.ACTION_MULTIPLE))
    }

    @Test
    fun dispatchInvokesCallbackAndConsumesMappedDown() {
        val dispatched = mutableListOf<Pair<BoardAction, BoardKey>>()
        val consumed = dispatchBoardKeyEvent(
            keyCode = KeyEvent.KEYCODE_H,
            action = KeyEvent.ACTION_DOWN,
            focused = false,
        ) { action, key -> dispatched += action to key }
        assertTrue(consumed)
        assertEquals(listOf(BoardAction.HINT to BoardKey.H), dispatched)
    }

    @Test
    fun dispatchDoesNotConsumeUnknownOrUpOrFocusGatedKeys() {
        var calls = 0
        val dispatch: (BoardAction, BoardKey) -> Unit = { _, _ -> calls++ }

        // 未知键。
        assertFalse(dispatchBoardKeyEvent(KeyEvent.KEYCODE_A, KeyEvent.ACTION_DOWN, true, dispatch))
        // 抬起沿。
        assertFalse(dispatchBoardKeyEvent(KeyEvent.KEYCODE_H, KeyEvent.ACTION_UP, true, dispatch))
        // 方向键在棋盘未聚焦时不映射 → 不消费（留给系统焦点/按钮）。
        assertFalse(dispatchBoardKeyEvent(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.ACTION_DOWN, false, dispatch))
        // Enter 未聚焦同样不消费。
        assertFalse(dispatchBoardKeyEvent(KeyEvent.KEYCODE_ENTER, KeyEvent.ACTION_DOWN, false, dispatch))
        assertEquals(0, calls)

        // 聚焦后方向键消费并分派。
        assertTrue(dispatchBoardKeyEvent(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.ACTION_DOWN, true, dispatch))
        assertEquals(1, calls)
    }
}
