package io.github.boulea7.spatialpuzzle.data

import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import java.io.File

/**
 * `puzzle-records.json` 战绩仓库（SPEC §7.1/§7.3）。
 *
 * 追加采用读-改-原子写；文件内单条坏记录由 [PuzzleCodec.decodeRecords]
 * 逐条跳过；总量上限 [MAX_STORED_RECORDS]，超出保留最新 500 条
 * （最佳纪录聚合只依赖全量历史中的 min，截断最近 500 条对 v1.0 足够，
 * 且 W2 的 recent 只展示 20 条）。
 */
class PuzzleRecordsStore(private val store: AtomicJsonStore) {

    constructor(file: File) : this(AtomicJsonStore(file))

    /** 读取全部可解码记录（坏条跳过；顶层损坏时尝试 .bak）。 */
    fun load(): List<PuzzleRecord> {
        val mainText = store.readMainText()
        if (mainText != null && mainText.isNotBlank()) {
            try {
                return PuzzleCodec.decodeRecords(mainText)
            } catch (_: PuzzleCodecException) {
                // 顶层 JSON 损坏：落备份。
            }
        }
        val backupText = store.readBackupText()
        if (backupText != null && backupText.isNotBlank()) {
            try {
                return PuzzleCodec.decodeRecords(backupText)
            } catch (_: PuzzleCodecException) {
                // 备份也坏：空库启动。
            }
        }
        return emptyList()
    }

    /** 追加一条完成记录并原子落盘；返回截断后的最新记录列表。 */
    fun appendRecord(record: PuzzleRecord): List<PuzzleRecord> {
        val current = load().toMutableList()
        current.add(record)
        val capped = cap(current)
        store.writeAtomic(PuzzleCodec.encodeRecords(capped))
        return capped
    }

    /** 全量替换（清除全部数据等场景）；同样应用上限。 */
    fun replaceAll(records: List<PuzzleRecord>) {
        store.writeAtomic(PuzzleCodec.encodeRecords(cap(records)))
    }

    private fun cap(records: List<PuzzleRecord>): List<PuzzleRecord> =
        if (records.size > MAX_STORED_RECORDS) records.takeLast(MAX_STORED_RECORDS) else records

    companion object {
        const val MAX_STORED_RECORDS: Int = 500
    }
}
