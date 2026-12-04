package io.github.boulea7.spatialpuzzle.app

import android.os.Bundle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import com.pico.spatial.ui.platform.LocalControllerHapticConfiguration
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import io.github.boulea7.spatialpuzzle.data.GalleryRepository
import io.github.boulea7.spatialpuzzle.spatial.HapticPuzzlePort
import io.github.boulea7.spatialpuzzle.spatial.ZeroHoverBuzzHapticConfiguration
import io.github.boulea7.spatialpuzzle.spatial.rememberSpatialHapticFeedback
import io.github.boulea7.spatialpuzzle.ui.GalleryWindowContent
import io.github.boulea7.spatialpuzzle.ui.ImportSource
import io.github.boulea7.spatialpuzzle.ui.RepositoryGalleryThumbSource
import io.github.boulea7.spatialpuzzle.ui.findPuzzleActivity
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme

/**
 * SpatialPuzzle 窗口图（WP1 双窗骨架 → WP7 W1 真实对局台 → WP8 真实图库/设置）：
 *
 * 1. [DefaultWindowContainer] —— W1 主拼图桌（Manifest 元数据 MainPlanarWindow，
 *    默认 1280×860dp Planar、材质背景），最小约束 960×640dp（SPEC §5.1），
 *    内容为真实 PuzzleDesk（Canvas 拖拽吸附 / 齿边 / 控制条 / 键盘等价 /
 *    完成卡 / 确认框 / 三步引导 / 右侧设置 Subwindow / 底部状态胶囊），
 *    位图经 GalleryPieceArtSource 缓存切片；
 * 2. [WindowContainer] id=[PuzzleWindowIds.GALLERY]（`puzzle_gallery`）——
 *    W2 图库战绩窗，760×880dp Planar、Automatic 缩放、Dynamic 世界缩放、
 *    材质背景；WP8 起内容为真实 [GalleryWindowContent]（14 内置图网格 +
 *    用户图删除 + 四导入通道 + 每图三难度最佳 + 战绩页），运行时由 W1 的
 *    「图库」按钮经 `LocalSpatialNavigator.openWindowContainer(GALLERY,GALLERY)`
 *    幂等打开。
 *
 * W1/W2 内容各自套 [PuzzleTheme]（三主题 + textScale fontScale +
 * reduceMotion）；外层保留 PICO [PicoTheme] 供 PICO design 组件取默认主题。
 * 语言/主题来自控制器唯一 StateFlow。WP9 增加 MR Stage（真机）。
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
            io.github.boulea7.spatialpuzzle.ui.GalleryPieceArtSource(
                GalleryRepository(context.applicationContext),
            )
        }

        // WP9：在组合层创建绑定 PICO LocalHandControllerHaptic 的触觉 helper，
        // 注入进程控制器的 HapticPuzzlePort（设置开关在端口内判定）；离开组合
        // 时 detach。JVM 截图测试直接渲染 PuzzleDesk，不经过本窗口图。
        val spatialHaptic = rememberSpatialHapticFeedback()
        DisposableEffect(controller, spatialHaptic) {
            (controller.haptics as? HapticPuzzlePort)?.attach(spatialHaptic)
            onDispose { (controller.haptics as? HapticPuzzlePort)?.attach(null) }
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

        // WP9：两窗统一注入 Zero Hover Buzz 触觉配置（hover/press/step 系统
        // 震动全关，只有刻意抓取/吸附/锁定/完成走自定义脉冲）。
        CompositionLocalProvider(
            LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
        ) {
            PicoTheme {
                io.github.boulea7.spatialpuzzle.ui.PuzzleDesk(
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
        val context = LocalContext.current
        val navigator = LocalSpatialNavigator.current
        val galleryRepository = remember { GalleryRepository(context.applicationContext) }
        val thumbSource = remember(galleryRepository) {
            RepositoryGalleryThumbSource(galleryRepository)
        }
        CompositionLocalProvider(
            LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
        ) {
            PicoTheme {
                PuzzleTheme(settings = state.settings) {
                    GalleryWindowContent(
                        controller = controller,
                        thumbSource = thumbSource,
                        builtinImages = galleryRepository.images,
                        onClose = {
                            runCatching {
                                navigator.closeWindowContainer(
                                    PuzzleWindowIds.GALLERY,
                                    PuzzleWindowIds.GALLERY,
                                )
                            }
                            controller.closeGallery()
                        },
                        onLaunchImport = { source ->
                            val activity = context.findPuzzleActivity()
                            when (source) {
                                ImportSource.PHOTO_PICKER -> activity?.launchPhotoPicker() ?: false
                                ImportSource.SAF_FILES -> activity?.launchDocumentPicker() ?: false
                                ImportSource.GAZE_DROP -> activity?.launchGazeDropTree() ?: false
                                // 分享指引由 GalleryWindow 经控制器 Toast 给出；
                                // 真实分享导入走 PuzzleActivity 的 ACTION_SEND intent。
                                ImportSource.SHARE -> true
                            }
                        },
                    )
                }
            }
        }
    }
}

// 窗口尺寸契约（与 PuzzleTokens / Manifest meta 保持一致；集中在此供 DSL 引用）。
private val PuzzleMainMinWidth = 960.dp
private val PuzzleMainMinHeight = 640.dp
private val PuzzleGalleryWidth = 760.dp
private val PuzzleGalleryHeight = 880.dp
