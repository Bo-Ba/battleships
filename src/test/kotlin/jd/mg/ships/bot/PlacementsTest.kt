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
    fun `the fleet has one 5, two 4, three 3 and four 2 cell ships`() {
        assertEquals(listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2), FLEET_SHIP_SIZES)
    }

    @Test
    fun `the catalog holds every placement of every ship size`() {
        assertEquals(180, PlacementCatalog.forSize(2).size)
        assertEquals(160, PlacementCatalog.forSize(3).size)
        assertEquals(140, PlacementCatalog.forSize(4).size)
        assertEquals(120, PlacementCatalog.forSize(5).size)
    }

    @Test
    fun `catalog placements are distinct`() {
        val ships = (2..5).flatMap { size -> PlacementCatalog.forSize(size).map { it.ship } }

        assertEquals(600, ships.toSet().size)
    }

    @Test
    fun `a placement covers consecutive cells to the right or down`() {
        assertEquals(
            listOf(Position(2, 4), Position(3, 4), Position(4, 4)),
            positions(Placement(ship(3, 2, 4, horizontal = true)).cells),
        )
        assertEquals(
            listOf(Position(7, 8), Position(7, 9)),
            positions(Placement(ship(2, 7, 8, horizontal = false)).cells),
        )
    }

    @Test
    fun `a ship that does not fit on the board has no placement`() {
        assertFailsWith<IllegalArgumentException> { Placement(ship(5, 6, 0, horizontal = true)) }
        assertFailsWith<IllegalArgumentException> { Placement(ship(2, 0, 9, horizontal = false)) }
    }

    @Test
    fun `the halo is every cell sharing an edge with the ship`() {
        val halo = Placement(ship(3, 4, 5, horizontal = true)).halo

        assertEquals(
            setOf(
                Position(3, 5), Position(7, 5),
                Position(4, 4), Position(5, 4), Position(6, 4),
                Position(4, 6), Position(5, 6), Position(6, 6),
            ),
            positions(halo.cells().toIntArray()).toSet(),
        )
    }

    @Test
    fun `corner neighbours are not in the halo`() {
        val halo = Placement(ship(3, 4, 5, horizontal = true)).halo

        listOf(Position(3, 4), Position(7, 4), Position(3, 6), Position(7, 6)).forEach {
            assertFalse(it.toCell() in halo, "$it is a corner neighbour")
        }
    }

    @Test
    fun `the halo shrinks along the edge and in the corner`() {
        assertEquals(8, Placement(ship(3, 4, 5, horizontal = true)).halo.cells().size)
        assertEquals(7, Placement(ship(5, 2, 0, horizontal = true)).halo.cells().size)
        assertEquals(6, Placement(ship(5, 0, 0, horizontal = true)).halo.cells().size)
        assertEquals(6, Placement(ship(4, 0, 3, horizontal = false)).halo.cells().size)
    }

    @Test
    fun `the halo does not wrap to the next or previous row`() {
        val endsAtRightEdge = Placement(ship(2, 8, 3, horizontal = true)).halo
        val startsAtLeftEdge = Placement(ship(2, 0, 4, horizontal = true)).halo

        assertFalse(Position(0, 4).toCell() in endsAtRightEdge)
        assertFalse(Position(9, 3).toCell() in startsAtLeftEdge)
    }

    @Test
    fun `no placement has its own cells in its halo`() {
        (2..5).flatMap { PlacementCatalog.forSize(it) }.forEach {
            assertFalse(it.halo.intersects(it.cellSet), "${it.ship} overlaps its halo")
            assertEquals(it.ship.size, it.cellSet.cells().size, "${it.ship} has a wrong cell set")
        }
    }

    private fun ship(size: Int, x: Int, y: Int, horizontal: Boolean) =
        ShipPlacement(size, Position(x, y), if (horizontal) HORIZONTAL else VERTICAL)

    private fun positions(cells: IntArray): List<Position> = cells.map { positionOf(it) }
}
