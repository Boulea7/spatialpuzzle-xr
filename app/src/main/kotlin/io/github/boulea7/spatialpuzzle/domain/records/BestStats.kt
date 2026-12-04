package io.github.boulea7.spatialpuzzle.domain.records

/**
 * 单个 `imageKey#gridN` 键的最佳纪录（SPEC §7.3）：
 * 最佳时间与最少步数**分别独立取 min**——同一局不一定同时贡献两项。
 */
data class BestEntry(
    val bestTimeMs: Long,
    val bestMoves: Int,
)

/**
 * 战绩聚合快照：每图每难度的最佳表、累计完成局数、最近对局（按完成时间
 * 降序取 [RECENT_LIMIT] 条）。空列表安全（W2 显示 records_empty）。
 */
data class RecordsSnapshot(
    val best: Map<String, BestEntry>,
    val completedCount: Int,
    val recent: List<PuzzleRecord>,
)

/** 最佳纪录键：`"<imageKey>#<gridN>"`，跨图片/跨难度严格隔离。 */
fun recordKey(imageKey: String, gridN: Int): String = "$imageKey#$gridN"

/** 最近对局保留条数（SPEC §7.3：最近 20 条）。 */
const val RECENT_LIMIT: Int = 20

/**
 * 聚合战绩记录（纯函数）。
 *
 * - 防御性跳过明显损坏的记录（空 imageKey、非正 gridN、负时长/步数/时间戳），
 *   与 `PuzzleCodec.decodeRecords` 的逐条跳过共同保证坏条不崩（§11.1 BestStatsTest）；
 * - 同键时间、步数分别取 min；
 * - [RecordsSnapshot.completedCount] 为有效完成记录总数；
 * - recent 按 [PuzzleRecord.completedAtEpochMs] 降序（同时间保持原顺序）取 20。
 */
fun aggregate(records: List<PuzzleRecord>): RecordsSnapshot {
    val valid = records.filter { it.isPlausible() }

    val best = LinkedHashMap<String, BestEntry>()
    for (r in valid) {
        val key = recordKey(r.imageKey, r.gridN)
        val current = best[key]
        best[key] = if (current == null) {
            BestEntry(bestTimeMs = r.elapsedMs, bestMoves = r.moves)
        } else {
            BestEntry(
                bestTimeMs = minOf(current.bestTimeMs, r.elapsedMs),
                bestMoves = minOf(current.bestMoves, r.moves),
            )
        }
    }

    val recent = valid
        .sortedByDescending { it.completedAtEpochMs }
        .take(RECENT_LIMIT)

    return RecordsSnapshot(
        best = best,
        completedCount = valid.size,
        recent = recent,
    )
}

/** 记录字段是否在合法域内（坏记录过滤口径）。 */
private fun PuzzleRecord.isPlausible(): Boolean =
    imageKey.isNotBlank() &&
        gridN in 3..5 &&
        seed >= 0L &&
        elapsedMs >= 0L &&
        moves >= 0 &&
        hintsUsed >= 0 &&
        completedAtEpochMs > 0L
