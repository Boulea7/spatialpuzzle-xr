package io.github.boulea7.spatialpuzzle.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import io.github.boulea7.spatialpuzzle.domain.puzzle.Clock
import io.github.boulea7.spatialpuzzle.domain.puzzle.SystemClock
import java.util.UUID

/** 导入结果：成功携带新索引条目；失败携带管线错误码（控制器映射文案）。 */
sealed class ImportOutcome {
    data class Success(val entry: UserImageEntry) : ImportOutcome()
    data class Failure(val error: ImageImportError) : ImportOutcome()
}

/**
 * 用户图片导入编排（WP5，SPEC §3.1）：URI → [ImagePipeline] 解码/EXIF/裁剪/
 * 私有副本 → [GalleryUserIndexStore.upsert] → [UserImageEntry]。
 *
 * 四个入口共用同一流程：Photo Picker（`PickVisualMedia`）、SAF
 * `ACTION_OPEN_DOCUMENT`（image MIME 通配）、系统分享 `ACTION_SEND` 的 image
 * 类型、GazeDrop 目录树（SAF `ACTION_OPEN_DOCUMENT_TREE` + [GazeDropIndexer]）。
 *
 * 本类不持有 UI 状态、不弹 Toast；线程由 [ImagePipeline] 的 `sp-puzzle-io`
 * 单线程执行器保证（[importUriAsync] 回调在 IO 线程，控制器用 StateFlow
 * 发布本身线程安全）。
 */
class ImportService(
    private val appContext: Context,
    private val userIndex: GalleryUserIndexStore,
    private val pipeline: ImagePipeline = ImagePipeline(appContext),
    private val clock: Clock = SystemClock,
) {

    /**
     * 阻塞导入一个图片 URI（在 IO 线程调用）。
     *
     * @param sourceDescription 来源通道的可读描述（写入索引，不含凭据），
     *        如 `photo-picker` / `saf-document` / `share` / `gazedrop`。
     * @param title 可选标题（如 GazeDrop 文件名）；缺省用 URI 显示名或稳定占位。
     */
    fun importUriBlocking(
        uri: Uri,
        sourceDescription: String,
        title: String? = null,
    ): ImportOutcome {
        val imageId = newImageId()
        return when (val result = pipeline.processUri(uri, imageId)) {
            is ImagePipelineResult.Success -> {
                val entry = UserImageEntry(
                    id = imageId,
                    title = title?.takeIf { it.isNotBlank() } ?: displayNameOrFallback(uri, imageId),
                    privatePath = result.sourceFile.absolutePath,
                    sourceUriDescription = sourceDescription,
                    importedAtEpochMs = clock.nowMs(),
                )
                userIndex.upsert(entry)
                ImportOutcome.Success(entry)
            }
            is ImagePipelineResult.Failure -> ImportOutcome.Failure(result.error)
        }
    }

    /** 异步导入；回调在管线 IO 线程触发（索引 upsert 也在该线程完成）。 */
    fun importUriAsync(
        uri: Uri,
        sourceDescription: String,
        title: String? = null,
        callback: (ImportOutcome) -> Unit,
    ) {
        val imageId = newImageId()
        pipeline.importUriAsync(uri, imageId) { result ->
            callback(
                when (result) {
                    is ImagePipelineResult.Success -> {
                        val entry = UserImageEntry(
                            id = result.imageId,
                            title = title?.takeIf { it.isNotBlank() }
                                ?: displayNameOrFallback(uri, result.imageId),
                            privatePath = result.sourceFile.absolutePath,
                            sourceUriDescription = sourceDescription,
                            importedAtEpochMs = clock.nowMs(),
                        )
                        userIndex.upsert(entry)
                        ImportOutcome.Success(entry)
                    }
                    is ImagePipelineResult.Failure -> ImportOutcome.Failure(result.error)
                },
            )
        }
    }

    /**
     * 列出 GazeDrop 收件箱树中的图片行（SPEC §3.1 通道 3）。
     * 用 `DocumentsContract.buildChildDocumentsUriUsingTree` 查询子文档，
     * 过滤/排序委托纯 Kotlin [GazeDropIndexer]（JVM 可测）。
     * 返回的 [GazeImageRow.uri] 是可直接交给 [importUriBlocking] 的文档 URI。
     */
    fun gazeDropImageRows(treeUri: Uri): List<GazeImageRow> {
        val resolver = appContext.contentResolver
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocumentId)

        val rows = mutableListOf<DocumentRow>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    rows += DocumentRow(
                        documentId = cursor.getString(idCol) ?: continue,
                        displayName = cursor.getString(nameCol) ?: "",
                        mimeType = cursor.getString(mimeCol) ?: "",
                    )
                }
            }
        } catch (_: Throwable) {
            // 树授权失效 / Provider 不可用：返回空列表，UI 显示 gazedrop_empty/错误文案。
            return emptyList()
        }

        return GazeDropIndexer.imageRows(rows).map { row ->
            GazeImageRow(
                documentId = row.documentId,
                displayName = row.displayName,
                mimeType = row.mimeType,
                uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, row.documentId),
            )
        }
    }

    /** 导入 GazeDrop 树中的一行（[GazeImageRow.uri] 已是文档 URI）。 */
    fun importGazeDropRow(row: GazeImageRow): ImportOutcome =
        importUriBlocking(row.uri, SOURCE_GAZEDROP, title = row.displayName)

    private fun displayNameOrFallback(uri: Uri, imageId: String): String {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (!name.isNullOrBlank()) return name.substringAfterLast('/').ifBlank { name }
                }
            }
            "photo-$imageId"
        } catch (_: Throwable) {
            "photo-$imageId"
        }
    }

    private fun newImageId(): String = "user-${UUID.randomUUID().toString().take(12)}"

    companion object {
        const val SOURCE_PHOTO_PICKER: String = "photo-picker"
        const val SOURCE_SAF_DOCUMENT: String = "saf-document"
        const val SOURCE_SHARE: String = "share"
        const val SOURCE_GAZEDROP: String = "gazedrop"
    }
}

/** GazeDrop 收件箱中的一张可导入图片（[DocumentRow] + 可打开的文档 URI）。 */
data class GazeImageRow(
    val documentId: String,
    val displayName: String,
    val mimeType: String,
    val uri: Uri,
)
