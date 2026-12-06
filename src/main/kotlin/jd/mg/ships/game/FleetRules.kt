package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

internal enum class PlacementViolation { OUT_OF_BOUNDS, OVERLAP, SHARED_EDGE, SIZE_NOT_AVAILABLE }

internal object FleetRules {
    val SHIP_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    fun violationOf(
        ship: ShipPlacement,
        acceptedShips: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): PlacementViolation? =
        when {
            ship.size !in remainingSizes -> PlacementViolation.SIZE_NOT_AVAILABLE
            !ship.fitsOnBoard() -> PlacementViolation.OUT_OF_BOUNDS
            acceptedShips.any { it.overlaps(ship) } -> PlacementViolation.OVERLAP
            acceptedShips.any { it.sharesEdgeWith(ship) } -> PlacementViolation.SHARED_EDGE
            else -> null
        }
}

private fun ShipPlacement.fitsOnBoard(): Boolean = cells().all { it.isOnBoard() }

private fun ShipPlacement.overlaps(other: ShipPlacement): Boolean = cells().any { it in other.cells() }

private fun ShipPlacement.sharesEdgeWith(other: ShipPlacement): Boolean =
    cells().any { cell -> cell.edgeNeighbours().any { it in other.cells() } }

private fun Position.edgeNeighbours(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1))
