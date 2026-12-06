package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {
    private val destroyer = ShipPlacement(2, Position(0, 0), HORIZONTAL)
    private val cruiser = ShipPlacement(3, Position(4, 4), VERTICAL)
    private val allPositionsRowByRow = (0 until 10).flatMap { y -> (0 until 10).map { x -> Position(x, y) } }

    @Test
    fun `a shot at water is a miss`() {
        val board = Board(listOf(destroyer))

        assertEquals(Shot(Position(5, 5), ShotResult.MISS), board.shoot(Position(5, 5)))
    }

    @Test
    fun `a shot at a ship that still floats is a hit`() {
        val board = Board(listOf(destroyer))

        assertEquals(Shot(Position(1, 0), ShotResult.HIT), board.shoot(Position(1, 0)))
    }

    @Test
    fun `the shot at the last intact cell of a ship sinks it and reveals the ship`() {
        val board = Board(listOf(cruiser))

        assertEquals(Shot(Position(4, 6), ShotResult.HIT), board.shoot(Position(4, 6)))
        assertEquals(Shot(Position(4, 4), ShotResult.HIT), board.shoot(Position(4, 4)))
        assertEquals(Shot(Position(4, 5), ShotResult.SUNK, cruiser), board.shoot(Position(4, 5)))
    }

    @Test
    fun `a repeated shot is rejected`() {
        val board = Board(listOf(destroyer))
        board.shoot(Position(5, 5))
        board.shoot(Position(0, 0))

        assertNull(board.shoot(Position(5, 5)))
        assertNull(board.shoot(Position(0, 0)))
    }

    @Test
    fun `a shot outside the board is rejected`() {
        val board = Board(listOf(destroyer))

        assertNull(board.shoot(Position(10, 0)))
        assertNull(board.shoot(Position(0, 10)))
        assertNull(board.shoot(Position(-1, 0)))
        assertNull(board.shoot(Position(0, -1)))
    }

    @Test
    fun `all positions are available row by row before the first shot`() {
        assertEquals(allPositionsRowByRow, Board(listOf(destroyer)).availablePositions())
    }

    @Test
    fun `every valid shot makes its position unavailable`() {
        val board = Board(listOf(destroyer))

        board.shoot(Position(3, 0))
        assertEquals(allPositionsRowByRow - Position(3, 0), board.availablePositions())

        board.shoot(Position(0, 0))
        assertEquals(allPositionsRowByRow - Position(3, 0) - Position(0, 0), board.availablePositions())
    }

    @Test
    fun `a rejected shot leaves the available positions unchanged`() {
        val board = Board(listOf(destroyer))
        board.shoot(Position(3, 0))

        board.shoot(Position(3, 0))
        board.shoot(Position(10, 10))

        assertEquals(99, board.availablePositions().size)
    }

    @Test
    fun `the fleet is all sunk only after its last ship sinks`() {
        val board = Board(listOf(destroyer, cruiser))
        assertFalse(board.allSunk)

        board.shoot(Position(0, 0))
        board.shoot(Position(1, 0))
        assertFalse(board.allSunk)

        board.shoot(Position(4, 4))
        board.shoot(Position(4, 5))
        assertFalse(board.allSunk)

        board.shoot(Position(4, 6))
        assertTrue(board.allSunk)
    }
}
