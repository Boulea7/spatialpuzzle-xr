package io.github.boulea7.spatialpuzzle.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

/**
 * 应用级短音效播放器（WP9，SPEC §6.1）。
 *
 * - 进程内单例式持有一个 [SoundPool]：`maxStreams = 12`（5×5 连拼连续锁定
 *   叠播也不耗尽流），音频属性 `USAGE_ASSISTANCE_SONIFICATION`（与 UI 反馈
 *   同类，不申请音频权限、不做背景音乐）；
 * - 构造时经 [AssetFileDescriptor] 把 [AudioCueMapping.ALL_ASSET_PATHS]
 *   全部预加载（Gradle 已对 `.ogg`/`.wav` 设置 `noCompress`，assets 内文件
 *   可直接 openFd）；任一资产加载失败只记日志并跳过该层，播放时静默降级；
 * - [play] 对每个 cue 的展开层按「表内基准增益 × 调用倍率 × 设置音量」缩放，
 *   受 `enabled` 总开关控制；所有平台调用全部 try/catch，任何异常都不向
 *   调用方（控制器事件链）抛出；
 * - [release] 在应用退出/测试清理时释放 SoundPool。
 *
 * 本类是 Android 平台实现，JVM 纯逻辑断言在 [AudioCueMappingTest] 与
 * `AssetLedgerTest`；真机加载/播放由 SPEC §11 的 AssetInstrumentedTest 与
 * docs/SOAK_CHECKLIST.md 的 30 分钟协议覆盖。
 */
class PuzzleSoundPlayer(context: Context) : AutoCloseable {

    private val appContext: Context = context.applicationContext

    private val soundPool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    } catch (throwable: Throwable) {
        Log.w(TAG, "SoundPool unavailable; audio cues will be silent", throwable)
        null
    }

    /** asset path → SoundPool sample id（仅记录成功 load 的资产）。 */
    private val soundIds: MutableMap<String, Int> = HashMap()

    @Volatile
    private var released: Boolean = false

    init {
        preloadAll()
    }

    private fun preloadAll() {
        val pool = soundPool ?: return
        for (path in AudioCueMapping.ALL_ASSET_PATHS) {
            try {
                // use {} 关闭 AFD：SoundPool.load(AFD) 已把 fd/offset/length
                // 交给原生加载器（内部 dup），立即关闭描述符是标准用法。
                appContext.assets.openFd(path).use { afd: AssetFileDescriptor ->
                    val sampleId = pool.load(afd, PRIORITY)
                    soundIds[path] = sampleId
                }
            } catch (throwable: Throwable) {
                // 资产缺失/解码失败/非文件型资产：静默跳过，其余 cue 照常。
                Log.w(TAG, "Failed to preload audio asset: $path", throwable)
            }
        }
    }

    /**
     * 播放一个 cue 的全部层。
     *
     * @param cue 提示表项（决定资产路径与基准增益，LOCK 自动双层叠播）。
     * @param gain 调用方线性倍率（默认 1；与表内增益相乘）。
     * @param enabled 设置「提示音开关」；false 时直接不播。
     * @param volume 设置音量 0..1；越界钳制。
     */
    fun play(
        cue: AudioCue,
        gain: Float = 1f,
        enabled: Boolean = true,
        volume: Float = 1f,
    ) {
        if (!enabled || released) return
        val pool = soundPool ?: return
        val volumeScale = volume.coerceIn(0f, 1f)
        val gainScale = gain.coerceIn(0f, 1f)
        if (volumeScale <= 0f || gainScale <= 0f) return
        for (layer in AudioCueMapping.layers(cue)) {
            playLayer(pool, layer.assetPath, layer.gain * gainScale * volumeScale)
        }
    }

    /** 播放表外单层资产（暂停/重开 click_003），增益口径同 [play]。 */
    fun playAsset(
        assetPath: String,
        baseGain: Float,
        enabled: Boolean = true,
        volume: Float = 1f,
    ) {
        if (!enabled || released) return
        val pool = soundPool ?: return
        val effective = baseGain.coerceIn(0f, 1f) * volume.coerceIn(0f, 1f)
        if (effective <= 0f) return
        playLayer(pool, assetPath, effective)
    }

    private fun playLayer(pool: SoundPool, assetPath: String, gain: Float) {
        val sampleId = soundIds[assetPath] ?: return
        val effectiveGain = gain.coerceIn(0f, 1f)
        if (effectiveGain <= 0f) return
        try {
            // left/right 同增益；loop=0 不循环；rate=1 原速。
            pool.play(sampleId, effectiveGain, effectiveGain, STREAM_PRIORITY, NO_LOOP, PLAY_RATE)
        } catch (throwable: Throwable) {
            // SoundPool 已释放/服务异常等：绝不影响状态机与 UI。
            Log.w(TAG, "SoundPool.play failed for $assetPath", throwable)
        }
    }

    /** 释放 SoundPool；幂等，重复调用不抛。 */
    override fun close() {
        if (released) return
        released = true
        soundIds.clear()
        try {
            soundPool?.release()
        } catch (throwable: Throwable) {
            Log.w(TAG, "SoundPool.release failed", throwable)
        }
    }

    /** 测试/诊断：成功加载的资产数。 */
    internal fun loadedAssetCount(): Int = soundIds.size

    private companion object {
        const val TAG: String = "PuzzleSoundPlayer"
        const val MAX_STREAMS: Int = 12
        const val PRIORITY: Int = 1
        const val STREAM_PRIORITY: Int = 1
        const val NO_LOOP: Int = 0
        const val PLAY_RATE: Float = 1f
    }
}
