package io.github.boulea7.spatialpuzzle.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * SpatialPuzzle「木桌拼图」设计令牌（SPEC §5.1 色板的 Compose 落地）。
 *
 * 视觉语言：纯暖纸白液态玻璃面板、真实打光与暖棕阴影；不使用纯黑描边
 * （碎片齿边阴影用半透明棕 [PieceShadow]），所有图标为自绘 Canvas/Vector。
 *
 * 颜色 hex 为 ARGB（`Color(0xAARRGGBB)`），由 SPEC §5.1 的 `#rrggbb` 1:1 转换。
 * 深色/高对比系以深棕 [DarkPaper] `#211C16` 为底、暖纸文字 [DarkInk]。
 */
object PuzzleTokens {

    // ---- SPEC §5.1 品牌色板（浅色默认） ----
    /** 暖纸白面板底 `#F7F2E7`。 */
    val Paper: Color = Color(0xFFF7F2E7)

    /** 棋盘底 `#EFE6D2`。 */
    val Board: Color = Color(0xFFEFE6D2)

    /** 拼图蓝 `#2F6FED`：选中 / 主 CTA / 品牌齿片。 */
    val PuzzleBlue: Color = Color(0xFF2F6FED)

    /** 松绿 `#2E9E6B`：对位正确 / 锁定 / 正确格角标。 */
    val PineGreen: Color = Color(0xFF2E9E6B)

    /** 青蓝 `#38BDF8`：错误候选格高亮（不仅靠颜色，另有对勾角标与粗描边）。 */
    val CandidateCyan: Color = Color(0xFF38BDF8)

    /** 暖橙 `#E8833A`：提示。 */
    val HintOrange: Color = Color(0xFFE8833A)

    /** 完成金 `#E0A93B`：完成演出 / 金边脉冲。 */
    val CompleteGold: Color = Color(0xFFE0A93B)

    /** 深棕墨文字 `#2B2620`（与暖纸底对比 ≥ 12:1）。 */
    val Ink: Color = Color(0xFF2B2620)

    /** 次级文字（暖棕灰，仍满足 ≥ 4.5:1）。 */
    val InkSecondary: Color = Color(0xFF6B5F4E)

    /** 碎片齿边阴影 `#00000022`（半透明棕黑，不用纯黑描边）。 */
    val PieceShadow: Color = Color(0x22000000)

    /** 暖发丝分隔线（低透明棕）。 */
    val Hairline: Color = Color(0x1F2B2620)

    // ---- 深色 / 实底高对比系（`#211C16` 家族） ----
    /** 深棕底 `#211C16`。 */
    val DarkPaper: Color = Color(0xFF211C16)

    /** 深色棋盘底 `#2E2820`。 */
    val DarkBoard: Color = Color(0xFF2E2820)

    /** 深色 elevated 面板 `#3A332A`。 */
    val DarkSurface: Color = Color(0xFF3A332A)

    /** 深色底上的暖纸文字（= [Paper]）。 */
    val DarkInk: Color = Color(0xFFF7F2E7)

    /** 深色底上次级文字。 */
    val DarkInkSecondary: Color = Color(0xFFC9BDA8)

    // ---- 液态玻璃面（暖纸白 + 透明度；打光边用渐变，不用黑边） ----
    /** 主窗玻璃面（约 92% 暖纸白）。 */
    val GlassWindow: Color = Color(0xF2F7F2E7)

    /** 卡片玻璃面（约 82%）。 */
    val GlassCard: Color = Color(0xD1F7F2E7)

    /** 铬件胶囊（约 66%）。 */
    val GlassPill: Color = Color(0xA8F7F2E7)

    // ---- 间距 / 热区契约（SPEC §4 第 17 项、§5） ----
    /** 可点元素最小热区 60dp（眼动 hover + 捏合 / 手柄射线 / 键盘等价）。 */
    val HitTargetMin: Dp = 60.dp

    /** 相邻控件最小间距 16dp（SP-ERG-002）。 */
    val GapMin: Dp = 16.dp

    /** 破坏性操作组隔离间距 24dp。 */
    val DestructiveGap: Dp = 24.dp

    /** 窗口内边距。 */
    val WindowPadding: Dp = 24.dp

    /** 卡片内边距。 */
    val CardPadding: Dp = 20.dp

    // ---- 圆角 ----
    val RadiusWindow: Dp = 28.dp
    val RadiusCard: Dp = 20.dp
    val RadiusControl: Dp = 16.dp
    val RadiusPill: Dp = 999.dp

    // ---- 字阶（metadata ≥ 14sp，正文 ≥ 17sp，CE-002） ----
    val TextMetaSize = 14.sp
    val TextBodySize = 17.sp
    val TextTitleSize = 28.sp
    val TextHeroSize = 40.sp

    // ---- 窗口尺寸契约（SPEC §5.1 表面清单） ----
    /** W1 主对局窗 Manifest 默认 1280×860dp，最小 960×640dp。 */
    val MainWindowDefaultWidth: Dp = 1280.dp
    val MainWindowDefaultHeight: Dp = 860.dp
    val MainWindowMinWidth: Dp = 960.dp
    val MainWindowMinHeight: Dp = 640.dp

    /** W2 图库战绩窗 760×880dp。 */
    val GalleryWindowWidth: Dp = 760.dp
    val GalleryWindowHeight: Dp = 880.dp

    /** 设置 Subwindow 宽 360dp（WP7）。 */
    val SettingsSubwindowWidth: Dp = 360.dp
}
