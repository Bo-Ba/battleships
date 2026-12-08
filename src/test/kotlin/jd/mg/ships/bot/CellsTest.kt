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
        // when
        val topLeft = Position(0, 0).toCell()
        val topRight = Position(9, 0).toCell()
        val startOfSecondRow = Position(0, 1).toCell()
        val bottomRight = Position(9, 9).toCell()

        // then
        assertEquals(0, topLeft)
        assertEquals(9, topRight)
        assertEquals(10, startOfSecondRow)
        assertEquals(99, bottomRight)
    }

    @Test
    fun `every position survives the round trip through its cell`() {
        for (y in 0 until 10) {
            for (x in 0 until 10) {
                // when
                val roundTrip = positionOf(Position(x, y).toCell())

                // then
                assertEquals(Position(x, y), roundTrip)
            }
        }
    }

    @Test
    fun `positions outside the board have no cell`() {
        // when & then
        assertFailsWith<IllegalArgumentException> { Position(10, 0).toCell() }
        assertFailsWith<IllegalArgumentException> { Position(0, -1).toCell() }
    }

    @Test
    fun `a cell set holds cells on both sides of the 64 bit word boundary`() {
        // given
        val set = CellSet.of(63, 64, 99)

        // when & then
        assertTrue(63 in set)
        assertTrue(64 in set)
        assertTrue(99 in set)
        assertFalse(0 in set)
        assertFalse(62 in set)
        assertFalse(65 in set)
        assertEquals(listOf(63, 64, 99), set.cells)
    }

    @Test
    fun `cell 0 and cell 64 are different cells`() {
        // given
        val cellZero = CellSet.of(0)
        val cellSixtyFour = CellSet.of(64)

        // when & then
        assertNotEquals(cellZero, cellSixtyFour)
        assertFalse(cellZero.intersects(cellSixtyFour))
    }

    @Test
    fun `sets intersect only when they share a cell`() {
        // when & then
        assertFalse(CellSet.of(63).intersects(CellSet.of(64)))
        assertTrue(CellSet.of(64).intersects(CellSet.of(64, 99)))
        assertTrue(CellSet.of(5, 70).intersects(CellSet.of(5)))
    }

    @Test
    fun `cells can be added and removed`() {
        // when
        val union = CellSet.of(63) + CellSet.of(64)
        val withOneMoreCell = CellSet.of(63) + 99
        val withoutACell = CellSet.of(63, 64, 99) - CellSet.of(64)

        // then
        assertEquals(CellSet.of(63, 64), union)
        assertEquals(CellSet.of(63, 99), withOneMoreCell)
        assertEquals(CellSet.of(63, 99), withoutACell)
    }

    @Test
    fun `only the empty set is empty`() {
        // when & then
        assertTrue(CellSet.EMPTY.isEmpty())
        assertFalse(CellSet.of(0).isEmpty())
        assertFalse(CellSet.of(99).isEmpty())
        assertEquals(emptyList(), CellSet.EMPTY.cells)
    }
}
