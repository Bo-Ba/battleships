package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

internal const val BOARD_SIZE = 10

internal fun Position.isOnBoard(): Boolean = x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE

internal fun ShipPlacement.cells(): List<Position> =
    (0 until size).map { offset ->
        when (direction) {
            Direction.HORIZONTAL -> Position(position.x + offset, position.y)
            Direction.VERTICAL -> Position(position.x, position.y + offset)
        }
    }
