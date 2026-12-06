package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position

internal const val BOARD_SIZE = 10
internal const val CELL_COUNT = BOARD_SIZE * BOARD_SIZE

private const val WORD_BITS = 64

internal fun Position.toCell(): Int {
    require(isOnBoard()) { "Position $this is outside the board" }
    return y * BOARD_SIZE + x
}

internal fun Position.isOnBoard(): Boolean = x in 0 until BOARD_SIZE && y in 0 until BOARD_SIZE

internal fun positionOf(cell: Int): Position {
    requireCell(cell)
    return Position(cell % BOARD_SIZE, cell / BOARD_SIZE)
}

internal data class CellSet(val low: Long, val high: Long) {
    operator fun contains(cell: Int): Boolean =
        if (cell < WORD_BITS) (low and bit(cell)) != 0L else (high and bit(cell - WORD_BITS)) != 0L

    fun intersects(other: CellSet): Boolean = (low and other.low) != 0L || (high and other.high) != 0L

    fun isEmpty(): Boolean = low == 0L && high == 0L

    operator fun plus(other: CellSet): CellSet = CellSet(low or other.low, high or other.high)

    operator fun plus(cell: Int): CellSet {
        requireCell(cell)
        return if (cell < WORD_BITS) CellSet(low or bit(cell), high) else CellSet(low, high or bit(cell - WORD_BITS))
    }

    operator fun minus(other: CellSet): CellSet = CellSet(low and other.low.inv(), high and other.high.inv())

    val cells: List<Int>
        get() = (0 until CELL_COUNT).filter { it in this }

    companion object {
        val EMPTY = CellSet(0L, 0L)

        fun of(vararg cells: Int): CellSet = cells.fold(EMPTY) { set, cell -> set + cell }
    }
}

private fun bit(index: Int): Long = 1L shl index

private fun requireCell(cell: Int) {
    require(cell in 0 until CELL_COUNT) { "Cell $cell is outside the board" }
}
