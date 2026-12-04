package io.github.boulea7.spatialpuzzle.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 双语表完整性门禁（WP6 验收，仿 focusspace I18nCompletenessTest）：
 *  - ZH/EN 是同一个 [PuzzleStrings] 数据类、全部命名键在两个 bank 构造时
 *    都提供（缺键即编译错误）；这里反射钉死 String 字段数 ≥ 100 且两语
 *    每个 String 字段非 blank；
 *  - 三个参数化 lambda（piecesProgress / pieceDesc / completeStats）
 *    两语占位顺序与输出契约一致；
 *  - 扫描 `app/src/main/kotlin` 除 PuzzleStrings.kt 外的所有 Kotlin 源：
 *    去掉注释后，任何字符串字面量含 CJK 统一表意文字即失败
 *    （用户可见中文只能住在双语表；注释/KDoc 允许中文）。
 */
class I18nCompletenessTest {

    @Test
    fun zhAndEnBundlesAreCompleteWithAtLeast100StringKeys() {
        val stringFieldCount = PuzzleStrings::class.java.declaredFields.count {
            it.type == String::class.java
        }
        assertTrue(
            "expected the full bilingual table (>=100 String keys), was $stringFieldCount",
            stringFieldCount >= 100,
        )
        assertStringFieldsNonBlank(PuzzleStringsBank.ZH_CN, "ZH")
        assertStringFieldsNonBlank(PuzzleStringsBank.EN_US, "EN")
    }

    @Test
    fun localeBanksResolve() {
        assertEquals(PuzzleStringsBank.ZH_CN, PuzzleStringsBank.forLocale(PuzzleLocale.ZH_CN))
        assertEquals(PuzzleStringsBank.EN_US, PuzzleStringsBank.forLocale(PuzzleLocale.EN_US))
    }

    @Test
    fun parameterizedLambdasMatchContractInBothLocales() {
        val zh = PuzzleStringsBank.ZH_CN
        val en = PuzzleStringsBank.EN_US

        assertEquals("已拼 3/9", zh.piecesProgress(3, 9))
        assertEquals("3/9 placed", en.piecesProgress(3, 9))

        // pieceDesc(targetRow, targetCol, currentRow, currentCol, status)：
        // 目标行列 0 基 → 文案 +1；状态短语由调用方本地化传入。
        val zhDesc = zh.pieceDesc(0, 2, -1, -1, zh.pieceStatusTray)
        assertTrue(zhDesc.contains("第 1 行第 3 列"))
        assertTrue(zhDesc.contains(zh.pieceStatusTray))
        val enDesc = en.pieceDesc(4, 4, 4, 4, en.pieceStatusLocked)
        assertTrue(enDesc.contains("row 5, column 5"))
        assertTrue(enDesc.contains(en.pieceStatusLocked))

        // completeStats(timeText, moves, hints)。
        assertEquals("用时 04:20 · 16 步 · 提示 2 次", zh.completeStats("04:20", 16, 2))
        assertEquals("Time 04:20 · 16 moves · 2 hints", en.completeStats("04:20", 16, 2))
    }

    @Test
    fun wp5GalleryTitlesAndImportKeysAreBilingual() {
        val zh = PuzzleStringsBank.ZH_CN
        val en = PuzzleStringsBank.EN_US
        val pairs = listOf(
            zh.galleryTitleSunsetMountains to en.galleryTitleSunsetMountains,
            zh.galleryTitleNightCity to en.galleryTitleNightCity,
            zh.galleryTitleOceanLighthouse to en.galleryTitleOceanLighthouse,
            zh.galleryTitleForestFox to en.galleryTitleForestFox,
            zh.galleryTitleDesertCactus to en.galleryTitleDesertCactus,
            zh.galleryTitleSpacePlanets to en.galleryTitleSpacePlanets,
            zh.galleryTitleMandala to en.galleryTitleMandala,
            zh.galleryTitleKoiPond to en.galleryTitleKoiPond,
            zh.galleryTitleBalloons to en.galleryTitleBalloons,
            zh.galleryTitleSnowCabin to en.galleryTitleSnowCabin,
            zh.galleryTitleColorField to en.galleryTitleColorField,
            zh.galleryTitleFlowerMeadow to en.galleryTitleFlowerMeadow,
            zh.galleryTitleGingerCat to en.galleryTitleGingerCat,
            zh.galleryTitleLittleRobot to en.galleryTitleLittleRobot,
        )
        assertEquals(14, pairs.size)
        pairs.forEach { (z, e) ->
            assertTrue("zh title blank", z.isNotBlank())
            assertTrue("en title blank", e.isNotBlank())
            // 英文标题不得含 CJK。
            assertFalseCjk(e)
        }
        assertEquals("日落群山", zh.galleryImageTitle("sunset-mountains"))
        assertEquals("Sunset Mountains", en.galleryImageTitle("sunset-mountains"))
        assertEquals("小机器人", zh.galleryImageTitle("little-robot"))
        assertEquals("Little Robot", en.galleryImageTitle("little-robot"))

        listOf(
            zh.importFromPhotos, zh.importFromFiles, zh.importFromShare, zh.importGazedrop,
            zh.gazedropEmpty, zh.imageUnreadable, zh.pickerUnavailable, zh.importing, zh.importDone,
        ).forEach { assertTrue(it.isNotBlank()) }
        listOf(
            en.importFromPhotos, en.importFromFiles, en.importFromShare, en.importGazedrop,
            en.gazedropEmpty, en.imageUnreadable, en.pickerUnavailable, en.importing, en.importDone,
        ).forEach { assertFalseCjk(it) }
    }

    @Test
    fun galleryTitleBankMatchesPackedManifestForEveryId() {
        // The 14 scene titles must be identical across gallery.json and the
        // bilingual string bank that the gallery UI actually renders.
        val manifest = io.github.boulea7.spatialpuzzle.data.GalleryManifestParser
            .parse(io.github.boulea7.spatialpuzzle.data.GalleryAssetPaths.galleryJson()
                .readText(Charsets.UTF_8))
        assertEquals(14, manifest.images.size)
        val zh = PuzzleStringsBank.ZH_CN
        val en = PuzzleStringsBank.EN_US
        manifest.images.forEach { image ->
            assertEquals("zh title drift for ${image.id}", image.titleZh, zh.galleryImageTitle(image.id))
            assertEquals("en title drift for ${image.id}", image.titleEn, en.galleryImageTitle(image.id))
        }
    }

    @Test
    fun noUserVisibleCjkLiteralsOutsideStringsTable() {
        val kotlinRoot = locateMainKotlinRoot()
        val violations = mutableListOf<String>()
        kotlinRoot.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            if (file.name == "PuzzleStrings.kt") return@forEach
            val stripped = stripComments(file.readText(Charsets.UTF_8))
            STRING_LITERAL.findAll(stripped).forEach { match ->
                if (CJK.containsMatchIn(match.value)) {
                    violations += "${file.relativeTo(kotlinRoot)}: ${match.value.take(80)}"
                }
            }
        }
        assertTrue(
            "CJK string literals must live only in PuzzleStrings.kt; found:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun assertStringFieldsNonBlank(bundle: PuzzleStrings, locale: String) {
        PuzzleStrings::class.java.declaredFields.forEach { field ->
            if (field.type != String::class.java) return@forEach
            field.isAccessible = true
            val value = field.get(bundle) as? String
            assertTrue("$locale field ${field.name} must be non-blank", !value.isNullOrBlank())
        }
    }

    private fun assertFalseCjk(text: String) {
        assertTrue("expected no CJK in English copy: $text", !CJK.containsMatchIn(text))
    }

    private fun locateMainKotlinRoot(): File {
        val candidates = listOf(
            File("src/main/kotlin"),
            File("../app/src/main/kotlin"),
            File(System.getProperty("user.dir"), "src/main/kotlin"),
            File(System.getProperty("user.dir"), "app/src/main/kotlin"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Cannot locate app/src/main/kotlin from user.dir=${System.getProperty("user.dir")}")
    }

    private companion object {
        val CJK = Regex("[\\u4e00-\\u9fff]")
        // Double-quoted Kotlin string literal (handles escaped quotes / backslashes).
        val STRING_LITERAL = Regex("\"(?:[^\"\\\\]|\\\\.)*\"")

        /** Remove block comments (incl. KDoc, nested) and line comments while preserving newlines. */
        fun stripComments(source: String): String {
            val noBlock = BLOCK_COMMENT.replace(source) { match ->
                "\n".repeat(match.value.count { it == '\n' })
            }
            return LINE_COMMENT.replace(noBlock, "")
        }

        val BLOCK_COMMENT = Regex("/\\*[\\s\\S]*?\\*/")
        val LINE_COMMENT = Regex("(?m)//[^\n]*")
    }
}
