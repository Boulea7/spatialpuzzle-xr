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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.i18n.PuzzleLocale
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens

/**
 * W2 图库战绩窗骨架（WP1），窗口 id 固定为
 * [io.github.boulea7.spatialpuzzle.app.PuzzleWindowIds.GALLERY]
 * （`puzzle_gallery`，760×880dp Planar，Automatic resize，材质背景）。
 *
 * WP4/WP7 起这里替换为真实内容：14 张内置 CC0/原创图网格、用户图片索引、
 * Photo Picker / SAF / 分享 / GazeDrop 四个导入入口、每图每难度最佳纪录与
 * 最近对局。WP1 先交付与 W1 同一令牌/双语体系的本地化占位结构与品牌图形，
 * 并由 Roborazzi 截图测试渲染真实 Compose 树。WP6 起语言由控制器注入。
 *
 * @param locale 当前语言（生产来自 PuzzleController.uiState；截图测试可注入）。
 */
@Composable
fun GalleryWindowSkeleton(
    locale: PuzzleLocale = PuzzleLocale.ZH_CN,
    rootModifier: Modifier = Modifier,
) {
    val strings = PuzzleStringsBank.forLocale(locale)

    Box(
        modifier = rootModifier
            .fillMaxSize()
            .background(PuzzleTokens.Paper),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0x33FFFFFF), Color(0x00FFFFFF)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(PuzzleTokens.WindowPadding),
            verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandPuzzleMark(size = 56.dp)
                Column(modifier = Modifier.padding(start = PuzzleTokens.GapMin)) {
                    Text(
                        text = strings.galleryTitle,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PuzzleTokens.Ink,
                    )
                    Text(
                        text = strings.gallerySubtitle,
                        fontSize = PuzzleTokens.TextBodySize,
                        fontWeight = FontWeight.Normal,
                        color = PuzzleTokens.InkSecondary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PuzzleTokens.RadiusCard))
                    .background(PuzzleTokens.GlassCard)
                    .border(
                        width = 1.dp,
                        color = PuzzleTokens.Hairline,
                        shape = RoundedCornerShape(PuzzleTokens.RadiusCard),
                    )
                    .padding(PuzzleTokens.CardPadding),
            ) {
                Text(
                    text = strings.galleryPlaceholderBody,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.Normal,
                    color = PuzzleTokens.InkSecondary,
                )
            }

            GalleryFeatureRow(
                accent = PuzzleTokens.PuzzleBlue,
                glyph = Glyph.LIBRARY,
                title = strings.galleryFeatureLibrary,
                desc = strings.galleryFeatureLibraryDesc,
            )
            GalleryFeatureRow(
                accent = PuzzleTokens.PineGreen,
                glyph = Glyph.IMPORT,
                title = strings.galleryFeatureImport,
                desc = strings.galleryFeatureImportDesc,
            )
            GalleryFeatureRow(
                accent = PuzzleTokens.CompleteGold,
                glyph = Glyph.RECORDS,
                title = strings.galleryFeatureRecords,
                desc = strings.galleryFeatureRecordsDesc,
            )

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(PuzzleTokens.RadiusPill))
                    .background(PuzzleTokens.Ink.copy(alpha = 0.06f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = strings.skeletonBadge,
                    fontSize = PuzzleTokens.TextMetaSize,
                    fontWeight = FontWeight.Medium,
                    color = PuzzleTokens.InkSecondary,
                )
            }
        }
    }
}

/** 骨架能力行的自绘小图形种类（不引入图标包）。 */
private enum class Glyph { LIBRARY, IMPORT, RECORDS }

@Composable
private fun GalleryFeatureRow(
    accent: Color,
    glyph: Glyph,
    title: String,
    desc: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PuzzleTokens.RadiusCard))
            .background(PuzzleTokens.GlassCard)
            .border(
                width = 1.dp,
                color = PuzzleTokens.Hairline,
                shape = RoundedCornerShape(PuzzleTokens.RadiusCard),
            )
            .padding(PuzzleTokens.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        FeatureGlyph(glyph = glyph, accent = accent, modifier = Modifier.size(56.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = PuzzleTokens.Ink,
            )
            Text(
                text = desc,
                fontSize = PuzzleTokens.TextMetaSize,
                fontWeight = FontWeight.Normal,
                color = PuzzleTokens.InkSecondary,
            )
        }
    }
}

@Composable
private fun FeatureGlyph(glyph: Glyph, accent: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val u = size.minDimension
        drawRoundRect(
            color = accent.copy(alpha = 0.14f),
            topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
            size = androidx.compose.ui.geometry.Size(u, u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.22f, u * 0.22f),
        )
        when (glyph) {
            Glyph.LIBRARY -> {
                // 三格图库网格。
                val cell = u * 0.20f
                val gap = u * 0.08f
                val start = (u - (cell * 3 + gap * 2)) / 2f
                for (r in 0..2) for (c in 0..2) {
                    drawRoundRect(
                        color = if (r == 1 && c == 1) PuzzleTokens.PineGreen else accent,
                        topLeft = androidx.compose.ui.geometry.Offset(start + c * (cell + gap), start + r * (cell + gap)),
                        size = androidx.compose.ui.geometry.Size(cell, cell),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.28f, cell * 0.28f),
                    )
                }
            }
            Glyph.IMPORT -> {
                // 向下导入箭头 + 托盘线。
                val stroke = u * 0.07f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(u * 0.5f, u * 0.22f)
                    lineTo(u * 0.5f, u * 0.62f)
                    moveTo(u * 0.32f, u * 0.46f)
                    lineTo(u * 0.5f, u * 0.66f)
                    lineTo(u * 0.68f, u * 0.46f)
                }
                drawPath(
                    path = path,
                    color = accent,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                    ),
                )
                drawLine(
                    color = accent,
                    start = androidx.compose.ui.geometry.Offset(u * 0.26f, u * 0.78f),
                    end = androidx.compose.ui.geometry.Offset(u * 0.74f, u * 0.78f),
                    strokeWidth = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
            Glyph.RECORDS -> {
                // 奖杯/纪录柱：三根递增柱 + 顶部金点。
                val barW = u * 0.16f
                val baseY = u * 0.78f
                val heights = listOf(u * 0.22f, u * 0.34f, u * 0.46f)
                val xs = listOf(u * 0.24f, u * 0.42f, u * 0.60f)
                heights.forEachIndexed { i, h ->
                    drawRoundRect(
                        color = if (i == 2) PuzzleTokens.CompleteGold else accent,
                        topLeft = androidx.compose.ui.geometry.Offset(xs[i], baseY - h),
                        size = androidx.compose.ui.geometry.Size(barW, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW * 0.4f, barW * 0.4f),
                    )
                }
                drawCircle(PuzzleTokens.CompleteGold, radius = u * 0.07f, center = androidx.compose.ui.geometry.Offset(u * 0.68f, u * 0.20f))
            }
        }
    }
}
