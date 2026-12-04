package io.github.boulea7.spatialpuzzle.data

import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** WP4 战绩仓库测试（SPEC §7.3、§11.1 PuzzleRecordsStoreTest）：追加/重载/500 上限/坏条跳过。 */
class PuzzleRecordsStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun file(): File = File(tempFolder.root, "spatialpuzzle/puzzle-records.json")

    private fun record(i: Int): PuzzleRecord = PuzzleRecord(
        puzzleId = "builtin:bricks-4-seed-$i",
        imageKey = "builtin:bricks",
        gridN = 4,
        seed = i.toLong(),
        elapsedMs = i.toLong() * 1000L,
        moves = i,
        hintsUsed = i % 3,
        completedAtEpochMs = i.toLong() * 1000L,
        titleZh = "日落群山",
        titleEn = "Sunset Mountains",
    )

    @Test
    fun appendAndReloadPreservesOrder() {
        val store = PuzzleRecordsStore(file())
        assertTrue(store.load().isEmpty())

        store.appendRecord(record(1))
        store.appendRecord(record(2))
        store.appendRecord(record(3))

        val loaded = store.load()
        assertEquals(listOf(record(1), record(2), record(3)), loaded)

        // 跨仓库实例（模拟进程重启）从同一文件重载。
        val reopened = PuzzleRecordsStore(file())
        assertEquals(listOf(record(1), record(2), record(3)), reopened.load())
    }

    @Test
    fun capsStoredRecordsAt500KeepingLatest() {
        val store = PuzzleRecordsStore(file())
        var latest: List<PuzzleRecord> = emptyList()
        for (i in 1..505) {
            latest = store.appendRecord(record(i))
        }
        assertEquals(PuzzleRecordsStore.MAX_STORED_RECORDS, 500)
        assertEquals(500, latest.size)
        // 内存返回的是截断后的最新 500 条（i=6..505）。
        assertEquals(6_000L, latest.first().completedAtEpochMs)
        assertEquals(505_000L, latest.last().completedAtEpochMs)

        // 磁盘重载同样是 500 条且首尾正确。
        val reloaded = PuzzleRecordsStore(file()).load()
        assertEquals(500, reloaded.size)
        assertEquals(6, reloaded.first().seed)
        assertEquals(505, reloaded.last().seed)
    }

    @Test
    fun badEntriesAreSkippedAndTopLevelCorruptionReturnsEmpty() {
        val f = file()
        f.parentFile.mkdirs()
        // 一条合法记录 + 一个非对象坏条。
        f.writeText(
            """[{"puzzleId":"good","imageKey":"builtin:x","gridN":3,"seed":1,
               |"elapsedMs":10,"moves":2,"hintsUsed":0,"completedAtEpochMs":100,
               |"titleZh":"好","titleEn":"Good"}, "junk-entry", 7]""".trimMargin(),
        )
        val loaded = PuzzleRecordsStore(f).load()
        assertEquals(1, loaded.size)
        assertEquals("good", loaded.single().puzzleId)
        assertEquals("好", loaded.single().titleZh)

        // 顶层整体损坏不抛异常，返回空列表。
        f.writeText("<<<not json>>>")
        assertTrue(PuzzleRecordsStore(f).load().isEmpty())
    }

    @Test
    fun replaceAllPersistsSnapshot() {
        val store = PuzzleRecordsStore(file())
        store.appendRecord(record(1))
        store.replaceAll(listOf(record(10), record(11)))
        assertEquals(listOf(record(10), record(11)), store.load())
    }
}
