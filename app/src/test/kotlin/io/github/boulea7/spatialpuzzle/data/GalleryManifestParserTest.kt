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
        // 图库修订后钉死的 14 个原创场景 id 与顺序（tools/gen_puzzle_art.py）。
        assertEquals(
            listOf(
                "sunset-mountains", "night-city", "ocean-lighthouse", "forest-fox",
                "desert-cactus", "space-planets", "mandala", "koi-pond",
                "balloons", "snow-cabin", "color-field", "flower-meadow",
                "ginger-cat", "little-robot",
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
        // 视觉评审后图库整体替换为 14 张仓内脚本原创场景（MIT）；
        // CC0 纹理不再打包（来源台账保留在 ASSET_CREDITS 历史说明中）。
        assertEquals(0, manifest.images.count { it.license == "CC0-1.0" })
        assertEquals(14, manifest.images.count { it.license == "MIT" })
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
    fun sunsetMountainsSeedRecommendationMatchesFixedFirstSeed() {
        // 首图 sunset-mountains 沿用 WP5 钉死的固定种子 88213
        // （PuzzleControllerTestFactory.FIXED_SEED 与截图夹具同一口径）。
        val manifest = GalleryManifestParser.parse(realJson)
        assertEquals(88213L, manifest.requireById("sunset-mountains").seedRecommendation)
        assertEquals(88226L, manifest.requireById("little-robot").seedRecommendation)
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
