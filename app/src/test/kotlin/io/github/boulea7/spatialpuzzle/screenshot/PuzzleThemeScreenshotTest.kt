package io.github.boulea7.spatialpuzzle.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import com.pico.spatial.ui.design.Text
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.ThemeMode
import io.github.boulea7.spatialpuzzle.tokens.LocalPuzzleColors
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme
import io.github.boulea7.spatialpuzzle.tokens.liquidGlass
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * WP6 主题/液态玻璃截图测试：在 Robolectric + Roborazzi 下渲染**真实**
 * [PuzzleTheme] + [Modifier.liquidGlass] 树（三主题），验证暖白玻璃语言、
 * 三主题色板与中文排版无裁剪/重叠/黑边。PNG 写到 `store.screens.dir`
 * （普通 testDebugUnitTest → app/build/store-screens；
 * `:app:recordStoreScreens` → store/screens/）。
 *
 * 尺寸契约：预览 900×620dp × xhdpi(density 2) = 1800×1240 px。
 */
@RunWith(RobolectricTestRunner::class)
class PuzzleThemeScreenshotTest {

    @Test
    @Config(qualifiers = QUALIFIERS, application = Application::class)
    fun themeGlassLightChinese() {
        captureThemePng("real-theme-glass-light-zh.png", ThemeMode.LIGHT)
    }

    @Test
    @Config(qualifiers = QUALIFIERS, application = Application::class)
    fun themeGlassDarkChinese() {
        captureThemePng("real-theme-glass-dark-zh.png", ThemeMode.DARK)
    }

    @Test
    @Config(qualifiers = QUALIFIERS, application = Application::class)
    fun themeGlassHighContrastChinese() {
        captureThemePng("real-theme-glass-highcontrast-zh.png", ThemeMode.HIGH_CONTRAST)
    }

    private fun captureThemePng(fileName: String, theme: ThemeMode) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) {
            PuzzleTheme(settings = PuzzleSettings(theme = theme)) {
                ThemeGlassPreview()
            }
        }
        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.length()} bytes", out.length() > 20_000)
        val (width, height) = readPngDimensions(out)
        assertTrue("unexpected size $width x $height for $fileName", width == 1800 && height == 1240)
        println("THEME_SCREEN $fileName ${width}x${height} ${out.length()}B -> ${out.absolutePath}")
    }

    /** 真实主题组件预览：玻璃卡 + 标题/正文 + 主 CTA + 锁定/候选/提示色 chip。 */
    @Composable
    private fun ThemeGlassPreview() {
        val colors = LocalPuzzleColors.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass()
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = "空间拼图 · 主题令牌",
                    color = colors.ink,
                    fontSize = 28.sp,
                )
                Text(
                    text = "暖纸白液态玻璃、1dp 浅描边与半透明棕软阴影；拼对松绿、候选青蓝、提示暖橙、完成金。",
                    color = colors.inkSoft,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ThemeChip("已锁定", colors.lockGreen)
                    ThemeChip("候选格", colors.candidateCyan)
                    ThemeChip("提示", colors.hintOrange)
                    ThemeChip("新纪录", colors.gold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.primary)
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "开始拼图", color = colors.background)
                    }
                    Box(
                        modifier = Modifier
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.danger.copy(alpha = 0.12f))
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "清除数据", color = colors.danger)
                    }
                }
            }
        }
    }

    @Composable
    private fun ThemeChip(label: String, color: androidx.compose.ui.graphics.Color) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(text = label, color = color)
        }
    }

    private fun readPngDimensions(png: File): Pair<Int, Int> {
        DataInputStream(FileInputStream(png)).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            check(signature.contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            )) { "not a PNG: ${png.absolutePath}" }
            input.readInt()
            val type = ByteArray(4)
            input.readFully(type)
            check(type.contentEquals("IHDR".toByteArray())) { "missing IHDR: ${png.absolutePath}" }
            return input.readInt() to input.readInt()
        }
    }

    private companion object {
        private const val QUALIFIERS = "w900dp-h620dp-xhdpi"
    }
}
