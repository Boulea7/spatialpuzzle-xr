package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleUiState
import io.github.boulea7.spatialpuzzle.domain.puzzle.formatMmSs
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import io.github.boulea7.spatialpuzzle.domain.records.recordKey
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import io.github.boulea7.spatialpuzzle.tokens.liquidGlass

/**
 * W2 战绩视图（WP8）：按 imageKey×gridN 的最佳用时 / 最少步数 + 累计完成数，
 * 以及最近 20 局。数据全部来自 [PuzzleUiState.records]（控制器唯一聚合），
 * 完成结算后控制器发布即刷新；空态走 [EmptyState] + recordsEmpty。
 */
@Composable
fun RecordsView(
    state: PuzzleUiState,
    modifier: Modifier = Modifier,
) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val snapshot = state.records

    if (snapshot.best.isEmpty() && snapshot.recent.isEmpty()) {
        EmptyState(
            title = strings.recordsTitle,
            body = strings.recordsEmpty,
            modifier = modifier,
            glyph = PuzzleGlyph.RECORDS,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = PuzzleTokens.WindowPadding,
            vertical = PuzzleTokens.CardPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                RecordSummaryChip(label = strings.completedCount, value = "${snapshot.completedCount}")
            }
        }

        item {
            Text(
                text = strings.galleryBestByGrid,
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
        }

        val bestEntries = snapshot.best.entries.sortedWith(
            compareBy({ it.key.substringBefore('#') }, { it.key.substringAfter('#').toIntOrNull() ?: 0 }),
        )
        items(bestEntries, key = { "best-${it.key}" }) { entry ->
            BestRecordRow(state = state, recordKey = entry.key, bestTimeMs = entry.value.bestTimeMs, bestMoves = entry.value.bestMoves)
        }

        if (snapshot.recent.isNotEmpty()) {
            item {
                Text(
                    text = strings.recentGames,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(snapshot.recent, key = { "recent-${it.completedAtEpochMs}-${it.puzzleId}" }) { record ->
                RecentRecordRow(state = state, record = record)
            }
        }
    }
}

@Composable
private fun RecordSummaryChip(label: String, value: String) {
    val colors = LocalPuzzleColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
            .padding(PuzzleTokens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Normal,
            color = colors.inkSoft,
        )
        Text(
            text = value,
            fontSize = PuzzleTokens.TextTitleSize,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
        )
    }
}

@Composable
private fun BestRecordRow(state: PuzzleUiState, recordKey: String, bestTimeMs: Long, bestMoves: Int) {
    val strings = state.strings
    val colors = LocalPuzzleColors.current
    val imageKey = recordKey.substringBefore('#')
    val n = recordKey.substringAfter('#').toIntOrNull() ?: 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
            .padding(horizontal = PuzzleTokens.CardPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = imageTitleForKey(state, imageKey),
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
            Text(
                text = "$n×$n",
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Medium,
                color = colors.primary,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${strings.bestTime} ${formatMmSs(bestTimeMs)}",
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Medium,
                color = colors.ink,
            )
            Text(
                text = "${strings.bestMoves} $bestMoves",
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Medium,
                color = colors.inkSoft,
            )
        }
    }
}

@Composable
private fun RecentRecordRow(state: PuzzleUiState, record: PuzzleRecord) {
    val colors = LocalPuzzleColors.current
    val title = if (state.locale == LocaleTag.EN_US) record.titleEn else record.titleZh
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass()
            .padding(horizontal = PuzzleTokens.CardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        PuzzleIcon(glyph = PuzzleGlyph.CHECK, tint = colors.lockGreen, modifier = Modifier.size(22.dp))
        Text(
            text = "$title · ${record.gridN}×${record.gridN}",
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${formatMmSs(record.elapsedMs)} · ${record.moves}",
            fontSize = PuzzleTokens.TextMetaSize,
            fontWeight = FontWeight.Normal,
            color = colors.inkSoft,
        )
    }
}

/** 把 `builtin:<id>` / `user:<id>` 图片键解析为当前语言标题。 */
internal fun imageTitleForKey(state: PuzzleUiState, imageKey: String): String {
    val strings = state.strings
    return when {
        imageKey.startsWith("builtin:") ->
            strings.galleryImageTitle(imageKey.removePrefix("builtin:"))
        imageKey.startsWith("user:") -> {
            val id = imageKey.removePrefix("user:")
            state.galleryUser.firstOrNull { it.id == id }?.title?.takeIf { it.isNotBlank() }
                ?: id
        }
        else -> imageKey
    }
}
