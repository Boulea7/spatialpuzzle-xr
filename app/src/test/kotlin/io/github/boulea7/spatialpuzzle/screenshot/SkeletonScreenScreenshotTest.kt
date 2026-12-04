package io.github.boulea7.spatialpuzzle.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.spatialpuzzle.i18n.PuzzleLocale
import io.github.boulea7.spatialpuzzle.ui.GalleryWindowSkeleton
import io.github.boulea7.spatialpuzzle.ui.PuzzleDeskSkeleton
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * WP1 骨架屏幕的 JVM 截图测试：在 Robolectric（NATIVE 图形）+ Roborazzi 下渲染
 * **真实 Compose 树**（[PuzzleDeskSkeleton] / [GalleryWindowSkeleton]，含 PICO
 * design Button/Text 与 Canvas 品牌图形），输出 PNG 到 `store.screens.dir`
 * （Gradle Test 任务注入；普通 testDebugUnitTest 落到 app/build/store-screens，
 * `:app:recordStoreScreens` 直接写入 store/screens/）。
 *
 * Spatial 容器宿主（DefaultWindowContainer / WindowContainer /
 * LocalSpatialNavigator）不在 JVM 渲染范围内：导航通过 `onOpenGallery` 回调
 * 注入空实现，与 wordspace StoreScreenScreenshotTest 同一策略。
 *
 * 尺寸契约（dp × xhdpi density 2）：
 * - W1 MainPlanarWindow 默认 1280×860dp → 2560×1720 px；
 * - W2 puzzle_gallery 760×880dp → 1520×1760 px。
 *
 * 每个用例断言 PNG 已写出、体积合理且 IHDR 尺寸精确，防止截图静默 no-op
 * （roborazzi.test.record=true 由 Gradle 任务设置）。
 */
@RunWith(RobolectricTestRunner::class)
class SkeletonScreenScreenshotTest {

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun deskSkeletonChinese() {
        captureSkeletonPng(
            fileName = "real-desk-skeleton-zh.png",
            expectedWidthPx = DESK_WIDTH_PX,
            expectedHeightPx = DESK_HEIGHT_PX,
        ) {
            PuzzleDeskSkeleton(locale = PuzzleLocale.ZH_CN, onToggleLocale = { }, onOpenGallery = { })
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun deskSkeletonEnglish() {
        captureSkeletonPng(
            fileName = "real-desk-skeleton-en.png",
            expectedWidthPx = DESK_WIDTH_PX,
            expectedHeightPx = DESK_HEIGHT_PX,
        ) {
            PuzzleDeskSkeleton(locale = PuzzleLocale.EN_US, onToggleLocale = { }, onOpenGallery = { })
        }
    }

    @Test
    @Config(qualifiers = GALLERY_QUALIFIERS, application = Application::class)
    fun gallerySkeletonChinese() {
        captureSkeletonPng(
            fileName = "real-gallery-skeleton-zh.png",
            expectedWidthPx = GALLERY_WIDTH_PX,
            expectedHeightPx = GALLERY_HEIGHT_PX,
        ) {
            GalleryWindowSkeleton(locale = PuzzleLocale.ZH_CN)
        }
    }

    @Test
    @Config(qualifiers = GALLERY_QUALIFIERS, application = Application::class)
    fun gallerySkeletonEnglish() {
        captureSkeletonPng(
            fileName = "real-gallery-skeleton-en.png",
            expectedWidthPx = GALLERY_WIDTH_PX,
            expectedHeightPx = GALLERY_HEIGHT_PX,
        ) {
            GalleryWindowSkeleton(locale = PuzzleLocale.EN_US)
        }
    }

    private fun captureSkeletonPng(
        fileName: String,
        expectedWidthPx: Int,
        expectedHeightPx: Int,
        content: @Composable () -> Unit,
    ) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) { content() }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.absolutePath} (${out.length()} bytes)", out.length() > 20_000)
        val (width, height) = readPngDimensions(out)
        assertTrue("screenshot has no decodable dimensions: ${out.absolutePath}", width > 0 && height > 0)
        assertTrue(
            "unexpected size for $fileName: ${width}x$height, expected ${expectedWidthPx}x$expectedHeightPx " +
                "(panel dp x xhdpi density 2)",
            width == expectedWidthPx && height == expectedHeightPx,
        )
        println("SKELETON_SCREEN $fileName ${width}x${height} ${out.length()}B -> ${out.absolutePath}")
    }

    /** Parses the PNG IHDR width/height (big-endian uint32 at bytes 16..23). */
    private fun readPngDimensions(png: File): Pair<Int, Int> {
        DataInputStream(FileInputStream(png)).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            check(signature.contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            )) {
                "not a PNG: ${png.absolutePath}"
            }
            input.readInt() // IHDR chunk length
            val type = ByteArray(4)
            input.readFully(type)
            check(type.contentEquals("IHDR".toByteArray())) { "missing IHDR: ${png.absolutePath}" }
            val width = input.readInt()
            val height = input.readInt()
            return width to height
        }
    }

    companion object {
        // Panel dp sizes from AndroidManifest (MainPlanarWindow 1280x860) and
        // SpatialPuzzleApp (puzzle_gallery 760x880), rendered at xhdpi density 2.
        private const val DESK_QUALIFIERS = "w1280dp-h860dp-xhdpi"
        private const val GALLERY_QUALIFIERS = "w760dp-h880dp-xhdpi"
        private const val DESK_WIDTH_PX = 1280 * 2
        private const val DESK_HEIGHT_PX = 860 * 2
        private const val GALLERY_WIDTH_PX = 760 * 2
        private const val GALLERY_HEIGHT_PX = 880 * 2
    }
}
