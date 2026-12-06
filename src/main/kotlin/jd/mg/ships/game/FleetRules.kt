package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement

internal enum class PlacementViolation { OUT_OF_BOUNDS, OVERLAP, SHARED_EDGE, SIZE_NOT_AVAILABLE }

internal sealed interface PlacementVerdict {
    data object Accepted : PlacementVerdict
    data class Rejected(val violation: PlacementViolation) : PlacementVerdict
}

internal object FleetRules {
    val SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    fun judge(
        ship: ShipPlacement,
        acceptedShips: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): PlacementVerdict {
        if (ship.size !in remainingSizes) return PlacementVerdict.Rejected(PlacementViolation.SIZE_NOT_AVAILABLE)
        val candidate = Ship(ship)
        val accepted = acceptedShips.map { Ship(it) }
        return when {
            !candidate.fitsOnBoard() -> PlacementVerdict.Rejected(PlacementViolation.OUT_OF_BOUNDS)
            accepted.any { it.overlaps(candidate) } -> PlacementVerdict.Rejected(PlacementViolation.OVERLAP)
            accepted.any { it.sharesEdgeWith(candidate) } -> PlacementVerdict.Rejected(PlacementViolation.SHARED_EDGE)
            else -> PlacementVerdict.Accepted
        }
    }
}
