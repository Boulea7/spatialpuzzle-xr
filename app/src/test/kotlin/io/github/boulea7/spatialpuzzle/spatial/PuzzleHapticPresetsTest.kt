package io.github.boulea7.spatialpuzzle.spatial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 触觉预设纯逻辑测试（任务验收）：[PuzzleHapticPresets] 参数钉死
 * SPEC §5.2/§6.2 与 WP9 契约；[HapticPreset.coerced] 把越界参数钳到
 * PICO SDK 合法区间（level 0..100、frequency 50..500 Hz、duration 5..200 ms）；
 * 完成序列为 LOCK 双脉冲、间隔 90ms。
 */
class PuzzleHapticPresetsTest {

    @Test
    fun presetParametersMatchContract() {
        assertEquals(HapticPreset(level = 32, frequencyHz = 220, durationMs = 14), PuzzleHapticPresets.GRAB)
        assertEquals(HapticPreset(level = 45, frequencyHz = 180, durationMs = 18), PuzzleHapticPresets.SNAP)
        assertEquals(HapticPreset(level = 60, frequencyHz = 160, durationMs = 22), PuzzleHapticPresets.LOCK)
    }

    @Test
    fun shippedPresetsAreAlreadyWithinSdkRanges() {
        listOf(PuzzleHapticPresets.GRAB, PuzzleHapticPresets.SNAP, PuzzleHapticPresets.LOCK).forEach { preset ->
            val coerced = preset.coerced()
            assertEquals(preset, coerced)
            assertTrue(preset.level in 0..100)
            assertTrue(preset.frequencyHz in 50..500)
            assertTrue(preset.durationMs in 5..200)
        }
    }

    @Test
    fun coerceClampsOutOfRangeParameters() {
        val tooHigh = HapticPreset(level = 999, frequencyHz = 9_999, durationMs = 9_999).coerced()
        assertEquals(100, tooHigh.level)
        assertEquals(500, tooHigh.frequencyHz)
        assertEquals(200, tooHigh.durationMs)

        val tooLow = HapticPreset(level = -50, frequencyHz = 1, durationMs = 0).coerced()
        assertEquals(0, tooLow.level)
        assertEquals(50, tooLow.frequencyHz)
        assertEquals(5, tooLow.durationMs)

        // 边界值保持不变。
        val boundaries = HapticPreset(level = 0, frequencyHz = 50, durationMs = 5).coerced()
        assertEquals(HapticPreset(0, 50, 5), boundaries)
        val upper = HapticPreset(level = 100, frequencyHz = 500, durationMs = 200).coerced()
        assertEquals(HapticPreset(100, 500, 200), upper)
    }

    @Test
    fun completeSequenceIsDoubleLockPulseWith90MsGap() {
        val sequence = PuzzleHapticPresets.completeSequence()
        assertEquals(2, sequence.size)
        assertEquals(PuzzleHapticPresets.LOCK, sequence[0])
        assertEquals(PuzzleHapticPresets.LOCK, sequence[1])
        assertEquals(90L, PuzzleHapticPresets.COMPLETE_PULSE_GAP_MS)
    }
}
