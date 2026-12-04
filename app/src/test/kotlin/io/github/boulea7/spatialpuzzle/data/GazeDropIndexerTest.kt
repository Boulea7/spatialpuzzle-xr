package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [GazeDropIndexer] 纯 Kotlin 测试（WP5 验收）：假 Document 行过滤 image MIME
 * 前缀与大小写不敏感排序。ContentResolver/DocumentsContract 部分在
 * [ImportService.gazeDropImageRows]（Android 层，仪器/真机验证）。
 */
class GazeDropIndexerTest {

    private fun row(id: String, name: String, mime: String) =
        DocumentRow(documentId = id, displayName = name, mimeType = mime)

    @Test
    fun filtersOnlyImageMimeRows() {
        val rows = listOf(
            row("1", "a.jpg", "image/jpeg"),
            row("2", "report.pdf", "application/pdf"),
            row("3", "pic.PNG", "image/png"),
            row("4", "clip.mp4", "video/mp4"),
            row("5", "unknown", ""),
            row("6", "anim.webp", "image/webp"),
            row("7", "upper.JPG", "IMAGE/JPEG"),
            row("8", "notes.txt", "text/plain"),
        )

        val images = GazeDropIndexer.imageRows(rows)
        // 行 1/3/6/7 的 MIME 以 image/ 开头（含大写 IMAGE/JPEG），其余过滤；
        // 按文件名小写排序：a.jpg < anim.webp < pic.PNG(pic.png) < upper.JPG(upper.jpg)。
        assertEquals(
            listOf("a.jpg", "anim.webp", "pic.PNG", "upper.JPG"),
            images.map { it.displayName },
        )
        assertEquals(4, images.size)
        assertTrue(images.all { it.mimeType.startsWith("image/", ignoreCase = true) })
    }

    @Test
    fun sortsCaseInsensitiveByName() {
        val rows = listOf(
            row("a", "Zebra.JPG", "image/jpeg"),
            row("b", "apple.png", "image/png"),
            row("c", "Banana.jpg", "image/jpeg"),
            row("d", "cherry.webp", "image/webp"),
        )
        assertEquals(
            listOf("apple.png", "Banana.jpg", "cherry.webp", "Zebra.JPG"),
            GazeDropIndexer.imageRows(rows).map { it.displayName },
        )
    }

    @Test
    fun emptyAndNonImageInputReturnsEmpty() {
        assertEquals(emptyList<DocumentRow>(), GazeDropIndexer.imageRows(emptyList()))
        val onlyDocs = listOf(
            row("1", "a.pdf", "application/pdf"),
            row("2", "b", "application/octet-stream"),
        )
        assertEquals(emptyList<DocumentRow>(), GazeDropIndexer.imageRows(onlyDocs))
    }

    @Test
    fun doesNotMutateInputOrder() {
        val rows = listOf(
            row("a", "z.jpg", "image/jpeg"),
            row("b", "a.jpg", "image/jpeg"),
        )
        GazeDropIndexer.imageRows(rows)
        assertEquals(listOf("z.jpg", "a.jpg"), rows.map { it.displayName })
    }
}
