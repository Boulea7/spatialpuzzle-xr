package io.github.boulea7.spatialpuzzle.screenshot

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleControllerTestFactory
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.app.TestControllerBundle
import io.github.boulea7.spatialpuzzle.data.GalleryAssetPaths
import io.github.boulea7.spatialpuzzle.data.GalleryRepository
import io.github.boulea7.spatialpuzzle.data.UserImageEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.ui.GalleryThumbSource
import io.github.boulea7.spatialpuzzle.ui.PieceArtSource
import java.io.File
import java.util.Random

/**
 * WP7/WP8 Roborazzi 截图夹具：在 JVM/Robolectric 下用真实 [PuzzleController]
 * （TemporaryFolder 下的真实 JSON Store + 内存设置 + DirectPuzzleIo +
 * FixedSeedSource(88213)）构造确定性对局状态；画面位图直接解码**仓内打包的
 * 真实 14 张原创场景 JPEG**（[ScreenshotArt] 用 Android [BitmapFactory]
 * 直接解码 `app/src/main/assets/gallery/<id>.jpg`，Robolectric NATIVE 图形下
 * 真实解码），切片走生产 [GalleryRepository.slicePieces]，因此商店帧与 APK 内
 * 图片完全一致，不再使用合成红砖占位图。
 *
 * 帧契约：
 * - [midGameBundle]：sunset-mountains / 4×4 / seed 88213，锁定前 [lockedCount] 片，
 *   计时推进到 04:12；[withHint] 时保留静态提示标记（截图 settled 画静态帧）；
 * - [completedBundle]：按 PuzzleControllerTest  proven 序列逐片放对 16 片，
 *   进入 COMPLETED 并生成完成结算 / 新纪录；
 * - [cropBitmap]：1200×900 的日落场景横裁，供 real-crop-zh 的 Fit 映射与 0.72 方框演示。
 */
object PuzzleScreenshotFixtures {

    const val FIXED_SEED: Long = PuzzleControllerTestFactory.FIXED_SEED // 88213

    /** 商店帧主图：图库第一张「日落群山」，与 gallery.json 顺序/种子一致。 */
    const val FIRST_IMAGE_ID: String = "sunset-mountains"

    /** 1280×860dp @xhdpi 的 IHDR 像素尺寸。 */
    const val DESK_WIDTH_PX: Int = 2560
    const val DESK_HEIGHT_PX: Int = 1720

    fun midGameBundle(
        tempRoot: File,
        locale: LocaleTag = LocaleTag.ZH_CN,
        lockedCount: Int = 3,
        withHint: Boolean = true,
        gridN: Int = 4,
    ): TestControllerBundle {
        val clock = MutableClock(PuzzleControllerTestFactory.START_MS)
        val bundle = PuzzleControllerTestFactory.create(
            tempRoot = tempRoot,
            clock = clock,
            settings = PuzzleSettings(locale = locale, onboardingSeen = true, lastGridN = gridN),
            seedSource = io.github.boulea7.spatialpuzzle.app.FixedSeedSource(FIXED_SEED),
        )
        val controller = bundle.controller
        controller.startNewGame(SelectedImage.Builtin(FIRST_IMAGE_ID), n = gridN, seed = FIXED_SEED)

        clock.advance(1_000L)
        controller.handleIntent(PuzzleIntent.Start)

        // 锁定前 lockedCount 片（pieces 行优先，take 即顶部若干片）。
        val pieces = controller.uiState.value.game!!.pieces
        pieces.take(lockedCount).forEach { piece ->
            clock.advance(1_000L)
            controller.onKeyboardPlace(piece.id, piece.target)
        }

        // 把活跃计时推进到 t=263000：Start@11000 → 活跃 252000ms = 04:12。
        clock.advance(263_000L - clock.nowMs())
        if (withHint) controller.hint()
        controller.tick()
        return bundle
    }

    fun completedBundle(tempRoot: File): TestControllerBundle {
        val clock = MutableClock(PuzzleControllerTestFactory.START_MS)
        val bundle = PuzzleControllerTestFactory.create(
            tempRoot = tempRoot,
            clock = clock,
            settings = PuzzleSettings(locale = LocaleTag.ZH_CN, onboardingSeen = true),
            seedSource = io.github.boulea7.spatialpuzzle.app.FixedSeedSource(FIXED_SEED),
        )
        val controller = bundle.controller
        controller.startNewGame(SelectedImage.Builtin(FIRST_IMAGE_ID), n = 4, seed = FIXED_SEED)

        clock.advance(1_000L)
        controller.handleIntent(PuzzleIntent.Start)

        val targets = controller.uiState.value.game!!.pieces.map { it.id to it.target }
        targets.forEach { (pieceId, cell) ->
            clock.advance(1_000L)
            controller.onKeyboardPlace(pieceId, cell)
        }
        // 完成态已结算 16s；再 tick 一次确保发布。
        controller.tick()
        return bundle
    }

    /** 1200×900 日落场景横裁（4:3），供裁剪屏 Fit 映射与 0.72 方框演示。 */
    fun cropBitmap(): Bitmap = ScreenshotArt.cropLandscape(FIRST_IMAGE_ID, width = 1200, height = 900)
        ?: renderUserPlaceholder(1200, 900, seed = 20261204L)

    /**
     * W8 图库帧夹具：同一 [FIRST_IMAGE_ID] 依次通关 3×3 / 4×4 / 5×5，使日落卡的
     * 三档最佳标记与 RecordsView 聚合都有真实数据；再写入两条用户图片索引
     * （私有占位文件；缩略图由 [FixtureGalleryThumbSource] 确定性生成）。
     */
    fun galleryBundle(tempRoot: File, locale: LocaleTag = LocaleTag.ZH_CN): TestControllerBundle {
        val clock = MutableClock(PuzzleControllerTestFactory.START_MS)
        val bundle = PuzzleControllerTestFactory.create(
            tempRoot = tempRoot,
            clock = clock,
            settings = PuzzleSettings(locale = locale, onboardingSeen = true, lastGridN = 4),
            seedSource = io.github.boulea7.spatialpuzzle.app.FixedSeedSource(FIXED_SEED),
        )
        val controller = bundle.controller
        listOf(3, 4, 5).forEach { n ->
            controller.startNewGame(SelectedImage.Builtin(FIRST_IMAGE_ID), n = n, seed = FIXED_SEED + n)
            clock.advance(1_000L)
            controller.handleIntent(PuzzleIntent.Start)
            val targets = controller.uiState.value.game!!.pieces.map { it.id to it.target }
            targets.forEach { (pieceId, cell) ->
                clock.advance(1_000L)
                controller.onKeyboardPlace(pieceId, cell)
            }
            controller.tick()
        }

        val titles = if (locale == LocaleTag.ZH_CN) {
            listOf("我的照片 A", "海边日落")
        } else {
            listOf("My Photo A", "Seaside Sunset")
        }
        titles.forEachIndexed { index, title ->
            val id = "user-shot-${index + 1}"
            val dir = File(bundle.dir, "images/$id").apply { mkdirs() }
            val privateFile = File(dir, "source.jpg")
            privateFile.writeBytes(ByteArray(32) { it.toByte() })
            bundle.galleryIndexStore.upsert(
                UserImageEntry(
                    id = id,
                    title = title,
                    privatePath = privateFile.absolutePath,
                    sourceUriDescription = "photo-picker",
                    importedAtEpochMs = 1_700_000_000_000L + index,
                ),
            )
        }
        controller.refreshGalleryUser()
        return bundle
    }

    /**
     * 用户导入图的确定性占位位图（仅在图库「我的照片」区可见时使用；真实帧中
     * 该区在折叠下方）。暖纸渐变 + 彩色几何，绝不使用红砖纹理。
     */
    fun renderUserPlaceholder(width: Int, height: Int, seed: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rng = Random(seed)
        val top = intArrayOf(0x2F, 0x6F, 0xED)
        val bottom = intArrayOf(0x38, 0xBD, 0xF8)
        val shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            AndroidColor.rgb(top[0], top[1], top[2]),
            AndroidColor.rgb(bottom[0], bottom[1], bottom[2]),
            Shader.TileMode.CLAMP,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        val accents = intArrayOf(0xE0, 0xA9, 0x3B, 0xE8, 0x83, 0x3A, 0x2E, 0x9E, 0x6B, 0xC4, 0x4B, 0x8E)
        repeat(14) {
            val color = AndroidColor.rgb(
                accents[rng.nextInt(accents.size / 3) * 3],
                accents[rng.nextInt(accents.size / 3) * 3 + 1],
                accents[rng.nextInt(accents.size / 3) * 3 + 2],
            )
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; alpha = 200 }
            val cx = rng.nextFloat() * width
            val cy = rng.nextFloat() * height
            val rad = rng.nextFloat() * width * 0.18f + width * 0.05f
            canvas.drawCircle(cx, cy, rad, p)
        }
        return bitmap
    }
}

/**
 * 截图专用真实资产解码：用 Android [BitmapFactory] 直接解码仓库内
 * `app/src/main/assets/gallery` 的打包 JPEG（Robolectric NATIVE 图形在测试
 * JVM 内真实解码，走文件路径而非 AssetManager，时序确定），缩略图按采样 +
 * 缩放降到 512px。按 `id:targetPx` 缓存。
 */
object ScreenshotArt {
    private val cache = LinkedHashMap<String, Bitmap>()

    fun load(id: String, targetPx: Int? = null): Bitmap? {
        val key = "$id:${targetPx ?: "native"}"
        synchronized(cache) {
            cache[key]?.takeIf { !it.isRecycled }?.let { return it }
        }
        val file = File(GalleryAssetPaths.galleryDir(), "$id.jpg")
        if (!file.exists()) return null

        // First pass: read bounds to pick a power-of-two sample for thumbnails.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        if (targetPx != null && bounds.outWidth > targetPx) {
            sample = 1
            while (bounds.outWidth / sample > targetPx * 2) sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }
            .getOrNull() ?: return null
        val result = if (targetPx != null && (decoded.width != targetPx || decoded.height != targetPx)) {
            val scaled = Bitmap.createScaledBitmap(decoded, targetPx, targetPx, true)
            if (scaled !== decoded && !decoded.isRecycled) decoded.recycle()
            scaled
        } else {
            decoded
        }
        synchronized(cache) { cache[key] = result }
        return result
    }

    /** Center-crop a square scene to the requested landscape size and scale. */
    fun cropLandscape(id: String, width: Int, height: Int): Bitmap? {
        val source = load(id, null) ?: return null
        val side = minOf(source.width, source.height)
        val targetAspect = width.toFloat() / height.toFloat()
        val cropW: Int
        val cropH: Int
        if (side.toFloat() / side >= targetAspect) {
            cropH = side
            cropW = (side * targetAspect).toInt().coerceAtMost(side)
        } else {
            cropW = side
            cropH = (side / targetAspect).toInt().coerceAtMost(side)
        }
        val left = (source.width - cropW) / 2
        val top = (source.height - cropH) / 2
        val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH)
        return Bitmap.createScaledBitmap(cropped, width, height, true)
    }
}

/**
 * 截图专用 [PieceArtSource]：源位图与切片都来自真实打包场景 JPEG，切片走生产
 * [GalleryRepository.slicePieces]（与真机同一套切分口径），按 image+n 缓存。
 */
class FixturePieceArtSource : PieceArtSource {

    private var sliceKey: String? = null
    private var cachedSlices: List<Bitmap>? = null

    override fun sourceFor(image: SelectedImage?, n: Int): Bitmap? {
        val id = (image as? SelectedImage.Builtin)?.id ?: PuzzleScreenshotFixtures.FIRST_IMAGE_ID
        return ScreenshotArt.load(id, null)
            ?: ScreenshotArt.load(PuzzleScreenshotFixtures.FIRST_IMAGE_ID, null)
    }

    override fun slicesFor(image: SelectedImage?, n: Int): List<Bitmap>? {
        val id = (image as? SelectedImage.Builtin)?.id ?: PuzzleScreenshotFixtures.FIRST_IMAGE_ID
        val key = "$id#$n"
        cachedSlices?.takeIf { sliceKey == key && it.none { b -> b.isRecycled } }?.let { return it }
        val source = sourceFor(image, n) ?: return null
        val slices = GalleryRepository.slicePieces(source, n)
        sliceKey = key
        cachedSlices = slices
        return slices
    }
}

/**
 * 截图专用 [GalleryThumbSource]：内置卡直接解码真实 512px 场景缩略图
 * （与生产 [io.github.boulea7.spatialpuzzle.ui.RepositoryGalleryThumbSource]
 * 同一接缝、同一 THUMB_PX）；用户图用确定性占位位图。
 */
class FixtureGalleryThumbSource : GalleryThumbSource {

    private val userCache = LinkedHashMap<String, Bitmap>()

    override fun builtinThumb(id: String): Bitmap? = ScreenshotArt.load(id, THUMB_PX)

    override fun userThumb(entry: UserImageEntry): Bitmap? =
        userCache.getOrPut("user:${entry.id}") {
            PuzzleScreenshotFixtures.renderUserPlaceholder(
                width = THUMB_PX,
                height = THUMB_PX,
                seed = entry.id.hashCode().toLong() and 0xffffffffL,
            )
        }

    private companion object {
        const val THUMB_PX: Int = 512
    }
}
