package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

internal enum class Player {
    ONE,
    TWO,
    ;

    val opponent: Player
        get() = when (this) {
            ONE -> TWO
            TWO -> ONE
        }
}

internal enum class EndReason { ALL_SHIPS_SUNK, INVALID_MOVES, TIME_LIMIT, BOT_FAILURE }

internal sealed interface MatchEvent {
    data class ShipPlaced(val player: Player, val ship: ShipPlacement) : MatchEvent
    data class ShotFired(val player: Player, val shot: Shot) : MatchEvent
    data class MatchEnded(val winner: Player, val reason: EndReason) : MatchEvent
}

internal fun interface MatchListener {
    fun onEvent(event: MatchEvent)
}
