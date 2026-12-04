package io.github.boulea7.spatialpuzzle.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * WP9 资产台账门禁（任务验收）：`app/src/main/assets/audio/` 中每个文件都在
 * `ASSET_CREDITS.md` 登记，台账中出现的每个音频文件名都有对应包内文件
 * （一一对应，不多不少）；8 条 Kenney OGG 必须是 `OggS` 容器头，自合成
 * WAV 必须是 `RIFF....WAVE` 头且为 44.1 kHz 16-bit 单声道。
 *
 * 纯 JVM 文件断言，不依赖 Android/Robolectric。
 */
class AssetLedgerTest {

    private val repoRoot: File by lazy { locateRepoRoot() }
    private val audioDir: File = File(repoRoot, "app/src/main/assets/audio")
    private val creditsFile: File = File(repoRoot, "ASSET_CREDITS.md")

    private val expectedAudioFiles: Set<String> = setOf(
        "click_001.ogg",
        "click_003.ogg",
        "select_001.ogg",
        "drop_001.ogg",
        "confirmation_001.ogg",
        "switch_001.ogg",
        "confirmation_004.ogg",
        "impactWood_medium_000.ogg",
        "complete_arpeggio.wav",
    )

    @Test
    fun audioDirectoryContainsExactlyTheNineRegisteredCues() {
        assertTrue("audio dir must exist: ${audioDir.absolutePath}", audioDir.isDirectory)
        val actual = audioDir.listFiles { f -> f.isFile }?.map { it.name }?.toSet() ?: emptySet()
        assertEquals(
            "assets/audio file set must match the WP9 cue table exactly",
            expectedAudioFiles,
            actual,
        )
    }

    @Test
    fun everyAudioFileIsRegisteredInAssetCreditsAndViceVersa() {
        assertTrue("ASSET_CREDITS.md must exist", creditsFile.isFile)
        val credits = creditsFile.readText(Charsets.UTF_8)

        val actualFiles = audioDir.listFiles { f -> f.isFile }?.map { it.name }?.toSet() ?: emptySet()
        actualFiles.forEach { name ->
            assertTrue(
                "$name must be registered in ASSET_CREDITS.md",
                credits.contains(name),
            )
        }

        // 台账中所有 .ogg/.wav 文件名 token 都必须对应包内真实文件（一一对应）。
        val registered = AUDIO_NAME_REGEX.findAll(credits).map { it.value }.toSet()
        val missingInAssets = registered - actualFiles
        assertTrue(
            "ASSET_CREDITS lists audio files not present in assets/audio: $missingInAssets",
            missingInAssets.isEmpty(),
        )
        // 九个契约文件都必须被台账 token 覆盖。
        assertTrue(
            "ASSET_CREDITS must register all nine cues: ${expectedAudioFiles - registered}",
            registered.containsAll(expectedAudioFiles),
        )
    }

    @Test
    fun oggFilesHaveOggSContainerHeader() {
        expectedAudioFiles.filter { it.endsWith(".ogg") }.forEach { name ->
            val file = File(audioDir, name)
            assertTrue("$name must be non-empty", file.length() > 100L)
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(4)
                val read = raf.read(header)
                assertEquals("$name header read 4 bytes", 4, read)
                assertEquals(
                    "$name must be an Ogg Vorbis file (OggS magic)",
                    "OggS",
                    String(header, Charsets.US_ASCII),
                )
            }
        }
    }

    @Test
    fun completeArpeggioWavHasRiffWaveHeaderAnd44100Mono16Bit() {
        val wav = File(audioDir, "complete_arpeggio.wav")
        assertTrue("complete_arpeggio.wav must exist", wav.isFile)
        assertTrue("WAV must be a real ~1.2s cue (>100KB PCM)", wav.length() > 100_000L)
        RandomAccessFile(wav, "r").use { raf ->
            val head = ByteArray(44)
            assertEquals(44, raf.read(head))
            assertEquals("RIFF", String(head, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(head, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(head, 12, 4, Charsets.US_ASCII))
            // audioFormat at offset 20 (2 bytes LE): 1 = PCM.
            val audioFormat = leShort(head, 20)
            assertEquals("WAV must be PCM (format=1)", 1, audioFormat)
            val channels = leShort(head, 22)
            assertEquals("WAV must be mono", 1, channels)
            val sampleRate = leInt(head, 24)
            assertEquals("WAV sample rate must be 44100", 44_100, sampleRate)
            val bitsPerSample = leShort(head, 34)
            assertEquals("WAV must be 16-bit", 16, bitsPerSample)
        }
    }

    private fun leShort(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun leInt(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun locateRepoRoot(): File {
        val userDir = File(System.getProperty("user.dir", "."))
        val candidates = listOf(
            File(".").canonicalFile,
            userDir,
            userDir.parentFile,
            File("../").canonicalFile,
        )
        return candidates.firstOrNull { candidate ->
            File(candidate, "app/src/main/assets/audio").isDirectory &&
                File(candidate, "ASSET_CREDITS.md").isFile
        } ?: error(
            "Cannot locate repo root with app/src/main/assets/audio and ASSET_CREDITS.md; " +
                "user.dir=${userDir.absolutePath}, candidates=${candidates.map { it.absolutePath }}",
        )
    }

    private companion object {
        // 仅匹配文件名 token（不含路径分隔符），覆盖 .ogg/.wav。
        val AUDIO_NAME_REGEX: Regex = Regex("[A-Za-z0-9_.-]+\\.(?:ogg|wav)")
    }
}
