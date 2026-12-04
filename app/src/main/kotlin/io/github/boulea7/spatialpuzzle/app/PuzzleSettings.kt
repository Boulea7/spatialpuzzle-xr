package io.github.boulea7.spatialpuzzle.app

import io.github.boulea7.spatialpuzzle.domain.puzzle.EdgeStyle

/**
 * 应用设置模型（SPEC §7.3 设置键表）。纯 Kotlin 数据类 + [coerced] 纯钳制逻辑，
 * 不依赖 Android；[io.github.boulea7.spatialpuzzle.platform.SettingsPrefs]
 * 负责 SharedPreferences 持久化，控制器只依赖 [SettingsStore] 接口，
 * JVM 测试用 [InMemorySettingsStore]。
 *
 * 默认值与 SPEC §7.3 一一对应：locale=zh-CN、theme=light、textScale=1.0、
 * reduceMotion=false、hapticsEnabled=true、soundEnabled=true、soundVolume=0.5、
 * edgeStyle=jigsaw、ghostOpacity=0.25、mrPieceMeters=0.16、mrScatterRadius=1.2、
 * lastImageId=null、lastGridN=4、onboardingSeen=false。
 */
data class PuzzleSettings(
    val locale: LocaleTag = LocaleTag.ZH_CN,
    val theme: ThemeMode = ThemeMode.LIGHT,
    /** 文字缩放：就近吸附到 1.0 / 1.15 / 1.3 三档。 */
    val textScale: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    /** 音量 0..1。 */
    val soundVolume: Float = 0.5f,
    val edgeStyle: EdgeStyle = EdgeStyle.JIGSAW,
    /** 棋盘底图 ghost 不透明度：{0（关）, 0.15, 0.25, 0.35} 就近钳制。 */
    val ghostOpacity: Float = 0.25f,
    /** MR 单片边长（米），范围 0.12..0.22。 */
    val mrPieceMeters: Float = 0.16f,
    /** MR 散片允许半径（米），范围 0.8..1.5。 */
    val mrScatterRadius: Float = 1.2f,
    val lastImageId: String? = null,
    /** 上次难度网格 n（3/4/5），默认 4。 */
    val lastGridN: Int = 4,
    val onboardingSeen: Boolean = false,
) {
    /**
     * 返回所有取值都落在合法档位/区间内的副本。任何读入路径
     * （SharedPreferences、未来云配置）都应先过 [coerced]，
     * 保证手改/旧版偏好不可能把越界值带进 UI 与 MR 几何。
     */
    fun coerced(): PuzzleSettings = copy(
        textScale = nearestStep(textScale, TEXT_SCALE_STEPS),
        soundVolume = soundVolume.coerceIn(0f, 1f),
        ghostOpacity = nearestStep(ghostOpacity, GHOST_OPACITY_STEPS),
        mrPieceMeters = mrPieceMeters.coerceIn(MR_PIECE_MIN_M, MR_PIECE_MAX_M),
        mrScatterRadius = mrScatterRadius.coerceIn(MR_RADIUS_MIN_M, MR_RADIUS_MAX_M),
        lastGridN = lastGridN.coerceIn(GRID_MIN, GRID_MAX),
    )

    companion object {
        val TEXT_SCALE_STEPS: List<Float> = listOf(1.0f, 1.15f, 1.3f)
        val GHOST_OPACITY_STEPS: List<Float> = listOf(0.0f, 0.15f, 0.25f, 0.35f)
        const val MR_PIECE_MIN_M: Float = 0.12f
        const val MR_PIECE_MAX_M: Float = 0.22f
        const val MR_RADIUS_MIN_M: Float = 0.8f
        const val MR_RADIUS_MAX_M: Float = 1.5f
        const val GRID_MIN: Int = 3
        const val GRID_MAX: Int = 5

        /** 就近吸附到 [steps] 中最近的档位；等距时取列表中靠前的档位（确定性）。 */
        fun nearestStep(value: Float, steps: List<Float>): Float =
            steps.minByOrNull { kotlin.math.abs(it - value) } ?: value
    }
}

/** 语言标签（与 i18n 的 PuzzleLocale tag 对应：ZH_CN→"zh-CN"，EN_US→"en-US"）。 */
enum class LocaleTag { ZH_CN, EN_US }

/** 主题模式：纯白液态玻璃默认 / 深色 / 高对比。 */
enum class ThemeMode { LIGHT, DARK, HIGH_CONTRAST }

/**
 * 设置持久化接口（控制器依赖）。Android 实现为
 * [io.github.boulea7.spatialpuzzle.platform.SettingsPrefs]；
 * JVM/测试用 [InMemorySettingsStore]。
 */
interface SettingsStore {
    fun load(): PuzzleSettings
    fun save(settings: PuzzleSettings)
}

/** 测试与无 Android 环境使用的内存 [SettingsStore]。 */
class InMemorySettingsStore(initial: PuzzleSettings = PuzzleSettings()) : SettingsStore {
    @Volatile
    private var current: PuzzleSettings = initial.coerced()

    override fun load(): PuzzleSettings = current

    override fun save(settings: PuzzleSettings) {
        current = settings.coerced()
    }
}
