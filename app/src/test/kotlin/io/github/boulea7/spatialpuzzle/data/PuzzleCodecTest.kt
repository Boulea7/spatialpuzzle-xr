package io.github.boulea7.spatialpuzzle.data

import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.Piece
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleLayout
import io.github.boulea7.spatialpuzzle.domain.puzzle.ScatterPose
import io.github.boulea7.spatialpuzzle.domain.puzzle.UndoEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP4 编解码测试（SPEC §7.2、§11.1 PuzzleCodecTest）：
 * 全 placement 多态往返、缺字段默认、坏 JSON/未知 schema 抛
 * [PuzzleCodecException]、records 坏条跳过、Scatter 不持久化世界位姿
 * 而映射为 Tray 槽位并完整往返（`scatterMapsToTrayAndRoundTrips`）。
 */
class PuzzleCodecTest {

    private fun fullDto(): PuzzleSaveDto = PuzzleSaveDto(
        schemaVersion = SCHEMA_VERSION,
        updatedAtEpochMs = 1_796_349_600_000L,
        puzzleId = "builtin-sunset-mountains-4-seed-88213",
        imageKind = "builtin",
        imageId = "sunset-mountains",
        titleZh = "日落群山",
        titleEn = "Sunset Mountains",
        crop = listOf(0.0, 0.0, 1.0, 1.0),
        gridN = 4,
        seed = 88213L,
        phase = "PLAYING",
        elapsedActiveMs = 245_000L,
        pausedAtEpochMs = 1_796_349_000_000L,
        moves = 21,
        hintsUsed = 2,
        edgeStyle = "jigsaw",
        pieces = listOf(
            PieceDto("0-0", 0, 0, "board", row = 0, col = 0),
            PieceDto("1-2", 1, 2, "tray", slot = 7),
            PieceDto("3-3", 3, 3, "scatter"),
        ),
        undoStack = listOf(
            UndoDto("2-1", "tray", slot = 3),
            UndoDto("0-1", "board", row = 0, col = 1),
            UndoDto("4-4", "scatter"),
        ),
    )

    @Test
    fun saveDtoRoundTripsAllPlacementKindsAndNullablePause() {
        val dto = fullDto()
        val json = PuzzleCodec.encodeSave(dto)
        val decoded = PuzzleCodec.decodeSave(json)
        assertEquals(dto, decoded)

        // pausedAt = null 也往返。
        val pausedNull = dto.copy(pausedAtEpochMs = null, phase = "PAUSED")
        assertEquals(pausedNull, PuzzleCodec.decodeSave(PuzzleCodec.encodeSave(pausedNull)))
    }

    @Test
    fun encodedSaveFollowsSpecShapeAndNeverPersistsScatterPose() {
        val json = PuzzleCodec.encodeSave(fullDto())
        val root = JSONObject(json)
        assertEquals(1, root.getInt("schemaVersion"))
        assertEquals("builtin-sunset-mountains-4-seed-88213", root.getString("puzzleId"))
        val image = root.getJSONObject("image")
        assertEquals("builtin", image.getString("kind"))
        assertEquals("sunset-mountains", image.getString("id"))
        assertEquals("日落群山", image.getString("titleZh"))
        assertEquals("Sunset Mountains", image.getString("titleEn"))
        assertEquals(4, image.getJSONArray("crop").length())

        val pieces = root.getJSONArray("pieces")
        assertEquals(3, pieces.length())
        // board 放置对象只有 type/row/col。
        val boardPlacement = pieces.getJSONObject(0).getJSONObject("placement")
        assertEquals("board", boardPlacement.getString("type"))
        assertEquals(0, boardPlacement.getInt("row"))
        assertEquals(0, boardPlacement.getInt("col"))
        assertFalse(boardPlacement.has("slot"))
        // tray 只有 type/slot。
        val trayPlacement = pieces.getJSONObject(1).getJSONObject("placement")
        assertEquals("tray", trayPlacement.getString("type"))
        assertEquals(7, trayPlacement.getInt("slot"))
        assertFalse(trayPlacement.has("row"))
        // scatter 判别值存在但没有任何世界位姿字段。
        val scatterPlacement = pieces.getJSONObject(2).getJSONObject("placement")
        assertEquals("scatter", scatterPlacement.getString("type"))
        assertFalse(scatterPlacement.has("position"))
        assertFalse(scatterPlacement.has("pose"))
        assertFalse(scatterPlacement.has("yawRad"))
        assertFalse(scatterPlacement.has("x"))
        assertFalse(scatterPlacement.has("normal"))

        // 整个文档不得出现位姿载荷痕迹。
        assertFalse(json.contains("ScatterPose"))
        assertFalse(json.contains("yaw"))
    }

    @Test
    fun missingFieldsGetDefaults() {
        val dto = PuzzleCodec.decodeSave("""{"schemaVersion":1}""")
        assertEquals(SCHEMA_VERSION, dto.schemaVersion)
        assertEquals(0L, dto.updatedAtEpochMs)
        assertEquals("", dto.puzzleId)
        assertEquals("builtin", dto.imageKind)
        assertEquals("", dto.imageId)
        assertEquals("", dto.titleZh)
        assertEquals("", dto.titleEn)
        assertEquals(listOf(0.0, 0.0, 1.0, 1.0), dto.crop)
        assertEquals(4, dto.gridN)
        assertEquals(0L, dto.seed)
        assertEquals("READY", dto.phase)
        assertEquals(0L, dto.elapsedActiveMs)
        assertEquals(null, dto.pausedAtEpochMs)
        assertEquals(0, dto.moves)
        assertEquals(0, dto.hintsUsed)
        assertEquals("jigsaw", dto.edgeStyle)
        assertTrue(dto.pieces.isEmpty())
        assertTrue(dto.undoStack.isEmpty())
    }

    @Test
    fun nullPausedAtDecodesToNull() {
        val dto = PuzzleCodec.decodeSave(
            """{"schemaVersion":1,"pausedAtEpochMs":null,"phase":"PAUSED"}""",
        )
        assertEquals(null, dto.pausedAtEpochMs)
        assertEquals("PAUSED", dto.phase)
    }

    @Test
    fun badJsonThrowsCodecException() {
        assertThrows(PuzzleCodecException::class.java) { PuzzleCodec.decodeSave("not json") }
        assertThrows(PuzzleCodecException::class.java) { PuzzleCodec.decodeSave("") }
        assertThrows(PuzzleCodecException::class.java) { PuzzleCodec.decodeSave("[1,2,3]") }
        assertThrows(PuzzleCodecException::class.java) { PuzzleCodec.decodeRecords("{not array") }
    }

    @Test
    fun unknownSchemaVersionThrows() {
        assertThrows(PuzzleCodecException::class.java) {
            PuzzleCodec.decodeSave("""{"schemaVersion":2}""")
        }
        assertThrows(PuzzleCodecException::class.java) {
            PuzzleCodec.decodeSave("""{"schemaVersion":0}""")
        }
    }

    @Test
    fun recordsRoundTripAndBadEntriesAreSkipped() {
        val records = listOf(
            PuzzleRecord(
                puzzleId = "builtin-a-3-seed-1",
                imageKey = "builtin:a",
                gridN = 3,
                seed = 1L,
                elapsedMs = 12_345L,
                moves = 11,
                hintsUsed = 1,
                completedAtEpochMs = 1_700_000_000_000L,
                titleZh = "甲",
                titleEn = "A",
            ),
            PuzzleRecord(
                puzzleId = "user-b-5-seed-9",
                imageKey = "user:b",
                gridN = 5,
                seed = 9L,
                elapsedMs = 999_999L,
                moves = 88,
                hintsUsed = 3,
                completedAtEpochMs = 1_700_000_100_000L,
                titleZh = "乙",
                titleEn = "B",
            ),
        )
        val json = PuzzleCodec.encodeRecords(records)
        assertEquals(records, PuzzleCodec.decodeRecords(json))

        // 数组中混入非对象坏条与缺字段对象：好条保留，坏条跳过/默认。
        val mixed = """
            [
              ${PuzzleCodec.encodeRecords(listOf(records[0])).trim().removeSurrounding("[", "]")},
              "a broken entry",
              42,
              null,
              {"puzzleId":"partial"}
            ]
        """.trimIndent()
        val decoded = PuzzleCodec.decodeRecords(mixed)
        assertEquals(2, decoded.size)
        assertEquals(records[0], decoded.first())
        assertEquals("partial", decoded.last().puzzleId)
        assertEquals("", decoded.last().imageKey)
    }

    @Test
    fun scatterMapsToTrayAndRoundTrips() {
        val n = 3
        val seed = 55L
        val ids = (0 until n * n).map { "${it / n}-${it % n}" }
        val trayOrder = PuzzleLayout.trayOrder(ids, seed)
        val built = PuzzleLayout.buildPieces(n, seed)
        // buildPieces 按行优先产出 id；trayOrder 是同种子洗牌后的排列。
        assertEquals(ids, built.map { it.id })
        assertEquals(ids.toSet(), trayOrder.toSet())

        // 把其中一片改成 MR Scatter 世界位姿（模拟 MR 局中的未锁散片）。
        val scatteredId = trayOrder[3]
        val scatterPose = ScatterPose(
            position = Vec3(1.234, -0.567, 0.001),
            normal = Vec3(0.0, 0.0, 1.0),
            yawRad = 0.123,
        )
        val piecesWithScatter: List<Piece> = built.map { p ->
            if (p.id == scatteredId) p.copy(placement = Placement.Scatter(scatterPose)) else p
        }

        // 关键映射：Scatter → Tray(slot = trayOrder 索引)。
        val dtos = PuzzleCodec.piecesToDtos(piecesWithScatter, trayOrder)
        dtos.forEach { dto -> assertEquals("all persisted placements are tray/board", true, dto.placementType in setOf("tray", "board")) }
        val scatteredDto = dtos.first { it.id == scatteredId }
        assertEquals(PuzzleCodec.TYPE_TRAY, scatteredDto.placementType)
        assertEquals(trayOrder.indexOf(scatteredId), scatteredDto.slot)

        // 撤销栈里的 Scatter 前序同样降级。
        val undo = listOf(
            UndoEntry(pieceId = scatteredId, previous = Placement.Scatter(scatterPose)),
            UndoEntry(pieceId = trayOrder[0], previous = Placement.Tray(slot = 2)),
        )
        val undoDtos = PuzzleCodec.undoToDtos(undo, trayOrder)
        assertEquals(PuzzleCodec.TYPE_TRAY, undoDtos[0].previousType)
        assertEquals(trayOrder.indexOf(scatteredId), undoDtos[0].slot)
        assertEquals(PuzzleCodec.TYPE_TRAY, undoDtos[1].previousType)
        assertEquals(2, undoDtos[1].slot)

        val dto = PuzzleSaveDto(
            puzzleId = "user-x-3-seed-55",
            imageKind = "user",
            imageId = "x",
            gridN = 3,
            seed = seed,
            phase = "PLAYING",
            pieces = dtos,
            undoStack = undoDtos,
        )

        // 落盘 JSON 不含任何世界位姿。
        val json = PuzzleCodec.encodeSave(dto)
        val root = JSONObject(json)
        val jsonPieces = root.getJSONArray("pieces")
        for (i in 0 until jsonPieces.length()) {
            val placement = jsonPieces.getJSONObject(i).getJSONObject("placement")
            assertEquals("tray", placement.getString("type"))
            assertTrue(placement.has("slot"))
            assertFalse(placement.has("position"))
            assertFalse(placement.has("yawRad"))
        }
        assertFalse(json.contains("1.234"))
        assertFalse(json.contains("0.123"))

        // 解码 → DTO 相等 → 领域片全部回到 Tray（原 Scatter 片获得托盘槽位）。
        val decodedDto = PuzzleCodec.decodeSave(json)
        assertEquals(dto, decodedDto)
        val restoredPieces = PuzzleCodec.dtosToPieces(decodedDto.pieces)
        assertEquals(piecesWithScatter.size, restoredPieces.size)
        restoredPieces.forEach { p ->
            assertTrue("${p.id} restored to tray", p.placement is Placement.Tray)
        }
        val restoredScattered = restoredPieces.first { it.id == scatteredId }
        assertEquals(Placement.Tray(trayOrder.indexOf(scatteredId)), restoredScattered.placement)

        val restoredUndo = PuzzleCodec.dtosToUndo(decodedDto.undoStack)
        assertEquals(2, restoredUndo.size)
        assertEquals(Placement.Tray(trayOrder.indexOf(scatteredId)), restoredUndo[0].previous)
        assertEquals(Placement.Tray(2), restoredUndo[1].previous)

        // 再次编码仍稳定（幂等）。
        assertEquals(json, PuzzleCodec.encodeSave(decodedDto))
    }
}
