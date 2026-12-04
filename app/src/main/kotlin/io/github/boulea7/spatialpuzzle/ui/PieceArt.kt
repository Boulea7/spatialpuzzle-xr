package io.github.boulea7.spatialpuzzle.ui

import android.graphics.Bitmap
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.GalleryRepository

/**
 * 棋盘 / 完成卡位图来源（WP7）。UI 只依赖这个同步小接口：
 * - 生产实现 [GalleryPieceArtSource] 经 [GalleryRepository] 解码内置资产 /
 *   用户私有副本，并用 [GalleryRepository.slicePieces] 按 image+n 切片缓存；
 * - JVM 截图测试注入确定性假源（生成原创纹理后走同一个 slicePieces），
 *   使 Roborazzi 帧不依赖 AssetManager 解码时序。
 *
 * 实现方负责切片位图的缓存与切局回收（SPEC §8.3：切换对局 recycle/缓存淘汰）。
 */
interface PieceArtSource {
    /** 当前图片的正方形源位图（完成卡整图淡入用）；解码失败返回 null。 */
    fun sourceFor(image: SelectedImage?, n: Int): Bitmap?

    /** 按 n×n 行优先返回切片（片 id `"r-c"` 与领域约定一致）；失败返回 null。 */
    fun slicesFor(image: SelectedImage?, n: Int): List<Bitmap>?
}

/**
 * 生产位图源：单条当前对局缓存（源图 + 当前 image+n 切片）。
 * 切换 image/n 时回收上一组切片；源图保留到下一张图解码后回收，
 * 供完成卡复用整图。所有方法在主线程组合 `remember` 中调用；
 * 解码采样到 1536（内置资产原生尺寸），切片后单片约 307–512px，
 * 满足 1280×860 窗下棋盘格 ~160dp @density2（320px）的清晰度。
 */
class GalleryPieceArtSource(
    private val repository: GalleryRepository,
) : PieceArtSource {

    private var cachedImageKey: String? = null
    private var cachedSource: Bitmap? = null

    private var cachedSliceKey: String? = null
    private var cachedSlices: List<Bitmap>? = null

    override fun sourceFor(image: SelectedImage?, n: Int): Bitmap? {
        val key = imageKey(image) ?: return null
        cachedSource?.takeIf { cachedImageKey == key && !it.isRecycled }?.let { return it }
        val decoded = when (image) {
            is SelectedImage.Builtin -> repository.sourceBitmap(image.id)
            is SelectedImage.User -> repository.userBitmap(image.entry, GalleryRepository.GALLERY_SOURCE_PX)
            null -> null
        } ?: return null
        cachedSource?.takeIf { it !== decoded && !it.isRecycled }?.recycle()
        cachedImageKey = key
        cachedSource = decoded
        return decoded
    }

    override fun slicesFor(image: SelectedImage?, n: Int): List<Bitmap>? {
        val key = imageKey(image) ?: return null
        val sliceKey = "$key#$n"
        cachedSlices?.takeIf { cachedSliceKey == sliceKey && it.none { b -> b.isRecycled } }?.let { return it }
        val source = sourceFor(image, n) ?: return null
        val slices = GalleryRepository.slicePieces(source, n)
        cachedSlices?.forEach { bmp -> runCatching { if (!bmp.isRecycled) bmp.recycle() } }
        cachedSliceKey = sliceKey
        cachedSlices = slices
        return slices
    }

    /** 切局 / 清除数据时释放全部缓存位图。 */
    fun clear() {
        cachedSlices?.forEach { bmp -> runCatching { if (!bmp.isRecycled) bmp.recycle() } }
        cachedSlices = null
        cachedSliceKey = null
        cachedSource?.let { runCatching { if (!it.isRecycled) it.recycle() } }
        cachedSource = null
        cachedImageKey = null
    }

    private fun imageKey(image: SelectedImage?): String? = when (image) {
        null -> null
        is SelectedImage.Builtin -> "builtin:${image.id}"
        is SelectedImage.User -> "user:${image.entry.id}"
    }
}
