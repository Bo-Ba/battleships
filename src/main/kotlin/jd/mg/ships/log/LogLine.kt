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

    fun formatPlaceShip(time: LocalTime, ship: ShipPlacement): String =
        formatLine(time, "place-ship", describeShip(ship))

    fun formatShot(time: LocalTime, shot: Shot): String = formatLine(time, "shot", describeShot(shot))

    fun formatEnemyShot(time: LocalTime, shot: Shot): String = formatLine(time, "enemy-shot", describeShot(shot))

    fun formatGameOver(time: LocalTime, winner: Player, totalShots: Int, enemyTotalShots: Int): String =
        formatLine(
            time,
            "game-over",
            "result=${describeOutcome(winner)} total-shots=$totalShots enemy-total-shots=$enemyTotalShots",
        )

    fun formatEnemyShip(time: LocalTime, ship: ShipPlacement): String =
        formatLine(time, "enemy-ship", describeShip(ship))

    private fun formatLine(time: LocalTime, type: String, details: String): String =
        "${timeFormat.format(time)} $type: $details"

    private fun describeShip(ship: ShipPlacement): String =
        "size=${ship.size} pos=${describePosition(ship.position)} dir=${describeDirection(ship.direction)}"

    private fun describeShot(shot: Shot): String =
        "pos=${describePosition(shot.position)} result=${describeResult(shot)}"

    private fun describePosition(position: Position): String = "(${position.x},${position.y})"

    private fun describeDirection(direction: Direction): String = when (direction) {
        Direction.HORIZONTAL -> "horizontal"
        Direction.VERTICAL -> "vertical"
    }

    private fun describeResult(shot: Shot): String = when (shot.result) {
        ShotResult.MISS -> "miss"
        ShotResult.HIT -> "hit"
        ShotResult.SUNK -> "sunk ship-size=${requireSunkShip(shot).size}"
    }

    private fun requireSunkShip(shot: Shot): ShipPlacement =
        requireNotNull(shot.sunkShip) { "Sunk shot at ${shot.position} carries no sunk ship" }

    private fun describeOutcome(winner: Player): String = when (winner) {
        Player.ONE -> "win"
        Player.TWO -> "loss"
    }
}
