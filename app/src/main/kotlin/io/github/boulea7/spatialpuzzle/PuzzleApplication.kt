package io.github.boulea7.spatialpuzzle

import android.app.Activity
import android.app.Application
import android.os.Bundle
import io.github.boulea7.spatialpuzzle.app.PuzzleController
import io.github.boulea7.spatialpuzzle.app.spatialPuzzleApp
import com.pico.spatial.ui.foundation.dsl.launch

/**
 * SpatialPuzzle 应用入口（SPEC §8.2 仓库结构、§4 第 2 项）。
 *
 * - [onCreate] 先创建进程级单一 [PuzzleController]（构造注入设置/存档/战绩/
 *   图库索引 Store、时钟、IO 调度与 NoOp 端口；WP9 替换为真实音效触觉），
 *   再构建进程级 Spatial 窗口图（W1 主拼图桌 `DefaultWindowContainer`
 *   + W2 图库战绩 `WindowContainer(id = puzzle_gallery)`），与矩阵
 *   wordspace/focusspace 同一 `launch` 基线；
 * - 注册 [ActivityLifecycleCallbacks]：[Activity.onStopped] 调
 *   [PuzzleController.flushNow] 强制合并落盘（SPEC §2.5 S5、§7.2）。
 *
 * 本切片 Manifest 面板模式零 uses-permission；不创建任何网络/账号/收集组件。
 */
class PuzzleApplication : Application() {

    lateinit var controller: PuzzleController
        private set

    override fun onCreate() {
        super.onCreate()

        controller = PuzzleController.start(this)

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                // 500ms 合并写之外的进程退后台强制落盘（带 2s 超时）。
                runCatching { controller.flushNow() }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        // PICO DSL 的 launch 块是 SpatialAppScope 接收者 lambda（与 focusspace
        // `launch(::mainApp)` 同一签名）：块内 `this` 即 SpatialAppScope。
        launch { spatialPuzzleApp(this, controller) }
    }
}
