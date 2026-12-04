package io.github.boulea7.spatialpuzzle.screenshot

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleControllerTestFactory
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.app.TestControllerBundle
import io.github.boulea7.spatialpuzzle.data.GalleryRepository
import io.github.boulea7.spatialpuzzle.data.UserImageEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.MutableClock
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleIntent
import io.github.boulea7.spatialpuzzle.ui.GalleryThumbSource
import io.github.boulea7.spatialpuzzle.ui.PieceArtSource
import java.io.File
import java.util.Random

/**
 * WP7 Roborazzi 截图夹具：在 JVM/Robolectric 下用真实 [PuzzleController]
 * （TemporaryFolder 下的真实 JSON Store + 内存设置 + DirectPuzzleIo +
 * FixedSeedSource(88213)）构造确定性对局状态，并用 [FixturePieceArtSource]
 * 生成原创红砖纹理位图、走生产 [GalleryRepository.slicePieces] 切片，
 * 使截图帧不依赖 AssetManager 解码时序。
 *
 * 帧契约：
 * - [midGameBundle]：bricks051 / 4×4 / seed 88213，锁定前 [lockedCount] 片，
 *   计时推进到 04:12；[withHint] 时保留 3s 提示标记（截图 settled 画静态帧）；
 * - [completedBundle]：按 PuzzleControllerTest  proven 序列逐片放对 16 片，
 *   进入 COMPLETED 并生成完成结算 / 新纪录；
 * - [cropBitmap]：1200×900 确定性砖纹，供 real-crop-zh。
 */
object PuzzleScreenshotFixtures {

    const val FIXED_SEED: Long = PuzzleControllerTestFactory.FIXED_SEED // 88213

    /** 1280×860dp @xhdpi 的 IHDR 像素尺寸。 */
    const val DESK_WIDTH_PX: Int = 2560
    const val DESK_HEIGHT_PX: Int = 1720

    fun midGameBundle(
        tempRoot: File,
        locale: LocaleTag = LocaleTag.ZH_CN,
        lockedCount: Int = 3,
        withHint: Boolean = true,
    ): TestControllerBundle {
        val clock = MutableClock(PuzzleControllerTestFactory.START_MS)
        val bundle = PuzzleControllerTestFactory.create(
            tempRoot = tempRoot,
            clock = clock,
            settings = PuzzleSettings(locale = locale, onboardingSeen = true),
            seedSource = io.github.boulea7.spatialpuzzle.app.FixedSeedSource(FIXED_SEED),
        )
        val controller = bundle.controller
        controller.startNewGame(SelectedImage.Builtin("bricks051"), n = 4, seed = FIXED_SEED)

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
        controller.startNewGame(SelectedImage.Builtin("bricks051"), n = 4, seed = FIXED_SEED)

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

    /** 1200×900 红砖纹理（4:3），供裁剪屏 Fit 映射与 0.72 方框演示。 */
    fun cropBitmap(): Bitmap = renderBrickTexture(width = 1200, height = 900, seed = 20261204)

    /**
     * W8 图库帧夹具：同一 bricks051 依次通关 3×3 / 4×4 / 5×5，使每张内置卡的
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
            controller.startNewGame(SelectedImage.Builtin("bricks051"), n = n, seed = FIXED_SEED + n)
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

    /** 1024×1024 正方形砖纹（棋盘源图 / 切片）。 */
    fun deskSourceBitmap(): Bitmap = renderBrickTexture(width = 1024, height = 1024, seed = 88213)

    /**
     * 确定性原创红砖纹理：暖灰砂浆底 + 错缝红砖（每砖颜色由种子决定）+
     * 少量噪点与砖面高光，保证切片后每片色彩可辨、拼合有连续纹理。
     */
    fun renderBrickTexture(width: Int, height: Int, seed: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rng = Random(seed)

        // 砂浆底。
        canvas.drawColor(AndroidColor.rgb(0xD8, 0xCB, 0xB8))

        val mortar = 5f
        val brickH = height / 14f
        val brickW = width / 6f
        val brickPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowCount = kotlin.math.ceil(height / brickH).toInt() + 1
        for (row in 0 until rowCount) {
            val y = row * brickH
            val offsetX = if (row % 2 == 0) 0f else -brickW / 2f
            var col = -1
            var x = offsetX - brickW
            while (x < width + brickW) {
                col++
                val base = intArrayOf(0xA8, 0x44, 0x2F)
                val vary = rng.nextInt(-18, 20)
                val r = (base[0] + vary).coerceIn(0x60, 0xD0)
                val g = (base[1] + rng.nextInt(-12, 14)).coerceIn(0x28, 0x70)
                val b = (base[2] + rng.nextInt(-10, 12)).coerceIn(0x1E, 0x58)
                brickPaint.color = AndroidColor.rgb(r, g, b)
                val rect = RectF(
                    x + mortar,
                    y + mortar,
                    x + brickW - mortar,
                    y + brickH - mortar,
                )
                canvas.drawRoundRect(rect, 3f, 3f, brickPaint)

                // 砖面顶部高光 + 底部暗边，增加切片立体感。
                shadePaint.color = AndroidColor.argb(28, 0xFF, 0xE0, 0xC8)
                canvas.drawRect(rect.left + 2f, rect.top + 2f, rect.right - 2f, rect.top + brickH * 0.18f, shadePaint)
                shadePaint.color = AndroidColor.argb(34, 0x3A, 0x14, 0x0C)
                canvas.drawRect(rect.left + 2f, rect.bottom - brickH * 0.16f, rect.right - 2f, rect.bottom - 2f, shadePaint)

                // 每砖确定性斑点。
                val dots = 6 + rng.nextInt(8)
                for (d in 0 until dots) {
                    val dx = rect.left + rng.nextFloat() * rect.width()
                    val dy = rect.top + rng.nextFloat() * rect.height()
                    shadePaint.color = AndroidColor.argb(
                        rng.nextInt(18, 46),
                        0x40 + rng.nextInt(30),
                        0x18,
                        0x10,
                    )
                    canvas.drawCircle(dx, dy, 1.2f + rng.nextFloat() * 2.2f, shadePaint)
                }
                x += brickW
            }
        }

        // 全局细噪点，避免大面积平涂。
        val noise = Paint()
        repeat(1400) {
            noise.color = AndroidColor.argb(rng.nextInt(6, 22), 0x2B, 0x26, 0x20)
            canvas.drawPoint(rng.nextFloat() * width, rng.nextFloat() * height, noise)
        }
        return bitmap
    }
}

/**
 * 截图专用 [PieceArtSource]：源位图为确定性砖纹，切片走生产
 * [GalleryRepository.slicePieces]（与真机同一套切分口径），按 n 缓存。
 */
class FixturePieceArtSource(
    private val sourceBitmap: Bitmap = PuzzleScreenshotFixtures.deskSourceBitmap(),
) : PieceArtSource {

    private var sliceN: Int = -1
    private var cachedSlices: List<Bitmap>? = null

    override fun sourceFor(image: SelectedImage?, n: Int): Bitmap? = sourceBitmap

    override fun slicesFor(image: SelectedImage?, n: Int): List<Bitmap>? {
        if (cachedSlices != null && sliceN == n) return cachedSlices
        val slices = GalleryRepository.slicePieces(sourceBitmap, n)
        sliceN = n
        cachedSlices = slices
        return slices
    }
}

/**
 * 截图专用 [GalleryThumbSource]：按图片 id 哈希生成确定性 512 砖纹位图并缓存，
 * 不依赖 Robolectric AssetManager 解码时序；与生产
 * [io.github.boulea7.spatialpuzzle.ui.RepositoryGalleryThumbSource] 同一接缝。
 */
class FixtureGalleryThumbSource : GalleryThumbSource {

    private val cache = LinkedHashMap<String, Bitmap>()

    override fun builtinThumb(id: String): Bitmap? =
        cache.getOrPut("builtin:$id") {
            PuzzleScreenshotFixtures.renderBrickTexture(
                width = THUMB_PX,
                height = THUMB_PX,
                seed = id.hashCode().toLong() and 0xffffffffL,
            )
        }

    override fun userThumb(entry: UserImageEntry): Bitmap? =
        cache.getOrPut("user:${entry.id}") {
            PuzzleScreenshotFixtures.renderBrickTexture(
                width = THUMB_PX,
                height = THUMB_PX,
                seed = entry.id.hashCode().toLong() and 0xffffffffL,
            )
        }

    private companion object {
        const val THUMB_PX: Int = 512
    }
}
