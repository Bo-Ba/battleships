package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FleetRulesTest {
    private val fullFleetSizes = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    @Test
    fun `the fleet has one 5, two 4, three 3 and four 2 cell ships`() {
        assertEquals(fullFleetSizes, FleetRules.SHIP_SIZES)
    }

    @Test
    fun `a ship inside the board is valid`() {
        assertNull(violationOnEmptyBoard(ShipPlacement(3, Position(4, 4), HORIZONTAL)))
    }

    @Test
    fun `ships ending on the last column and the last row fit on the board`() {
        assertNull(violationOnEmptyBoard(ShipPlacement(5, Position(5, 9), HORIZONTAL)))
        assertNull(violationOnEmptyBoard(ShipPlacement(5, Position(9, 5), VERTICAL)))
    }

    @Test
    fun `a horizontal ship past the right edge is out of bounds`() {
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            violationOnEmptyBoard(ShipPlacement(5, Position(6, 0), HORIZONTAL)),
        )
    }

    @Test
    fun `a vertical ship past the bottom edge is out of bounds`() {
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            violationOnEmptyBoard(ShipPlacement(3, Position(0, 8), VERTICAL)),
        )
    }

    @Test
    fun `a ship starting at a negative coordinate is out of bounds`() {
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            violationOnEmptyBoard(ShipPlacement(2, Position(-1, 0), HORIZONTAL)),
        )
        assertEquals(
            PlacementViolation.OUT_OF_BOUNDS,
            violationOnEmptyBoard(ShipPlacement(2, Position(0, -1), VERTICAL)),
        )
    }

    @Test
    fun `a ship crossing an accepted ship overlaps it`() {
        val accepted = listOf(ShipPlacement(5, Position(0, 2), HORIZONTAL))

        assertEquals(
            PlacementViolation.OVERLAP,
            FleetRules.violationOf(ShipPlacement(4, Position(2, 0), VERTICAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships side by side share an edge`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertEquals(
            PlacementViolation.SHARED_EDGE,
            FleetRules.violationOf(ShipPlacement(3, Position(1, 1), HORIZONTAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships end to end share an edge`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertEquals(
            PlacementViolation.SHARED_EDGE,
            FleetRules.violationOf(ShipPlacement(2, Position(3, 0), HORIZONTAL), accepted, fullFleetSizes),
        )
    }

    @Test
    fun `ships touching only at a corner are valid`() {
        val accepted = listOf(ShipPlacement(3, Position(0, 0), HORIZONTAL))

        assertNull(FleetRules.violationOf(ShipPlacement(2, Position(3, 1), VERTICAL), accepted, fullFleetSizes))
    }

    @Test
    fun `a size missing from the remaining sizes is not available`() {
        assertEquals(
            PlacementViolation.SIZE_NOT_AVAILABLE,
            FleetRules.violationOf(ShipPlacement(5, Position(0, 0), HORIZONTAL), emptyList(), listOf(4, 3)),
        )
    }

    @Test
    fun `a size outside the fleet is not available`() {
        assertEquals(
            PlacementViolation.SIZE_NOT_AVAILABLE,
            violationOnEmptyBoard(ShipPlacement(6, Position(0, 0), HORIZONTAL)),
        )
        assertEquals(
            PlacementViolation.SIZE_NOT_AVAILABLE,
            violationOnEmptyBoard(ShipPlacement(-1, Position(0, 0), HORIZONTAL)),
        )
    }

    @Test
    fun `a size far beyond the board is not available`() {
        assertEquals(
            PlacementViolation.SIZE_NOT_AVAILABLE,
            violationOnEmptyBoard(ShipPlacement(Int.MAX_VALUE, Position(0, 0), HORIZONTAL)),
        )
    }

    private fun violationOnEmptyBoard(ship: ShipPlacement): PlacementViolation? =
        FleetRules.violationOf(ship, emptyList(), fullFleetSizes)
}
