package io.github.boulea7.spatialpuzzle.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * 返回优先级路由测试（WP6 验收）：COMPLETE → CONFIRM → SETTINGS →
 * ONBOARDING → GALLERY（注册的 navigator 关闭回调）→ 根 false。
 * 用 [PuzzleController] + 假调度/端口/临时目录走真实 handleBack 状态机。
 */
class BackRoutingTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /**
     * 路由优先级测试的标准前置：用户已看过三步引导（[PuzzleSettings.onboardingSeen]
     * =true），控制器初始 overlay=NONE。首启 ONBOARDING 初始态由
     * [freshInstallStartsOnboardingOverlayAndBackMarksSeenThenRootFalse] 单独钉死。
     */
    private fun postOnboardingBundle(): TestControllerBundle =
        tempFolder.newControllerBundle(settings = PuzzleSettings(onboardingSeen = true))

    @Test
    fun freshInstallStartsOnboardingOverlayAndBackMarksSeenThenRootFalse() {
        // 默认 PuzzleSettings：onboardingSeen=false → 进程启动即 ONBOARDING 层。
        val bundle = tempFolder.newControllerBundle()
        val c = bundle.controller
        assertEquals(BackOverlay.ONBOARDING, c.uiState.value.overlay)
        assertFalse(c.uiState.value.onboardingSeen)

        // 首次返回按优先级消费 ONBOARDING，同时把「已看引导」落盘。
        assertTrue(c.handleBack())
        assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
        assertTrue(bundle.settingsStore.load().onboardingSeen)
        assertTrue(c.uiState.value.onboardingSeen)

        // 引导关闭后再返回 → 根层 false（Activity finish）。
        assertFalse(c.handleBack())
        assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
    }

    @Test
    fun rootWithNoOverlayAndNoGalleryReturnsFalse() {
        val bundle = postOnboardingBundle()
        assertFalse(bundle.controller.handleBack())
        assertEquals(BackOverlay.NONE, bundle.controller.uiState.value.overlay)
        assertFalse(bundle.controller.uiState.value.galleryOpen)
    }

    @Test
    fun eachModalOverlayIsConsumedAndDismissed() {
        val bundle = postOnboardingBundle()
        val c = bundle.controller

        listOf(
            BackOverlay.COMPLETE,
            BackOverlay.CONFIRM,
            BackOverlay.SETTINGS,
        ).forEach { overlay ->
            c.setOverlay(overlay)
            assertEquals(overlay, c.uiState.value.overlay)
            assertTrue("back should consume $overlay", c.handleBack())
            assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
        }

        // ONBOARDING 返回同时标记引导已看（设置落盘）。
        c.setOverlay(BackOverlay.ONBOARDING)
        assertTrue(c.handleBack())
        assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
        assertTrue(bundle.settingsStore.load().onboardingSeen)
        assertTrue(c.uiState.value.onboardingSeen)
    }

    @Test
    fun galleryBackInvokesRegisteredCloseActionAndCloses() {
        val bundle = postOnboardingBundle()
        val c = bundle.controller
        var closeCount = 0
        c.galleryCloseAction = { closeCount++ }

        c.openGallery()
        assertTrue(c.uiState.value.galleryOpen)
        assertTrue(c.handleBack())
        assertEquals(1, closeCount)
        assertFalse(c.uiState.value.galleryOpen)

        // 图库关闭后再返回 → 根层 false（Activity finish）。
        assertFalse(c.handleBack())
        assertEquals(1, closeCount)
    }

    @Test
    fun overlayPriorityWinsOverOpenGallery() {
        val bundle = postOnboardingBundle()
        val c = bundle.controller
        var closeCount = 0
        c.galleryCloseAction = { closeCount++ }

        c.openGallery()
        c.setOverlay(BackOverlay.COMPLETE)
        // COMPLETE 优先：消费模态但不动图库。
        assertTrue(c.handleBack())
        assertEquals(BackOverlay.NONE, c.uiState.value.overlay)
        assertTrue(c.uiState.value.galleryOpen)
        assertEquals(0, closeCount)

        // 依次关掉其余模态层（图库仍开着）。
        c.setOverlay(BackOverlay.CONFIRM)
        assertTrue(c.handleBack())
        c.setOverlay(BackOverlay.SETTINGS)
        assertTrue(c.handleBack())
        c.setOverlay(BackOverlay.ONBOARDING)
        assertTrue(c.handleBack())
        assertTrue(c.uiState.value.galleryOpen)
        assertEquals(0, closeCount)

        // 模态清空后，下一次返回才关 W2。
        assertTrue(c.handleBack())
        assertEquals(1, closeCount)
        assertFalse(c.uiState.value.galleryOpen)

        // 再返回 → 根。
        assertFalse(c.handleBack())
    }

    @Test
    fun galleryBackWithoutRegisteredActionStillClosesState() {
        val bundle = postOnboardingBundle()
        val c = bundle.controller
        c.openGallery()
        // 未注册 navigator 关闭回调（JVM/截图环境）：不抛异常且状态关闭。
        assertTrue(c.handleBack())
        assertFalse(c.uiState.value.galleryOpen)
        assertFalse(c.handleBack())
    }
}
