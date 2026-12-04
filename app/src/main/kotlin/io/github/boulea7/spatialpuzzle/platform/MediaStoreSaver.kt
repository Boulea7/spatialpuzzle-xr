package io.github.boulea7.spatialpuzzle.platform

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore

/**
 * 完成图保存到系统相册（WP5，SPEC §3.2/§4 第 14 项）。
 *
 * 走 `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`，相对路径
 * `Pictures/SpatialPuzzle/`，先 `IS_PENDING=1` 写入、压缩 q95 后再置 0 可见。
 * minSdk 32（≥ API 29），**不需要任何存储权限**（SPEC §7.4 面板模式零权限）。
 * 任何失败（Provider 异常 / 压缩失败 / 磁盘）返回 null，调用方显示
 * `save_image_failed` 文案，不崩溃。
 */
object MediaStoreSaver {

    const val ALBUM_RELATIVE_PATH: String = "Pictures/SpatialPuzzle"
    const val JPEG_QUALITY: Int = 95

    /**
     * 保存 [bitmap] 为 JPEG 到 Pictures/SpatialPuzzle，返回可分享/可提示的
     * content Uri；失败返回 null。
     */
    fun saveCompletedJpeg(context: Context, bitmap: Bitmap, quality: Int = JPEG_QUALITY): Uri? {
        val resolver = context.applicationContext.contentResolver
        val displayName = "spatialpuzzle-${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, ALBUM_RELATIVE_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (_: Throwable) {
            null
        } ?: return null

        val compressed = try {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out) && run {
                    out.flush()
                    true
                }
            } ?: false
        } catch (_: Throwable) {
            false
        }

        if (!compressed) {
            // 清理 pending 残项，避免相册出现 0 字节/不可读条目。
            runCatching { resolver.delete(uri, null, null) }
            return null
        }

        val done = ContentValues().apply {
            put(MediaStore.Images.Media.IS_PENDING, 0)
        }
        return try {
            resolver.update(uri, done, null, null)
            uri
        } catch (_: Throwable) {
            // 数据已写入；仅可见性更新失败时仍返回 uri（相册通常在 pending 解除后可见，
            // 这里保守返回 uri，调用方按成功提示；极端情况下用户可在文件管理器找到）。
            uri
        }
    }
}
