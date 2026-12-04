package io.github.boulea7.spatialpuzzle.data

import java.io.File

/** 存档加载恢复结果（W1 顶部状态条据此显示 `save_corrupt` 文案）。 */
enum class SaveRecovery {
    /** 主文件正常解码。 */
    LOADED_MAIN,
    /** 主文件损坏，已从 .bak 恢复并回写主文件。 */
    RESTORED_FROM_BACKUP,
    /** 主备皆坏，已隔离为 *.corrupt-* 并以新局启动。 */
    RESET_CORRUPT,
    /** 首次安装，无任何存档文件。 */
    EMPTY,
}

/**
 * `puzzle-save.json` 仓库（SPEC §7.1/§7.2）：[AtomicJsonStore] + [PuzzleCodec]。
 *
 * `load()` 的恢复链：主文件 codec 解码 → 失败则读 `.bak` 解码并把备份
 * 复制回主文件（不经过 writeAtomic，避免把坏主复制覆盖好备份）→
 * 主备皆坏则 [AtomicJsonStore.quarantineCorrupt] 隔离并返回 null（开新局）。
 * 每次恢复经 [onRecovery] 回调通知控制器（WP6 接 `save_corrupt` 状态条）。
 */
class PuzzleSaveStore(
    private val store: AtomicJsonStore,
    private val onRecovery: ((SaveRecovery) -> Unit)? = null,
) {

    constructor(file: File, onRecovery: ((SaveRecovery) -> Unit)? = null)
        : this(AtomicJsonStore(file), onRecovery)

    /** 原子写入当前存档 DTO。 */
    fun save(dto: PuzzleSaveDto) {
        store.writeAtomic(PuzzleCodec.encodeSave(dto))
    }

    /**
     * 加载存档；无存档或主备皆坏被隔离时返回 null。
     * 坏 JSON / 未知 schemaVersion 走同一恢复链（[PuzzleCodecException]）。
     */
    fun load(): PuzzleSaveDto? {
        val mainText = store.readMainText()
        if (mainText != null && mainText.isNotBlank()) {
            try {
                val dto = PuzzleCodec.decodeSave(mainText)
                onRecovery?.invoke(SaveRecovery.LOADED_MAIN)
                return dto
            } catch (_: PuzzleCodecException) {
                // 主文件损坏（含 schemaVersion≠1）：落到备份。
            }
        }

        val backupText = store.readBackupText()
        if (backupText != null && backupText.isNotBlank()) {
            try {
                val dto = PuzzleCodec.decodeSave(backupText)
                // 用有效备份修复主文件；直接复制，保留 .bak 本身。
                try {
                    store.backupFile.copyTo(store.file, overwrite = true)
                } catch (_: Exception) {
                    // 回写失败不影响本次使用备份。
                }
                onRecovery?.invoke(SaveRecovery.RESTORED_FROM_BACKUP)
                return dto
            } catch (_: PuzzleCodecException) {
                // 备份同样损坏：隔离主备。
            }
        }

        if (!store.file.exists() && !store.backupFile.exists()) {
            onRecovery?.invoke(SaveRecovery.EMPTY)
            return null
        }

        store.quarantineCorrupt()
        onRecovery?.invoke(SaveRecovery.RESET_CORRUPT)
        return null
    }

    /** 测试/诊断：底层原子存储（断言 .bak/.tmp/corrupt 文件用）。 */
    fun atomicStore(): AtomicJsonStore = store
}
