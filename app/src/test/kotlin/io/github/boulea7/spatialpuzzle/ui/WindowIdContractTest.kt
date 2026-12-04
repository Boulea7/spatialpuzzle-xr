package io.github.boulea7.spatialpuzzle.ui

import io.github.boulea7.spatialpuzzle.app.PuzzleWindowIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * WP8 窗口 id 契约（任务要求）：代码常量 [PuzzleWindowIds.GALLERY] 必须字面等于
 * `puzzle_gallery`，且与仓根 `vibelab.yaml` 的 `spatial.containers` 声明一致，
 * 防止导航 id / 商店清单 / Manifest 元数据漂移。
 */
class WindowIdContractTest {

    @Test
    fun galleryWindowIdLiteralMatchesContract() {
        assertEquals("puzzle_gallery", PuzzleWindowIds.GALLERY)
        assertEquals("MainPlanarWindow", PuzzleWindowIds.MAIN)
    }

    @Test
    fun vibelabYamlDeclaresGalleryContainerWithSameId() {
        val yaml = locateRepoRoot().resolve("vibelab.yaml")
        assertTrue("vibelab.yaml must exist at repo root: ${yaml.absolutePath}", yaml.isFile)
        val text = yaml.readText(Charsets.UTF_8)

        // containers 列表中的 id 条目（YAML 形如 `    - id: "puzzle_gallery"`）。
        val containerBlock = text.substringAfter("containers:", missingDelimiterValue = "")
        assertTrue("vibelab.yaml must contain spatial.containers", containerBlock.isNotBlank())
        assertTrue(
            "vibelab.yaml containers must declare id \"${PuzzleWindowIds.GALLERY}\"",
            containerBlock.contains("id: \"${PuzzleWindowIds.GALLERY}\""),
        )
        assertTrue(
            "vibelab.yaml gallery container must use planar form",
            containerBlock.contains("puzzle_gallery") && containerBlock.contains("form: \"planar\"") ||
                containerBlock.contains("form: planar"),
        )
    }

    @Test
    fun appWiringReferencesStableGalleryId() {
        val appSource = locateRepoRoot()
            .resolve("app/src/main/kotlin/io/github/boulea7/spatialpuzzle/app/SpatialPuzzleApp.kt")
        assertTrue("SpatialPuzzleApp.kt must exist", appSource.isFile)
        val source = appSource.readText(Charsets.UTF_8)
        assertTrue(
            "SpatialPuzzleApp must open/close PuzzleWindowIds.GALLERY",
            source.contains("PuzzleWindowIds.GALLERY"),
        )
        assertTrue(
            "SpatialPuzzleApp must host GalleryWindowContent",
            source.contains("GalleryWindowContent("),
        )
    }

    /** 从测试工作目录（app/）向上找含 vibelab.yaml 的仓根。 */
    private fun locateRepoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(8) {
            if (File(dir, "vibelab.yaml").isFile) return dir
            dir = dir.parentFile ?: return@repeat
        }
        return File(".")
    }
}
