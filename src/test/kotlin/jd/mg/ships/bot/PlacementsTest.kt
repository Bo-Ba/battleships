package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class PlacementsTest {
    @Test
    fun `the catalog holds every placement of every ship size`() {
        // when
        val destroyers = PlacementCatalog.forSize(2)
        val cruisers = PlacementCatalog.forSize(3)
        val battleships = PlacementCatalog.forSize(4)
        val carriers = PlacementCatalog.forSize(5)

        // then
        assertEquals(180, destroyers.size)
        assertEquals(160, cruisers.size)
        assertEquals(140, battleships.size)
        assertEquals(120, carriers.size)
    }

    @Test
    fun `catalog placements are distinct`() {
        // when
        val ships = (2..5).flatMap { size -> PlacementCatalog.forSize(size).map { it.ship } }

        // then
        assertEquals(600, ships.toSet().size)
    }

    @Test
    fun `a placement covers consecutive cells to the right or down`() {
        // when
        val horizontal = Placement(ship(3, 2, 4, horizontal = true))
        val vertical = Placement(ship(2, 7, 8, horizontal = false))

        // then
        assertEquals(listOf(Position(2, 4), Position(3, 4), Position(4, 4)), positions(horizontal.cells))
        assertEquals(listOf(Position(7, 8), Position(7, 9)), positions(vertical.cells))
    }

    @Test
    fun `a ship that does not fit on the board has no placement`() {
        // when & then
        assertFailsWith<IllegalArgumentException> { Placement(ship(5, 6, 0, horizontal = true)) }
        assertFailsWith<IllegalArgumentException> { Placement(ship(2, 0, 9, horizontal = false)) }
    }

    @Test
    fun `the halo is every cell sharing an edge with the ship`() {
        // when
        val halo = Placement(ship(3, 4, 5, horizontal = true)).halo

        // then
        assertEquals(
            setOf(
                Position(3, 5), Position(7, 5),
                Position(4, 4), Position(5, 4), Position(6, 4),
                Position(4, 6), Position(5, 6), Position(6, 6),
            ),
            positions(halo.cells.toIntArray()).toSet(),
        )
    }

    @Test
    fun `corner neighbours are not in the halo`() {
        // when
        val halo = Placement(ship(3, 4, 5, horizontal = true)).halo

        // then
        listOf(Position(3, 4), Position(7, 4), Position(3, 6), Position(7, 6)).forEach {
            assertFalse(it.toCell() in halo, "$it is a corner neighbour")
        }
    }

    @Test
    fun `the halo shrinks along the edge and in the corner`() {
        // when
        val inTheMiddle = Placement(ship(3, 4, 5, horizontal = true)).halo
        val alongTheTopEdge = Placement(ship(5, 2, 0, horizontal = true)).halo
        val inTheTopLeftCorner = Placement(ship(5, 0, 0, horizontal = true)).halo
        val alongTheLeftEdge = Placement(ship(4, 0, 3, horizontal = false)).halo

        // then
        assertEquals(8, inTheMiddle.cells.size)
        assertEquals(7, alongTheTopEdge.cells.size)
        assertEquals(6, inTheTopLeftCorner.cells.size)
        assertEquals(6, alongTheLeftEdge.cells.size)
    }

    @Test
    fun `the halo does not wrap to the next or previous row`() {
        // when
        val endsAtRightEdge = Placement(ship(2, 8, 3, horizontal = true)).halo
        val startsAtLeftEdge = Placement(ship(2, 0, 4, horizontal = true)).halo

        // then
        assertFalse(Position(0, 4).toCell() in endsAtRightEdge)
        assertFalse(Position(9, 3).toCell() in startsAtLeftEdge)
    }

    @Test
    fun `no placement has its own cells in its halo`() {
        // when
        val placements = (2..5).flatMap { PlacementCatalog.forSize(it) }

        // then
        placements.forEach {
            assertFalse(it.halo.intersects(it.cellSet), "${it.ship} overlaps its halo")
            assertEquals(it.ship.size, it.cellSet.cells.size, "${it.ship} has a wrong cell set")
        }
    }

    private fun ship(size: Int, x: Int, y: Int, horizontal: Boolean) =
        ShipPlacement(size, Position(x, y), if (horizontal) HORIZONTAL else VERTICAL)

    private fun positions(cells: IntArray): List<Position> = cells.map { positionOf(it) }
}
