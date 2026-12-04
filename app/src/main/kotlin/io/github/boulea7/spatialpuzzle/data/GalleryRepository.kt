package io.github.boulea7.spatialpuzzle.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

/**
 * 内置图库与用户图片的读取仓库（WP5，SPEC §3.3/§3.2）。
 *
 * - 清单从 `assets/gallery/gallery.json` 经 [GalleryManifestParser] 读取；
 * - 内置图位图从 AssetManager 解码，[builtinBitmap] 按 `maxPx` 采样、
 *   [sourceBitmap] 取 1536 全尺寸；
 * - 用户图从 [UserImageEntry.privatePath]（管线自持副本）解码；
 * - [slicePieces] 把正方形源图切成 n×n 片；
 * - [SliceCache] 提供进程内 LruCache（按 KB、约 1/8 堆）与可选磁盘缓存。
 *
 * 本类的 Bitmap 方法是 Android 层；几何/采样数学在纯 Kotlin 的
 * [ImageDecodeMath] / [CropGeometry]，JVM 测试覆盖。
 */
class GalleryRepository(
    private val appContext: Context,
    val manifest: GalleryManifest = loadManifest(appContext),
    private val cacheRoot: File = File(appContext.filesDir, "spatialpuzzle/cache"),
) {

    /** 14 张内置图清单（顺序即 gallery.json 顺序）。 */
    val images: List<GalleryImage> get() = manifest.images

    fun image(id: String): GalleryImage? = manifest.byId(id)

    /**
     * 解码内置图并把最长边采样到 ≤ [maxPx]（2 的幂 inSampleSize，
     * 复用 [inSampleSize] 纯数学）。Asset 读取用 AssetManager.open。
     */
    fun builtinBitmap(id: String, maxPx: Int): Bitmap? {
        val entry = manifest.byId(id) ?: return null
        return decodeAssetSampled("gallery/${entry.file}", maxPx)
    }

    /** 内置图全尺寸源位图（打包产物为 1536×1536）。 */
    fun sourceBitmap(id: String): Bitmap? = builtinBitmap(id, GALLERY_SOURCE_PX)

    /** 解码用户导入图的私有副本，最长边 ≤ [maxPx]。 */
    fun userBitmap(entry: UserImageEntry, maxPx: Int): Bitmap? =
        decodeFileSampled(File(entry.privatePath), maxPx)

    /**
     * 按图片键解码源图：`builtin:<id>` 走 assets，`user:<imageId>` 走
     * [userEntries] 索引中的私有路径。供控制器/UI 在不依赖 app 层
     * SelectedImage 类型时使用。
     */
    fun sourceBitmapForKey(imageKey: String, userEntries: List<UserImageEntry>, maxPx: Int): Bitmap? {
        if (imageKey.startsWith(BUILTIN_KEY_PREFIX)) {
            return builtinBitmap(imageKey.removePrefix(BUILTIN_KEY_PREFIX), maxPx)
        }
        if (imageKey.startsWith(USER_KEY_PREFIX)) {
            val id = imageKey.removePrefix(USER_KEY_PREFIX)
            val entry = userEntries.firstOrNull { it.id == id } ?: return null
            return userBitmap(entry, maxPx)
        }
        return null
    }

    private fun decodeAssetSampled(assetPath: String, maxPx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.assets.open(assetPath).use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sample = inSampleSize(bounds.outWidth, bounds.outHeight, maxPx)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            appContext.assets.open(assetPath).use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        const val GALLERY_SOURCE_PX: Int = 1536
        const val BUILTIN_KEY_PREFIX: String = "builtin:"
        const val USER_KEY_PREFIX: String = "user:"

        /** 从 AssetManager 读取并解析 gallery.json（失败抛异常，资产是打包必需项）。 */
        fun loadManifest(context: Context): GalleryManifest {
            val json = context.assets.open("gallery/gallery.json").bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            return GalleryManifestParser.parse(json)
        }

        /** 文件路径采样解码（用户私有副本 / 磁盘缓存）。 */
        fun decodeFileSampled(file: File, maxPx: Int): Bitmap? {
            return try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                val sample = inSampleSize(bounds.outWidth, bounds.outHeight, maxPx)
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    },
                )
            } catch (_: Throwable) {
                null
            }
        }

        /**
         * 把正方形源图切成 n×n 片（行优先，片 id 约定 `"r-c"` 与
         * [io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout] 一致）。
         * 先取居中正方形（边长 = min(w,h)），再按 [slicePx] 整数等分；
         * 返回列表顺序为 r 行 c 列行优先，调用方按 piece.id 取用。
         * 每片是独立 Bitmap（createBitmap 子图），源图可在切片后回收。
         */
        fun slicePieces(source: Bitmap, n: Int): List<Bitmap> {
            require(n > 0) { "n must be positive, was $n" }
            val side = minOf(source.width, source.height)
            val left = (source.width - side) / 2
            val top = (source.height - side) / 2
            val cell = slicePx(side, n)
            val pieces = ArrayList<Bitmap>(n * n)
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val x = left + c * cell
                    val y = top + r * cell
                    // 最后一片吃到边界，避免整数除法留下 1..n-1 px 残边。
                    val w = if (c == n - 1) side - c * cell else cell
                    val h = if (r == n - 1) side - r * cell else cell
                    pieces += Bitmap.createBitmap(source, x, y, w, h)
                }
            }
            return pieces
        }
    }
}

/**
 * 切片位图缓存（WP5，SPEC §3.2）。
 *
 * 内存层是 [LruCache]，容量按 KB 计、约为最大堆的 1/8（默认下限 64 MiB 的
 * KB 数）；`sizeOf` 用 `Bitmap.getByteCount()/1024`。可选磁盘层位于
 * `filesDir/spatialpuzzle/cache/<puzzleId>/<pieceId>.png`，重开同局可直接
 * 读盘（PNG 无损；磁盘写由调用方在 IO 线程经 [persist] 触发）。
 *
 * 生命周期：切换/清除对局时调 [evictPuzzle] 移除该 puzzle 的内存条目并删除
 * 磁盘目录；[recycleAll] 用于进程级清理（调用方须确保 UI 不再引用这些位图）。
 * LruCache 淘汰的位图不自动 recycle——Compose/Canvas 可能仍持有引用，
 * 回收只在显式 [recycleEvicted] / [recycleAll] 且无引用时由调用方决定。
 */
class SliceCache(
    private val diskRoot: File? = null,
    maxMemoryKb: Int = (Runtime.getRuntime().maxMemory() / 8L / 1024L)
        .toInt().coerceAtLeast(MIN_MEMORY_CACHE_KB),
) {

    private val memory = object : LruCache<String, Bitmap>(maxMemoryKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    /** 内存键：`<puzzleId>/<pieceId>`。 */
    private fun key(puzzleId: String, pieceId: String): String = "$puzzleId/$pieceId"

    /** 取切片：先内存，未命中再读磁盘（读到后回填内存）。 */
    fun get(puzzleId: String, pieceId: String): Bitmap? {
        val k = key(puzzleId, pieceId)
        memory.get(k)?.let { return it }
        val disk = diskFile(puzzleId, pieceId)
        if (disk != null && disk.exists()) {
            val bitmap = GalleryRepository.decodeFileSampled(disk, Int.MAX_VALUE)
            if (bitmap != null) {
                memory.put(k, bitmap)
                return bitmap
            }
        }
        return null
    }

    /** 放入内存缓存（不写盘；写盘用 [persist]）。 */
    fun put(puzzleId: String, pieceId: String, bitmap: Bitmap) {
        memory.put(key(puzzleId, pieceId), bitmap)
    }

    /** 把切片以 PNG 写入磁盘缓存（应在 IO 线程调用）；失败静默（缓存可重建）。 */
    fun persist(puzzleId: String, pieceId: String, bitmap: Bitmap): Boolean {
        val target = diskFile(puzzleId, pieceId) ?: return false
        return try {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** 该 puzzle 的磁盘缓存文件。 */
    fun diskFile(puzzleId: String, pieceId: String): File? {
        val root = diskRoot ?: return null
        // 防路径穿越：id 只允许字母数字、'-'、'_'。
        if (!SAFE_ID.matches(puzzleId) || !SAFE_ID.matches(pieceId)) return null
        return File(File(root, puzzleId), "$pieceId.png")
    }

    /** 淘汰一个对局的全部内存条目并删除其磁盘缓存目录（切换对局时调用）。 */
    fun evictPuzzle(puzzleId: String) {
        val prefix = "$puzzleId/"
        val snapshot = memory.snapshot()
        snapshot.keys.forEach { k ->
            if (k.startsWith(prefix)) memory.remove(k)
        }
        diskRoot?.let { root ->
            val dir = File(root, puzzleId)
            if (dir.isDirectory) deleteRecursively(dir)
        }
    }

    /** 清空全部内存缓存（不 recycle；见类注释）。 */
    fun clearMemory() {
        memory.evictAll()
    }

    /** 清空内存并 recycle 所有缓存位图（仅在确认无 UI 引用时调用）。 */
    fun recycleAll() {
        val snapshot = memory.snapshot()
        snapshot.values.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
        memory.evictAll()
    }

    private fun deleteRecursively(dir: File) {
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) deleteRecursively(child) else child.delete()
        }
        dir.delete()
    }

    companion object {
        /** 内存缓存下限 64 MiB（KB），避免小堆设备上缓存过小。 */
        const val MIN_MEMORY_CACHE_KB: Int = 64 * 1024

        /** puzzleId/pieceId 安全字符（与 `<imageId>-<n>-<seed>` 与 `r-c` 兼容）。 */
        private val SAFE_ID = Regex("[A-Za-z0-9_-]+")
    }
}
