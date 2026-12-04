package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [GalleryManifestParser] 测试（WP5 验收）：解析打包进 APK 的真实
 * `assets/gallery/gallery.json`——14 条、id 唯一、许可只允许 CC0-1.0/MIT；
 * 另覆盖解析器对对象/裸数组/缺字段/非法输入的契约。
 */
class GalleryManifestParserTest {

    private val realJson: String = GalleryAssetPaths.galleryJson().readText(Charsets.UTF_8)

    @Test
    fun parsesRealGalleryJsonWith14Entries() {
        val manifest = GalleryManifestParser.parse(realJson)
        assertEquals(14, manifest.images.size)
        // 任务契约钉死的 14 个 id 与顺序。
        assertEquals(
            listOf(
                "bricks051", "bricks059", "bricks060", "carpet012", "fabric004",
                "diamondplate", "galaxy", "nebula", "band", "day",
                "ripple-cyan", "wood-rings", "pine-grid", "violet-gold-orbit",
            ),
            manifest.images.map { it.id },
        )
    }

    @Test
    fun idsAreUnique() {
        val manifest = GalleryManifestParser.parse(realJson)
        val ids = manifest.images.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun licensesAreOnlyCc0OrMit() {
        val manifest = GalleryManifestParser.parse(realJson)
        manifest.images.forEach { image ->
            assertTrue(
                "${image.id} license=${image.license} not allowed",
                image.license == "CC0-1.0" || image.license == "MIT",
            )
        }
        // 10 张外部 CC0 + 4 张原创 MIT 的构成与 SPEC §3.3 一致。
        assertEquals(10, manifest.images.count { it.license == "CC0-1.0" })
        assertEquals(4, manifest.images.count { it.license == "MIT" })
    }

    @Test
    fun everyEntryHasBilingualTitlesSourceAndFile() {
        val manifest = GalleryManifestParser.parse(realJson)
        manifest.images.forEach { image ->
            assertTrue("${image.id} file blank", image.file.isNotBlank())
            assertTrue("${image.id} zh title blank", image.titleZh.isNotBlank())
            assertTrue("${image.id} en title blank", image.titleEn.isNotBlank())
            assertTrue("${image.id} source blank", image.source.isNotBlank())
            assertEquals("${image.id} file should be <id>.jpg", "${image.id}.jpg", image.file)
            assertTrue("${image.id} seedRecommendation positive", (image.seedRecommendation ?: 0L) > 0L)
        }
    }

    @Test
    fun bricks051SeedRecommendationMatchesSpecExample() {
        // SPEC §7.2 的 puzzleId 示例使用 bricks051 + 4×4 + seed 88213。
        val manifest = GalleryManifestParser.parse(realJson)
        assertEquals(88213L, manifest.requireById("bricks051").seedRecommendation)
    }

    @Test
    fun parserAcceptsBareArrayAndObjectWrapper() {
        val bare = """[{"id":"a","file":"a.jpg","titleZh":"甲","titleEn":"A",
            "license":"MIT","source":"x","seedRecommendation":7}]"""
        val fromArray = GalleryManifestParser.parse(bare)
        assertEquals(1, fromArray.images.size)
        assertEquals("a", fromArray.images[0].id)
        assertEquals(7L, fromArray.images[0].seedRecommendation)

        val wrapped = """{"schemaVersion":1,"images":[{"id":"b","file":"b.jpg",
            "titleZh":"乙","titleEn":"B","license":"CC0-1.0","source":"y",
            "seedRecommendation":null}]}"""
        val fromObject = GalleryManifestParser.parse(wrapped)
        assertEquals(1, fromObject.images.size)
        assertNull(fromObject.images[0].seedRecommendation)
    }

    @Test(expected = GalleryManifestException::class)
    fun parserRejectsObjectWithoutImages() {
        GalleryManifestParser.parse("""{"schemaVersion":1}""")
    }

    @Test(expected = Exception::class)
    fun parserRejectsInvalidJson() {
        GalleryManifestParser.parse("not json")
    }
}
