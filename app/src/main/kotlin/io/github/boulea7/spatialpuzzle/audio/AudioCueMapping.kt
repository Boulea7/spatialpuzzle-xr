package io.github.boulea7.spatialpuzzle.audio

/**
 * 音效提示纯表（SPEC §6.1 音效资产与触发点）。
 *
 * 本文件是零 Android 依赖的纯 Kotlin 映射：每个 [AudioCue] 对应
 * `app/src/main/assets/audio/` 下一个已核验资产与基准增益（任务 WP9 契约）。
 * [PuzzleSoundPlayer] 与 [SoundPuzzlePort] 只消费本表；新增/调整音效只改这里
 * 并同步 `ASSET_CREDITS.md` 与 `AssetLedgerTest`。
 *
 * 增益口径：表内 [AudioCue.gain] 是该层的基准线性音量（0..1），播放时再乘
 * 设置音量 `soundVolume` 与调用方倍率；LOCK 是双层叠播
 * （confirmation_001 对位确认 + impactWood_medium_000 木片归位），
 * 两层各自有独立基准增益。
 *
 * 资产来源：8 条 Kenney CC0-1.0 OGG（Interface Sounds / Impact Sounds 包，
 * 2026-12-04 从本机已核验资产库复制，校验和与源文件一致）+ 1 条本项目
 * `tools/gen_puzzle_audio.py` 固定种子合成的 MIT WAV 完成琶音。
 */
enum class AudioCue(
    /** 相对 assets 根的资产路径（SoundPool 经 AssetFileDescriptor 加载）。 */
    val assetPath: String,
    /** 基准增益（SPEC §6.1 表中的音量值）。 */
    val gain: Float,
) {
    /** 按钮/控件点击：click_001，音量 0.25。 */
    CLICK("audio/click_001.ogg", 0.25f),

    /** 抓起碎片：select_001，音量 0.3。 */
    GRAB("audio/select_001.ogg", 0.30f),

    /** 松手吸附到格（无论对错，音调不变不惩罚）：drop_001，音量 0.4。 */
    SNAP("audio/drop_001.ogg", 0.40f),

    /**
     * 对位锁定：confirmation_001（0.5）叠 [AudioCueMapping.LOCK_WOOD_ASSET]
     * 木音（0.35），由 [AudioCueMapping.layers] 展开为两层。
     */
    LOCK("audio/confirmation_001.ogg", 0.50f),

    /** 提示：switch_001，音量 0.3。 */
    HINT("audio/switch_001.ogg", 0.30f),

    /** 完成：固定种子合成 5 音上行琶音 WAV（约 1.2s，MIT），音量 0.6。 */
    COMPLETE("audio/complete_arpeggio.wav", 0.60f),

    /** 错误/拒绝：confirmation_004，音量 0.3。 */
    ERROR("audio/confirmation_004.ogg", 0.30f),
}

/** 一个音效层：资产路径 + 该层基准增益。 */
data class CueLayer(val assetPath: String, val gain: Float)

/**
 * Cue → 播放层展开表。普通 cue 一层；[AudioCue.LOCK] 叠 confirmation + wood。
 * 另登记暂停/重开专用的 click_003（SPEC §6.1：暂停/重开 click_003，音量 0.3）。
 */
object AudioCueMapping {

    /** 暂停 / 重开 UI 音（click_003.ogg，基准增益 0.3）。 */
    const val PAUSE_RESTART_ASSET: String = "audio/click_003.ogg"
    const val PAUSE_RESTART_GAIN: Float = 0.30f

    /** LOCK 叠播的轻木音（impactWood_medium_000.ogg，基准增益 0.35）。 */
    const val LOCK_WOOD_ASSET: String = "audio/impactWood_medium_000.ogg"
    const val LOCK_WOOD_GAIN: Float = 0.35f

    /** 全部需要预加载的资产路径（7 个 cue 主资产 + click_003 + 木音）。 */
    val ALL_ASSET_PATHS: List<String> = buildList {
        AudioCue.entries.forEach { add(it.assetPath) }
        add(PAUSE_RESTART_ASSET)
        add(LOCK_WOOD_ASSET)
    }

    /** 展开 cue 的播放层（顺序即叠播顺序：确认音先、木音叠后）。 */
    fun layers(cue: AudioCue): List<CueLayer> = when (cue) {
        AudioCue.LOCK -> listOf(
            CueLayer(AudioCue.LOCK.assetPath, AudioCue.LOCK.gain),
            CueLayer(LOCK_WOOD_ASSET, LOCK_WOOD_GAIN),
        )
        else -> listOf(CueLayer(cue.assetPath, cue.gain))
    }

    /** 暂停/重开层。 */
    fun pauseRestartLayer(): CueLayer = CueLayer(PAUSE_RESTART_ASSET, PAUSE_RESTART_GAIN)
}
