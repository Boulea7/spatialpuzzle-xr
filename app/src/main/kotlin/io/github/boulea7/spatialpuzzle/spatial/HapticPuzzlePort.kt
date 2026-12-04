package io.github.boulea7.spatialpuzzle.spatial

import io.github.boulea7.spatialpuzzle.app.PuzzleHapticPort
import io.github.boulea7.spatialpuzzle.app.SettingsStore

/**
 * [PuzzleHapticPort] 的生产实现（WP9，SPEC §6.2）。
 *
 * 平台 [SpatialHapticFeedback] 依赖 PICO CompositionLocal
 * `LocalHandControllerHaptic`，只能在 Compose 组合中创建；窗口图
 * （[io.github.boulea7.spatialpuzzle.app.spatialPuzzleApp]）在 W1 内容里
 * `rememberSpatialHapticFeedback()` 后调用 [attach] 注入。组合尚未就绪
 * （或 JVM/预览环境）时 [feedback] 为 null，所有触觉调用静默 no-op。
 *
 * 每次触发先读 [SettingsStore] 的 `hapticsEnabled`（设置 Subwindow 开关
 * 立即生效），再把控制器事件映射到 [PuzzleHapticPresets]：
 * grab→GRAB(32/220/14)、snap→SNAP(45/180/18)、lock→LOCK(60/160/22)、
 * complete→LOCK 双脉冲 90ms。平台调用与设置读取全部 try/catch，
 * 触觉任何异常都不得影响状态机/30 分钟 soak。
 */
class HapticPuzzlePort(
    private val settingsStore: SettingsStore,
) : PuzzleHapticPort {

    /** 组合层注入的平台 helper；null 表示当前无 PICO 触觉运行时。 */
    @Volatile
    var feedback: SpatialHapticFeedback? = null
        private set

    /** 由 Compose 层在 remember/DisposableEffect 中 attach/detach。 */
    fun attach(feedback: SpatialHapticFeedback?) {
        this.feedback = feedback
    }

    override fun grab() = emit { it.grab() }

    override fun snap() = emit { it.snap() }

    override fun lock() = emit { it.lock() }

    override fun complete() = emit { it.complete() }

    private inline fun emit(action: (SpatialHapticFeedback) -> Unit) {
        val enabled = try {
            settingsStore.load().hapticsEnabled
        } catch (_: Throwable) {
            // 设置读取异常时保守静默（触觉是增强反馈，不是核心链路）。
            false
        }
        if (!enabled) return
        val helper = feedback ?: return
        try {
            action(helper)
        } catch (_: Throwable) {
            // 平台触觉服务异常/非头显环境：静默降级为光效+音效+状态变化。
        }
    }
}
