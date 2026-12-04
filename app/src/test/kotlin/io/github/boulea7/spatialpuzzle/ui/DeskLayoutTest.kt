package io.github.boulea7.spatialpuzzle.ui

import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import io.github.boulea7.spatialpuzzle.domain.puzzle.Phase
import io.github.boulea7.spatialpuzzle.domain.puzzle.Piece
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleConfig
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import io.github.boulea7.spatialpuzzle.domain.puzzle.Placement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP7 [computeDeskLayout] / [hitTestPiece] / [pointerToNormalized] 纯几何测试。
 *
 * 尺寸锚点（任务契约）：
 * - 默认窗 1280×860dp @xhdpi(density=2) → 2560×1720px，n=4 棋盘 ≈640dp；
 * - 同窗 n=3 / 9 槽 → 棋盘 + 右侧 3 列×3 行托盘成组居中，槽 ≈110dp；
 * - n=5 → 托盘 5 列×5 行、槽 ≈104dp，棋盘格 128dp（≥80dp 地板）；
 * - 最小宽 960×640dp（1920×1280px）→ BOTTOM_WRAP，槽位在 trayRect 内且
 *   位于底部控制条预留带之上；
 * - 命中优先级：拖拽中 > 未锁 Board > Tray；锁定片不响应；
 * - 指针归一化与格中心口径往返一致。
 */
class DeskLayoutTest {

    private fun layout(
        wPx: Float = DEFAULT_W_PX,
        hPx: Float = DEFAULT_H_PX,
        density: Float = DENSITY_XHDPI,
        n: Int = 4,
        trayCount: Int = n * n,
    ): DeskLayout = computeDeskLayout(wPx, hPx, density, n, trayCount)

    @Test
    fun default1280x860N4BoardIsAbout640Dp() {
        val l = layout(n = 4, trayCount = 16)
        assertEquals(DeskLayoutMode.SIDE_RAIL, l.mode)
        // regionH = 860dp - 20(outer) - 80(topChrome) - 100(bottomChrome) - 20(outer)
        //        = 640dp = 1280px；棋盘边长取 regionH（高度约束先到）。
        assertEquals(1280f, l.boardRect.width, 2f)
        assertEquals(1280f, l.boardRect.height, 2f)
        assertEquals(320f, l.boardCellPx, 0.5f)
        assertEquals(640f, l.boardRect.width / DENSITY_XHDPI, 1f)
        // 棋盘为正方形且在全窗内。
        assertTrue(l.boardRect.left >= OUTER_PAD_DP * DENSITY_XHDPI - 1f)
        assertTrue(l.boardRect.right <= DEFAULT_W_PX - OUTER_PAD_DP * DENSITY_XHDPI + 1f)
    }

    @Test
    fun defaultDeskN3TraySlotsAreAbout110Dp() {
        val l = layout(n = 3, trayCount = 9)
        assertEquals(DeskLayoutMode.SIDE_RAIL, l.mode)
        assertEquals(9, l.traySlots.size)
        // 9 槽按 n=3 排成 3 列 × 3 行；高度方向可容纳约 200dp 槽，宽度方向约
        // 181dp，均高于 110dp 目标，故槽位取目标 110dp = 220px。
        l.traySlots.forEach { slot ->
            assertEquals(220f, slot.width, 1.5f)
            assertEquals(220f, slot.height, 1.5f)
        }
        assertEquals(220f, l.piecePx, 1.5f)
        assertEquals(110f, l.piecePx / DENSITY_XHDPI, 1f)
        // 槽位全部落在托盘外框内。
        l.traySlots.forEach { slot ->
            assertTrue("slot $slot outside tray ${l.trayRect}", slot.left >= l.trayRect.left - 1f)
            assertTrue(slot.right <= l.trayRect.right + 1f)
            assertTrue(slot.top >= l.trayRect.top - 1f)
            assertTrue(slot.bottom <= l.trayRect.bottom + 1f)
        }
    }

    @Test
    fun n5BoardCellsMeet80DpFloorAndBoardMeets480Dp() {
        val l = layout(n = 5, trayCount = 25)
        val cellDp = l.boardCellPx / DENSITY_XHDPI
        assertTrue("n=5 cell ${cellDp}dp should be >= 80dp", cellDp >= 80f)
        assertTrue("board ${l.boardRect.width / DENSITY_XHDPI}dp should be >= 480dp",
            l.boardRect.width / DENSITY_XHDPI >= 480f)
        // 默认窗棋盘仍由高度决定为 640dp，格 128dp。
        assertEquals(128f, cellDp, 1f)
    }

    @Test
    fun sideRailPlacesTrayAdjacentToBoardAndCentersTheCluster() {
        // W1 布局修订（商店帧评审）：旧算法把 2 列窄托盘右贴缘、棋盘居左，
        // 中间留下约 437dp 空当；新算法把棋盘 + 紧邻 n×n 托盘作为整体居中。
        val l = layout(n = 4, trayCount = 16)
        assertEquals(DeskLayoutMode.SIDE_RAIL, l.mode)
        val d = DENSITY_XHDPI
        val regionLeft = OUTER_PAD_DP * d
        val regionRight = DEFAULT_W_PX - OUTER_PAD_DP * d

        // 棋盘仍由高度决定为 640dp 正方形、格 320px。
        assertEquals(1280f, l.boardRect.width, 2f)
        assertEquals(1280f, l.boardRect.height, 2f)
        assertEquals(320f, l.boardCellPx, 0.5f)

        // 托盘紧贴棋盘右侧，间距恰为 GAP_DP（16dp = 32px），不再有大空当。
        assertEquals(GAP_DP * d, l.trayRect.left - l.boardRect.right, 1f)
        assertTrue(l.trayRect.left - l.boardRect.right <= GAP_DP * d + 1f)

        // 集群在可用区域内水平居中：左右外边距相等且为正。
        val leftMargin = l.boardRect.left - regionLeft
        val rightMargin = regionRight - l.trayRect.right
        assertEquals(leftMargin, rightMargin, 1f)
        assertTrue("cluster should be inset from region edges, left=$leftMargin", leftMargin > 0f)

        // 托盘为 4 列 × 4 行，槽位 110dp（220px）——旧 2 列 8 行时仅约 67dp。
        val columnLefts = l.traySlots.map { it.left }.distinct().sorted()
        assertEquals(4, columnLefts.size)
        l.traySlots.forEach { slot ->
            assertEquals(220f, slot.width, 1.5f)
            assertEquals(220f, slot.height, 1.5f)
            assertTrue("slot $slot outside tray ${l.trayRect}", slot.left >= l.trayRect.left - 1f)
            assertTrue(slot.right <= l.trayRect.right + 1f)
            assertTrue(slot.top >= l.trayRect.top - 1f)
            assertTrue(slot.bottom <= l.trayRect.bottom + 1f)
        }
        // 全部几何落在 2560×1720 窗内。
        assertTrue(l.trayRect.right <= DEFAULT_W_PX + 1f)
        assertTrue(l.boardRect.top >= 0f && l.boardRect.bottom <= DEFAULT_H_PX + 1f)
    }

    @Test
    fun sideRailN3AndN5UseNColumnsWithReadableSlotsAndCells() {
        val n3 = layout(n = 3, trayCount = 9)
        assertEquals(DeskLayoutMode.SIDE_RAIL, n3.mode)
        assertEquals(3, n3.traySlots.map { it.left }.distinct().size)
        n3.traySlots.forEach { slot ->
            assertEquals(220f, slot.width, 1.5f) // 110dp 目标槽
            assertEquals(220f, slot.height, 1.5f)
        }

        val n5 = layout(n = 5, trayCount = 25)
        assertEquals(DeskLayoutMode.SIDE_RAIL, n5.mode)
        assertEquals(5, n5.traySlots.map { it.left }.distinct().size)
        val cellDp = n5.boardCellPx / DENSITY_XHDPI
        assertTrue("n=5 board cell ${cellDp}dp should be >= 80dp", cellDp >= 80f)
        n5.traySlots.forEach { slot ->
            val slotDp = slot.width / DENSITY_XHDPI
            // 宽度约束下 n=5 槽位约 104dp（208px），远大于旧 2 列 13 行的 ~37dp。
            assertTrue("n=5 tray slot ${slotDp}dp should stay >= 96dp", slotDp >= 96f)
            assertTrue(slot.left >= n5.trayRect.left - 1f)
            assertTrue(slot.right <= n5.trayRect.right + 1f)
        }
        // 棋盘与托盘相邻不重叠。
        assertTrue(n5.trayRect.left >= n5.boardRect.right - 1f)
    }

    @Test
    fun minWidth960x640UsesBottomWrapAndSlotsStayAboveControlBand() {
        val l = layout(
            wPx = 1920f,
            hPx = 1280f,
            density = DENSITY_XHDPI,
            n = 4,
            trayCount = 16,
        )
        assertEquals(DeskLayoutMode.BOTTOM_WRAP, l.mode)
        assertEquals(16, l.traySlots.size)

        // 托盘槽位全部在 trayRect 内。
        l.traySlots.forEach { slot ->
            assertTrue("slot left", slot.left >= l.trayRect.left - 1f)
            assertTrue("slot right", slot.right <= l.trayRect.right + 1f)
            assertTrue("slot top", slot.top >= l.trayRect.top - 1f)
            assertTrue("slot bottom", slot.bottom <= l.trayRect.bottom + 1f)
        }

        // 底部控制条实际占据：外下边距 20dp + 条高约 80dp（60 控件 + 20 纵向内边距）
        // = 100dp = 200px；托盘带底边（= regionBottom = h - outerPad - bottomChrome
        // = 1280 - 40 - 200 = 1040px）必须在控制条顶（1280-200=1080px）之上。
        val controlBandTopPx = DEFAULT_MIN_H_PX - (OUTER_PAD_DP + CONTROL_BAR_RESERVED_DP) * DENSITY_XHDPI
        assertTrue(
            "tray bottom ${l.trayRect.bottom} must be above control band top $controlBandTopPx",
            l.trayRect.bottom <= controlBandTopPx + 1f,
        )

        // 棋盘正方形且在托盘带之上（boardAreaBottom = trayRect.top - gap）。
        assertEquals(l.boardRect.width, l.boardRect.height, 0.5f)
        assertTrue(l.boardRect.bottom <= l.trayRect.top - GAP_DP * DENSITY_XHDPI + 1f)
    }

    @Test
    fun narrowBoundaryAt1080DpStillUsesSideRail() {
        // widthDp == 1080 走 SIDE_RAIL（阈值是 >=）。
        val l = computeDeskLayout(wPx = 1080f * DENSITY_XHDPI, hPx = 860f * DENSITY_XHDPI,
            density = DENSITY_XHDPI, n = 3, trayCount = 9)
        assertEquals(DeskLayoutMode.SIDE_RAIL, l.mode)
    }

    @Test
    fun hitTestDraggedPieceWinsRegardlessOfPosition() {
        val l = layout(n = 3, trayCount = 9)
        val state = minimalState(
            pieces = listOf(Piece("0-0", 0, 0, Placement.Tray(0))),
            grabbedPieceId = "grabbed-9",
        )
        // 点在棋盘左上角空白处；拖拽态优先级最高，直接返回被抓片 id。
        assertEquals("grabbed-9", hitTestPiece(l, 10f, 10f, state))
    }

    @Test
    fun hitTestTraySlotReturnsPieceInSlot() {
        val l = layout(n = 3, trayCount = 9)
        val state = minimalState(
            pieces = listOf(
                Piece("0-0", 0, 0, Placement.Tray(0)),
                Piece("0-1", 0, 1, Placement.Tray(3)),
            ),
        )
        val slot0 = l.traySlots[0]
        assertEquals("0-0", hitTestPiece(l, slot0.centerX(), slot0.centerY(), state))
        val slot3 = l.traySlots[3]
        assertEquals("0-1", hitTestPiece(l, slot3.centerX(), slot3.centerY(), state))
        // 槽位外空白不命中。
        assertNull(hitTestPiece(l, 2f, 2f, state))
    }

    @Test
    fun hitTestUnlockedBoardPieceReturnsId() {
        val l = layout(n = 3, trayCount = 9)
        // 目标 (0,0) 但放在错误格 (1,1)：未锁定，可抓。
        val state = minimalState(
            pieces = listOf(Piece("0-0", targetRow = 0, targetCol = 0, Placement.Board(1, 1))),
        )
        val rect = boardCellRect(l, row = 1, col = 1)
        assertEquals("0-0", hitTestPiece(l, rect.centerX(), rect.centerY(), state))
    }

    @Test
    fun hitTestLockedBoardPieceIsUnresponsive() {
        val l = layout(n = 3, trayCount = 9)
        // 放在目标格 (0,0) → locked 派生为 true；命中测试必须跳过。
        val state = minimalState(
            pieces = listOf(Piece("0-0", targetRow = 0, targetCol = 0, Placement.Board(0, 0))),
        )
        val rect = boardCellRect(l, row = 0, col = 0)
        assertNull(hitTestPiece(l, rect.centerX(), rect.centerY(), state))
        // 带 slop 的格内边缘也不响应锁定片。
        assertNull(hitTestPiece(l, rect.left + 2f, rect.top + 2f, state))
    }

    @Test
    fun hitTestNullStateReturnsNull() {
        val l = layout()
        assertNull(hitTestPiece(l, l.boardRect.centerX(), l.boardRect.centerY(), null))
    }

    @Test
    fun pointerToNormalizedMatchesCellCentersRoundTrip() {
        val l = layout(n = 4, trayCount = 16)
        for (r in 0..3) {
            for (c in 0..3) {
                val rect = boardCellRect(l, r, c)
                val (u, v) = pointerToNormalized(l, rect.centerX(), rect.centerY())
                assertEquals("u r=$r c=$c", (c + 0.5f) / 4f, u, 1e-4f)
                assertEquals("v r=$r c=$c", (r + 0.5f) / 4f, v, 1e-4f)
                // 反算像素回到格中心。
                val backX = l.boardRect.left + u * l.boardRect.width
                val backY = l.boardRect.top + v * l.boardRect.height
                assertEquals(rect.centerX(), backX, 0.01f)
                assertEquals(rect.centerY(), backY, 0.01f)
            }
        }
    }

    @Test
    fun layoutRejectsBadInputs() {
        runCatching { computeDeskLayout(0f, 860f, 2f, 3, 9) }.also {
            assertTrue(it.isFailure)
        }
        runCatching { computeDeskLayout(1280f, 860f, 0f, 3, 9) }.also {
            assertTrue(it.isFailure)
        }
        runCatching { computeDeskLayout(1280f, 860f, 2f, 2, 4) }.also {
            assertTrue(it.isFailure)
        }
        runCatching { computeDeskLayout(1280f, 860f, 2f, 3, 0) }.also {
            assertTrue(it.isFailure)
        }
    }

    @Test
    fun lockFeedbackEnvelopesAreFiniteAndReducedMotionIsStatic() {
        // 180ms 弹簧：起点/终点 scale=1，中段过冲 >1；超时归 1。
        assertEquals(1f, lockPopScale(lockAtMs = 1_000L, nowMs = 1_000L, reduceMotion = false, isLatest = true), 1e-6f)
        val midPop = lockPopScale(lockAtMs = 1_000L, nowMs = 1_090L, reduceMotion = false, isLatest = true)
        assertTrue("mid pop should overshoot, was $midPop", midPop > 1f)
        assertEquals(1f, lockPopScale(lockAtMs = 1_000L, nowMs = 1_200L, reduceMotion = false, isLatest = true), 1e-6f)
        // 减动效 / 非最新片：无弹簧。
        assertEquals(1f, lockPopScale(1_000L, 1_090L, reduceMotion = true, isLatest = true), 1e-6f)
        assertEquals(1f, lockPopScale(1_000L, 1_090L, reduceMotion = false, isLatest = false), 1e-6f)

        // 金边脉冲包络：新锁片 900ms 内 1→0 线性衰减；超时/减动效/非最新为 0。
        assertEquals(1f, goldLockPulseEnvelope(1_000L, 1_000L, reduceMotion = false, isLatest = true), 1e-6f)
        assertEquals(0.5f, goldLockPulseEnvelope(1_000L, 1_450L, reduceMotion = false, isLatest = true), 1e-6f)
        assertEquals(0f, goldLockPulseEnvelope(1_000L, 1_901L, reduceMotion = false, isLatest = true), 1e-6f)
        assertEquals(0f, goldLockPulseEnvelope(1_000L, 1_450L, reduceMotion = true, isLatest = true), 1e-6f)
        assertEquals(0f, goldLockPulseEnvelope(1_000L, 1_450L, reduceMotion = false, isLatest = false), 1e-6f)
        assertEquals(0f, goldLockPulseEnvelope(null, 1_450L, reduceMotion = false, isLatest = true), 1e-6f)
    }

    private fun FloatRect.centerX(): Float = (left + right) / 2f
    private fun FloatRect.centerY(): Float = (top + bottom) / 2f

    private fun minimalState(
        pieces: List<Piece>,
        grabbedPieceId: String? = null,
    ): PuzzleState = PuzzleState(
        config = PuzzleConfig(
            imageKey = "builtin:sunset-mountains",
            gridN = 3,
            seed = 88213L,
            edgeStyle = EdgeStyle.JIGSAW,
        ),
        phase = Phase.PLAYING,
        pieces = pieces,
        trayOrder = pieces.map { it.id },
        grabbedPieceId = grabbedPieceId,
    )

    private companion object {
        const val DENSITY_XHDPI = 2f
        const val DEFAULT_W_PX = 1280f * 2f
        const val DEFAULT_H_PX = 860f * 2f
        const val DEFAULT_MIN_H_PX = 640f * 2f
        /** PuzzleDesk ControlBar 外纵向 padding(20dp) + 条内容高约 80dp 的预留。 */
        const val CONTROL_BAR_RESERVED_DP = 100f
    }
}
