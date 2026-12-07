package jd.mg.ships.game

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

private val ALL_POSITIONS: List<Position> =
    (0 until GameRules.BOARD_SIZE).flatMap { y -> (0 until GameRules.BOARD_SIZE).map { x -> Position(x, y) } }

internal class Board(fleet: List<ShipPlacement>) {
    private val ships = fleet.map { Ship(it) }
    private val shotPositions = mutableSetOf<Position>()

    val allSunk: Boolean
        get() = ships.all { it.isSunk() }

    fun availablePositions(): List<Position> = ALL_POSITIONS.filterNot { it in shotPositions }

    fun shoot(position: Position): Shot? {
        if (!position.isOnBoard() || position in shotPositions) return null
        shotPositions += position
        val ship = ships.find { position in it.cells } ?: return Shot(position, ShotResult.MISS)
        return if (ship.isSunk()) Shot(position, ShotResult.SUNK, ship.placement) else Shot(position, ShotResult.HIT)
    }

    private fun Ship.isSunk(): Boolean = shotPositions.containsAll(cells)
}
