package io.github.boulea7.spatialpuzzle.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WP9 音频纯表契约（任务验收）：[AudioCue] 七个提示的资产路径与基准增益
 * 钉死 SPEC §6.1 / WP9 包说明；LOCK 必须展开为 confirmation + wood 双层；
 * 所有登记资产路径唯一且非空，与 `assets/audio/` 文件集（AssetLedgerTest）对应。
 */
class AudioCueMappingTest {

    @Test
    fun cuePathsAndGainsMatchSpecTable() {
        assertEquals("audio/click_001.ogg", AudioCue.CLICK.assetPath)
        assertEquals(0.25f, AudioCue.CLICK.gain, 1e-6f)

        assertEquals("audio/select_001.ogg", AudioCue.GRAB.assetPath)
        assertEquals(0.30f, AudioCue.GRAB.gain, 1e-6f)

        assertEquals("audio/drop_001.ogg", AudioCue.SNAP.assetPath)
        assertEquals(0.40f, AudioCue.SNAP.gain, 1e-6f)

        assertEquals("audio/confirmation_001.ogg", AudioCue.LOCK.assetPath)
        assertEquals(0.50f, AudioCue.LOCK.gain, 1e-6f)

        assertEquals("audio/switch_001.ogg", AudioCue.HINT.assetPath)
        assertEquals(0.30f, AudioCue.HINT.gain, 1e-6f)

        assertEquals("audio/complete_arpeggio.wav", AudioCue.COMPLETE.assetPath)
        assertEquals(0.60f, AudioCue.COMPLETE.gain, 1e-6f)

        assertEquals("audio/confirmation_004.ogg", AudioCue.ERROR.assetPath)
        assertEquals(0.30f, AudioCue.ERROR.gain, 1e-6f)
    }

    @Test
    fun lockLayersOverlayConfirmationAndWood() {
        val layers = AudioCueMapping.layers(AudioCue.LOCK)
        assertEquals(2, layers.size)
        assertEquals(CueLayer("audio/confirmation_001.ogg", 0.50f), layers[0])
        assertEquals(
            CueLayer("audio/impactWood_medium_000.ogg", 0.35f),
            layers[1],
        )
    }

    @Test
    fun singleLayerCuesResolveToTheirOwnAsset() {
        listOf(
            AudioCue.CLICK,
            AudioCue.GRAB,
            AudioCue.SNAP,
            AudioCue.HINT,
            AudioCue.COMPLETE,
            AudioCue.ERROR,
        ).forEach { cue ->
            val layers = AudioCueMapping.layers(cue)
            assertEquals("${cue.name} must be a single layer", 1, layers.size)
            assertEquals(cue.assetPath, layers[0].assetPath)
            assertEquals(cue.gain, layers[0].gain, 1e-6f)
        }
    }

    @Test
    fun pauseRestartLayerUsesClick003AtGain03() {
        assertEquals("audio/click_003.ogg", AudioCueMapping.PAUSE_RESTART_ASSET)
        assertEquals(0.30f, AudioCueMapping.PAUSE_RESTART_GAIN, 1e-6f)
        assertEquals(
            CueLayer("audio/click_003.ogg", 0.30f),
            AudioCueMapping.pauseRestartLayer(),
        )
        assertEquals("audio/impactWood_medium_000.ogg", AudioCueMapping.LOCK_WOOD_ASSET)
        assertEquals(0.35f, AudioCueMapping.LOCK_WOOD_GAIN, 1e-6f)
    }

    @Test
    fun allRegisteredAssetPathsAreNonBlankAndUnique() {
        val paths = AudioCueMapping.ALL_ASSET_PATHS
        assertTrue("expected 9 registered audio assets, was ${paths.size}", paths.size == 9)
        assertTrue(paths.all { it.isNotBlank() && it.startsWith("audio/") })
        assertEquals(paths.size, paths.toSet().size)
        // 七个 cue 主资产都在预加载列表中。
        AudioCue.entries.forEach { assertTrue(paths.contains(it.assetPath)) }
    }
}
