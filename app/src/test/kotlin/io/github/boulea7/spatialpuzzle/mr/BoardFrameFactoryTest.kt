package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 [BoardFrameFactory] 契约：水平/垂直基向量正交单位且构成右手系
 * （right × up = normal）、中心沿 normal 抬 1mm、宽高等于 boardMeters、
 * 墙面 normal 朝玩家且 right = normalize(up × normal)、非法输入拒绝。
 */
class BoardFrameFactoryTest {

    private fun deskCandidate(
        center: Vec3 = Vec3(0.0, 0.75, 0.0),
        kind: PlaneKind = PlaneKind.DESK_HORIZONTAL,
    ) = PlaneCandidate(
        id = "desk-1",
        kind = kind,
        areaM2 = 1.2,
        center = center,
        heightM = center.y,
        polygon = emptyList(),
    )

    private fun wallCandidate(center: Vec3 = Vec3(0.0, 1.2, -1.0)) = PlaneCandidate(
        id = "wall-1",
        kind = PlaneKind.WALL_VERTICAL,
        areaM2 = 2.0,
        center = center,
        heightM = center.y,
        polygon = emptyList(),
    )

    private fun assertVec(expected: Vec3, actual: Vec3, eps: Double = 1e-9) {
        assertEquals(expected.x, actual.x, eps)
        assertEquals(expected.y, actual.y, eps)
        assertEquals(expected.z, actual.z, eps)
    }

    private fun assertOrthonormalRightHanded(frame: io.github.boulea7.spatialpuzzle.domain.puzzle.BoardFrame) {
        assertEquals(1.0, frame.right.length(), 1e-9)
        assertEquals(1.0, frame.up.length(), 1e-9)
        assertEquals(1.0, frame.normal.length(), 1e-9)
        assertEquals(0.0, dot(frame.right, frame.up), 1e-9)
        assertEquals(0.0, dot(frame.right, frame.normal), 1e-9)
        assertEquals(0.0, dot(frame.up, frame.normal), 1e-9)
        // 右手系：right × up == normal。
        val cross = cross(frame.right, frame.up)
        assertEquals(frame.normal.x, cross.x, 1e-9)
        assertEquals(frame.normal.y, cross.y, 1e-9)
        assertEquals(frame.normal.z, cross.z, 1e-9)
    }

    @Test
    fun horizontalDeskFrameUsesUpNormalAndLiftedCenter() {
        val frame = BoardFrameFactory.frameFor(deskCandidate(), boardMeters = 0.64)

        assertEquals(Vec3(0.0, 1.0, 0.0), frame.normal)
        assertEquals(Vec3(0.0, 0.0, -1.0), frame.up)
        // right 由 cross(up, normal) 归一得到；用分量容差断言（允许 -0.0 符号零）。
        assertVec(Vec3(1.0, 0.0, 0.0), frame.right)
        assertOrthonormalRightHanded(frame)

        // center 沿 normal 抬 0.001 m。
        assertEquals(Vec3(0.0, 0.751, 0.0), frame.center)
        assertEquals(0.64, frame.widthM, 1e-12)
        assertEquals(0.64, frame.heightM, 1e-12)
    }

    @Test
    fun otherHorizontalKindUsesSameBasis() {
        val frame = BoardFrameFactory.frameFor(
            deskCandidate(center = Vec3(0.2, 1.5, -0.3), kind = PlaneKind.OTHER_HORIZONTAL),
            boardMeters = 0.48,
        )
        assertEquals(Vec3(0.0, 1.0, 0.0), frame.normal)
        assertEquals(Vec3(0.2, 1.501, -0.3), frame.center)
        assertEquals(0.48, frame.widthM, 1e-12)
        assertOrthonormalRightHanded(frame)
    }

    @Test
    fun wallFrameDefaultsNormalTowardPlusZAndRightIsUpCrossNormal() {
        val frame = BoardFrameFactory.frameFor(wallCandidate(), boardMeters = 0.8)

        assertEquals(Vec3(0.0, 1.0, 0.0), frame.up)
        assertEquals(Vec3(0.0, 0.0, 1.0), frame.normal)
        // right = up × normal = (0,1,0) × (0,0,1) = (1,0,0)。
        assertVec(Vec3(1.0, 0.0, 0.0), frame.right)
        assertOrthonormalRightHanded(frame)
        // 抬升沿 +Z 1mm。
        assertEquals(Vec3(0.0, 1.2, -0.999), frame.center)
        assertEquals(0.8, frame.widthM, 1e-12)
        assertEquals(0.8, frame.heightM, 1e-12)
    }

    @Test
    fun wallNormalPointsAtPlayerAndRightFollowsUpCrossNormal() {
        // 墙面中心 (0,1.2,-1)；玩家在 (0.3, 1.5, 2.0)（忽略 Y，取水平方向）。
        val player = Vec3(0.3, 1.5, 2.0)
        val frame = BoardFrameFactory.frameFor(wallCandidate(), boardMeters = 0.64, playerPosition = player)

        assertEquals(Vec3(0.0, 1.0, 0.0), frame.up)
        val expectedNormal = Vec3(0.3, 0.0, 3.0).normalizedOrNull()!!
        assertEquals(expectedNormal.x, frame.normal.x, 1e-9)
        assertEquals(0.0, frame.normal.y, 1e-9)
        assertEquals(expectedNormal.z, frame.normal.z, 1e-9)
        // normal 必须朝向玩家（点积 ≈ 1）。
        val toPlayer = Vec3(player.x - 0.0, 0.0, player.z - (-1.0)).normalizedOrNull()!!
        assertEquals(1.0, dot(frame.normal, toPlayer), 1e-9)
        // right = normalize(up × normal)。
        val expectedRight = cross(Vec3(0.0, 1.0, 0.0), frame.normal).normalizedOrNull()!!
        assertEquals(expectedRight.x, frame.right.x, 1e-9)
        assertEquals(expectedRight.y, frame.right.y, 1e-9)
        assertEquals(expectedRight.z, frame.right.z, 1e-9)
        assertOrthonormalRightHanded(frame)
        // 抬升沿朝玩家的 normal 1mm。
        assertEquals(0.0 + frame.normal.x * 0.001, frame.center.x, 1e-12)
        assertEquals(1.2, frame.center.y, 1e-12)
        assertEquals(-1.0 + frame.normal.z * 0.001, frame.center.z, 1e-12)
    }

    @Test
    fun rejectsUnknownPlaneAndNonPositiveBoardSize() {
        val unknown = PlaneCandidate(
            id = "u",
            kind = PlaneKind.UNKNOWN,
            areaM2 = 1.0,
            center = Vec3(0.0, 0.75, 0.0),
            heightM = 0.75,
            polygon = emptyList(),
        )
        assertThrows(IllegalArgumentException::class.java) {
            BoardFrameFactory.frameFor(unknown, 0.64)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BoardFrameFactory.frameFor(deskCandidate(), boardMeters = 0.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BoardFrameFactory.frameFor(deskCandidate(), boardMeters = -0.1)
        }
    }

    @Test
    fun boardSizesMatchGridContract() {
        // 3×3@0.16 → 0.48；4×4@0.16 → 0.64；5×5@0.16 → 0.80。
        listOf(3 to 0.48, 4 to 0.64, 5 to 0.80).forEach { (n, meters) ->
            val frame = BoardFrameFactory.frameFor(deskCandidate(), boardMeters = n * 0.16)
            assertEquals(meters, frame.widthM, 1e-12)
            assertTrue(frame.widthM > 0.0)
        }
    }
}
