package io.github.boulea7.spatialpuzzle.platform

import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * Spatial 入口 Activity（PICO Spatial SDK 6.3.4 [SpatialLaunchActivity]，
 * 实为 FragmentActivity 子类）。Manifest 声明全 configChanges + singleTask，
 * 配置变化不重建（SPEC §4 第 11 项）。
 *
 * 返回键统一走 Android 13+ [OnBackInvokedCallback]（系统返回手势 / 手柄 B /
 * Esc 在 Spatial 输入链中汇入同一通道）。WP1 骨架阶段没有 BackRouter，
 * 未被上层消费时直接 [finish]；WP6 将接入返回优先级
 * （完成卡 / 确认卡 / 设置 Subwindow / W2 / W1 逐层关闭，SPEC §5.5）：
 *
 * ```
 * val handled = PuzzleController.shared.handleBack()
 * if (!handled) finish()
 * ```
 */
class PuzzleActivity : SpatialLaunchActivity() {

    private var backCallback: OnBackInvokedCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback {
                // WP6: 交给 PuzzleController BackRouter；当前骨架无内层路由，
                // 系统返回直接结束 Activity（Spatial 宿主会保留窗口状态）。
                finish()
            }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { callback ->
                try {
                    onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
                } catch (_: Throwable) {
                    // dispatcher 可能已分离。
                }
            }
            backCallback = null
        }
        super.onDestroy()
    }
}
