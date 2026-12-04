package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.i18n.PuzzleLocale
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * W1 主拼图桌骨架（WP1）。
 *
 * 这是 Spatial Compose 主窗口 `DefaultWindowContainer` 内的真实内容树：
 * 暖纸白令牌底色 + 左上打光渐变、原创 Canvas 品牌齿片、≥60dp 的「图库」
 * 主按钮（由 [onOpenGallery] 接到 `LocalSpatialNavigator.openWindowContainer
 * (PuzzleWindowIds.GALLERY, …)`，见 `app/SpatialPuzzleApp.kt`）、中/EN 本地
 * 切换与本地化占位卡（含 3×3 棋盘预览）。
 *
 * WP6 起占位卡替换为真实 `PuzzleSurface`（棋盘 + 托盘 + 拖拽），顶栏按钮
 * 扩展为提示/撤销/暂停/重开/参考图控制条；所有按钮保持 PICO design 控件、
 * ≥60dp 热区与键盘/手柄焦点等价。
 *
 * @param initialLocale 截图测试可注入英文首帧；生产默认中文，按钮在本地切换。
 * @param onOpenGallery 打开 W2 图库战绩窗（生产接线 Spatial navigator；JVM 截图传空 lambda）。
 * @param rootModifier 由 Spatial 容器作用域提供 `Modifier.windowConstraints(960×640)`；
 *        JVM 截图默认 [Modifier]。
 */
@Composable
fun PuzzleDeskSkeleton(
    initialLocale: PuzzleLocale = PuzzleLocale.ZH_CN,
    onOpenGallery: () -> Unit = {},
    rootModifier: Modifier = Modifier,
) {
    var locale by remember { mutableStateOf(initialLocale) }
    val strings = PuzzleStringsBank.forLocale(locale)

    Box(
        modifier = rootModifier
            .fillMaxSize()
            .background(PuzzleTokens.Paper),
    ) {
        // 左上暖光（真实打光语言：高光来自左上方，不用纯黑边框）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0x40FFFFFF), Color(0x00FFFFFF)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(PuzzleTokens.WindowPadding),
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            // ---- 顶栏：品牌 + 语言切换 + 图库入口 ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                BrandPuzzleMark(size = 72.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        fontSize = PuzzleTokens.TextTitleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = PuzzleTokens.Ink,
                    )
                    Text(
                        text = strings.tagline,
                        fontSize = PuzzleTokens.TextBodySize,
                        fontWeight = FontWeight.Normal,
                        color = PuzzleTokens.InkSecondary,
                    )
                }

                // 中/EN 本地切换：PICO Button 自带焦点/手柄/键盘等价通道。
                Button(
                    onClick = {
                        locale = if (locale == PuzzleLocale.ZH_CN) PuzzleLocale.EN_US else PuzzleLocale.ZH_CN
                    },
                    modifier = Modifier
                        .height(PuzzleTokens.HitTargetMin)
                        .border(
                            width = 1.dp,
                            color = PuzzleTokens.Hairline,
                            shape = RoundedCornerShape(PuzzleTokens.RadiusControl),
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PuzzleTokens.GlassWindow,
                        contentColor = PuzzleTokens.Ink,
                    ),
                    shape = RoundedCornerShape(PuzzleTokens.RadiusControl),
                ) {
                    Text(
                        text = strings.languageToggleLabel,
                        fontSize = PuzzleTokens.TextBodySize,
                        fontWeight = FontWeight.SemiBold,
                        color = PuzzleTokens.Ink,
                        modifier = Modifier.semantics { contentDescription = strings.languageToggleA11y },
                    )
                }

                // W2 图库战绩窗入口（主 CTA，拼图蓝）。
                Button(
                    onClick = onOpenGallery,
                    modifier = Modifier
                        .height(PuzzleTokens.HitTargetMin)
                        .width(168.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PuzzleTokens.PuzzleBlue,
                        contentColor = PuzzleTokens.Paper,
                    ),
                    shape = RoundedCornerShape(PuzzleTokens.RadiusControl),
                ) {
                    Text(
                        text = strings.galleryButton,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PuzzleTokens.Paper,
                        modifier = Modifier.semantics { contentDescription = strings.galleryButtonA11y },
                    )
                }
            }

            // ---- 本地化占位卡：标题 + 说明 + 棋盘品牌预览 + 基线徽标 ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(PuzzleTokens.RadiusWindow))
                    .background(PuzzleTokens.GlassCard)
                    .border(
                        width = 1.dp,
                        color = PuzzleTokens.Hairline,
                        shape = RoundedCornerShape(PuzzleTokens.RadiusWindow),
                    )
                    .padding(PuzzleTokens.WindowPadding),
                verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
            ) {
                Text(
                    text = strings.deskSkeletonTitle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PuzzleTokens.Ink,
                )
                Text(
                    text = strings.deskSkeletonBody,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.Normal,
                    color = PuzzleTokens.InkSecondary,
                )
                PuzzleBoardPreview(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(PuzzleTokens.RadiusPill))
                            .background(PuzzleTokens.PuzzleBlue.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = PuzzleTokens.PuzzleBlue.copy(alpha = 0.30f),
                                shape = RoundedCornerShape(PuzzleTokens.RadiusPill),
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = strings.skeletonBadge,
                            fontSize = PuzzleTokens.TextMetaSize,
                            fontWeight = FontWeight.SemiBold,
                            color = PuzzleTokens.PuzzleBlue,
                        )
                    }
                    Spacer(Modifier.width(PuzzleTokens.GapMin))
                    Text(
                        text = "3×3 · 4×4 · 5×5",
                        fontSize = PuzzleTokens.TextMetaSize,
                        fontWeight = FontWeight.Medium,
                        color = PuzzleTokens.InkSecondary,
                    )
                }
            }
        }
    }
}
