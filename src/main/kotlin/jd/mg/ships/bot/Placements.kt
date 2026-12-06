package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

internal val FLEET_SHIP_SIZES = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

internal class Placement(val ship: ShipPlacement) {
    init {
        require(ship.fitsOnBoard()) { "Ship $ship does not fit on the board" }
    }

    val cells: IntArray = ship.positions().map { it.toCell() }.toIntArray()
    val cellSet: CellSet = CellSet.of(*cells)
    val halo: CellSet = cellSetOf(ship.positions().flatMap { it.edgeNeighbours() }) - cellSet
}

internal object PlacementCatalog {
    private val bySize: Map<Int, List<Placement>> =
        FLEET_SHIP_SIZES.distinct().associateWith { placementsOfSize(it) }

    fun forSize(size: Int): List<Placement> =
        requireNotNull(bySize[size]) { "The fleet has no ship of size $size" }

    private fun placementsOfSize(size: Int): List<Placement> =
        Direction.values().flatMap { direction ->
            (0 until BOARD_SIZE).flatMap { y ->
                (0 until BOARD_SIZE).map { x -> ShipPlacement(size, Position(x, y), direction) }
            }
        }
            .filter { it.fitsOnBoard() }
            .map { Placement(it) }
}

private fun ShipPlacement.positions(): List<Position> =
    (0 until size).map { offset ->
        when (direction) {
            Direction.HORIZONTAL -> Position(position.x + offset, position.y)
            Direction.VERTICAL -> Position(position.x, position.y + offset)
        }
    }

private fun ShipPlacement.fitsOnBoard(): Boolean = positions().all { it.isOnBoard() }

private fun Position.isOnBoard(): Boolean = x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE

private fun Position.edgeNeighbours(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1))

private fun cellSetOf(positions: List<Position>): CellSet =
    positions.filter { it.isOnBoard() }.fold(CellSet.EMPTY) { set, position -> set + position.toCell() }
