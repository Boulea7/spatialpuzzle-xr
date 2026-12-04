package io.github.boulea7.spatialpuzzle.app

import android.os.Bundle
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import io.github.boulea7.spatialpuzzle.ui.GalleryWindowSkeleton
import io.github.boulea7.spatialpuzzle.ui.PuzzleDeskSkeleton

/**
 * SpatialPuzzle 窗口图（WP1 双窗骨架；由
 * [io.github.boulea7.spatialpuzzle.PuzzleApplication] 的 `launch(::spatialPuzzleApp)`
 * 构建，模式与 focusspace/wordspace 已验证基线一致）：
 *
 * 1. [DefaultWindowContainer] —— W1 主拼图桌（Manifest 元数据 MainPlanarWindow，
 *    默认 1280×860dp Planar、材质背景），最小约束 960×640dp（SPEC §5.1），
 *    内容为 [PuzzleDeskSkeleton]；
 * 2. [WindowContainer] id=[PuzzleWindowIds.GALLERY]（`puzzle_gallery`）——
 *    W2 图库战绩窗，760×880dp Planar、Automatic 缩放、Dynamic 世界缩放、
 *    材质背景；运行时由 W1 的「图库」按钮经
 *    `LocalSpatialNavigator.openWindowContainer(GALLERY, GALLERY, Bundle())`
 *    幂等打开（稳定 id 单例），内容为 [GalleryWindowSkeleton]。
 *
 * WP7 在此图接入设置 Subwindow（360dp Right）与 Augment 状态胶囊；WP9 增加
 * MR Stage（SpatialPuzzleRoom，需真机与 SPATIAL_DATA 权限）。
 */
fun spatialPuzzleApp(scope: SpatialAppScope) = with(scope) {
    DefaultWindowContainer {
        // WindowContainerScope 的 Modifier.windowConstraints 成员扩展（focusspace
        // Main.kt 同款已验证用法）：W1 任意缩放不得小于 960×640dp。
        val deskConstraints = Modifier.windowConstraints(
            minWidth = PuzzleMainMinWidth,
            minHeight = PuzzleMainMinHeight,
            minDepth = 0.dp,
            maxWidth = Dp.Infinity,
            maxHeight = Dp.Infinity,
            maxDepth = Dp.Infinity,
        )
        PicoTheme {
            val navigator = LocalSpatialNavigator.current
            PuzzleDeskSkeleton(
                onOpenGallery = {
                    // 稳定 id 单例：重复点击只把同一 W2 带到前台，不新建窗口。
                    runCatching {
                        navigator.openWindowContainer(
                            PuzzleWindowIds.GALLERY,
                            PuzzleWindowIds.GALLERY,
                            Bundle(),
                        )
                    }
                },
                rootModifier = deskConstraints,
            )
        }
    }

    WindowContainer(
        id = PuzzleWindowIds.GALLERY,
        resizeType = ContainerResizeType.Automatic,
        defaultSize = WindowContainerSize(
            width = PuzzleGalleryWidth,
            height = PuzzleGalleryHeight,
            depth = 0.dp,
        ),
        form = Form.Planar,
        worldScale = WorldScale.Dynamic,
        enableMaterialBackground = true,
    ) {
        PicoTheme {
            GalleryWindowSkeleton()
        }
    }
}

// 窗口尺寸契约（与 PuzzleTokens / Manifest meta 保持一致；集中在此供 DSL 引用）。
private val PuzzleMainMinWidth = 960.dp
private val PuzzleMainMinHeight = 640.dp
private val PuzzleGalleryWidth = 760.dp
private val PuzzleGalleryHeight = 880.dp
