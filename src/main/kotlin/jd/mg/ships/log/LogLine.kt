package jd.mg.ships.log

import jd.mg.ships.game.Player
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object LogLine {
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.ROOT)

    fun placeShip(time: LocalTime, ship: ShipPlacement): String = line(time, "place-ship", shipText(ship))

    fun shot(time: LocalTime, shot: Shot): String = line(time, "shot", shotText(shot))

    fun enemyShot(time: LocalTime, shot: Shot): String = line(time, "enemy-shot", shotText(shot))

    fun gameOver(time: LocalTime, winner: Player, totalShots: Int, enemyTotalShots: Int): String =
        line(
            time,
            "game-over",
            "result=${outcomeText(winner)} total-shots=$totalShots enemy-total-shots=$enemyTotalShots",
        )

    fun enemyShip(time: LocalTime, ship: ShipPlacement): String = line(time, "enemy-ship", shipText(ship))

    private fun line(time: LocalTime, type: String, details: String): String =
        "${timeFormat.format(time)} $type: $details"

    private fun shipText(ship: ShipPlacement): String =
        "size=${ship.size} pos=${positionText(ship.position)} dir=${directionText(ship.direction)}"

    private fun shotText(shot: Shot): String = "pos=${positionText(shot.position)} result=${resultText(shot)}"

    private fun positionText(position: Position): String = "(${position.x},${position.y})"

    private fun directionText(direction: Direction): String = when (direction) {
        Direction.HORIZONTAL -> "horizontal"
        Direction.VERTICAL -> "vertical"
    }

    private fun resultText(shot: Shot): String = when (shot.result) {
        ShotResult.MISS -> "miss"
        ShotResult.HIT -> "hit"
        ShotResult.SUNK -> "sunk ship-size=${sunkShipSize(shot)}"
    }

    private fun sunkShipSize(shot: Shot): Int {
        val sunkShip = requireNotNull(shot.sunkShip) { "Sunk shot at ${shot.position} carries no sunk ship" }
        return sunkShip.size
    }

    private fun outcomeText(winner: Player): String = when (winner) {
        Player.ONE -> "win"
        Player.TWO -> "loss"
    }
}
