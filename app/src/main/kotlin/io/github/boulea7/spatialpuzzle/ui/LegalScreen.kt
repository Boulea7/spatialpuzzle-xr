package io.github.boulea7.spatialpuzzle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStrings
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 设置「关于」区四份法律/台账文档（WP8）：内容是打包资产，不用 WebView。 */
enum class LegalDoc(val assetPath: String) {
    PRIVACY("legal/privacy.md"),
    LICENSE("legal/mit.txt"),
    CREDITS("legal/credits.md"),
    THIRD_PARTY("legal/third_party.md"),
}

/** 文档标题取双语表（不直接把资产首行当 UI 标题，保证语言切换一致）。 */
fun LegalDoc.title(strings: PuzzleStrings): String = when (this) {
    LegalDoc.PRIVACY -> strings.settingsPrivacy
    LegalDoc.LICENSE -> strings.settingsLicense
    LegalDoc.CREDITS -> strings.settingsCredits
    LegalDoc.THIRD_PARTY -> strings.settingsLicense + " / " + strings.settingsCredits
}

/**
 * 法律文档滚动屏：从 `assets/legal/` 读取纯文本，用极小的 Markdown 行渲染器
 * （`#`/`##`/`###` 标题、`-`/数字列表、`|` 表格行、`**`/反引号清理）呈现。
 * 不引入 WebView / Markdown 库；文档是随包静态文本，离线可读。
 */
@Composable
fun LegalScreen(
    doc: LegalDoc,
    strings: PuzzleStrings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalPuzzleColors.current
    val text by produceState(initialValue = "", doc.assetPath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(doc.assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = PuzzleTokens.WindowPadding, vertical = PuzzleTokens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(PuzzleTokens.GapMin),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PuzzleIconButton(
                glyph = PuzzleGlyph.BACK,
                contentDescription = strings.back,
                onClick = onBack,
            )
            Text(
                text = doc.title(strings),
                fontSize = PuzzleTokens.TextTitleSize,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = PuzzleTokens.GapMin),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (text.isBlank()) {
                Text(
                    text = strings.errorGeneric,
                    fontSize = PuzzleTokens.TextBodySize,
                    fontWeight = FontWeight.Normal,
                    color = colors.inkSoft,
                )
            } else {
                LegalMarkdown(text = text)
            }
        }
    }
}

/** 极简 Markdown 行渲染：标题分级、列表圆点、表格去管道、其余按段落正文。 */
@Composable
private fun LegalMarkdown(text: String) {
    val colors = LocalPuzzleColors.current
    text.lines().forEach { rawLine ->
        val line = rawLine.trimEnd()
        when {
            line.isBlank() -> Unit
            // 表格分隔行（| --- | --- |）跳过。
            isTableSeparator(line) -> Unit
            line.startsWith("### ") -> LegalHeading(line.removePrefix("### "), PuzzleTokens.TextBodySize, FontWeight.SemiBold)
            line.startsWith("## ") -> LegalHeading(line.removePrefix("## "), 20.sp, FontWeight.SemiBold)
            line.startsWith("# ") -> LegalHeading(line.removePrefix("# "), PuzzleTokens.TextTitleSize, FontWeight.Bold)
            line.startsWith("|") -> LegalTableRow(line)
            line.startsWith("- ") || line.startsWith("* ") -> LegalBullet(line.removePrefix("- ").removePrefix("* "))
            Regex("^\\d+\\.\\s").containsMatchIn(line) -> LegalBullet(line, ordered = true)
            else -> Text(
                text = cleanInline(line),
                fontSize = PuzzleTokens.TextBodySize,
                fontWeight = FontWeight.Normal,
                color = colors.ink,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LegalHeading(text: String, size: androidx.compose.ui.unit.TextUnit, weight: FontWeight) {
    val colors = LocalPuzzleColors.current
    Text(
        text = cleanInline(text),
        fontSize = size,
        fontWeight = weight,
        color = colors.ink,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    )
}

@Composable
private fun LegalBullet(text: String, ordered: Boolean = false) {
    val colors = LocalPuzzleColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!ordered) {
            Box(
                modifier = Modifier
                    .padding(top = 9.dp)
                    .size(7.dp)
                    .background(colors.primary),
            )
        }
        Text(
            text = cleanInline(text),
            fontSize = PuzzleTokens.TextBodySize,
            fontWeight = FontWeight.Normal,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LegalTableRow(line: String) {
    val colors = LocalPuzzleColors.current
    val cells = line.trim().removePrefix("|").removeSuffix("|")
        .split("|")
        .map { cleanInline(it.trim()) }
    Text(
        text = cells.joinToString("   ·   "),
        fontSize = PuzzleTokens.TextMetaSize,
        fontWeight = FontWeight.Normal,
        color = colors.inkSoft,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    )
}

/** 去掉 `**加粗**`、反引号与链接语法，保留可读文本。 */
private fun cleanInline(raw: String): String = raw
    .replace("**", "")
    .replace("`", "")
    .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
    .trim()

private fun isTableSeparator(line: String): Boolean =
    line.startsWith("|") && line.contains("---") && line.replace("|", "").replace("-", "").replace(":", "").trim().isEmpty()
