package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.io.File

internal object ShootingSampleLog {
    private val lines = File("docs/games_log.log").readLines()
    private val shipPattern = Regex("""place-ship: size=(\d+) pos=\((\d+),(\d+)\) dir=(\w+)""")
    private val enemyShotPattern = Regex("""enemy-shot: pos=\((\d+),(\d+)\) result=(miss|hit|sunk)""")

    fun playerTwoShots(count: Int): List<Shot> {
        val playerOneFleet = lines.mapNotNull { shipPattern.find(it) }.map { shipOf(it) }
        return lines.mapNotNull { enemyShotPattern.find(it) }.take(count).map { shotOf(it, playerOneFleet) }
    }

    private fun shipOf(match: MatchResult): ShipPlacement {
        val (size, x, y, direction) = match.destructured
        return ShipPlacement(size.toInt(), Position(x.toInt(), y.toInt()), Direction.valueOf(direction.uppercase()))
    }

    private fun shotOf(match: MatchResult, playerOneFleet: List<ShipPlacement>): Shot {
        val (x, y, result) = match.destructured
        val position = Position(x.toInt(), y.toInt())
        return when (result) {
            "miss" -> Shot(position, ShotResult.MISS)
            "hit" -> Shot(position, ShotResult.HIT)
            else -> {
                val sunkShip = playerOneFleet.single { position.toCell() in Placement(it).cellSet }
                Shot(position, ShotResult.SUNK, sunkShip)
            }
        }
    }
}
