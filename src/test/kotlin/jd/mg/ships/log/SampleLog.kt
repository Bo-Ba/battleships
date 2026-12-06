package jd.mg.ships.log

import jd.mg.ships.game.EndReason
import jd.mg.ships.game.MatchEvent
import jd.mg.ships.game.Player
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.io.File

internal object SampleLog {
    private val linePattern = Regex("""\d{2}:\d{2}:\d{2}\.\d{3} ([a-z-]+): (.+)""")

    val text: String = File("docs/games_log.log").readText()

    private val entries: List<Entry> = text.lines().filter(String::isNotEmpty).map(::parseEntry)

    val playerOneFleet: List<ShipPlacement> = entries.filter { it.type == "place-ship" }.map(::shipOf)

    val playerTwoFleet: List<ShipPlacement> = entries.filter { it.type == "enemy-ship" }.map(::shipOf)

    val shots: List<MatchEvent.ShotFired> =
        entries.filter { it.type == "shot" || it.type == "enemy-shot" }.map(::shotFiredOf)

    val winner: Player = winnerOf(entries.single { it.type == "game-over" })

    val events: List<MatchEvent> =
        playerOneFleet.map { MatchEvent.ShipPlaced(Player.ONE, it) } +
            playerTwoFleet.map { MatchEvent.ShipPlaced(Player.TWO, it) } +
            shots +
            MatchEvent.MatchEnded(winner, EndReason.ALL_SHIPS_SUNK)

    private class Entry(val type: String, private val fields: Map<String, String>) {
        operator fun get(key: String): String = requireNotNull(fields[key]) { "Sample $type line has no $key" }
    }

    private fun parseEntry(line: String): Entry {
        val match = requireNotNull(linePattern.matchEntire(line)) { "Unexpected sample line: $line" }
        val (type, details) = match.destructured
        val fields = details.split(" ").associate { it.substringBefore("=") to it.substringAfter("=") }
        return Entry(type, fields)
    }

    private fun shipOf(entry: Entry): ShipPlacement =
        ShipPlacement(entry["size"].toInt(), positionOf(entry["pos"]), Direction.valueOf(entry["dir"].uppercase()))

    private fun shotFiredOf(entry: Entry): MatchEvent.ShotFired {
        val shooter = shooterOf(entry)
        val position = positionOf(entry["pos"])
        val result = ShotResult.valueOf(entry["result"].uppercase())
        val sunkShip = when (result) {
            ShotResult.MISS, ShotResult.HIT -> null
            ShotResult.SUNK -> targetFleetOf(shooter).single { position in cellsOf(it) }
        }
        return MatchEvent.ShotFired(shooter, Shot(position, result, sunkShip))
    }

    private fun shooterOf(entry: Entry): Player = when (entry.type) {
        "shot" -> Player.ONE
        "enemy-shot" -> Player.TWO
        else -> error("Sample ${entry.type} line is not a shot")
    }

    private fun targetFleetOf(shooter: Player): List<ShipPlacement> = when (shooter) {
        Player.ONE -> playerTwoFleet
        Player.TWO -> playerOneFleet
    }

    private fun winnerOf(gameOver: Entry): Player = when (val result = gameOver["result"]) {
        "win" -> Player.ONE
        "loss" -> Player.TWO
        else -> error("Unexpected game-over result: $result")
    }

    private fun positionOf(text: String): Position {
        val (x, y) = text.removeSurrounding("(", ")").split(",").map(String::toInt)
        return Position(x, y)
    }

    private fun cellsOf(ship: ShipPlacement): List<Position> = (0 until ship.size).map { offset ->
        when (ship.direction) {
            Direction.HORIZONTAL -> Position(ship.position.x + offset, ship.position.y)
            Direction.VERTICAL -> Position(ship.position.x, ship.position.y + offset)
        }
    }
}
