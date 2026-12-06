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
            assertTrue(sources(packageDir).isNotEmpty(), "no sources found under $sourceRoot/$packageDir")
        }
    }

    @Test
    fun `bot imports only the contract and the Kotlin standard library`() {
        val outside = importLines("bot").filterNot { line ->
            line.startsWith("import jd.mg.ships.tournament.api.") || line.startsWith("import kotlin.")
        }

        assertEquals(emptyList(), outside)
    }

    @Test
    fun `bot names no Java or local engine types`() {
        assertEquals(emptyList(), linesContaining("bot", listOf("java.", "javax.", "jd.mg.ships.game", "jd.mg.ships.log")))
    }

    @Test
    fun `bot uses no language feature that an old Kotlin compiler rejects`() {
        assertEquals(emptyList(), linesContaining("bot", tooNewForOldCompilers))
    }

    @Test
    fun `engine depends on neither the bot nor the log`() {
        assertEquals(emptyList(), linesContaining("game", listOf("jd.mg.ships.bot", "jd.mg.ships.log")))
    }

    @Test
    fun `log does not depend on the bot`() {
        assertEquals(emptyList(), linesContaining("log", listOf("jd.mg.ships.bot")))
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
