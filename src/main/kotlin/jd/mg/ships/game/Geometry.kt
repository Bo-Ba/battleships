package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

internal const val BOARD_SIZE = 10

internal fun Position.isOnBoard(): Boolean = x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE

private val Position.positionsSharingAnEdge: List<Position>
    get() = listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1))

internal class Ship(val placement: ShipPlacement) {
    val cells: Set<Position> =
        (0 until placement.size).map { offset ->
            when (placement.direction) {
                Direction.HORIZONTAL -> Position(placement.position.x + offset, placement.position.y)
                Direction.VERTICAL -> Position(placement.position.x, placement.position.y + offset)
            }
        }.toSet()

    fun fitsOnBoard(): Boolean = cells.all { it.isOnBoard() }

    fun overlaps(other: Ship): Boolean = cells.any { it in other.cells }

    fun sharesEdgeWith(other: Ship): Boolean =
        cells.any { cell -> cell.positionsSharingAnEdge.any { it in other.cells } }
}
