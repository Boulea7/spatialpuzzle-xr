package io.github.boulea7.spatialpuzzle.data

import java.io.File

/**
 * 测试中定位仓库资产的路径助手。Gradle `testDebugUnitTest` 的工作目录是
 * 模块目录 `app/`；直接从仓库根跑 JUnit 或 IDE 运行时工作目录可能是仓库根，
 * 因此按候选路径依次探测（与 DomainLayerGuardTest 同一兼容策略）。
 */
object GalleryAssetPaths {

    fun repoRoot(): File {
        val userDir = File(System.getProperty("user.dir", "."))
        val candidates = listOf(
            File(".").canonicalFile, // app/ when run by Gradle
            userDir,
            userDir.parentFile,
            File("../").canonicalFile,
        )
        return candidates.firstOrNull { candidate ->
            File(candidate, "app/src/main/assets/gallery/gallery.json").exists()
        } ?: error(
            "Cannot locate repo root with app/src/main/assets/gallery/gallery.json; " +
                "user.dir=${userDir.absolutePath}, candidates=${candidates.map { it.absolutePath }}",
        )
    }

    fun galleryDir(): File = File(repoRoot(), "app/src/main/assets/gallery")

    fun galleryJson(): File = File(galleryDir(), "gallery.json")

    fun assetCredits(): File = File(repoRoot(), "ASSET_CREDITS.md")
}
