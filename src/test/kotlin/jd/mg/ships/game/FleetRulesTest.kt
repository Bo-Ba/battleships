package jd.mg.ships.game

import jd.mg.ships.game.PlacementVerdict.Accepted
import jd.mg.ships.game.PlacementVerdict.Rejected
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

class FleetRulesTest {
    private val fullFleetSizes = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    @Test
    fun `a ship inside the board is valid`() {
        // when
        val verdict = verdictOnEmptyBoard(ShipPlacement(3, Position(4, 4), HORIZONTAL))

        // then
        assertEquals(Accepted, verdict)
    }

    @Test
    fun `ships ending on the last column and the last row fit on the board`() {
        // when
        val endingOnTheLastColumn = verdictOnEmptyBoard(ShipPlacement(5, Position(5, 9), HORIZONTAL))
        val endingOnTheLastRow = verdictOnEmptyBoard(ShipPlacement(5, Position(9, 5), VERTICAL))

        // then
        assertEquals(Accepted, endingOnTheLastColumn)
        assertEquals(Accepted, endingOnTheLastRow)
    }

    @Test
    fun `a horizontal ship past the right edge is out of bounds`() {
        // when
        val verdict = verdictOnEmptyBoard(ShipPlacement(5, Position(6, 0), HORIZONTAL))

        // then
        assertEquals(Rejected(PlacementViolation.OUT_OF_BOUNDS), verdict)
    }

    @Test
    fun `a vertical ship past the bottom edge is out of bounds`() {
        // when
        val verdict = verdictOnEmptyBoard(ShipPlacement(3, Position(0, 8), VERTICAL))

        // then
        assertEquals(Rejected(PlacementViolation.OUT_OF_BOUNDS), verdict)
    }

    @Test
    fun `a ship starting at a negative coordinate is out of bounds`() {
        // when
        val startingLeftOfTheBoard = verdictOnEmptyBoard(ShipPlacement(2, Position(-1, 0), HORIZONTAL))
        val startingAboveTheBoard = verdictOnEmptyBoard(ShipPlacement(2, Position(0, -1), VERTICAL))

        // then
        assertEquals(Rejected(PlacementViolation.OUT_OF_BOUNDS), startingLeftOfTheBoard)
        assertEquals(Rejected(PlacementViolation.OUT_OF_BOUNDS), startingAboveTheBoard)
    }

    @Test
    fun `a ship crossing an accepted ship overlaps it`() {
        // given
        val accepted = listOf(ShipPlacement(5, Position(0, 2), HORIZONTAL))

        // when
        val verdict = FleetRules.judge(ShipPlacement(4, Position(2, 0), VERTICAL), accepted, fullFleetSizes)

        // then
        assertEquals(Rejected(PlacementViolation.OVERLAP), verdict)
    }

    @Test
    fun `ships side by side share an edge`() {
        // given
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        // when
        val verdict = FleetRules.judge(ShipPlacement(3, Position(1, 1), HORIZONTAL), accepted, fullFleetSizes)

        // then
        assertEquals(Rejected(PlacementViolation.SHARED_EDGE), verdict)
    }

    @Test
    fun `ships end to end share an edge`() {
        // given
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        // when
        val verdict = FleetRules.judge(ShipPlacement(2, Position(3, 0), HORIZONTAL), accepted, fullFleetSizes)

        // then
        assertEquals(Rejected(PlacementViolation.SHARED_EDGE), verdict)
    }

    @Test
    fun `ships touching only at a corner are valid`() {
        // given
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        // when
        val verdict = FleetRules.judge(ShipPlacement(2, Position(3, 1), VERTICAL), accepted, fullFleetSizes)

        // then
        assertEquals(Accepted, verdict)
    }

    @Test
    fun `a size missing from the remaining sizes is not available`() {
        // given
        val remainingSizes = listOf(4, 3)

        // when
        val verdict = FleetRules.judge(ShipPlacement(5, Position(0, 0), HORIZONTAL), emptyList(), remainingSizes)

        // then
        assertEquals(Rejected(PlacementViolation.SIZE_NOT_AVAILABLE), verdict)
    }

    @Test
    fun `a size outside the fleet is not available`() {
        // when
        val tooLarge = verdictOnEmptyBoard(ShipPlacement(6, Position(0, 0), HORIZONTAL))
        val negative = verdictOnEmptyBoard(ShipPlacement(-1, Position(0, 0), HORIZONTAL))

        // then
        assertEquals(Rejected(PlacementViolation.SIZE_NOT_AVAILABLE), tooLarge)
        assertEquals(Rejected(PlacementViolation.SIZE_NOT_AVAILABLE), negative)
    }

    @Test
    fun `a size far beyond the board is not available`() {
        // when
        val verdict = verdictOnEmptyBoard(ShipPlacement(Int.MAX_VALUE, Position(0, 0), HORIZONTAL))

        // then
        assertEquals(Rejected(PlacementViolation.SIZE_NOT_AVAILABLE), verdict)
    }

    private fun verdictOnEmptyBoard(ship: ShipPlacement): PlacementVerdict =
        FleetRules.judge(ship, emptyList(), fullFleetSizes)
}
