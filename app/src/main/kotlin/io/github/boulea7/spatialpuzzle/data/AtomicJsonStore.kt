package io.github.boulea7.spatialpuzzle.data

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * 原子文本文件存储（SPEC §7.2 写入协议）。
 *
 * 对 `file`（主文件）维护同目录三个伴生文件：
 * - `file + ".tmp"`：写入临时文件，flush + `FileDescriptor.sync()` 后参与提交；
 * - `file + ".bak"`：每次提交前把上一版主文件复制为备份；
 * - `file + ".corrupt-<epochMs>"`：主备皆坏时的隔离文件（不删除用户数据）。
 *
 * 提交顺序严格按 SPEC：写 `.tmp`（flush+fsync）→ 旧主复制为 `.bak` →
 * tmp 原子 rename（优先 `ATOMIC_MOVE`，失败回退 `File.renameTo`）。
 * 本类只做文本级原子性与文件恢复；JSON 语义损坏由 [PuzzleSaveStore] /
 * [PuzzleRecordsStore] 经 codec 判定后调用 [quarantineCorrupt]。
 *
 * 单线程 IO Executor 是上层约定；[writeAtomic] 仍加 `@Synchronized`
 * 作为同一文件多写者的兜底锁。
 */
class AtomicJsonStore(val file: File) {

    val backupFile: File get() = File(file.parentFile, file.name + ".bak")
    val tmpFile: File get() = File(file.parentFile, file.name + ".tmp")

    /**
     * 原子写入 [text]。
     * @throws IOException 所有提交手段都失败时抛出（调用方捕获后内存状态继续可用）。
     */
    @Synchronized
    fun writeAtomic(text: String) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        // 1) 写 tmp 并 flush + fsync（sync 失败尽力而为：字节已 flush 到 OS，
        //    同目录原子 rename 仍是提交点；沙箱/某些文件系统可能拒绝 sync）。
        FileOutputStream(tmpFile).use { fos ->
            fos.write(text.toByteArray(StandardCharsets.UTF_8))
            fos.flush()
            try {
                fos.fd.sync()
            } catch (_: IOException) {
                // fsync 不阻断提交。
            }
        }

        // 2) 上一版主文件复制为 .bak（覆盖旧备份）。
        if (file.exists()) {
            try {
                file.copyTo(backupFile, overwrite = true)
            } catch (_: IOException) {
                // 备份失败不阻断本次提交；tmp 仍可原子替换主文件。
            }
        }

        // 3) 原子提交：优先 NIO ATOMIC_MOVE，失败回退 java.io rename。
        try {
            Files.move(
                tmpFile.toPath(),
                file.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
            return
        } catch (_: IOException) {
            // 落到传统 rename。
        }
        if (tmpFile.renameTo(file)) return

        // 最后兜底：复制替换并清理 tmp（非原子，但保证内容落盘）。
        try {
            Files.copy(tmpFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            tmpFile.delete()
        } catch (e: IOException) {
            throw IOException("Failed to atomically persist ${file.absolutePath}", e)
        }
    }

    /** 读取主文件文本；不存在或不可读返回 null。 */
    fun readMainText(): String? = readTextOrNull(file)

    /** 读取 .bak 文本；不存在或不可读返回 null。 */
    fun readBackupText(): String? = readTextOrNull(backupFile)

    /**
     * 文件级恢复读取：主文件可读且非空白 → 返回主文本；否则读 .bak；
     * 主备都拿不到文本时把现存主/备改名隔离为 `*.corrupt-<epochMs>` 并返回 null。
     *
     * 注意：本方法不判断 JSON 合法性；JSON 损坏由上层 codec 走
     * [readBackupText] + [quarantineCorrupt] 的语义恢复流程。
     */
    fun readMainOrBackup(): String? {
        readMainText()?.takeIf { it.isNotBlank() }?.let { return it }
        readBackupText()?.takeIf { it.isNotBlank() }?.let { return it }
        quarantineCorrupt()
        return null
    }

    /**
     * 把主文件与 .bak（若存在）改名隔离为 `<name>.corrupt-<epochMs>`；
     * rename 失败时退回复制+删除。返回隔离后的文件列表（测试据此断言）。
     */
    fun quarantineCorrupt(nowEpochMs: Long = System.currentTimeMillis()): List<File> {
        val quarantined = ArrayList<File>(2)
        listOf(file, backupFile).forEach { candidate ->
            if (!candidate.exists()) return@forEach
            val target = File(candidate.parentFile, "${candidate.name}.corrupt-$nowEpochMs")
            val moved = try {
                candidate.renameTo(target)
            } catch (_: SecurityException) {
                false
            }
            if (!moved) {
                try {
                    Files.copy(candidate.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    candidate.delete()
                } catch (_: IOException) {
                    // 隔离失败也不崩溃：上层以空数据启动。
                    return@forEach
                }
            }
            quarantined += target
        }
        // 崩溃可能留下的 .tmp 不属于任何已提交版本，清理掉，避免残留。
        if (tmpFile.exists()) tmpFile.delete()
        return quarantined
    }

    /** 目录下是否还有 `.tmp` 残留（测试断言用）。 */
    fun hasTmpResidue(): Boolean = tmpFile.exists()

    private fun readTextOrNull(f: File): String? = try {
        if (!f.exists()) null else f.readText(StandardCharsets.UTF_8)
    } catch (_: IOException) {
        null
    }
}
