package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WP3 解码降采样/切片数学测试（SPEC §3.2）。 */
class ImageDecodeMathTest {

    @Test
    fun inSampleSizePinsTarget2048Case() {
        // 任务契约钉死：4000×3000 → targetMax 2048 → sampleSize 2（解码约 2000×1500）。
        assertEquals(2, inSampleSize(outW = 4000, outH = 3000, targetMax = 2048))
    }

    @Test
    fun inSampleSizeIsPowerOfTwoAndBoundsLongestEdge() {
        val cases = listOf(
            Triple(4000, 3000, 2048) to 2,
            Triple(2048, 2048, 2048) to 1,
            Triple(1000, 800, 2048) to 1,
            Triple(8000, 6000, 2048) to 4,
            Triple(12000, 9000, 2048) to 8,
            Triple(3024, 4032, 2048) to 2,
        )
        cases.forEach { (args, expected) ->
            val (w, h, target) = args
            val s = inSampleSize(w, h, target)
            assertEquals("inSampleSize($w,$h,$target)", expected, s)
            // 2 的幂。
            assertTrue("sample $s is power of two", s and (s - 1) == 0)
            // 采样后最长边不超过 target（整数下取整口径）。
            assertTrue("decoded longest edge <= target for $w×$h s=$s", maxOf(w, h) / s <= target)
            // 且没有过度降采样：再除以 2 就会明显小于目标的一半以上？这里只钉最小采样率语义：
            // s/2 时最长边 > target（除非 s==1 原图已达标）。
            if (s > 1) {
                assertTrue("sample $s is the smallest fitting power for $w×$h", maxOf(w, h) / (s / 2) > target)
            }
        }
    }

    @Test
    fun slicePxDividesSourceByGrid() {
        // 任务契约钉死：2048 / 5 = 409。
        assertEquals(409, slicePx(sourcePx = 2048, n = 5))
        assertEquals(682, slicePx(2048, 3))
        assertEquals(512, slicePx(2048, 4))
        assertEquals(2048, slicePx(2048, 1))
    }
}
