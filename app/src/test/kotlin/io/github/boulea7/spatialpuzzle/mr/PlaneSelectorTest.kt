package io.github.boulea7.spatialpuzzle.mr

import io.github.boulea7.spatialpuzzle.domain.puzzle.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 [PlaneSelector] 契约测试：分类规则（面积门槛、桌面高度区间、墙面高度
 * 区间、倾斜拒绝）、默认选择的桌面优先、面积过滤、score 排序与 id 升序
 * tie-break、空列表 null。
 */
class PlaneSelectorTest {

    private fun candidate(
        id: String,
        kind: PlaneKind,
        areaM2: Double,
        y: Double,
        x: Double = 0.0,
        z: Double = 0.0,
    ) = PlaneCandidate(
        id = id,
        kind = kind,
        areaM2 = areaM2,
        center = Vec3(x, y, z),
        heightM = y,
        polygon = emptyList(),
    )

    @Test
    fun classifiesDeskWallAndOtherHorizontalByHeightAndNormal() {
        assertEquals(
            PlaneKind.DESK_HORIZONTAL,
            PlaneSelector.classify(areaM2 = 1.2, centerY = 0.75, normal = Vec3(0.0, 1.0, 0.0)),
        )
        assertEquals(
            PlaneKind.DESK_HORIZONTAL,
            PlaneSelector.classify(areaM2 = 0.6, centerY = 0.6, normal = Vec3(0.0, -1.0, 0.0)),
        )
        assertEquals(
            PlaneKind.DESK_HORIZONTAL,
            PlaneSelector.classify(areaM2 = 1.96, centerY = 1.1, normal = Vec3(0.0, 1.0, 0.0)),
        )
        assertEquals(
            PlaneKind.WALL_VERTICAL,
            PlaneSelector.classify(areaM2 = 2.0, centerY = 1.2, normal = Vec3(0.0, 0.0, 1.0)),
        )
        assertEquals(
            PlaneKind.WALL_VERTICAL,
            PlaneSelector.classify(areaM2 = 1.0, centerY = 0.8, normal = Vec3(1.0, 0.0, 0.0)),
        )
        assertEquals(
            PlaneKind.WALL_VERTICAL,
            PlaneSelector.classify(areaM2 = 1.0, centerY = 1.8, normal = Vec3(0.0, 0.0, -1.0)),
        )
        assertEquals(
            PlaneKind.OTHER_HORIZONTAL,
            PlaneSelector.classify(areaM2 = 1.0, centerY = 1.5, normal = Vec3(0.0, 1.0, 0.0)),
        )
        assertEquals(
            PlaneKind.OTHER_HORIZONTAL,
            PlaneSelector.classify(areaM2 = 1.0, centerY = 0.3, normal = Vec3(0.0, 1.0, 0.0)),
        )
    }

    @Test
    fun rejectsSmallAreaTiltedAndOutOfRangeHeights() {
        // 面积低于 0.6 m²：即使在桌面高度也 UNKNOWN。
        assertEquals(
            PlaneKind.UNKNOWN,
            PlaneSelector.classify(areaM2 = 0.59, centerY = 0.75, normal = Vec3(0.0, 1.0, 0.0)),
        )
        assertEquals(
            PlaneKind.UNKNOWN,
            PlaneSelector.classify(areaM2 = 0.0, centerY = 0.75, normal = Vec3(0.0, 1.0, 0.0)),
        )
        // 倾斜法向（|ny| 介于 0.3 与 0.7）不锚定。
        val tilted = Vec3(0.7071, 0.5, 0.5).let {
            val len = kotlin.math.sqrt(it.x * it.x + it.y * it.y + it.z * it.z)
            Vec3(it.x / len, it.y / len, it.z / len)
        }
        assertEquals(PlaneKind.UNKNOWN, PlaneSelector.classify(1.5, 0.9, tilted))
        // 墙面中心高度越界。
        assertEquals(
            PlaneKind.UNKNOWN,
            PlaneSelector.classify(1.5, 0.5, Vec3(0.0, 0.0, 1.0)),
        )
        assertEquals(
            PlaneKind.UNKNOWN,
            PlaneSelector.classify(1.5, 2.2, Vec3(0.0, 0.0, 1.0)),
        )
    }

    @Test
    fun selectDefaultReturnsNullForEmptyOrAllIneligible() {
        assertNull(PlaneSelector.selectDefault(emptyList()))
        val tooSmall = candidate("tiny", PlaneKind.DESK_HORIZONTAL, areaM2 = 0.4, y = 0.75)
        val unknown = candidate("unknown", PlaneKind.UNKNOWN, areaM2 = 5.0, y = 0.75)
        assertNull(PlaneSelector.selectDefault(listOf(tooSmall, unknown)))
    }

    @Test
    fun deskIsPreferredOverWallAndOtherHorizontalRegardlessOfArea() {
        val deskSmall = candidate("desk-small", PlaneKind.DESK_HORIZONTAL, areaM2 = 0.6, y = 0.75)
        val wallLarge = candidate("wall-large", PlaneKind.WALL_VERTICAL, areaM2 = 1.96, y = 1.2)
        val shelfLarge = candidate("shelf-large", PlaneKind.OTHER_HORIZONTAL, areaM2 = 1.96, y = 1.5)
        val selected = PlaneSelector.selectDefault(listOf(wallLarge, shelfLarge, deskSmall))
        assertEquals("desk-small", selected?.id)
    }

    @Test
    fun wallBeatsOtherHorizontalAndAreaScoreIsCappedAtPreferred() {
        val wall = candidate("wall", PlaneKind.WALL_VERTICAL, areaM2 = 0.6, y = 1.2)
        val shelf = candidate("shelf", PlaneKind.OTHER_HORIZONTAL, areaM2 = 3.0, y = 1.5)
        assertEquals("wall", PlaneSelector.selectDefault(listOf(shelf, wall))?.id)

        // 面积分在 PREFERRED_AREA 处封顶：同类别大面积不改变类别排序。
        val deskA = candidate("desk-a", PlaneKind.DESK_HORIZONTAL, areaM2 = 1.96, y = 0.7)
        val deskB = candidate("desk-b", PlaneKind.DESK_HORIZONTAL, areaM2 = 3.0, y = 0.8)
        // 面积分相同（都封顶 1）→ id 升序 tie-break。
        assertEquals("desk-a", PlaneSelector.selectDefault(listOf(deskB, deskA))?.id)
    }

    @Test
    fun equalScoreTieBreaksByAscendingId() {
        val z = candidate("z-plane", PlaneKind.WALL_VERTICAL, areaM2 = 1.0, y = 1.2)
        val a = candidate("a-plane", PlaneKind.WALL_VERTICAL, areaM2 = 1.0, y = 1.2)
        val m = candidate("m-plane", PlaneKind.WALL_VERTICAL, areaM2 = 1.0, y = 1.2)
        assertEquals("a-plane", PlaneSelector.selectDefault(listOf(z, m, a))?.id)
    }

    @Test
    fun scoreIsFiniteAndOrderedByKind() {
        val desk = candidate("d", PlaneKind.DESK_HORIZONTAL, 1.0, 0.75)
        val wall = candidate("w", PlaneKind.WALL_VERTICAL, 1.0, 1.2)
        val other = candidate("o", PlaneKind.OTHER_HORIZONTAL, 1.0, 1.5)
        val unknown = candidate("u", PlaneKind.UNKNOWN, 1.0, 0.75)
        assertTrue(PlaneSelector.score(desk) > PlaneSelector.score(wall))
        assertTrue(PlaneSelector.score(wall) > PlaneSelector.score(other))
        assertTrue(PlaneSelector.score(other) > PlaneSelector.score(unknown))
    }
}
