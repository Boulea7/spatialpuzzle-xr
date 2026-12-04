package io.github.boulea7.spatialpuzzle.spatial

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.pico.spatial.ui.platform.ControllerHapticConfiguration
import com.pico.spatial.ui.platform.HandController
import com.pico.spatial.ui.platform.HandControllerHapticType
import com.pico.spatial.ui.platform.LocalHandControllerHaptic
import com.pico.spatial.ui.platform.SpatialHandControllerHaptic

/*
 * SpatialHapticFeedback.kt — adapted for SpatialPuzzle (WP9) from the matrix
 * sibling app focusspace-xr (local reference checkout under
 * `~/Developer/Personal/focusspace-xr`):
 *   focusspace-xr/app/src/main/kotlin/io/github/boulea7/focusspace/spatial/SpatialHapticFeedback.kt
 * (same file pattern also in wordspace-xr). Package renamed to
 * io.github.boulea7.spatialpuzzle.spatial; the preset table and the
 * lock()/complete() double-pulse helpers are added for this product.
 *
 * MIT License
 * Copyright (c) 2026 Boulea7
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 * See THIRD_PARTY_NOTICES.md section 6 for the attribution record.
 */

/**
 * Enforces PICO Space Pro's "Zero Hover Buzz" ergonomics redline:
 * sets hover, default press, and step vibrations to [HandControllerHapticType.None]
 * so passive gaze or controller ray sweeps never cause motor fatigue.
 * Injected into both WindowContainers via
 * `LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration`
 * in [io.github.boulea7.spatialpuzzle.app.spatialPuzzleApp].
 */
val ZeroHoverBuzzHapticConfiguration: ControllerHapticConfiguration =
    ControllerHapticConfiguration(
        hover = HandControllerHapticType.None,
        press = HandControllerHapticType.None,
        step = HandControllerHapticType.None,
        none = HandControllerHapticType.None,
    )

/**
 * One deliberate haptic preset: broadband LRA level (0..100), carrier
 * frequency (50..500 Hz) and duration (5..200 ms). Raw constructor values are
 * clamped by [coerced] before reaching the PICO SDK; the product presets in
 * [PuzzleHapticPresets] already sit inside the valid ranges (SPEC §6.2).
 */
data class HapticPreset(
    val level: Int,
    val frequencyHz: Int,
    val durationMs: Int,
) {
    /** Return a copy with every parameter clamped to the SDK-valid range. */
    fun coerced(): HapticPreset = copy(
        level = level.coerceIn(LEVEL_MIN, LEVEL_MAX),
        frequencyHz = frequencyHz.coerceIn(FREQUENCY_MIN_HZ, FREQUENCY_MAX_HZ),
        durationMs = durationMs.coerceIn(DURATION_MIN_MS, DURATION_MAX_MS),
    )

    companion object {
        const val LEVEL_MIN: Int = 0
        const val LEVEL_MAX: Int = 100
        const val FREQUENCY_MIN_HZ: Int = 50
        const val FREQUENCY_MAX_HZ: Int = 500
        const val DURATION_MIN_MS: Int = 5
        const val DURATION_MAX_MS: Int = 200
    }
}

/**
 * SpatialPuzzle feedback presets (SPEC §5.2/§6.2, task WP9 contract).
 * Grab/snap reuse the matrix-verified confirmSelection/commitPinch parameters;
 * lock uses the product-proposed 60/160/22 pulse (to be verified on a real
 * headset during the deferred MR package); completion is a double LOCK pulse
 * 90 ms apart.
 */
object PuzzleHapticPresets {
    /** 抓起碎片：32 级 / 220 Hz / 14 ms（矩阵 confirmSelection 已验证）。 */
    val GRAB: HapticPreset = HapticPreset(level = 32, frequencyHz = 220, durationMs = 14)

    /** 松手吸附：45 级 / 180 Hz / 18 ms（矩阵 commitPinch 已验证）。 */
    val SNAP: HapticPreset = HapticPreset(level = 45, frequencyHz = 180, durationMs = 18)

    /** 对位锁定：60 级 / 160 Hz / 22 ms（本产品拟定，真机核对后回写）。 */
    val LOCK: HapticPreset = HapticPreset(level = 60, frequencyHz = 160, durationMs = 22)

    /** 完成序列：LOCK 双脉冲（间隔见 [SpatialHapticFeedback.complete]）。 */
    fun completeSequence(): List<HapticPreset> = listOf(LOCK, LOCK)

    /** 完成双脉冲间隔（毫秒）。 */
    const val COMPLETE_PULSE_GAP_MS: Long = 90L
}

/**
 * Compose-facing 50-500 Hz broadband LRA haptic feedback helper built on
 * PICO Spatial SDK 6.3.4's [LocalHandControllerHaptic].
 * Invoke ONLY on deliberate pinch/button commits — never on hover.
 *
 * Every platform call is wrapped in try/catch: on non-headset preview /
 * Robolectric environments the CompositionLocal still resolves to a stub but
 * `feedback` may throw, and the 30-minute soak must never crash on haptics.
 */
class SpatialHapticFeedback(
    private val platformHaptic: SpatialHandControllerHaptic,
    private val handler: Handler = Handler(Looper.getMainLooper()),
) {
    // ---- matrix-preserved generic pulses (focusspace/wordspace parity) ----

    fun commitPinch() {
        pulse(level = 45, frequencyHz = 180, durationMs = 18, hand = HandController.Right)
    }

    fun confirmSelection() {
        pulse(level = 32, frequencyHz = 220, durationMs = 14, hand = HandController.Right)
    }

    fun destructiveConfirm() {
        pulse(level = 68, frequencyHz = 120, durationMs = 28, hand = HandController.Right)
    }

    // ---- SpatialPuzzle cue helpers (WP9) ----

    /** 抓起碎片（[PuzzleHapticPresets.GRAB]）。 */
    fun grab() = pulsePreset(PuzzleHapticPresets.GRAB)

    /** 松手吸附到格（[PuzzleHapticPresets.SNAP]，对错同反馈）。 */
    fun snap() = pulsePreset(PuzzleHapticPresets.SNAP)

    /** 对位锁定（[PuzzleHapticPresets.LOCK]）。 */
    fun lock() = pulsePreset(PuzzleHapticPresets.LOCK)

    /**
     * 完成：LOCK 双脉冲，第二脉冲经主线程 [Handler.postDelayed] 延迟
     * [PuzzleHapticPresets.COMPLETE_PULSE_GAP_MS]（90 ms），与完成琶音/
     * 完成卡出现节奏对齐。
     */
    fun complete() {
        pulsePreset(PuzzleHapticPresets.LOCK)
        try {
            handler.postDelayed({ pulsePreset(PuzzleHapticPresets.LOCK) }, PuzzleHapticPresets.COMPLETE_PULSE_GAP_MS)
        } catch (_: Throwable) {
            // Handler/looper unavailable (unlikely on Android): first pulse already sent.
        }
    }

    /** 按 [HapticPreset]（先钳制到 SDK 区间）发一次脉冲。 */
    fun pulsePreset(preset: HapticPreset, hand: HandController = HandController.Right) {
        val valid = preset.coerced()
        pulse(
            level = valid.level,
            frequencyHz = valid.frequencyHz,
            durationMs = valid.durationMs,
            hand = hand,
        )
    }

    fun pulse(
        level: Int = 45,
        frequencyHz: Int = 180,
        durationMs: Int = 18,
        hand: HandController = HandController.Right,
    ) {
        val customType = HandControllerHapticType.custom(
            level = level.coerceIn(0, 100),
            frequency = frequencyHz.coerceIn(50, 500),
            duration = durationMs.coerceIn(5, 200),
        ).coerceToValidRange()

        try {
            platformHaptic.feedback(customType, hand)
        } catch (_: Throwable) {
            // Gracefully no-op on non-headset preview environments.
        }
    }
}

/**
 * Remembers a [SpatialHapticFeedback] bound to PICO OS 6's [LocalHandControllerHaptic].
 */
@Composable
fun rememberSpatialHapticFeedback(): SpatialHapticFeedback {
    val platformHaptic = LocalHandControllerHaptic.current
    return remember(platformHaptic) { SpatialHapticFeedback(platformHaptic) }
}
