package io.github.boulea7.spatialpuzzle.data

/**
 * GazeDrop 收件箱中的一个文档行（SAF `DocumentsContract` 查询的纯数据投影）。
 *
 * @param documentId `DocumentsContract.Document.COLUMN_DOCUMENT_ID`，
 *        用于 `buildDocumentUriUsingTree(treeUri, documentId)` 打开具体图片。
 * @param displayName `COLUMN_DISPLAY_NAME`（文件名，可能含扩展名）。
 * @param mimeType `COLUMN_MIME_TYPE`（如 `image/jpeg`、`image/png`）。
 */
data class DocumentRow(
    val documentId: String,
    val displayName: String,
    val mimeType: String,
)

/**
 * GazeDrop 收件箱图片索引的纯 Kotlin 过滤/排序（WP5，SPEC §3.1 通道 3）。
 *
 * 与 Android `ContentResolver` / `DocumentsContract` 完全解耦：
 * [io.github.boulea7.spatialpuzzle.data.ImportService] 负责用
 * `buildChildDocumentsUriUsingTree` 查询 `Downloads/GazeDrop` 树并把游标行
 * 映射成 [DocumentRow]，本对象只做可 JVM 测试的判定：
 * - 只保留 MIME 以 `image/` 开头的行（GazeDrop 可能落盘其他文件）；
 * - 按显示名大小写不敏感升序排序，保证收件箱列表顺序稳定、可复现。
 */
object GazeDropIndexer {

    const val IMAGE_MIME_PREFIX: String = "image/"

    fun isImageRow(row: DocumentRow): Boolean =
        row.mimeType.startsWith(IMAGE_MIME_PREFIX, ignoreCase = true)

    /** 过滤图片行并按文件名（小写）排序；不修改入参列表。 */
    fun imageRows(rows: List<DocumentRow>): List<DocumentRow> =
        rows.filter { isImageRow(it) }
            .sortedBy { it.displayName.lowercase() }
}
