package io.github.boulea7.spatialpuzzle.domain.records

/**
 * 一条已完成对局的战绩记录（SPEC §7.3）。
 *
 * 纯 Kotlin 数据模型，由完成事件（PuzzleCompleted）在 IO 层落账；
 * `imageKey` 形如 `builtin:<id>` 或 `user:<imageId>`，与 [gridN] 共同
 * 构成最佳纪录键（见 [recordKey]）。双语文案标题随记录快照保存，
 * 使旧记录在图片库改名后仍能显示当时的标题。
 */
data class PuzzleRecord(
    val puzzleId: String,
    val imageKey: String,
    val gridN: Int,
    val seed: Long,
    /** 活跃计时毫秒（暂停缺口不计，SPEC §7.3）。 */
    val elapsedMs: Long,
    val moves: Int,
    val hintsUsed: Int,
    val completedAtEpochMs: Long,
    val titleZh: String,
    val titleEn: String,
)
