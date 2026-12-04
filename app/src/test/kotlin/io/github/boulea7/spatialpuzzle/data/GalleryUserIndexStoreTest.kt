package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** WP4 用户图片索引仓库测试：upsert/list/remove 与跨实例持久化。 */
class GalleryUserIndexStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun file(): File = File(tempFolder.root, "spatialpuzzle/gallery-user.json")

    private fun entry(id: String, title: String = "照片 $id") = UserImageEntry(
        id = id,
        title = title,
        privatePath = "spatialpuzzle/images/$id/source.jpg",
        sourceUriDescription = "Photo Picker content://media/picker/$id",
        importedAtEpochMs = 1_700_000_000_000L + id.hashCode().toLong(),
    )

    @Test
    fun upsertListUpdateAndRemove() {
        val store = GalleryUserIndexStore(file())
        assertTrue(store.list().isEmpty())

        store.upsert(entry("img-1"))
        store.upsert(entry("img-2"))
        assertEquals(listOf("img-1", "img-2"), store.list().map { it.id })

        // 同 id upsert 为更新而非新增。
        store.upsert(entry("img-1", title = "改名后的照片"))
        val list = store.list()
        assertEquals(2, list.size)
        assertEquals("改名后的照片", list.first { it.id == "img-1" }.title)

        // 持久化跨实例。
        val reopened = GalleryUserIndexStore(file())
        assertEquals(2, reopened.list().size)
        assertEquals("改名后的照片", reopened.list().first { it.id == "img-1" }.title)

        assertTrue(store.remove("img-1"))
        assertEquals(listOf("img-2"), store.list().map { it.id })
        assertFalse(store.remove("img-1"))
        assertFalse(store.remove("missing"))
    }

    @Test
    fun corruptFileDoesNotCrashList() {
        val f = file()
        f.parentFile.mkdirs()
        f.writeText("not an array at all")
        assertTrue(GalleryUserIndexStore(f).list().isEmpty())
    }
}
