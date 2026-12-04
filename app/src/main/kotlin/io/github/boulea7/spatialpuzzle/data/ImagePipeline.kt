package io.github.boulea7.spatialpuzzle.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory

/**
 * 导入管线的错误码（WP5 / SPEC §3.2）。控制器把错误码映射到双语字符串
 * （`image_unreadable` / `picker_unavailable` 等），管线本身不持有文案。
 */
enum class ImageImportError {
    /** URI/文件打不开或没有图像尺寸（坏 URI、被删除、非图片）。 */
    UNREADABLE,
    /** 尺寸合法但 Bitmap 解码失败（格式不支持 / OOM 等）。 */
    DECODE_FAILED,
    /** 中心正方形裁剪失败。 */
    CROP_FAILED,
    /** 私有副本写入失败（磁盘满 / 目录不可建）。 */
    WRITE_FAILED,
}

/** 管线结果：成功携带自持私有副本与最终像素尺寸；失败携带错误码。 */
sealed class ImagePipelineResult {
    data class Success(
        val imageId: String,
        val sourceFile: File,
        val width: Int,
        val height: Int,
    ) : ImagePipelineResult()

    data class Failure(val error: ImageImportError, val detail: String? = null) : ImagePipelineResult()
}

/**
 * 用户图片导入管线（WP5，SPEC §3.1/§3.2）。
 *
 * 固定顺序（任务契约）：
 * 1. `inJustDecodeBounds` 量尺寸；
 * 2. [inSampleSize] 算 2 的幂采样率，带 `inSampleSize` 解码（目标最长边 2048）；
 * 3. [ExifInterface] 读 orientation，用 [Matrix] 旋转/翻转（竖拍照片方向正确）；
 * 4. 中心正方形裁剪（默认裁剪框 side=1，与 [defaultSquareCrop] 同口径）；
 * 5. [copyPrivateJpeg] 写 `filesDir/spatialpuzzle/images/<imageId>/source.jpg`
 *    （≤2048、JPEG q90），后续全部读私有副本，原 URI/文件删除不影响对局。
 *
 * 所有 Bitmap/IO 工作在注入的单线程守护 Executor（默认 `sp-puzzle-io`）上执行；
 * [processUri] 是阻塞实现，[importUriAsync] 把它派发到 IO 线程并回调。
 * 任何异常都被捕获为 [ImagePipelineResult.Failure]，绝不抛到主线程。
 */
class ImagePipeline(
    private val appContext: Context,
    private val ioExecutor: Executor = defaultIoExecutor(),
) {

    /** 异步处理 content:// URI（Photo Picker / SAF / 分享 / GazeDrop 文档 URI）。 */
    fun importUriAsync(uri: Uri, imageId: String, callback: (ImagePipelineResult) -> Unit) {
        ioExecutor.execute { callback(processUri(uri, imageId)) }
    }

    /** 异步处理文件路径（测试或文件通道）。 */
    fun importFileAsync(file: File, imageId: String, callback: (ImagePipelineResult) -> Unit) {
        ioExecutor.execute { callback(processFile(file, imageId)) }
    }

    /** 阻塞执行完整 URI 管线；供 [ImportService] 在其 IO 调度上调用。 */
    fun processUri(uri: Uri, imageId: String): ImagePipelineResult {
        return try {
            val resolver = appContext.contentResolver
            val bounds = readBounds { resolver.openInputStream(uri) }
                ?: return failure(ImageImportError.UNREADABLE, "bounds unavailable for $uri")
            if (bounds.width <= 0 || bounds.height <= 0) {
                return failure(ImageImportError.UNREADABLE, "bad bounds ${bounds.width}x${bounds.height}")
            }

            val sample = inSampleSize(bounds.width, bounds.height, SOURCE_MAX_PX)
            val decoded = decodeSampledStream({ resolver.openInputStream(uri) }, sample) ?: return failure(
                ImageImportError.DECODE_FAILED, "decode returned null for $uri",
            )

            val orientation = readExifOrientation { resolver.openInputStream(uri) }
            val oriented = applyOrientationMatrix(decoded, orientation)
            val cropped = centerSquareCrop(oriented) ?: return failure(
                ImageImportError.CROP_FAILED, "center crop failed",
            )
            val sourceFile = copyPrivateJpeg(cropped, imageId, appContext.filesDir)
                ?: return failure(ImageImportError.WRITE_FAILED, "write private jpeg failed for $imageId")

            ImagePipelineResult.Success(imageId, sourceFile, cropped.width, cropped.height)
        } catch (t: Throwable) {
            failure(ImageImportError.UNREADABLE, t.message)
        }
    }

    /** 阻塞执行文件路径管线（与 [processUri] 同构，EXIF 直接读文件）。 */
    fun processFile(file: File, imageId: String): ImagePipelineResult {
        return try {
            if (!file.exists() || !file.isFile) {
                return failure(ImageImportError.UNREADABLE, "missing file ${file.absolutePath}")
            }
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return failure(ImageImportError.UNREADABLE, "bad bounds for ${file.name}")
            }
            val sample = inSampleSize(boundsOptions.outWidth, boundsOptions.outHeight, SOURCE_MAX_PX)
            val decoded = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            ) ?: return failure(ImageImportError.DECODE_FAILED, "decode null for ${file.name}")

            val orientation = try {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL,
                )
            } catch (_: Throwable) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val oriented = applyOrientationMatrix(decoded, orientation)
            val cropped = centerSquareCrop(oriented) ?: return failure(
                ImageImportError.CROP_FAILED, "center crop failed",
            )
            val sourceFile = copyPrivateJpeg(cropped, imageId, appContext.filesDir)
                ?: return failure(ImageImportError.WRITE_FAILED, "write private jpeg failed for $imageId")
            ImagePipelineResult.Success(imageId, sourceFile, cropped.width, cropped.height)
        } catch (t: Throwable) {
            failure(ImageImportError.UNREADABLE, t.message)
        }
    }

    // ------------------------------------------------------------- helpers

    private fun readBounds(open: () -> InputStream?): Bounds? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = open() ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, options) }
        return Bounds(options.outWidth, options.outHeight)
    }

    private fun readExifOrientation(open: () -> InputStream?): Int = try {
        val stream = open() ?: return ExifInterface.ORIENTATION_NORMAL
        stream.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL,
            )
        }
    } catch (_: Throwable) {
        // EXIF 读取失败不阻断导入：按正常方向使用解码位图。
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun failure(error: ImageImportError, detail: String?): ImagePipelineResult.Failure =
        ImagePipelineResult.Failure(error, detail)

    companion object {
        /** 源图最长边上限（SPEC §3.2：输出 ≤2048；5×5 每片约 410px 足够）。 */
        const val SOURCE_MAX_PX: Int = 2048

        /** 私有副本 JPEG 质量（SPEC §3.1：q90）。 */
        const val PRIVATE_JPEG_QUALITY: Int = 90

        /** 私有图片根目录名（filesDir/spatialpuzzle/images）。 */
        const val IMAGES_DIR: String = "images"

        /** 单线程守护 IO 执行器，线程名固定为 sp-puzzle-io（SPEC §8.3）。 */
        fun defaultIoExecutor(): Executor = Executors.newSingleThreadExecutor(object : ThreadFactory {
            private val group = ThreadGroup("spatialpuzzle-io")
            override fun newThread(runnable: Runnable): Thread =
                Thread(group, runnable, "sp-puzzle-io").apply { isDaemon = true }
        })

        /** 带 [sampleSize] 的流解码（ARGB_8888）；失败返回 null。 */
        fun decodeSampledStream(open: () -> InputStream?, sampleSize: Int): Bitmap? {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val stream = open() ?: return null
            return stream.use { BitmapFactory.decodeStream(it, null, options) }
        }

        /**
         * 按 EXIF orientation 应用旋转/翻转矩阵（Android 官方推荐映射表）。
         * 单位矩阵时原样返回；产生新位图时回收旧位图，避免 2048² 双份驻留。
         */
        fun applyOrientationMatrix(src: Bitmap, orientation: Int): Bitmap {
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.setRotate(90f)
                    matrix.preScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.setRotate(270f)
                    matrix.preScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
                else -> return src
            }
            val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            if (rotated !== src) src.recycle()
            return rotated
        }

        /**
         * 中心正方形裁剪：取短边全长为边长、居中（与 [defaultSquareCrop]
         * side=1 的默认裁剪同口径）。已是正方形时原样返回。
         */
        fun centerSquareCrop(src: Bitmap): Bitmap? {
            val side = minOf(src.width, src.height)
            if (side <= 0) return null
            val left = (src.width - side) / 2
            val top = (src.height - side) / 2
            if (src.width == side && src.height == side) return src
            val cropped = Bitmap.createBitmap(src, left, top, side, side)
            if (cropped !== src) src.recycle()
            return cropped
        }

        /**
         * 把处理后的源图写为私有自持副本
         * `<filesDir>/spatialpuzzle/images/<imageId>/source.jpg`（JPEG q90）。
         * 失败返回 null（调用方映射 [ImageImportError.WRITE_FAILED]）。
         */
        fun copyPrivateJpeg(bitmap: Bitmap, imageId: String, filesDir: File): File? {
            return try {
                val dir = File(File(filesDir, "spatialpuzzle"), "$IMAGES_DIR/$imageId")
                if (!dir.exists() && !dir.mkdirs()) return null
                val outFile = File(dir, "source.jpg")
                FileOutputStream(outFile).use { fos ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, PRIVATE_JPEG_QUALITY, fos)) {
                        return null
                    }
                    fos.flush()
                }
                outFile
            } catch (_: Throwable) {
                null
            }
        }
    }
}

/** 解码边界（纯数据，避免在管线签名里暴露 BitmapFactory.Options）。 */
private data class Bounds(val width: Int, val height: Int)
