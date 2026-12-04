package io.github.boulea7.spatialpuzzle.audio

import io.github.boulea7.spatialpuzzle.app.PuzzleSoundPort
import io.github.boulea7.spatialpuzzle.app.SettingsStore

/**
 * [PuzzleSoundPort] 的生产实现（WP9）：把控制器事件映射到 [AudioCue] 表，
 * 经应用级 [PuzzleSoundPlayer]（SoundPool）播放 Kenney CC0 OGG 与自合成 WAV。
 *
 * 每次触发都实时读取 [SettingsStore]：设置 Subwindow 里的「提示音」开关与
 * 音量立即生效，无需重建播放器。所有播放异常已在 [PuzzleSoundPlayer] 内
 * 吞掉，本类也不向外抛。
 *
 * 映射契约（SPEC §6.1，与控制器事件接线一致）：
 * - [click] → CLICK（click_001，0.25），通用按钮；
 * - [pauseRestart] → click_003（0.3），暂停/重开专用；
 * - [grab] → GRAB（select_001，0.3）；
 * - [snap] `locked=false` → SNAP（drop_001，0.4，对错同调）；
 *   `locked=true` → LOCK 双层（confirmation_001 0.5 + wood 0.35）；
 * - [hint] → HINT（switch_001，0.3）；
 * - [complete] → COMPLETE（complete_arpeggio.wav，0.6）；
 * - [error] → ERROR（confirmation_004，0.3）。
 */
class SoundPuzzlePort(
    private val player: PuzzleSoundPlayer,
    private val settingsStore: SettingsStore,
) : PuzzleSoundPort {

    override fun click() {
        val (enabled, volume) = feedbackSettings()
        player.play(AudioCue.CLICK, gain = 1f, enabled = enabled, volume = volume)
    }

    /** 暂停 / 重开：click_003（任务 WP9 资产表指定）。 */
    override fun pauseRestart() {
        val (enabled, volume) = feedbackSettings()
        player.playAsset(
            assetPath = AudioCueMapping.PAUSE_RESTART_ASSET,
            baseGain = AudioCueMapping.PAUSE_RESTART_GAIN,
            enabled = enabled,
            volume = volume,
        )
    }

    override fun grab() {
        val (enabled, volume) = feedbackSettings()
        player.play(AudioCue.GRAB, gain = 1f, enabled = enabled, volume = volume)
    }

    override fun snap(locked: Boolean) {
        val (enabled, volume) = feedbackSettings()
        if (locked) {
            // LOCK 展开为 confirmation + wood 两层，各自使用表内基准增益。
            player.play(AudioCue.LOCK, gain = 1f, enabled = enabled, volume = volume)
        } else {
            player.play(AudioCue.SNAP, gain = 1f, enabled = enabled, volume = volume)
        }
    }

    override fun hint() {
        val (enabled, volume) = feedbackSettings()
        player.play(AudioCue.HINT, gain = 1f, enabled = enabled, volume = volume)
    }

    override fun complete() {
        val (enabled, volume) = feedbackSettings()
        player.play(AudioCue.COMPLETE, gain = 1f, enabled = enabled, volume = volume)
    }

    override fun error() {
        val (enabled, volume) = feedbackSettings()
        player.play(AudioCue.ERROR, gain = 1f, enabled = enabled, volume = volume)
    }

    /** 释放底层 SoundPool（进程生命周期通常不需要；测试/极端清理用）。 */
    fun release() {
        runCatching { player.close() }
    }

    private fun feedbackSettings(): Pair<Boolean, Float> {
        val settings = settingsStore.load()
        return settings.soundEnabled to settings.soundVolume
    }
}
