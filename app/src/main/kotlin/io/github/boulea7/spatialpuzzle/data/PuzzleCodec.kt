package io.github.boulea7.spatialpuzzle.data

import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import io.github.boulea7.spatialpuzzle.domain.puzzle.Piece
import io.github.boulea7.spatialpuzzle.domain.puzzle.UndoEntry
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 当前存档 schema 版本（SPEC §7.2：schemaVersion=1）。 */
const val SCHEMA_VERSION: Int = 1

/** 编解码失败（坏 JSON、schema 版本不支持、结构非法）；调用方捕获后走备份/隔离/新局。 */
class PuzzleCodecException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 存档传输 DTO（SPEC §7.2 顶层 schema）。字段保持扁平，JSON 中图片元数据
 * 按 SPEC 嵌套在 `image` 对象内；[PuzzleCodec] 负责两种形态互转。
 */
data class PuzzleSaveDto(
    val schemaVersion: Int = SCHEMA_VERSION,
    val updatedAtEpochMs: Long = 0L,
    val puzzleId: String = "",
    val imageKind: String = "builtin",
    val imageId: String = "",
    val titleZh: String = "",
    val titleEn: String = "",
    /** 归一化裁剪框 `[centerU, centerV, side? ...]`；契约为 `[x0,y0,x1,y1]` 四元组。 */
    val crop: List<Double> = listOf(0.0, 0.0, 1.0, 1.0),
    val gridN: Int = 4,
    val seed: Long = 0L,
    /** Phase 枚举名：READY/PLAYING/PAUSED/COMPLETED。 */
    val phase: String = "READY",
    val elapsedActiveMs: Long = 0L,
    val pausedAtEpochMs: Long? = null,
    val moves: Int = 0,
    val hintsUsed: Int = 0,
    /** EdgeStyle 的小写 JSON 值：`jigsaw` / `square`。 */
    val edgeStyle: String = "jigsaw",
    val pieces: List<PieceDto> = emptyList(),
    val undoStack: List<UndoDto> = emptyList(),
)

/**
 * 单片 DTO。[placementType] 为 `tray`/`board`/`scatter` 判别值；
 * tray 用 [slot]，board 用 [row]/[col]。**scatter 不携带世界位姿**
 * （SPEC §7.2：ScatterPose 由 seed+frame 派生，不持久化）。
 */
data class PieceDto(
    val id: String,
    val targetRow: Int,
    val targetCol: Int,
    val placementType: String,
    val row: Int = 0,
    val col: Int = 0,
    val slot: Int = 0,
)

/** 撤销栈条目 DTO：[pieceId] 的前序 placement 多态字段。 */
data class UndoDto(
    val pieceId: String,
    val previousType: String,
    val row: Int = 0,
    val col: Int = 0,
    val slot: Int = 0,
)

/**
 * org.json 编解码（JVM 单测使用真实 org.json 依赖，非 Android stub）。
 * 缺字段给默认值；顶层坏 JSON / schemaVersion≠1 抛 [PuzzleCodecException]；
 * records 数组内逐条坏记录跳过。
 */
object PuzzleCodec {

    // ------------------------------------------------------------ save

    fun encodeSave(dto: PuzzleSaveDto): String {
        val root = JSONObject()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("updatedAtEpochMs", dto.updatedAtEpochMs)
            .put("puzzleId", dto.puzzleId)

        val cropArray = JSONArray()
        dto.crop.forEach { cropArray.put(it) }
        root.put(
            "image",
            JSONObject()
                .put("kind", dto.imageKind)
                .put("id", dto.imageId)
                .put("titleZh", dto.titleZh)
                .put("titleEn", dto.titleEn)
                .put("crop", cropArray),
        )

        root.put("gridN", dto.gridN)
        root.put("seed", dto.seed)
        root.put("phase", dto.phase)
        root.put("elapsedActiveMs", dto.elapsedActiveMs)
        if (dto.pausedAtEpochMs == null) {
            root.put("pausedAtEpochMs", JSONObject.NULL)
        } else {
            root.put("pausedAtEpochMs", dto.pausedAtEpochMs)
        }
        root.put("moves", dto.moves)
        root.put("hintsUsed", dto.hintsUsed)
        root.put("edgeStyle", dto.edgeStyle)

        val piecesArray = JSONArray()
        dto.pieces.forEach { piecesArray.put(pieceToJson(it)) }
        root.put("pieces", piecesArray)

        val undoArray = JSONArray()
        dto.undoStack.forEach { undoArray.put(undoToJson(it)) }
        root.put("undoStack", undoArray)

        return root.toString(2)
    }

    fun decodeSave(json: String): PuzzleSaveDto {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw PuzzleCodecException("Save JSON is not a valid object", e)
        }

        val version = root.optInt("schemaVersion", SCHEMA_VERSION)
        if (version != SCHEMA_VERSION) {
            throw PuzzleCodecException("Unsupported schemaVersion=$version (expected $SCHEMA_VERSION)")
        }

        val image = root.optJSONObject("image") ?: JSONObject()
        val cropSource = image.optJSONArray("crop") ?: root.optJSONArray("crop")
        val crop = if (cropSource != null) {
            (0 until cropSource.length()).map { cropSource.optDouble(it, 0.0) }
        } else {
            listOf(0.0, 0.0, 1.0, 1.0)
        }

        val pausedAt = if (root.has("pausedAtEpochMs") && !root.isNull("pausedAtEpochMs")) {
            root.optLong("pausedAtEpochMs", 0L)
        } else {
            null
        }

        val pieces = root.optJSONArray("pieces")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.optJSONObject(i)
                    ?: throw PuzzleCodecException("pieces[$i] is not a JSON object")
                decodePiece(o)
            }
        } ?: emptyList()

        val undo = root.optJSONArray("undoStack")?.let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.optJSONObject(i)
                    ?: throw PuzzleCodecException("undoStack[$i] is not a JSON object")
                decodeUndo(o)
            }
        } ?: emptyList()

        return PuzzleSaveDto(
            schemaVersion = version,
            updatedAtEpochMs = root.optLong("updatedAtEpochMs", 0L),
            puzzleId = root.optString("puzzleId", ""),
            imageKind = image.optString("kind", root.optString("imageKind", "builtin")),
            imageId = image.optString("id", root.optString("imageId", "")),
            titleZh = image.optString("titleZh", root.optString("titleZh", "")),
            titleEn = image.optString("titleEn", root.optString("titleEn", "")),
            crop = crop,
            gridN = root.optInt("gridN", 4),
            seed = root.optLong("seed", 0L),
            phase = root.optString("phase", "READY").ifBlank { "READY" },
            elapsedActiveMs = root.optLong("elapsedActiveMs", 0L),
            pausedAtEpochMs = pausedAt,
            moves = root.optInt("moves", 0),
            hintsUsed = root.optInt("hintsUsed", 0),
            edgeStyle = root.optString("edgeStyle", "jigsaw").ifBlank { "jigsaw" },
            pieces = pieces,
            undoStack = undo,
        )
    }

    // ------------------------------------------------------------ records

    fun encodeRecords(list: List<PuzzleRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("puzzleId", r.puzzleId)
                    .put("imageKey", r.imageKey)
                    .put("gridN", r.gridN)
                    .put("seed", r.seed)
                    .put("elapsedMs", r.elapsedMs)
                    .put("moves", r.moves)
                    .put("hintsUsed", r.hintsUsed)
                    .put("completedAtEpochMs", r.completedAtEpochMs)
                    .put("titleZh", r.titleZh)
                    .put("titleEn", r.titleEn),
            )
        }
        return arr.toString(2)
    }

    /**
     * 解码战绩数组：顶层不是合法 JSON 数组抛 [PuzzleCodecException]；
     * 数组内单条坏记录（缺字段类型错/非对象）逐条跳过，不影响其余记录。
     */
    fun decodeRecords(json: String): List<PuzzleRecord> {
        val arr = try {
            JSONArray(json)
        } catch (e: JSONException) {
            throw PuzzleCodecException("Records JSON is not a valid array", e)
        }
        val out = ArrayList<PuzzleRecord>(arr.length())
        for (i in 0 until arr.length()) {
            try {
                val o = arr.optJSONObject(i) ?: continue
                out += PuzzleRecord(
                    puzzleId = o.optString("puzzleId", ""),
                    imageKey = o.optString("imageKey", ""),
                    gridN = o.optInt("gridN", 4),
                    seed = o.optLong("seed", 0L),
                    elapsedMs = o.optLong("elapsedMs", 0L),
                    moves = o.optInt("moves", 0),
                    hintsUsed = o.optInt("hintsUsed", 0),
                    completedAtEpochMs = o.optLong("completedAtEpochMs", 0L),
                    titleZh = o.optString("titleZh", ""),
                    titleEn = o.optString("titleEn", ""),
                )
            } catch (_: Exception) {
                // 跳过坏条。
            }
        }
        return out
    }

    // ------------------------------------------------------------ domain mappers

    /**
     * 领域片 → 存档 DTO。关键契约（SPEC §7.2）：[Placement.Scatter] 的世界位姿
     * 不持久化，映射为 [PieceDto.placementType]=`tray`、`slot` = 该片在
     * [trayOrder] 中的索引；续局按托盘/重布种子恢复，不依赖跨会话锚点。
     */
    fun piecesToDtos(pieces: List<Piece>, trayOrder: List<String>): List<PieceDto> =
        pieces.map { p ->
            when (val placement = p.placement) {
                is Placement.Tray -> PieceDto(
                    id = p.id,
                    targetRow = p.targetRow,
                    targetCol = p.targetCol,
                    placementType = TYPE_TRAY,
                    slot = placement.slot,
                )
                is Placement.Board -> PieceDto(
                    id = p.id,
                    targetRow = p.targetRow,
                    targetCol = p.targetCol,
                    placementType = TYPE_BOARD,
                    row = placement.row,
                    col = placement.col,
                )
                is Placement.Scatter -> PieceDto(
                    id = p.id,
                    targetRow = p.targetRow,
                    targetCol = p.targetCol,
                    placementType = TYPE_TRAY,
                    slot = trayOrder.indexOf(p.id).let { if (it >= 0) it else 0 },
                )
            }
        }

    /** DTO → 领域片；`scatter` 类型（无位姿载荷）与未知类型统一安全回到 Tray。 */
    fun dtosToPieces(dtos: List<PieceDto>): List<Piece> =
        dtos.map { d ->
            val placement: Placement = when (d.placementType) {
                TYPE_BOARD -> Placement.Board(d.row, d.col)
                else -> Placement.Tray(d.slot)
            }
            Piece(
                id = d.id,
                targetRow = d.targetRow,
                targetCol = d.targetCol,
                placement = placement,
            )
        }

    /** 撤销栈 → DTO，Scatter 前序同样降级为 Tray 槽位。 */
    fun undoToDtos(undoStack: List<UndoEntry>, trayOrder: List<String>): List<UndoDto> =
        undoStack.map { u ->
            when (val previous = u.previous) {
                is Placement.Tray -> UndoDto(
                    pieceId = u.pieceId,
                    previousType = TYPE_TRAY,
                    slot = previous.slot,
                )
                is Placement.Board -> UndoDto(
                    pieceId = u.pieceId,
                    previousType = TYPE_BOARD,
                    row = previous.row,
                    col = previous.col,
                )
                is Placement.Scatter -> UndoDto(
                    pieceId = u.pieceId,
                    previousType = TYPE_TRAY,
                    slot = trayOrder.indexOf(u.pieceId).let { if (it >= 0) it else 0 },
                )
            }
        }

    fun dtosToUndo(dtos: List<UndoDto>): List<UndoEntry> =
        dtos.map { d ->
            val previous: Placement = when (d.previousType) {
                TYPE_BOARD -> Placement.Board(d.row, d.col)
                else -> Placement.Tray(d.slot)
            }
            UndoEntry(pieceId = d.pieceId, previous = previous)
        }

    // ------------------------------------------------------------ JSON helpers

    private fun pieceToJson(p: PieceDto): JSONObject {
        val placement = JSONObject().put("type", p.placementType)
        when (p.placementType) {
            TYPE_TRAY -> placement.put("slot", p.slot)
            TYPE_BOARD -> placement.put("row", p.row).put("col", p.col)
            TYPE_SCATTER -> {
                // 显式不写任何世界位姿字段（SPEC §7.2）。
            }
            else -> placement.put("slot", p.slot)
        }
        return JSONObject()
            .put("id", p.id)
            .put("targetRow", p.targetRow)
            .put("targetCol", p.targetCol)
            .put("placement", placement)
    }

    private fun undoToJson(u: UndoDto): JSONObject {
        val previous = JSONObject().put("type", u.previousType)
        when (u.previousType) {
            TYPE_TRAY -> previous.put("slot", u.slot)
            TYPE_BOARD -> previous.put("row", u.row).put("col", u.col)
            TYPE_SCATTER -> Unit
            else -> previous.put("slot", u.slot)
        }
        return JSONObject().put("pieceId", u.pieceId).put("previous", previous)
    }

    private fun decodePiece(o: JSONObject): PieceDto {
        val placement = o.optJSONObject("placement") ?: JSONObject()
        return PieceDto(
            id = o.optString("id", ""),
            targetRow = o.optInt("targetRow", 0),
            targetCol = o.optInt("targetCol", 0),
            placementType = placement.optString("type", TYPE_TRAY).ifBlank { TYPE_TRAY },
            row = placement.optInt("row", 0),
            col = placement.optInt("col", 0),
            slot = placement.optInt("slot", 0),
        )
    }

    private fun decodeUndo(o: JSONObject): UndoDto {
        val previous = o.optJSONObject("previous") ?: JSONObject()
        return UndoDto(
            pieceId = o.optString("pieceId", ""),
            previousType = previous.optString("type", TYPE_TRAY).ifBlank { TYPE_TRAY },
            row = previous.optInt("row", 0),
            col = previous.optInt("col", 0),
            slot = previous.optInt("slot", 0),
        )
    }

    const val TYPE_TRAY = "tray"
    const val TYPE_BOARD = "board"
    const val TYPE_SCATTER = "scatter"
}
