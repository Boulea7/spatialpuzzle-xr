package io.github.boulea7.spatialpuzzle.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 正方形裁剪框纯几何（SPEC §3.2「正方形裁剪框」）。
 *
 * 坐标约定：[CropFrame.centerU]/[CropFrame.centerV] 是裁剪中心在源图
 * 宽/高方向上的归一化坐标（0..1，分别相对 srcW/srcH）；[CropFrame.side]
 * 是 1:1 正方形边长，**以源图短边为基准**的比例（∈ (0,1]）：
 * 源像素正方形边长 = `side * min(srcW, srcH)`。
 *
 * 这样默认裁剪 `side=1` 即取短边全长的居中正方形（4000×3000 → 3000×3000），
 * 与 WP5 `ImagePipeline` 的中心裁剪、EXIF 尺寸交换表共用同一口径。
 * 本文件零 Android import，JVM 可测；Bitmap/EXIF 旋转在 Android 层。
 */
data class CropFrame(
    val centerU: Double,
    val centerV: Double,
    val side: Double,
)

/** 源图像素矩形（左上/右下，含左/上、不含右/下的半开口径由调用方约定；本层只做整数映射）。 */
data class PixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * 默认中心正方形裁剪：中心 (0.5, 0.5)，边长取短边全长（[CropFrame.side]=1）。
 * 源图必须为正尺寸。
 */
fun defaultSquareCrop(srcW: Int, srcH: Int): CropFrame {
    require(srcW > 0 && srcH > 0) { "source dimensions must be positive: ${srcW}x$srcH" }
    return CropFrame(centerU = 0.5, centerV = 0.5, side = 1.0)
}

/**
 * 把裁剪框钳制为「完全落在源图内的 1:1 正方形」：
 * - [CropFrame.side] 钳到 (0, 1]（最小给一个极小正边，避免零面积）；
 * - 像素半边长 `hp = side * min(w,h) / 2`；
 * - 中心归一化坐标按各自维度钳到 `[hp/w, 1-hp/w]`（v 对 h 同理），
 *   保证映射后的像素矩形不越界。
 */
fun clampCrop(f: CropFrame, srcW: Int, srcH: Int): CropFrame {
    require(srcW > 0 && srcH > 0) { "source dimensions must be positive: ${srcW}x$srcH" }
    val side = f.side.coerceIn(MIN_SIDE, 1.0)
    val shortEdge = min(srcW, srcH).toDouble()
    val halfPx = side * shortEdge / 2.0

    val minU = halfPx / srcW
    val maxU = 1.0 - halfPx / srcW
    val minV = halfPx / srcH
    val maxV = 1.0 - halfPx / srcH

    return CropFrame(
        centerU = f.centerU.coerceIn(minU, maxU),
        centerV = f.centerV.coerceIn(minV, maxV),
        side = side,
    )
}

/**
 * 裁剪框 → 源图像素矩形。先 [clampCrop] 保证不越界，再把中心映射到像素、
 * 正方形边长取 `side * min(srcW,srcH)`，四舍五入为整数边界。
 */
fun toSourcePixels(f: CropFrame, srcW: Int, srcH: Int): PixelRect {
    val c = clampCrop(f, srcW, srcH)
    val shortEdge = min(srcW, srcH).toDouble()
    val pxSide = c.side * shortEdge
    val cx = c.centerU * srcW
    val cy = c.centerV * srcH
    val half = pxSide / 2.0
    val left = (cx - half).roundToInt()
    val top = (cy - half).roundToInt()
    val right = (cx + half).roundToInt()
    val bottom = (cy + half).roundToInt()
    return PixelRect(
        left = left.coerceIn(0, srcW),
        top = top.coerceIn(0, srcH),
        right = right.coerceIn(0, srcW),
        bottom = bottom.coerceIn(0, srcH),
    )
}

/**
 * 像素矩形 → 裁剪框（[toSourcePixels] 的逆映射，用于滑块/框体回写与往返测试）。
 * 要求矩形为正方形且在图内；[CropFrame.side] 以短边为基准。
 */
fun cropFrameFromPixels(rect: PixelRect, srcW: Int, srcH: Int): CropFrame {
    require(srcW > 0 && srcH > 0)
    require(rect.width > 0 && rect.height > 0) { "pixel rect must be non-empty: $rect" }
    val shortEdge = min(srcW, srcH).toDouble()
    val side = (rect.width.toDouble() / shortEdge).coerceIn(MIN_SIDE, 1.0)
    return CropFrame(
        centerU = ((rect.left + rect.right) / 2.0) / srcW,
        centerV = ((rect.top + rect.bottom) / 2.0) / srcH,
        side = side,
    )
}

/**
 * EXIF orientation → 解码后是否需要交换宽高（与 WP5 ImagePipeline 的
 * 旋转/翻转表一致）。EXIF 5/6/7/8 对应 90°/270° 旋转（含镜像组合），
 * 交换宽高；1/2/3/4 不交换。未知 orientation 按不交换处理（保守不崩）。
 *
 * @return （应用方向后的宽, 应用方向后的高）
 */
fun exifSwappedDimensions(orientation: Int, w: Int, h: Int): Pair<Int, Int> =
    when (orientation) {
        5, 6, 7, 8 -> h to w
        else -> w to h
    }

/** 裁剪边长下限（归一化）：防止零面积/除零，实际 UI 滑块下限远大于此。 */
const val MIN_CROP_SIDE: Double = 1e-4

private const val MIN_SIDE: Double = MIN_CROP_SIDE
