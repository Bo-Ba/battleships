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
    fun `the fleet has one 5, two 4, three 3 and four 2 cell ships`() {
        assertEquals(fullFleetSizes, FleetRules.SHIP_SIZES)
    }

    @Test
    fun `a ship inside the board is valid`() {
        assertEquals(Accepted, verdictOnEmptyBoard(ShipPlacement(3, Position(4, 4), HORIZONTAL)))
    }

    @Test
    fun `ships ending on the last column and the last row fit on the board`() {
        assertEquals(Accepted, verdictOnEmptyBoard(ShipPlacement(5, Position(5, 9), HORIZONTAL)))
        assertEquals(Accepted, verdictOnEmptyBoard(ShipPlacement(5, Position(9, 5), VERTICAL)))
    }

    @Test
    fun `a horizontal ship past the right edge is out of bounds`() {
        assertEquals(
            Rejected(PlacementViolation.OUT_OF_BOUNDS),
            verdictOnEmptyBoard(ShipPlacement(5, Position(6, 0), HORIZONTAL)),
        )
    }

    @Test
    fun `a vertical ship past the bottom edge is out of bounds`() {
        assertEquals(
            Rejected(PlacementViolation.OUT_OF_BOUNDS),
            verdictOnEmptyBoard(ShipPlacement(3, Position(0, 8), VERTICAL)),
        )
    }

    @Test
    fun `a ship starting at a negative coordinate is out of bounds`() {
        assertEquals(
            Rejected(PlacementViolation.OUT_OF_BOUNDS),
            verdictOnEmptyBoard(ShipPlacement(2, Position(-1, 0), HORIZONTAL)),
        )
        assertEquals(
            Rejected(PlacementViolation.OUT_OF_BOUNDS),
            verdictOnEmptyBoard(ShipPlacement(2, Position(0, -1), VERTICAL)),
        )
    }

    @Test
    fun `a ship crossing an accepted ship overlaps it`() {
        val accepted = listOf(ShipPlacement(5, Position(0, 2), HORIZONTAL))

        assertEquals(
            Rejected(PlacementViolation.OVERLAP),
            FleetRules.judge(ShipPlacement(4, Position(2, 0), VERTICAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships side by side share an edge`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertEquals(
            Rejected(PlacementViolation.SHARED_EDGE),
            FleetRules.judge(ShipPlacement(3, Position(1, 1), HORIZONTAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships end to end share an edge`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertEquals(
            Rejected(PlacementViolation.SHARED_EDGE),
            FleetRules.judge(ShipPlacement(2, Position(3, 0), HORIZONTAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships touching only at a corner are valid`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertEquals(Accepted, FleetRules.judge(ShipPlacement(2, Position(3, 1), VERTICAL), accepted, fullFleetSizes))
    }

    @Test
    fun `a size missing from the remaining sizes is not available`() {
        assertEquals(
            Rejected(PlacementViolation.SIZE_NOT_AVAILABLE),
            FleetRules.judge(ShipPlacement(5, Position(0, 0), HORIZONTAL), emptyList(), listOf(4, 3)),
        )
    }

    @Test
    fun `a size outside the fleet is not available`() {
        assertEquals(
            Rejected(PlacementViolation.SIZE_NOT_AVAILABLE),
            verdictOnEmptyBoard(ShipPlacement(6, Position(0, 0), HORIZONTAL)),
        )
        assertEquals(
            Rejected(PlacementViolation.SIZE_NOT_AVAILABLE),
            verdictOnEmptyBoard(ShipPlacement(-1, Position(0, 0), HORIZONTAL)),
        )
    }

    @Test
    fun `a size far beyond the board is not available`() {
        assertEquals(
            Rejected(PlacementViolation.SIZE_NOT_AVAILABLE),
            verdictOnEmptyBoard(ShipPlacement(Int.MAX_VALUE, Position(0, 0), HORIZONTAL)),
        )
    }

    private fun verdictOnEmptyBoard(ship: ShipPlacement): PlacementVerdict =
        FleetRules.judge(ship, emptyList(), fullFleetSizes)
}
