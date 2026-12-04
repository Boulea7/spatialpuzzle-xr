package io.github.boulea7.spatialpuzzle.app

import io.github.boulea7.spatialpuzzle.data.UserImageEntry
import io.github.boulea7.spatialpuzzle.domain.puzzle.PuzzleState
import io.github.boulea7.spatialpuzzle.domain.records.PuzzleRecord
import io.github.boulea7.spatialpuzzle.domain.records.RecordsSnapshot
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings

/**
 * PuzzleController 发布的唯一 UI 状态（WP6，SPEC §4 第 2 项）。
 *
 * W1 对局窗、W2 图库战绩窗、设置 Subwindow、Augment 胶囊与后续 MR HUD
 * 都收集同一个 `StateFlow<PuzzleUiState>`，只向 [PuzzleController] 发意图；
 * 任何 Composable/单例都不持有第二份对局状态。
 */
data class PuzzleUiState(
    /** 当前语言标签（与 [strings] 同源，便于不需要文案的逻辑判断）。 */
    val locale: LocaleTag,
    /** 当前语言的完整双语文案表；切语言只换引用，不重建 Activity。 */
    val strings: PuzzleStrings,
    /** 已 coerce 的设置快照（主题/字号/动效/音效触觉/齿边/透明度等）。 */
    val settings: PuzzleSettings,
    /** 当前对局状态机状态；无对局（首次启动/清除数据后）为 null。 */
    val game: PuzzleState?,
    /** 当前选中的图片（内置 id 或用户导入条目）。 */
    val image: SelectedImage?,
    /** 战绩聚合快照（每图每难度最佳、完成数、最近 20 条）。 */
    val records: RecordsSnapshot,
    /** 用户导入图片索引（gallery-user.json）。 */
    val galleryUser: List<UserImageEntry>,
    /** 最近一次完成的结算信息（含新纪录标记）；完成卡据此渲染。 */
    val completion: CompletionInfo?,
    /** 一次性 Toast 消息（seq 去重，UI 展示后调 dismissToast）。 */
    val toast: ToastMessage?,
    /** 模态返回层优先级状态（返回键逐层关闭，见 [BackOverlay]）。 */
    val overlay: BackOverlay,
    /** 三步引导是否已看过（与 settings.onboardingSeen 同源的便捷镜像）。 */
    val onboardingSeen: Boolean,
    /** W2 图库战绩窗是否由控制器逻辑标记为打开（实际窗口由 Spatial navigator 管理）。 */
    val galleryOpen: Boolean,
    /** 提示高亮剩余毫秒（250ms tick 驱动倒计时；0 表示无有效提示）。 */
    val hintRemainingMs: Long = 0L,
    /**
     * 当前对局的实时活跃计时（毫秒）：PLAYING 时把当前 RUNNING 区间结算进来，
     * PAUSED/READY/COMPLETED 取状态机已结算值。控制条直接渲染，无需自己持钟。
     */
    val elapsedMs: Long = 0L,
)

/** 当前选中的图片：14 张内置图之一，或用户导入的私有图片条目。 */
sealed interface SelectedImage {
    data class Builtin(val id: String) : SelectedImage
    data class User(val entry: UserImageEntry) : SelectedImage
}

/** 完成结算：战绩记录 + 相对旧最佳的时间/步数新纪录标记（两项独立判定）。 */
data class CompletionInfo(
    val record: PuzzleRecord,
    val isNewTime: Boolean,
    val isNewMoves: Boolean,
)

/**
 * 返回键/手柄 B/Esc 的模态层优先级（SPEC §5.5、WP6 handleBack）：
 * COMPLETE（完成卡）→ CONFIRM（重开/新局/清除确认）→ SETTINGS（设置 Subwindow）
 * → ONBOARDING（三步引导）→ GALLERY（W2 图库窗，经注册的 navigator 关闭回调）
 * → 根层返回 false 让 Activity finish。
 */
enum class BackOverlay { NONE, ONBOARDING, CONFIRM, COMPLETE, SETTINGS }

/** 一条 Toast；[seq] 单调递增，UI 用它判断是否为新消息。 */
data class ToastMessage(val seq: Long, val text: String)
