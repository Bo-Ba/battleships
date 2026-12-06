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
    ): PlacementViolation? {
        if (ship.size !in remainingSizes) return PlacementViolation.SIZE_NOT_AVAILABLE
        val candidate = Ship(ship)
        val accepted = acceptedShips.map { Ship(it) }
        return when {
            !candidate.fitsOnBoard() -> PlacementViolation.OUT_OF_BOUNDS
            accepted.any { it.overlaps(candidate) } -> PlacementViolation.OVERLAP
            accepted.any { it.sharesEdgeWith(candidate) } -> PlacementViolation.SHARED_EDGE
            else -> null
        }
    }
}

private fun Ship.fitsOnBoard(): Boolean = cells.all { it.isOnBoard() }

private fun Ship.overlaps(other: Ship): Boolean = cells.any { it in other.cells }

private fun Ship.sharesEdgeWith(other: Ship): Boolean =
    cells.any { cell -> cell.edgeNeighbours().any { it in other.cells } }

private fun Position.edgeNeighbours(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1))
