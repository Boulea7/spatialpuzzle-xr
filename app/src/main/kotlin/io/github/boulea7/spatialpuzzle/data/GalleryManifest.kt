package io.github.boulea7.spatialpuzzle.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 一张内置图库图片的清单条目（`assets/gallery/gallery.json`，WP5 / SPEC §3.3）。
 *
 * @param id 稳定图片 id（同时是包内文件名主干与存档 imageKey 的一部分），
 *        如 `sunset-mountains`、`koi-pond`。
 * @param file `assets/gallery/` 下的文件名，统一为 `<id>.jpg`（1536×1536 q85）。
 * @param titleZh / titleEn 中性双语标题（与 i18n 表的 14 个图片标题键一致，
 *        由 I18nCompletenessTest.galleryTitleBankMatchesPackedManifestForEveryId 钉死）。
 * @param license 图库修订后 14 张均为 `MIT`（仓内 `tools/gen_puzzle_art.py` 原创场景）；
 *        解析器仍接受 `CC0-1.0` 以兼容台账/历史清单。
 * @param source 来源描述 / 生成脚本说明（台账见 ASSET_CREDITS.md）。
 * @param seedRecommendation 该图首局推荐种子（正 Long）；null 表示不指定。
 */
data class GalleryImage(
    val id: String,
    val file: String,
    val titleZh: String,
    val titleEn: String,
    val license: String,
    val source: String,
    val seedRecommendation: Long?,
)

/** 图库清单：14 条 [GalleryImage]（当前均为原创 MIT 场景）。 */
data class GalleryManifest(val images: List<GalleryImage>) {

    /** 按 id 查找；未知 id 返回 null（调用方回退到错误文案，不崩）。 */
    fun byId(id: String): GalleryImage? = images.firstOrNull { it.id == id }

    fun requireById(id: String): GalleryImage =
        byId(id) ?: throw IllegalArgumentException("Unknown gallery image id: $id")
}

/**
 * [GalleryManifest] 的 org.json 解析器。运行时用 Android 内置 org.json，
 * JVM 单测用真实 org.json 依赖。兼容两种顶层形态：
 * `{"schemaVersion":1,"images":[...]}`（build_gallery.py 产物）与裸数组 `[...]`。
 * 缺字段给安全默认；条目结构非法时抛 [GalleryManifestException]，
 * 由 [GalleryRepository] / 调用方决定回退（清单是打包资产，正常不会坏）。
 */
object GalleryManifestParser {

    fun parse(json: String): GalleryManifest {
        val trimmed = json.trim()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONArray("images")
                    ?: throw GalleryManifestException("gallery.json object has no 'images' array")
            }
            else -> throw GalleryManifestException("gallery.json must be a JSON object or array")
        }

        val images = ArrayList<GalleryImage>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i)
                ?: throw GalleryManifestException("gallery images[$i] is not a JSON object")
            images += GalleryImage(
                id = o.optString("id", ""),
                file = o.optString("file", ""),
                titleZh = o.optString("titleZh", ""),
                titleEn = o.optString("titleEn", ""),
                license = o.optString("license", ""),
                source = o.optString("source", ""),
                seedRecommendation = if (o.isNull("seedRecommendation")) {
                    null
                } else {
                    // optLong 对缺失/非数字返回 0；0 不是合法推荐种子，归一为 null。
                    o.optLong("seedRecommendation", 0L).takeIf { it > 0L }
                },
            )
        }
        return GalleryManifest(images)
    }
}

class GalleryManifestException(message: String, cause: Throwable? = null) : Exception(message, cause)
