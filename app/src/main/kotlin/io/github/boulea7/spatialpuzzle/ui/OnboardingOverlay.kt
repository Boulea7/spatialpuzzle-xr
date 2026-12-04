package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * WP8 三步引导覆盖层（替换 WP7 的 S0 单行提示条）：
 * 1. 拖动碎片靠近格位自动吸附（EDGE_JIGSAW 图形）；
 * 2. 只有对位才锁定（CHECK 图形）；
 * 3. 图库/设置双窗与键盘快捷键（GALLERY 图形）。
 *
 * 跳过 / 最后一步完成都回调 [onFinish]（生产接 controller.markOnboardingSeen）；
 * [initialPage] 供截图确定性渲染指定页（real-onboarding-zh.png 取第 1 步）。
 */
@Composable
fun OnboardingOverlay(
    strings: PuzzleStrings,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
) {
    val colors = LocalPuzzleColors.current
    var page by remember { mutableStateOf(initialPage.coerceIn(0, STEP_COUNT - 1)) }

    val titles = listOf(strings.onboardingTitle1, strings.onboardingTitle2, strings.onboardingTitle3)
    val bodies = listOf(strings.onboardingBody1, strings.onboardingBody2, strings.onboardingBody3)
    val glyphs = listOf(PuzzleGlyph.EDGE_JIGSAW, PuzzleGlyph.CHECK, PuzzleGlyph.GALLERY)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ink.copy(alpha = SCRIM_ALPHA))
            .clickable(role = Role.Button, onClick = onFinish)
            .padding(PuzzleTokens.WindowPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .background(colors.glassSurface)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(PuzzleTokens.RadiusWindow))
                .padding(PuzzleTokens.WindowPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                PuzzleIcon(glyph = glyphs[page], tint = colors.primary, modifier = Modifier.size(52.dp))
            }

            // 步骤指示点（不仅靠位置：当前点放大 + 主色）。
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(STEP_COUNT) { i ->
                    val selected = i == page
                    Box(
                        modifier = Modifier
                            .size(if (selected) 14.dp else 10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) colors.primary else colors.ink.copy(alpha = 0.22f)),
                    )
                }
            }

            Text(
                text = titles[page],
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
            )
            Text(
                text = bodies[page],
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = colors.inkSoft,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                DialogButton(
                    label = strings.onboardingSkip,
                    onClick = onFinish,
                    modifier = Modifier.weight(1f),
                )
                DialogButton(
                    label = if (page == STEP_COUNT - 1) strings.onboardingGotIt else strings.onboardingNext,
                    glyph = if (page == STEP_COUNT - 1) PuzzleGlyph.CHECK else PuzzleGlyph.PLAY,
                    onClick = {
                        if (page == STEP_COUNT - 1) onFinish() else page++
                    },
                    modifier = Modifier.weight(1.4f),
                    primary = true,
                )
            }
        }
    }
}

private const val STEP_COUNT: Int = 3
private const val SCRIM_ALPHA: Float = 0.42f
