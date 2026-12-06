package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CellsTest {
    @Test
    fun `cells are numbered row by row from the top left corner`() {
        assertEquals(0, cellOf(Position(0, 0)))
        assertEquals(9, cellOf(Position(9, 0)))
        assertEquals(10, cellOf(Position(0, 1)))
        assertEquals(99, cellOf(Position(9, 9)))
    }

    @Test
    fun `every position survives the round trip through its cell`() {
        for (y in 0 until 10) {
            for (x in 0 until 10) {
                assertEquals(Position(x, y), positionOf(cellOf(Position(x, y))))
            }
        }
    }

    @Test
    fun `positions outside the board have no cell`() {
        assertFailsWith<IllegalArgumentException> { cellOf(Position(10, 0)) }
        assertFailsWith<IllegalArgumentException> { cellOf(Position(0, -1)) }
    }

    @Test
    fun `a cell set holds cells on both sides of the 64 bit word boundary`() {
        val set = CellSet.of(63, 64, 99)

        assertTrue(63 in set)
        assertTrue(64 in set)
        assertTrue(99 in set)
        assertFalse(0 in set)
        assertFalse(62 in set)
        assertFalse(65 in set)
        assertEquals(listOf(63, 64, 99), set.cells())
    }

    @Test
    fun `cell 0 and cell 64 are different cells`() {
        assertNotEquals(CellSet.of(0), CellSet.of(64))
        assertFalse(CellSet.of(0).intersects(CellSet.of(64)))
    }

    @Test
    fun `sets intersect only when they share a cell`() {
        assertFalse(CellSet.of(63).intersects(CellSet.of(64)))
        assertTrue(CellSet.of(64).intersects(CellSet.of(64, 99)))
        assertTrue(CellSet.of(5, 70).intersects(CellSet.of(5)))
    }

    @Test
    fun `cells can be added and removed`() {
        assertEquals(CellSet.of(63, 64), CellSet.of(63) + CellSet.of(64))
        assertEquals(CellSet.of(63, 99), CellSet.of(63) + 99)
        assertEquals(CellSet.of(63, 99), CellSet.of(63, 64, 99) - CellSet.of(64))
    }

    @Test
    fun `only the empty set is empty`() {
        assertTrue(CellSet.EMPTY.isEmpty())
        assertFalse(CellSet.of(0).isEmpty())
        assertFalse(CellSet.of(99).isEmpty())
        assertEquals(emptyList(), CellSet.EMPTY.cells())
    }
}
