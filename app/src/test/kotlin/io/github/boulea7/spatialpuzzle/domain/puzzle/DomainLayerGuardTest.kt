package io.github.boulea7.spatialpuzzle.domain.puzzle

import java.io.File
import java.io.FileFilter
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 领域层隔离守卫（WP2 验收硬性项）：`domain/puzzle` 是纯 Kotlin 核心，
 * 只允许 `kotlin.math` / `java.util` / `java.lang.System` 等 JVM 基础依赖，
 * 任何 `import android.*`（或 androidx）都会让核心无法在纯 JVM 单测中运行，
 * 也违反 SPEC 的分层约束。
 *
 * 路径解析兼容三种工作目录：Gradle 测试 JVM 默认工作目录是模块目录 `app/`，
 * 从仓库根直接跑 JUnit 时是仓库根，IDE 运行时可能是 `app/` 或仓库根。
 */
class DomainLayerGuardTest {

    @Test
    fun domainPackageHasNoAndroidImportsAndContainsCoreFiles() {
        val candidates = listOf(
            File("src/main/kotlin/io/github/boulea7/spatialpuzzle/domain/puzzle"),
            File("../app/src/main/kotlin/io/github/boulea7/spatialpuzzle/domain/puzzle"),
            File(System.getProperty("user.dir"), "app/src/main/kotlin/io/github/boulea7/spatialpuzzle/domain/puzzle"),
            File(System.getProperty("user.dir"), "src/main/kotlin/io/github/boulea7/spatialpuzzle/domain/puzzle"),
        )
        val dir: File = candidates.firstOrNull { it.isDirectory }
            ?: throw AssertionError(
                "domain/puzzle source dir not found; searched: " +
                    candidates.joinToString { it.absolutePath } +
                    " user.dir=${System.getProperty("user.dir")}",
            )

        val ktFiles: List<File> = dir.listFiles(
            FileFilter { f -> f.isFile && f.extension == "kt" },
        )?.toList() ?: emptyList()
        assertTrue("domain/puzzle must contain at least 6 Kotlin files, found ${ktFiles.size}", ktFiles.size >= 6)

        val required = setOf(
            "PuzzleModels.kt",
            "PuzzleTuning.kt",
            "PuzzleClock.kt",
            "SnapMath.kt",
            "PuzzleIntent.kt",
            "PuzzleEvent.kt",
            "PuzzleEngine.kt",
        )
        val present = ktFiles.map { it.name }.toSet()
        val missing = required - present
        assertTrue("missing core domain files: $missing (present=$present)", missing.isEmpty())

        val androidImport = Regex("^\\s*import\\s+(android|androidx)\\.")
        val violations = mutableListOf<String>()
        for (file in ktFiles) {
            file.useLines { lines ->
                lines.forEachIndexed { index, line ->
                    if (androidImport.containsMatchIn(line)) {
                        violations += "${file.name}:${index + 1}: $line"
                    }
                }
            }
        }
        assertTrue(
            "domain layer must be Android-free, but found Android imports:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }
}
