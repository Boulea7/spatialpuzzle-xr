package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP3 裁剪几何测试（SPEC §3.2、§11.1 CropGeometryTest）：
 * 默认中心正方形、clamp 完全在图内、像素映射往返幂等、EXIF 5/6/7/8 交换宽高表。
 */
class CropGeometryTest {

    @Test
    fun defaultSquareCropIsCenteredShortEdgeSquare() {
        val f = defaultSquareCrop(srcW = 4000, srcH = 3000)
        assertEquals(CropFrame(0.5, 0.5, 1.0), f)

        val rect = toSourcePixels(f, 4000, 3000)
        assertEquals(PixelRect(left = 500, top = 0, right = 3500, bottom = 3000), rect)
        assertEquals(3000, rect.width)
        assertEquals(3000, rect.height)

        val square = toSourcePixels(defaultSquareCrop(1080, 1920), 1080, 1920)
        assertEquals(PixelRect(0, 420, 1080, 1500), square)
        assertEquals(1080, square.width)
        assertEquals(1080, square.height)
    }

    @Test
    fun clampCropKeepsSquareFullyInsideImage() {
        // 极端中心 + 满边：钳到与默认中心裁剪同矩形。
        val clamped = clampCrop(CropFrame(centerU = 0.0, centerV = 0.0, side = 1.0), 4000, 3000)
        assertEquals(0.375, clamped.centerU, 1e-12) // 1500/4000
        assertEquals(0.5, clamped.centerV, 1e-12)    // 1500/3000
        assertEquals(1.0, clamped.side, 1e-12)
        // 中心被钳到最近合法位置：3000px 正方形贴左/贴满高 → (0,0)-(3000,3000)。
        assertEquals(PixelRect(0, 0, 3000, 3000), toSourcePixels(clamped, 4000, 3000))

        // side 越界钳到 (0,1]。
        assertEquals(1.0, clampCrop(CropFrame(0.5, 0.5, 3.0), 1000, 1000).side, 1e-12)
        val tiny = clampCrop(CropFrame(0.5, 0.5, -0.5), 1000, 1000)
        assertTrue(tiny.side > 0.0 && tiny.side <= 1.0)

        // 大量随机/边界组合：映射矩形必须完全在图内且近似正方形。
        val dims = listOf(4000 to 3000, 3000 to 4000, 1080 to 1920, 1920 to 1080, 2048 to 2048, 640 to 480)
        val centers = listOf(0.0, 0.1, 0.25, 0.5, 0.75, 0.9, 1.0, -0.4, 1.4)
        val sides = listOf(0.02, 0.15, 0.25, 0.5, 0.8, 1.0, 1.7)
        for ((w, h) in dims) {
            for (cu in centers) {
                for (cv in centers) {
                    for (s in sides) {
                        val c = clampCrop(CropFrame(cu, cv, s), w, h)
                        assertTrue("clamped side in (0,1]", c.side > 0.0 && c.side <= 1.0)
                        val r = toSourcePixels(c, w, h)
                        assertTrue("rect left>=0 ($r) for ${w}x$h f=$c", r.left >= 0)
                        assertTrue("rect top>=0 ($r)", r.top >= 0)
                        assertTrue("rect right<=w ($r w=$w)", r.right <= w)
                        assertTrue("rect bottom<=h ($r h=$h)", r.bottom <= h)
                        assertTrue("non-empty width", r.width > 0)
                        assertTrue("non-empty height", r.height > 0)
                        // 1:1 正方形经整数取整后两边差至多 1 px。
                        assertTrue("square-ish width=${r.width} height=${r.height}", kotlin.math.abs(r.width - r.height) <= 1)
                    }
                }
            }
        }
    }

    @Test
    fun pixelMappingRoundTripsIdempotently() {
        val frames = listOf(
            CropFrame(0.5, 0.5, 1.0),
            CropFrame(0.42, 0.58, 0.6),
            CropFrame(0.3, 0.7, 0.35),
            CropFrame(0.6, 0.4, 0.8),
        )
        val dims = listOf(4000 to 3000, 3000 to 4000, 1080 to 1920, 2048 to 2048)
        for ((w, h) in dims) {
            for (f0 in frames) {
                val f = clampCrop(f0, w, h)
                val rect = toSourcePixels(f, w, h)
                val back = cropFrameFromPixels(rect, w, h)
                // 逆映射得到的框再次映射必须得到同一整数矩形（往返幂等）。
                val rect2 = toSourcePixels(back, w, h)
                assertEquals("round-trip rect for $f0 on ${w}x$h", rect, rect2)
                // side 以短边为基准，误差在 2 px 以内。
                val expectedSidePx = f.side * minOf(w, h)
                assertTrue(
                    "side round trip ${back.side} vs ${f.side}",
                    kotlin.math.abs(back.side * minOf(w, h) - expectedSidePx) <= 2.0,
                )
                // 中心归一化往返误差 < 2/对应边长。
                assertEquals(f.centerU, back.centerU, 2.0 / w)
                assertEquals(f.centerV, back.centerV, 2.0 / h)
            }
        }
    }

    @Test
    fun exifSwappedDimensionsTableMatchesOrientation() {
        // 1/2/3/4 不交换；5/6/7/8 交换宽高（90/270 度旋转族）。
        val unchanged = listOf(1, 2, 3, 4, 0, 99)
        unchanged.forEach { o ->
            assertEquals("orientation $o keeps dims", 4000 to 3000, exifSwappedDimensions(o, 4000, 3000))
        }
        listOf(5, 6, 7, 8).forEach { o ->
            assertEquals("orientation $o swaps dims", 3000 to 4000, exifSwappedDimensions(o, 4000, 3000))
        }
        // 竖拍照片典型：3000×4000 存储 + orientation 6 → 应用后 4000×3000。
        assertEquals(4000 to 3000, exifSwappedDimensions(6, 3000, 4000))
    }
}
