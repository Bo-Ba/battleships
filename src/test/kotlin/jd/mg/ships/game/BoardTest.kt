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

    @Test
    fun `a shot at water is a miss`() {
        // given
        val board = Board(listOf(destroyer))

        // when
        val shot = board.shoot(Position(5, 5))

        // then
        assertEquals(Shot(Position(5, 5), ShotResult.MISS), shot)
    }

    @Test
    fun `a shot at a ship that still floats is a hit`() {
        // given
        val board = Board(listOf(destroyer))

        // when
        val shot = board.shoot(Position(1, 0))

        // then
        assertEquals(Shot(Position(1, 0), ShotResult.HIT), shot)
    }

    @Test
    fun `the shot at the last intact cell of a ship sinks it and reveals the ship`() {
        // given
        val board = Board(listOf(cruiser))

        // when
        val firstHit = board.shoot(Position(4, 6))
        val secondHit = board.shoot(Position(4, 4))
        val lastHit = board.shoot(Position(4, 5))

        // then
        assertEquals(Shot(Position(4, 6), ShotResult.HIT), firstHit)
        assertEquals(Shot(Position(4, 4), ShotResult.HIT), secondHit)
        assertEquals(Shot(Position(4, 5), ShotResult.SUNK, cruiser), lastHit)
    }

    @Test
    fun `a repeated shot is rejected`() {
        // given
        val board = Board(listOf(destroyer))
        board.shoot(Position(5, 5))
        board.shoot(Position(0, 0))

        // when
        val repeatedMiss = board.shoot(Position(5, 5))
        val repeatedHit = board.shoot(Position(0, 0))

        // then
        assertNull(repeatedMiss)
        assertNull(repeatedHit)
    }

    @Test
    fun `a shot outside the board is rejected`() {
        // given
        val board = Board(listOf(destroyer))

        // when
        val pastTheRightEdge = board.shoot(Position(10, 0))
        val pastTheBottomEdge = board.shoot(Position(0, 10))
        val pastTheLeftEdge = board.shoot(Position(-1, 0))
        val pastTheTopEdge = board.shoot(Position(0, -1))

        // then
        assertNull(pastTheRightEdge)
        assertNull(pastTheBottomEdge)
        assertNull(pastTheLeftEdge)
        assertNull(pastTheTopEdge)
    }

    @Test
    fun `all positions are available row by row before the first shot`() {
        // given
        val board = Board(listOf(destroyer))

        // when
        val available = board.availablePositions()

        // then
        assertEquals(ALL_POSITIONS_ROW_BY_ROW, available)
    }

    @Test
    fun `every valid shot makes its position unavailable`() {
        // given
        val board = Board(listOf(destroyer))

        // when
        board.shoot(Position(3, 0))
        val afterTheFirstShot = board.availablePositions()
        board.shoot(Position(0, 0))
        val afterTheSecondShot = board.availablePositions()

        // then
        assertEquals(ALL_POSITIONS_ROW_BY_ROW - Position(3, 0), afterTheFirstShot)
        assertEquals(ALL_POSITIONS_ROW_BY_ROW - Position(3, 0) - Position(0, 0), afterTheSecondShot)
    }

    @Test
    fun `a rejected shot leaves the available positions unchanged`() {
        // given
        val board = Board(listOf(destroyer))
        board.shoot(Position(3, 0))

        // when
        board.shoot(Position(3, 0))
        board.shoot(Position(10, 10))

        // then
        assertEquals(99, board.availablePositions().size)
    }

    @Test
    fun `the fleet is all sunk only after its last ship sinks`() {
        // given
        val board = Board(listOf(destroyer, cruiser))
        val beforeAnyShot = board.allSunk

        // when
        board.shoot(Position(0, 0))
        board.shoot(Position(1, 0))
        val afterTheDestroyerSinks = board.allSunk
        board.shoot(Position(4, 4))
        board.shoot(Position(4, 5))
        val withOneCruiserCellLeft = board.allSunk
        board.shoot(Position(4, 6))
        val afterTheCruiserSinks = board.allSunk

        // then
        assertFalse(beforeAnyShot)
        assertFalse(afterTheDestroyerSinks)
        assertFalse(withOneCruiserCellLeft)
        assertTrue(afterTheCruiserSinks)
    }
}
