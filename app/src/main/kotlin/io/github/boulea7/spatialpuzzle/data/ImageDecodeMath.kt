package io.github.boulea7.spatialpuzzle.data

/**
 * 位图解码降采样与切片尺寸纯数学（SPEC §3.2）。
 *
 * Android `BitmapFactory.Options.inSampleSize` 只接受 2 的幂；本函数给出
 * 「使解码后最长边不超过 [targetMax]」的最小 2 次幂采样率（质量优先，
 * 同时保证不 OOM）：4000×3000、target 2048 → 2（解码约 2000×1500）。
 * WP5 的 `ImagePipeline` 在 `inJustDecodeBounds` 量尺寸后调用本函数。
 */
fun inSampleSize(outW: Int, outH: Int, targetMax: Int): Int {
    require(outW > 0 && outH > 0) { "bounds must be positive: ${outW}x$outH" }
    require(targetMax > 0) { "targetMax must be positive, was $targetMax" }
    val longest = maxOf(outW, outH)
    var sample = 1
    // 最小的 2 的幂 s，使 longest / s <= targetMax（整数除法口径与
    // BitmapFactory 的尺寸下取整一致，故用乘法比较避免边界歧义）。
    while (sample < longest && longest > targetMax * sample) {
        sample *= 2
    }
    return sample
}

/**
 * 每片源像素边长：中心正方形源图（边长 sourcePx）按 n 等分的整数切片尺寸。
 * 2048 / 5 = 409（SPEC §2.2：5×5 每片约 410 px）。
 */
fun slicePx(sourcePx: Int, n: Int): Int {
    require(sourcePx > 0) { "sourcePx must be positive, was $sourcePx" }
    require(n > 0) { "n must be positive, was $n" }
    return sourcePx / n
}
