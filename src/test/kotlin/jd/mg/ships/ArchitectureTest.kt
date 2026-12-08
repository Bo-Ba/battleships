package jd.mg.ships

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArchitectureTest {
    private val sourceRoot = File("src/main/kotlin/jd/mg/ships")
    private val tooNewForOldCompilers = listOf(
        "sealed interface", "fun interface", "value class", "data object", "..<", "buildList", "kotlin.time", "@OptIn",
        ".entries", ".max()", ".min()", ".maxBy {", ".maxBy(", ".minBy {", ".minBy(",
    )

    @Test
    fun `guard reads the main sources`() {
        listOf("bot", "game", "log").forEach { packageDir ->
            // when
            val sources = sources(packageDir)

            // then
            assertTrue(sources.isNotEmpty(), "no sources found under $sourceRoot/$packageDir")
        }
    }

    @Test
    fun `bot imports only the contract and the Kotlin standard library`() {
        // when
        val outside = importLines("bot").filterNot { line ->
            line.startsWith("import jd.mg.ships.tournament.api.") || line.startsWith("import kotlin.")
        }

        // then
        assertEquals(emptyList(), outside)
    }

    @Test
    fun `bot names no Java or local engine types`() {
        // when
        val violations = linesContaining("bot", listOf("java.", "javax.", "jd.mg.ships.game", "jd.mg.ships.log"))

        // then
        assertEquals(emptyList(), violations)
    }

    @Test
    fun `bot uses no language feature that an old Kotlin compiler rejects`() {
        // when
        val violations = linesContaining("bot", tooNewForOldCompilers)

        // then
        assertEquals(emptyList(), violations)
    }

    @Test
    fun `engine depends on neither the bot nor the log`() {
        // when
        val violations = linesContaining("game", listOf("jd.mg.ships.bot", "jd.mg.ships.log"))

        // then
        assertEquals(emptyList(), violations)
    }

    @Test
    fun `log does not depend on the bot`() {
        // when
        val violations = linesContaining("log", listOf("jd.mg.ships.bot"))

        // then
        assertEquals(emptyList(), violations)
    }

    private fun sources(packageDir: String): List<File> =
        File(sourceRoot, packageDir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun importLines(packageDir: String): List<String> =
        sources(packageDir).flatMap { file -> file.readLines().map { it.trim() }.filter { it.startsWith("import ") } }

    private fun linesContaining(packageDir: String, forbidden: List<String>): List<String> =
        sources(packageDir).flatMap { file ->
            file.readLines()
                .filter { line -> forbidden.any { line.contains(it) } }
                .map { "${file.name}: ${it.trim()}" }
        }
}
