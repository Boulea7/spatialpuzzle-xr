package io.github.boulea7.spatialpuzzle.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * 打包图库资产一致性测试（WP5 验收，对应 SPEC §11.1 GalleryManifestTest）：
 * - gallery.json 的 14 条与 `app/src/main/assets/gallery/` 下文件一一对应；
 * - 每个文件头解析出的尺寸 ≥ 1024（构建产物契约为精确 1536×1536）；
 * - 单文件 < 2 MiB（APK 体积/内存预算）；
 * - ASSET_CREDITS.md 逐 id 登记。
 *
 * 尺寸解析只用 JDK（RandomAccessFile + JPEG SOF 标记 / PNG IHDR），
 * 与 `tools/build_gallery.py --check` 的 stdlib 解析同口径，不依赖 Android
 * Bitmap（纯 JVM 单测的 android.jar 是 stub）。
 */
class GalleryManifestTest {

    private val manifest = GalleryManifestParser.parse(
        GalleryAssetPaths.galleryJson().readText(Charsets.UTF_8),
    )
    private val galleryDir = GalleryAssetPaths.galleryDir()
    private val credits = GalleryAssetPaths.assetCredits().readText(Charsets.UTF_8)

    @Test
    fun fourteenEntriesMatchFilesOneToOne() {
        assertEquals(14, manifest.images.size)
        val listedFiles = manifest.images.map { it.file }.toSet()
        manifest.images.forEach { image ->
            val file = File(galleryDir, image.file)
            assertTrue("asset file missing for ${image.id}: ${file.path}", file.exists())
        }
        // 目录里的 14 张 <id>.jpg 与清单一一对应（gallery.json 本身不计）。
        val jpgs = galleryDir.listFiles { f -> f.isFile && f.extension.equals("jpg", ignoreCase = true) }
            ?.map { it.name }?.toSet() ?: emptySet()
        assertEquals("packaged jpg set must equal manifest file set", listedFiles, jpgs)
    }

    @Test
    fun everyImageHeaderDimensionsAtLeast1024AndExactly1536() {
        manifest.images.forEach { image ->
            val file = File(galleryDir, image.file)
            val (width, height) = readImageDimensions(file)
            assertTrue(
                "${image.id} width $width must be >= 1024",
                width >= 1024,
            )
            assertTrue(
                "${image.id} height $height must be >= 1024",
                height >= 1024,
            )
            // build_gallery.py 的硬契约：全部归一到 1536×1536。
            assertEquals("${image.id} width", 1536, width)
            assertEquals("${image.id} height", 1536, height)
        }
    }

    @Test
    fun everyImageUnderTwoMegabytes() {
        manifest.images.forEach { image ->
            val file = File(galleryDir, image.file)
            assertTrue(
                "${image.id} is ${file.length()} bytes, must be < 2 MiB",
                file.length() < 2L * 1024 * 1024,
            )
        }
    }

    @Test
    fun totalPictureAssetsStayUnderEightMebibytes() {
        // APK size budget for the whole bundled picture library (store review
        // requirement: JPEG/WebP total picture assets <= 8 MiB).
        val total = manifest.images.sumOf { image -> File(galleryDir, image.file).length() }
        assertTrue("gallery total $total bytes must be <= 8 MiB", total <= 8L * 1024 * 1024)
    }

    @Test
    fun allPackagedPicturesAreOriginalMitScenes() {
        manifest.images.forEach { image ->
            assertEquals("${image.id} must be the project's own MIT scene", "MIT", image.license)
            assertTrue("${image.id} source must name the committed generator",
                image.source.contains("tools/gen_puzzle_art.py"))
        }
    }

    @Test
    fun assetCreditsRegistersEveryId() {
        assertTrue("ASSET_CREDITS.md must exist and be non-blank", credits.isNotBlank())
        manifest.images.forEach { image ->
            assertTrue(
                "ASSET_CREDITS.md missing registration for ${image.id}",
                credits.contains(image.id),
            )
        }
        // 台账必须包含许可与修改说明关键词（WP5 交付契约）。
        assertTrue(credits.contains("CC0-1.0"))
        assertTrue(credits.contains("MIT"))
        assertTrue(credits.contains("2026-12-04"))
        assertTrue(credits.contains("中心裁剪"))
        assertTrue(credits.contains("build_gallery.py"))
        assertTrue(credits.contains("gen_puzzle_art.py"))
    }

    @Test
    fun creditLedgerPreservesRetiredCc0SourceProvenance() {
        // The first build shipped 10 CC0 textures that were replaced by the 14
        // original scenes; the ledger keeps their source URLs for provenance.
        assertTrue(credits.contains("ambientcg.com"))
        assertTrue(credits.contains("kenney.nl/assets/skyboxes-space"))
    }

    // ------------------------------------------------------------- header parser

    /** 解析 JPEG（SOF0..SOF15）或 PNG（IHDR）尺寸。 */
    private fun readImageDimensions(file: File): Pair<Int, Int> {
        RandomAccessFile(file, "r").use { raf ->
            val signature = ByteArray(8)
            raf.readFully(signature)
            if (signature.contentEquals(PNG_SIGNATURE)) {
                raf.seek(16) // 8 signature + 4 IHDR length + 4 "IHDR"
                val width = raf.readInt()
                val height = raf.readInt()
                return width to height
            }
            if (signature[0] == 0xFF.toByte() && signature[1] == 0xD8.toByte()) {
                return readJpegDimensions(raf)
            }
            throw AssertionError("${file.name}: unsupported image header")
        }
    }

    private fun readJpegDimensions(raf: RandomAccessFile): Pair<Int, Int> {
        raf.seek(2) // 跳过 SOI（FF D8）
        while (true) {
            // 定位下一个 0xFF 标记前缀（跳过填充 0xFF）。
            var byte = raf.read()
            while (byte != -1 && byte != 0xFF) byte = raf.read()
            while (byte == 0xFF) byte = raf.read()
            if (byte == -1) throw AssertionError("truncated JPEG markers")
            val marker = byte
            // 无长度段的独立标记。
            if (marker == 0xD8 || marker == 0xD9 || marker in 0xD0..0xD7) continue
            val segmentLength = raf.readUnsignedShort()
            if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
                raf.read() // precision
                val height = raf.readUnsignedShort()
                val width = raf.readUnsignedShort()
                return width to height
            }
            if (segmentLength < 2) throw AssertionError("bad JPEG segment length $segmentLength")
            raf.seek(raf.filePointer + (segmentLength - 2))
        }
    }

    private companion object {
        val PNG_SIGNATURE: ByteArray =
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    }
}
