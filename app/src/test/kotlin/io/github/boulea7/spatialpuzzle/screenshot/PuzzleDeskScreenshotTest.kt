package io.github.boulea7.spatialpuzzle.screenshot

import android.app.Application
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import io.github.boulea7.spatialpuzzle.data.CropFrame
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme
import io.github.boulea7.spatialpuzzle.ui.CropScreen
import io.github.boulea7.spatialpuzzle.ui.PuzzleDesk
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * WP7 W1 对局台真实帧截图测试（Robolectric NATIVE 图形 + Roborazzi）：
 * 渲染真实 [PuzzleDesk]（真实 PuzzleController 固定种子对局 + 直接解码仓内
 * 14 张原创场景 JPEG 的 [FixturePieceArtSource]，切片走生产
 * [io.github.boulea7.spatialpuzzle.data.GalleryRepository.slicePieces]）与
 * [CropScreen]，断言 PNG 写出、体积合理且 IHDR 尺寸精确。
 *
 * 尺寸契约（dp × xhdpi density 2）：W1 默认 1280×860dp → 2560×1720px。
 * 输出目录由 `store.screens.dir` 注入：
 * - 普通 `testDebugUnitTest` → app/build/store-screens（不碰 tracked 帧）；
 * - `:app:recordStoreScreens`（与兼容别名 `:app:recordPuzzleScreens` 同过滤器）
 *   → store/screens/（提交的商店/文档帧）。
 *
 * 必需帧：real-desk-zh.png、real-desk-en.png、real-desk-n3-zh.png、
 * real-desk-n5-zh.png（布局回归）、real-complete-zh.png、real-crop-zh.png。
 */
@RunWith(RobolectricTestRunner::class)
class PuzzleDeskScreenshotTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realDeskChineseMidGame() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.ZH_CN,
            lockedCount = 3,
            withHint = true,
        )
        capturePng(
            fileName = "real-desk-zh.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleDesk(
                controller = bundle.controller,
                artSource = FixturePieceArtSource(),
                onOpenGallery = {},
                onOpenSettings = {},
                screenshotSettled = true,
                spatialChrome = false,
            )
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realDeskEnglishMidGame() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.EN_US,
            lockedCount = 5,
            withHint = false,
        )
        capturePng(
            fileName = "real-desk-en.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleDesk(
                controller = bundle.controller,
                artSource = FixturePieceArtSource(),
                onOpenGallery = {},
                onOpenSettings = {},
                screenshotSettled = true,
                spatialChrome = false,
            )
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realDeskN3ChineseLayoutCheck() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.ZH_CN,
            lockedCount = 3,
            withHint = false,
            gridN = 3,
        )
        capturePng(
            fileName = "real-desk-n3-zh.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleDesk(
                controller = bundle.controller,
                artSource = FixturePieceArtSource(),
                onOpenGallery = {},
                onOpenSettings = {},
                screenshotSettled = true,
                spatialChrome = false,
            )
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realDeskN5ChineseLayoutCheck() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.ZH_CN,
            lockedCount = 4,
            withHint = false,
            gridN = 5,
        )
        capturePng(
            fileName = "real-desk-n5-zh.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleDesk(
                controller = bundle.controller,
                artSource = FixturePieceArtSource(),
                onOpenGallery = {},
                onOpenSettings = {},
                screenshotSettled = true,
                spatialChrome = false,
            )
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realCompleteChinese() {
        val bundle = PuzzleScreenshotFixtures.completedBundle(tempFolder.root)
        capturePng(
            fileName = "real-complete-zh.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleDesk(
                controller = bundle.controller,
                artSource = FixturePieceArtSource(),
                onOpenGallery = {},
                onOpenSettings = {},
                screenshotSettled = true,
                spatialChrome = false,
            )
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realCropChinese() {
        val bitmap = PuzzleScreenshotFixtures.cropBitmap()
        capturePng(
            fileName = "real-crop-zh.png",
            expectedWidthPx = PuzzleScreenshotFixtures.DESK_WIDTH_PX,
            expectedHeightPx = PuzzleScreenshotFixtures.DESK_HEIGHT_PX,
        ) {
            PuzzleTheme(settings = PuzzleSettings()) {
                CropScreen(
                    sourceBitmap = bitmap,
                    strings = PuzzleStringsBank.ZH_CN,
                    onConfirm = {},
                    onCancel = {},
                    initialFrame = CropFrame(centerU = 0.5, centerV = 0.5, side = 0.72),
                )
            }
        }
    }

    private fun capturePng(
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
        println("PUZZLE_SCREEN $fileName ${width}x$height ${out.length()}B -> ${out.absolutePath}")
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

    private companion object {
        const val DESK_QUALIFIERS = "w1280dp-h860dp-xhdpi"
    }
}
