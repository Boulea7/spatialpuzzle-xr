package io.github.boulea7.spatialpuzzle.app

/**
 * SpatialPuzzle 稳定窗口 id（SPEC §5.1 表面清单、§4 第 11 项）。
 *
 * - [MAIN] 对应 AndroidManifest 中 PuzzleActivity 的
 *   `pico.spatial.windowcontainer.id = MainPlanarWindow` 元数据，由
 *   `DefaultWindowContainer` 承载，不在运行时按 id 打开；
 * - [GALLERY] 是 W2 图库战绩窗的固定单例 id，主窗口经
 *   `LocalSpatialNavigator.openWindowContainer(GALLERY, GALLERY, Bundle())`
 *   幂等打开，开关 30 次窗口/Activity 数恒定；
 * - [SETTINGS] 预留给 WP7 设置 Subwindow（W1 内右侧 360dp Subwindow）。
 */
object PuzzleWindowIds {
    const val MAIN: String = "MainPlanarWindow"
    const val GALLERY: String = "puzzle_gallery"
    const val SETTINGS: String = "puzzle_settings"
}
