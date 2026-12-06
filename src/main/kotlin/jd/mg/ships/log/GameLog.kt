package jd.mg.ships.log

import jd.mg.ships.game.MatchEvent
import jd.mg.ships.game.MatchListener
import jd.mg.ships.game.Player
import jd.mg.ships.tournament.api.ShipPlacement
import java.time.Clock
import java.time.LocalTime

internal class GameLog(private val clock: Clock, private val output: Appendable) : MatchListener {
    private val enemyShips = mutableListOf<ShipPlacement>()
    private var totalShots = 0
    private var enemyTotalShots = 0

    override fun onEvent(event: MatchEvent) {
        when (event) {
            is MatchEvent.ShipPlaced -> onShipPlaced(event)
            is MatchEvent.ShotFired -> onShotFired(event)
            is MatchEvent.MatchEnded -> onMatchEnded(event)
        }
    }

    private fun onShipPlaced(placed: MatchEvent.ShipPlaced) {
        when (placed.player) {
            Player.ONE -> write(LogLine.formatPlaceShip(readClock(), placed.ship))
            Player.TWO -> enemyShips += placed.ship
        }
    }

    private fun onShotFired(fired: MatchEvent.ShotFired) {
        when (fired.player) {
            Player.ONE -> {
                totalShots++
                write(LogLine.formatShot(readClock(), fired.shot))
            }

            Player.TWO -> {
                enemyTotalShots++
                write(LogLine.formatEnemyShot(readClock(), fired.shot))
            }
        }
    }

    private fun onMatchEnded(ended: MatchEvent.MatchEnded) {
        write(LogLine.formatGameOver(readClock(), ended.winner, totalShots, enemyTotalShots))
        enemyShips.forEach { write(LogLine.formatEnemyShip(readClock(), it)) }
    }

    private fun readClock(): LocalTime = LocalTime.now(clock)

    private fun write(line: String) {
        output.append(line).append("\n")
    }
}
