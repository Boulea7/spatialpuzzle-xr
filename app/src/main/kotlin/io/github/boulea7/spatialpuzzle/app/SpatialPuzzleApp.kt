package io.github.boulea7.spatialpuzzle.app

import android.os.Bundle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import io.github.boulea7.spatialpuzzle.data.GalleryRepository
import io.github.boulea7.spatialpuzzle.i18n.PuzzleLocale
import io.github.boulea7.spatialpuzzle.ui.GalleryPieceArtSource
import io.github.boulea7.spatialpuzzle.ui.GalleryWindowSkeleton
import io.github.boulea7.spatialpuzzle.ui.PuzzleDesk

/**
 * SpatialPuzzle 窗口图（WP1 双窗骨架 → WP7 W1 真实对局台）：
 *
 * 1. [DefaultWindowContainer] —— W1 主拼图桌（Manifest 元数据 MainPlanarWindow，
 *    默认 1280×860dp Planar、材质背景），最小约束 960×640dp（SPEC §5.1），
 *    WP7 起内容为真实 [PuzzleDesk]（Canvas 拖拽吸附 / 齿边 / 控制条 /
 *    键盘等价 / 完成卡 / 确认框），位图经 [GalleryPieceArtSource] 缓存切片；
 * 2. [WindowContainer] id=[PuzzleWindowIds.GALLERY]（`puzzle_gallery`）——
 *    W2 图库战绩窗，760×880dp Planar、Automatic 缩放、Dynamic 世界缩放、
 *    材质背景；运行时由 W1 的「图库」按钮经
 *    `LocalSpatialNavigator.openWindowContainer(GALLERY, GALLERY, Bundle())`
 *    幂等打开，WP8 替换 [GalleryWindowSkeleton] 为真实 GalleryWindowContent。
 *
 * W1 内容自带 [io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme]
 * （三主题 + textScale fontScale + reduceMotion）；外层保留 PICO [PicoTheme]
 * 供 PICO design 组件取默认主题。语言/主题来自控制器唯一 StateFlow。
 * WP8 在此图接入设置 Subwindow（360dp Right）与 Augment 状态胶囊；
 * WP9 增加 MR Stage（SpatialPuzzleRoom，需真机与 SPATIAL_DATA 权限）。
 */
fun spatialPuzzleApp(scope: SpatialAppScope, controller: PuzzleController) = with(scope) {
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
        val navigator = LocalSpatialNavigator.current
        val context = LocalContext.current
        val artSource = remember {
            GalleryPieceArtSource(GalleryRepository(context.applicationContext))
        }

        // 注册 W2 窗口关闭动作，供控制器返回路由（手柄 B / Esc / 系统返回）调用。
        LaunchedEffect(navigator) {
            controller.galleryCloseAction = {
                runCatching {
                    navigator.closeWindowContainer(
                        PuzzleWindowIds.GALLERY,
                        PuzzleWindowIds.GALLERY,
                    )
                }
            }
        }

        PicoTheme {
            PuzzleDesk(
                controller = controller,
                artSource = artSource,
                onOpenGallery = {
                    // 稳定 id 单例：重复点击只把同一 W2 带到前台，不新建窗口。
                    controller.openGallery()
                    runCatching {
                        navigator.openWindowContainer(
                            PuzzleWindowIds.GALLERY,
                            PuzzleWindowIds.GALLERY,
                            Bundle(),
                        )
                    }
                },
                onOpenSettings = { controller.setOverlay(BackOverlay.SETTINGS) },
                modifier = deskConstraints,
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
        val state by controller.uiState.collectAsState()
        PicoTheme {
            io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme(settings = state.settings) {
                GalleryWindowSkeleton(locale = state.locale.toPuzzleLocale())
            }
        }
    }
}

/** app 层语言标签 → i18n 银行枚举。 */
private fun LocaleTag.toPuzzleLocale(): PuzzleLocale =
    if (this == LocaleTag.EN_US) PuzzleLocale.EN_US else PuzzleLocale.ZH_CN

// 窗口尺寸契约（与 PuzzleTokens / Manifest meta 保持一致；集中在此供 DSL 引用）。
private val PuzzleMainMinWidth = 960.dp
private val PuzzleMainMinHeight = 640.dp
private val PuzzleGalleryWidth = 760.dp
private val PuzzleGalleryHeight = 880.dp
