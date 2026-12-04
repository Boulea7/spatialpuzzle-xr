package io.github.boulea7.spatialpuzzle.app

import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * WP4 设置模型测试（SPEC §7.3、§11.1 PuzzleSettingsTest）：
 * 默认值与 SPEC 键表一致；[PuzzleSettings.coerced] 的档位吸附与区间钳制；
 * [InMemorySettingsStore] 的 load/save 与保存即钳制。
 */
class PuzzleSettingsTest {

    @Test
    fun defaultsMatchSpec73() {
        val s = PuzzleSettings()
        assertEquals(LocaleTag.ZH_CN, s.locale)
        assertEquals(ThemeMode.LIGHT, s.theme)
        assertEquals(1.0f, s.textScale)
        assertEquals(false, s.reduceMotion)
        assertEquals(true, s.hapticsEnabled)
        assertEquals(true, s.soundEnabled)
        assertEquals(0.5f, s.soundVolume)
        assertEquals(EdgeStyle.JIGSAW, s.edgeStyle)
        assertEquals(0.25f, s.ghostOpacity)
        assertEquals(0.16f, s.mrPieceMeters)
        assertEquals(1.2f, s.mrScatterRadius)
        assertNull(s.lastImageId)
        assertEquals(4, s.lastGridN)
        assertEquals(false, s.onboardingSeen)
        // 默认值本身已合法。
        assertEquals(s, s.coerced())
    }

    @Test
    fun textScaleSnapsToNearestAllowedStep() {
        fun coercedScale(v: Float) = PuzzleSettings(textScale = v).coerced().textScale
        assertEquals(1.0f, coercedScale(1.0f))
        assertEquals(1.15f, coercedScale(1.15f))
        assertEquals(1.3f, coercedScale(1.3f))
        assertEquals(1.0f, coercedScale(0.8f))
        assertEquals(1.0f, coercedScale(0.0f))
        assertEquals(1.15f, coercedScale(1.2f))
        assertEquals(1.3f, coercedScale(2.0f))
        assertEquals(1.3f, coercedScale(99f))
    }

    @Test
    fun soundVolumeClampedToUnitInterval() {
        assertEquals(0f, PuzzleSettings(soundVolume = -0.5f).coerced().soundVolume)
        assertEquals(0f, PuzzleSettings(soundVolume = 0f).coerced().soundVolume)
        assertEquals(0.7f, PuzzleSettings(soundVolume = 0.7f).coerced().soundVolume)
        assertEquals(1f, PuzzleSettings(soundVolume = 1f).coerced().soundVolume)
        assertEquals(1f, PuzzleSettings(soundVolume = 1.5f).coerced().soundVolume)
    }

    @Test
    fun ghostOpacitySnapsToAllowedSet() {
        fun coercedGhost(v: Float) = PuzzleSettings(ghostOpacity = v).coerced().ghostOpacity
        assertEquals(0f, coercedGhost(0f))
        assertEquals(0.15f, coercedGhost(0.15f))
        assertEquals(0.25f, coercedGhost(0.25f))
        assertEquals(0.35f, coercedGhost(0.35f))
        assertEquals(0f, coercedGhost(-0.1f))
        assertEquals(0.15f, coercedGhost(0.2f)) // 0.15/0.25 等距时取靠前档位
        assertEquals(0.25f, coercedGhost(0.22f))
        assertEquals(0.35f, coercedGhost(0.9f))
    }

    @Test
    fun mrRangesClamped() {
        assertEquals(0.12f, PuzzleSettings(mrPieceMeters = 0.05f).coerced().mrPieceMeters)
        assertEquals(0.16f, PuzzleSettings(mrPieceMeters = 0.16f).coerced().mrPieceMeters)
        assertEquals(0.22f, PuzzleSettings(mrPieceMeters = 0.5f).coerced().mrPieceMeters)

        assertEquals(0.8f, PuzzleSettings(mrScatterRadius = 0.3f).coerced().mrScatterRadius)
        assertEquals(1.2f, PuzzleSettings(mrScatterRadius = 1.2f).coerced().mrScatterRadius)
        assertEquals(1.5f, PuzzleSettings(mrScatterRadius = 2.0f).coerced().mrScatterRadius)
    }

    @Test
    fun lastGridNClampedToDifficulties() {
        assertEquals(3, PuzzleSettings(lastGridN = 2).coerced().lastGridN)
        assertEquals(4, PuzzleSettings(lastGridN = 4).coerced().lastGridN)
        assertEquals(5, PuzzleSettings(lastGridN = 9).coerced().lastGridN)
    }

    @Test
    fun coercedReturnsNewCopyAndKeepsOtherFields() {
        val original = PuzzleSettings(locale = LocaleTag.EN_US, theme = ThemeMode.DARK, textScale = 2f)
        val coerced = original.coerced()
        assertEquals(1.3f, coerced.textScale)
        assertEquals(LocaleTag.EN_US, coerced.locale)
        assertEquals(ThemeMode.DARK, coerced.theme)
        // 原对象不被修改。
        assertEquals(2f, original.textScale)
    }

    @Test
    fun inMemorySettingsStoreRoundTripsAndCoercesOnSave() {
        val store: SettingsStore = InMemorySettingsStore()
        assertEquals(PuzzleSettings(), store.load())

        store.save(PuzzleSettings(locale = LocaleTag.EN_US, textScale = 2.5f, soundVolume = 3f))
        val loaded = store.load()
        assertEquals(LocaleTag.EN_US, loaded.locale)
        assertEquals(1.3f, loaded.textScale)
        assertEquals(1f, loaded.soundVolume)

        // 自定义初始值也会被钳制。
        val seeded = InMemorySettingsStore(PuzzleSettings(mrPieceMeters = 9f))
        assertEquals(0.22f, seeded.load().mrPieceMeters)
    }
}
