package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * WP4 存档仓库测试（SPEC §7.2、§11.1 PuzzleSaveStoreTest）：
 * 原子写合法 JSON、第二次写 .bak 为上一版、主损坏从 bak 恢复、
 * 主备皆坏生成 *.corrupt-* 隔离且 load null、无 .tmp 残留、首次空库。
 */
class PuzzleSaveStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun saveFile(): File = File(tempFolder.root, "spatialpuzzle/puzzle-save.json")

    private fun dto(puzzleId: String, updatedAt: Long): PuzzleSaveDto = PuzzleSaveDto(
        puzzleId = puzzleId,
        imageKind = "builtin",
        imageId = "sunset-mountains",
        titleZh = "日落群山",
        titleEn = "Sunset Mountains",
        gridN = 4,
        seed = 88213L,
        phase = "PLAYING",
        updatedAtEpochMs = updatedAt,
        moves = 21,
        hintsUsed = 2,
        pieces = listOf(PieceDto("0-0", 0, 0, "board", row = 0, col = 0)),
    )

    @Test
    fun writeThenLoadRoundTripsValidJson() {
        val recoveries = mutableListOf<SaveRecovery>()
        val store = PuzzleSaveStore(saveFile()) { recoveries += it }
        val dto = dto("v1", updatedAt = 1000L)

        store.save(dto)

        val main = saveFile()
        assertTrue("main file exists", main.exists())
        // 写入内容是合法 JSON 且 schemaVersion=1。
        val root = org.json.JSONObject(main.readText())
        assertEquals(1, root.getInt("schemaVersion"))
        assertEquals("v1", root.getString("puzzleId"))
        assertFalse("no .tmp residue after write", store.atomicStore().hasTmpResidue())

        val loaded = store.load()
        assertEquals(dto, loaded)
        assertEquals(listOf(SaveRecovery.LOADED_MAIN), recoveries)
    }

    @Test
    fun secondWriteKeepsPreviousVersionAsBackup() {
        val store = PuzzleSaveStore(saveFile())
        store.save(dto("v1", updatedAt = 1L))
        store.save(dto("v2", updatedAt = 2L))

        val atomic = store.atomicStore()
        assertTrue("backup exists", atomic.backupFile.exists())
        assertFalse("no tmp residue", atomic.hasTmpResidue())

        val mainDto = PuzzleCodec.decodeSave(atomic.file.readText())
        val bakDto = PuzzleCodec.decodeSave(atomic.backupFile.readText())
        assertEquals("v2", mainDto.puzzleId)
        assertEquals(2L, mainDto.updatedAtEpochMs)
        assertEquals("v1", bakDto.puzzleId)
        assertEquals(1L, bakDto.updatedAtEpochMs)
    }

    @Test
    fun corruptMainRecoversFromBackup() {
        val recoveries = mutableListOf<SaveRecovery>()
        val store = PuzzleSaveStore(saveFile()) { recoveries += it }
        store.save(dto("v1", updatedAt = 1L))
        store.save(dto("v2", updatedAt = 2L))
        // 此时 .bak = v1，主 = v2。把主文件写坏。
        saveFile().writeText("{{{{ this is not json !!!")

        val loaded = store.load()
        assertNotNull("backup recovery returns a dto", loaded)
        assertEquals("v1", loaded!!.puzzleId)
        assertEquals(1L, loaded.updatedAtEpochMs)
        assertEquals(SaveRecovery.RESTORED_FROM_BACKUP, recoveries.single())

        // 主文件已用备份修复为合法 v1 JSON；.bak 保留。
        val repaired = PuzzleCodec.decodeSave(saveFile().readText())
        assertEquals("v1", repaired.puzzleId)
        assertTrue(store.atomicStore().backupFile.exists())
        assertFalse(store.atomicStore().hasTmpResidue())
    }

    @Test
    fun bothMainAndBackupCorruptQuarantinesAndReturnsNull() {
        val recoveries = mutableListOf<SaveRecovery>()
        val store = PuzzleSaveStore(saveFile()) { recoveries += it }
        store.save(dto("v1", 1L))
        store.save(dto("v2", 2L))

        saveFile().writeText("corrupt main bytes")
        store.atomicStore().backupFile.writeText("corrupt backup bytes")

        val loaded = store.load()
        assertNull(loaded)
        assertEquals(SaveRecovery.RESET_CORRUPT, recoveries.single())

        val dir = tempFolder.root
        val quarantined = dir.walkTopDown().filter { it.isFile && it.name.contains(".corrupt-") }.toList()
        assertTrue("expected main+backup quarantined files, got $quarantined", quarantined.size >= 2)
        assertTrue("original main removed", !saveFile().exists())
        assertTrue("original backup removed", !store.atomicStore().backupFile.exists())
        // 无 .tmp 残留。
        val tmpLeft = dir.walkTopDown().filter { it.name.endsWith(".tmp") }.toList()
        assertTrue("no .tmp residue: $tmpLeft", tmpLeft.isEmpty())
    }

    @Test
    fun missingFilesReturnNullAndReportEmpty() {
        val recoveries = mutableListOf<SaveRecovery>()
        val store = PuzzleSaveStore(File(tempFolder.root, "absent/puzzle-save.json")) { recoveries += it }
        assertNull(store.load())
        assertEquals(SaveRecovery.EMPTY, recoveries.single())
        val corrupt = tempFolder.root.walkTopDown().filter { it.name.contains(".corrupt-") }.toList()
        assertTrue(corrupt.isEmpty())
    }

    @Test
    fun backupOnlyIsLoadedWhenMainMissing() {
        val recoveries = mutableListOf<SaveRecovery>()
        val store = PuzzleSaveStore(saveFile()) { recoveries += it }
        store.save(dto("v1", 1L))
        store.save(dto("v2", 2L)) // 第二次写后 .bak = v1
        // 删掉主文件，保留 .bak（模拟主文件丢失）。
        assertTrue(saveFile().delete())
        val loaded = store.load()
        assertEquals("v1", loaded?.puzzleId)
        assertEquals(SaveRecovery.RESTORED_FROM_BACKUP, recoveries.single())
        // 备份已回写主文件。
        assertTrue(saveFile().exists())
    }
}
