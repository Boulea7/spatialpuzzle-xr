package io.github.boulea7.spatialpuzzle

import android.app.Activity
import android.app.Application
import android.os.Bundle
import io.github.boulea7.spatialpuzzle.app.spatialPuzzleApp
import com.pico.spatial.ui.foundation.dsl.launch

/**
 * SpatialPuzzle 应用入口（SPEC §8.2 仓库结构）。
 *
 * - [onCreate] 构建进程级 Spatial 窗口图（W1 主拼图桌 `DefaultWindowContainer`
 *   + W2 图库战绩 `WindowContainer(id = puzzle_gallery)`），与矩阵
 *   wordspace/focusspace 同一 `launch(::app)` 基线；
 * - 注册 [ActivityLifecycleCallbacks]：[Activity.onStopped] 是 WP6 控制器
 *   合并写盘 / 强制 flush 的挂载点（SPEC §2.5 S5、§7.2：Application.onStop
 *   强制落盘）。WP1 骨架阶段暂无仓库，钩子留空但位置固定，避免后续包改动
 *   Application 生命周期结构。
 *
 * 本切片 Manifest 零 uses-permission；不创建任何网络 / 账号 / 收集组件。
 */
class PuzzleApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                // WP6 钩子：PuzzleController.flushToDisk() —— 500ms 合并写之外的
                // 进程退后台强制落盘（puzzle-save.json 原子写 + .bak）。
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        launch(::spatialPuzzleApp)
    }
}
