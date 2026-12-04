package io.github.boulea7.spatialpuzzle.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 用户导入图片索引条目（`gallery-user.json`，SPEC §7.1/§3.1）。
 *
 * 图片本体自持复制在 `filesDir/spatialpuzzle/images/<id>/source.jpg`，
 * 索引只保存元数据与私有路径；`sourceUriDescription` 记录来源通道
 * （Photo Picker / SAF / 分享 / GazeDrop）的可读描述，不含任何凭据。
 */
data class UserImageEntry(
    val id: String,
    val title: String,
    val privatePath: String,
    val sourceUriDescription: String,
    val importedAtEpochMs: Long,
)

/**
 * `gallery-user.json` 索引仓库：list / upsert / remove，原子写 + org.json。
 * 逐条解码跳过坏条目；WP5 的 ImagePipeline 负责实际图片复制与 EXIF/裁剪。
 */
class GalleryUserIndexStore(private val store: AtomicJsonStore) {

    constructor(file: File) : this(AtomicJsonStore(file))

    /** 列出全部用户图片（按导入顺序）；坏条跳过。 */
    fun list(): List<UserImageEntry> {
        val text = store.readMainText() ?: store.readBackupText() ?: return emptyList()
        if (text.isBlank()) return emptyList()
        return try {
            decode(text)
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** 按 [UserImageEntry.id] 插入或更新；返回最新列表。 */
    fun upsert(entry: UserImageEntry): List<UserImageEntry> {
        val current = list().toMutableList()
        val index = current.indexOfFirst { it.id == entry.id }
        if (index >= 0) current[index] = entry else current.add(entry)
        store.writeAtomic(encode(current))
        return current
    }

    /** 删除指定 id；返回是否真的删除了一条。 */
    fun remove(id: String): Boolean {
        val current = list()
        val next = current.filterNot { it.id == id }
        if (next.size == current.size) return false
        store.writeAtomic(encode(next))
        return true
    }

    private fun encode(entries: List<UserImageEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("privatePath", e.privatePath)
                    .put("sourceUriDescription", e.sourceUriDescription)
                    .put("importedAtEpochMs", e.importedAtEpochMs),
            )
        }
        return arr.toString(2)
    }

    private fun decode(json: String): List<UserImageEntry> {
        val arr = JSONArray(json)
        val out = ArrayList<UserImageEntry>(arr.length())
        for (i in 0 until arr.length()) {
            try {
                val o = arr.optJSONObject(i) ?: continue
                out += UserImageEntry(
                    id = o.optString("id", ""),
                    title = o.optString("title", ""),
                    privatePath = o.optString("privatePath", ""),
                    sourceUriDescription = o.optString("sourceUriDescription", ""),
                    importedAtEpochMs = o.optLong("importedAtEpochMs", 0L),
                )
            } catch (_: Exception) {
                // 跳过坏条。
            }
        }
        return out
    }
}
