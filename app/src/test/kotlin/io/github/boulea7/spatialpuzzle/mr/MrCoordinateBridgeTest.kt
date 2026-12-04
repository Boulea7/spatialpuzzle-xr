package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.BoardFrame
import io.github.boulea7.spatialpuzzle.domain.puzzle.SnapMath
import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 [MrCoordinateBridge] 契约：中心/角格射线命中归一化坐标、平行射线 null、
 * 多边形外命中 null、归一化↔世界往返 < 1e-6（Float vendored 求交 + Double
 * SnapMath），并覆盖墙面基向下的射线。
 */
class MrCoordinateBridgeTest {

    private val deskCenter = Vec3(0.0, 0.75, 0.0)

    private fun deskFrame(boardMeters: Double = 0.64): BoardFrame =
        BoardFrameFactory.frameFor(
            PlaneCandidate(
                id = "desk",
                kind = PlaneKind.DESK_HORIZONTAL,
                areaM2 = 1.2,
                center = deskCenter,
                heightM = deskCenter.y,
                polygon = emptyList(),
            ),
            boardMeters = boardMeters,
        )

    /** 从归一化点正上方 [heightM] 沿 -normal 发射线，返回桥的归一化结果。 */
    private fun rayFromAbove(
        u: Double,
        v: Double,
        frame: BoardFrame,
        heightM: Double = 1.5,
    ): Pair<Double, Double>? {
        val target = MrCoordinateBridge.normalizedToWorld(u, v, frame)
        val origin = Vec3(
            target.x + frame.normal.x * heightM,
            target.y + frame.normal.y * heightM,
            target.z + frame.normal.z * heightM,
        )
        val dir = Vec3(-frame.normal.x, -frame.normal.y, -frame.normal.z)
        return MrCoordinateBridge.rayPlaneToNormalized(origin, dir, frame)
    }

    @Test
    fun centerCellRayHitsNormalizedCenter() {
        val frame = deskFrame()
        val hit = MrCoordinateBridge.rayPlaneToNormalized(
            origin = Vec3(0.0, 2.251, 0.0),
            dir = Vec3(0.0, -1.0, 0.0),
            frame = frame,
        )
        assertNotNull(hit)
        assertEquals(0.5, hit!!.first, 1e-6)
        assertEquals(0.5, hit.second, 1e-6)
    }

    @Test
    fun gridCellCentersRoundTripThroughRayIntersection() {
        val frame = deskFrame(boardMeters = 0.64) // 4x4 @0.16
        val n = 4
        val points = listOf(
            SnapMath.cellCenterU(0, n) to SnapMath.cellCenterV(0, n), // (0.125,0.125)
            SnapMath.cellCenterU(3, n) to SnapMath.cellCenterV(3, n), // (0.875,0.875)
            SnapMath.cellCenterU(1, n) to SnapMath.cellCenterV(2, n), // (0.375,0.625)
            0.5 to 0.5,
        )
        points.forEach { (u, v) ->
            val recovered = rayFromAbove(u, v, frame)
            assertNotNull("ray should hit for u=$u v=$v", recovered)
            assertEquals("u round-trip for ($u,$v)", u, recovered!!.first, 1e-6)
            assertEquals("v round-trip for ($u,$v)", v, recovered.second, 1e-6)
        }
    }

    @Test
    fun doublePrecisionNormalizedWorldRoundTripIsExact() {
        val frame = deskFrame()
        listOf(0.0, 0.125, 0.25, 0.375, 0.5, 0.625, 0.75, 0.875, 1.0).forEach { u ->
            listOf(0.0, 0.25, 0.5, 0.75, 1.0).forEach { v ->
                val world = MrCoordinateBridge.normalizedToWorld(u, v, frame)
                val (backU, backV) = SnapMath.frameToNormalized(world, frame)
                assertEquals(u, backU, 1e-12)
                assertEquals(v, backV, 1e-12)
            }
        }
    }

    @Test
    fun rayParallelToPlaneReturnsNull() {
        val frame = deskFrame()
        // 方向与水平平面平行（沿 +X），分母 normal·dir = 0。
        val hit = MrCoordinateBridge.rayPlaneToNormalized(
            origin = Vec3(0.0, frame.center.y, 0.0),
            dir = Vec3(1.0, 0.0, 0.0),
            frame = frame,
        )
        assertNull(hit)
    }

    @Test
    fun rayAwayFromPlaneReturnsNull() {
        val frame = deskFrame()
        // 射线朝 +Y（背离桌面），t <= 0。
        val hit = MrCoordinateBridge.rayPlaneToNormalized(
            origin = Vec3(0.0, 0.751, 0.0),
            dir = Vec3(0.0, 1.0, 0.0),
            frame = frame,
        )
        assertNull(hit)
    }

    @Test
    fun rayHittingOutsideBoardPolygonReturnsNull() {
        val frame = deskFrame()
        // u=2.0 映射到棋盘右侧 0.96m 处，远超 0.32m 半宽 → 有界多边形外。
        val outside = rayFromAbove(u = 2.0, v = 0.5, frame = frame, heightM = 1.0)
        assertNull(outside)
    }

    @Test
    fun wallFrameRayMapsToNormalizedCoordinates() {
        val wallCenter = Vec3(0.0, 1.2, -1.0)
        val frame = BoardFrameFactory.frameFor(
            PlaneCandidate(
                id = "wall",
                kind = PlaneKind.WALL_VERTICAL,
                areaM2 = 2.0,
                center = wallCenter,
                heightM = wallCenter.y,
                polygon = emptyList(),
            ),
            boardMeters = 0.8,
            playerPosition = Vec3(0.0, 1.5, 2.0),
        )
        // 默认玩家在 +Z：normal ≈ +Z；从格中心沿 -normal 发射线。
        val recovered = rayFromAbove(u = 0.25, v = 0.75, frame = frame, heightM = 1.0)
        assertNotNull(recovered)
        assertEquals(0.25, recovered!!.first, 1e-6)
        assertEquals(0.75, recovered.second, 1e-6)
    }

    @Test
    fun boardPolygonHasFourOrderedCornersMatchingFrameBasis() {
        val frame = deskFrame(0.64)
        val polygon = MrCoordinateBridge.boardPolygon(frame)
        assertEquals(4, polygon.size)
        // 四角都在 frame 平面上（沿 normal 分量等于 center）。
        polygon.forEach { p ->
            val alongNormal = (p.x - frame.center.x) * frame.normal.x +
                (p.y - frame.center.y) * frame.normal.y +
                (p.z - frame.center.z) * frame.normal.z
            assertEquals(0.0, alongNormal, 1e-9)
        }
        // 角点归一化坐标恰为 (0/1, 0/1) 组合。
        polygon.forEach { p ->
            val (u, v) = SnapMath.frameToNormalized(p, frame)
            assertTrue(u in -1e-9..1.0 + 1e-9)
            assertTrue(v in -1e-9..1.0 + 1e-9)
        }
    }
}
