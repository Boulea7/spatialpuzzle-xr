package io.github.boulea7.spatialpuzzle.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.GalleryImage
import io.github.boulea7.spatialpuzzle.data.GalleryRepository
import io.github.boulea7.spatialpuzzle.data.UserImageEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.domain.records.recordKey
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 图库缩略图源（WP8）：UI 只依赖这个同步小接口；生产实现经
 * [GalleryRepository] 解码内置资产 / 用户私有副本并带缩略缓存，
 * JVM 截图注入确定性假源（与 [PieceArtSource] 同一接缝策略）。
 */
interface GalleryThumbSource {
    fun builtinThumb(id: String): Bitmap?
    fun userThumb(entry: UserImageEntry): Bitmap?
}

/** 生产缩略图源：采样到 [THUMB_PX] 并缓存解码结果，避免滚动/重组重复解码。 */
class RepositoryGalleryThumbSource(
    private val repository: GalleryRepository,
) : GalleryThumbSource {

    private val cache = LinkedHashMap<String, Bitmap>(CACHE_SIZE, 0.75f, true)

    override fun builtinThumb(id: String): Bitmap? =
        cached("builtin:$id") { repository.builtinBitmap(id, THUMB_PX) }

    override fun userThumb(entry: UserImageEntry): Bitmap? =
        cached("user:${entry.id}") { repository.userBitmap(entry, THUMB_PX) }

    private fun cached(key: String, decode: () -> Bitmap?): Bitmap? {
        synchronized(cache) {
            cache[key]?.takeIf { !it.isRecycled }?.let { return it }
        }
        val bitmap = runCatching { decode() }.getOrNull() ?: return null
        synchronized(cache) {
            if (cache.size >= CACHE_SIZE) {
                val eldest = cache.keys.firstOrNull()
                if (eldest != null) cache.remove(eldest)
            }
            cache[key] = bitmap
        }
        return bitmap
    }

    private companion object {
        const val THUMB_PX: Int = 512
        const val CACHE_SIZE: Int = 24
    }
}

/**
 * W2 图库网格（WP8）：14 张内置图 + 用户导入图的双列 [LazyVerticalGrid]，
 * 每张卡片带当前语言标题与 3/4/5 三档最佳标记；用户卡片左上角有删除钮
 * （选中对勾在右上角，二者不重叠）；网格末尾是四个本地导入通道。点卡片只选中
 * （底部选择条再选难度/开局）。
 */
@Composable
fun GalleryGrid(
    state: PuzzleUiState,
    selection: GallerySelectionController,
    thumbSource: GalleryThumbSource,
    builtinImages: List<GalleryImage>,
    onLaunchImport: (ImportSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = state.strings
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = PuzzleTokens.WindowPadding,
            end = PuzzleTokens.WindowPadding,
            top = PuzzleTokens.CardPadding,
            bottom = PuzzleTokens.WindowPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            GridSectionHeader(text = strings.gallerySectionBuiltin)
        }

        items(builtinImages, key = { "builtin-${it.id}" }) { image ->
            GalleryImageCard(
                state = state,
                image = SelectedImage.Builtin(image.id),
                title = strings.galleryImageTitle(image.id),
                selected = selection.selectedImage == SelectedImage.Builtin(image.id),
                thumb = { thumbSource.builtinThumb(image.id) },
                thumbKey = "builtin-${image.id}",
                onSelect = { selection.selectImage(SelectedImage.Builtin(image.id)) },
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GridSectionHeader(text = strings.gallerySectionUser)
        }

        if (state.galleryUser.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = strings.galleryUserEmpty,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.Normal,
                    color = LocalPuzzleColors.current.inkSoft,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        } else {
            items(state.galleryUser, key = { "user-${it.id}" }) { entry ->
                GalleryImageCard(
                    state = state,
                    image = SelectedImage.User(entry),
                    title = entry.title.ifBlank { entry.id },
                    selected = selection.selectedImage == SelectedImage.User(entry),
                    thumb = { thumbSource.userThumb(entry) },
                    thumbKey = "user-${entry.id}",
                    onSelect = { selection.selectImage(SelectedImage.User(entry)) },
                    onDelete = { selection.requestDelete(entry) },
                    deleteDescription = strings.galleryDeleteUser,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            GridSectionHeader(text = strings.galleryImportSection)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            ImportEntriesRow(strings = strings, onLaunch = onLaunchImport)
        }
    }
}

/** 内置图库清单由 app 层从 [GalleryRepository.images] 注入（截图注入 14 条夹具）。 */

@Composable
private fun GridSectionHeader(text: String) {
    val colors = LocalPuzzleColors.current
    Text(
        text = text,
        fontSize = PuzzleTokens.TextTitleSize,
        fontWeight = FontWeight.SemiBold,
        color = colors.ink,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun GalleryImageCard(
    state: PuzzleUiState,
    image: SelectedImage,
    title: String,
    selected: Boolean,
    thumbKey: String,
    thumb: () -> Bitmap?,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    deleteDescription: String = "",
) {
    val colors = LocalPuzzleColors.current
    val shape = RoundedCornerShape(PuzzleTokens.RadiusCard)
    val imageKey = when (image) {
        is SelectedImage.Builtin -> "builtin:${image.id}"
        is SelectedImage.User -> "user:${image.entry.id}"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassSurface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.primary else colors.glassBorder,
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onSelect)
            .semantics { contentDescription = title },
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            GalleryThumbImage(thumbKey = thumbKey, load = thumb, modifier = Modifier.fillMaxSize())
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    PuzzleIcon(glyph = PuzzleGlyph.CHECK, tint = PuzzleTokens.Paper, modifier = Modifier.size(20.dp))
                }
            }
            if (onDelete != null) {
                PuzzleIconButton(
                    glyph = PuzzleGlyph.TRASH,
                    contentDescription = deleteDescription,
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(PuzzleTokens.HitTargetMin),
                    background = colors.glassSurface,
                )
            }
        }
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                maxLines = 1,
            )
            BestMarks(state = state, imageKey = imageKey)
        }
    }
}

@Composable
private fun BestMarks(state: PuzzleUiState, imageKey: String) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val marks = listOf(3, 4, 5).mapNotNull { n ->
        val best = state.records.best[recordKey(imageKey, n)] ?: return@mapNotNull null
        strings.galleryBestMark(n, formatMmSs(best.bestTimeMs), best.bestMoves)
    }
    if (marks.isEmpty()) {
        Text(
            text = strings.galleryNoBest,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Normal,
            color = colors.inkSoft,
        )
    } else {
        marks.forEach { mark ->
            Text(
                text = mark,
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Medium,
                color = colors.lockGreen,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GalleryThumbImage(
    thumbKey: String,
    load: () -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPuzzleColors.current
    // 首帧同步取缓存/解码结果保证截图与首屏有图；随后经 IO 重新加载
    // （生产源带缓存，不会重复解码），符合 GalleryRepository IO 加载口径。
    val initial = remember(thumbKey) { runCatching { load() }.getOrNull() }
    val bitmap by produceState(initialValue = initial, thumbKey) {
        val decoded = withContext(Dispatchers.IO) { runCatching { load() }.getOrNull() }
        if (decoded != null) value = decoded
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(PuzzleTokens.RadiusCard))
            .background(colors.board),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PuzzleIcon(glyph = PuzzleGlyph.GALLERY, tint = colors.inkSoft, modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
private fun ImportEntriesRow(
    strings: PuzzleStrings,
    onLaunch: (ImportSource) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleControlButton(
            glyph = PuzzleGlyph.IMPORT,
            label = strings.importFromPhotos,
            onClick = { onLaunch(ImportSource.PHOTO_PICKER) },
        )
        PuzzleControlButton(
            glyph = PuzzleGlyph.IMPORT,
            label = strings.importFromFiles,
            onClick = { onLaunch(ImportSource.SAF_FILES) },
        )
        PuzzleControlButton(
            glyph = PuzzleGlyph.USER,
            label = strings.importFromShare,
            onClick = { onLaunch(ImportSource.SHARE) },
        )
        PuzzleControlButton(
            glyph = PuzzleGlyph.CROP,
            label = strings.importGazedrop,
            onClick = { onLaunch(ImportSource.GAZE_DROP) },
        )
    }
}

private const val GRID_COLUMNS: Int = 2
