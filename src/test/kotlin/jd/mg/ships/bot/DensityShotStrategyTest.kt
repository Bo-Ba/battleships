package jd.mg.ships.bot

import jd.mg.ships.bot.ShootingFixtures.hit
import jd.mg.ships.bot.ShootingFixtures.knowledgeAfter
import jd.mg.ships.bot.ShootingFixtures.miss
import jd.mg.ships.tournament.api.Position
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DensityShotStrategyTest {
    private val strategy = DensityShotStrategy(Random(0))

    @Test
    fun `on an empty board a cell counts every placement of every ship over it`() {
        // given
        val knowledge = OpponentKnowledge()

        // when
        val placementsPerCell = strategy.countPlacementsPerCell(knowledge)

        // then
        val expected = mapOf(
            Position(0, 0) to 20,
            Position(1, 0) to 30,
            Position(4, 0) to 40,
            Position(1, 1) to 40,
            Position(4, 4) to 60,
            Position(5, 5) to 60,
            Position(9, 9) to 20,
        )
        assertEquals(expected, placementsPerCell.countsAt(expected.keys))
    }

    @Test
    fun `a miss removes every placement through it`() {
        // given
        val knowledge = knowledgeAfter(miss(4, 4))

        // when
        val placementsPerCell = strategy.countPlacementsPerCell(knowledge)

        // then
        val expected = mapOf(
            Position(4, 4) to 0,
            Position(4, 3) to 39,
            Position(3, 4) to 39,
            Position(5, 4) to 40,
            Position(4, 5) to 40,
            Position(4, 2) to 46,
            Position(6, 4) to 49,
            Position(5, 5) to 60,
        )
        assertEquals(expected, placementsPerCell.countsAt(expected.keys))
    }

    @Test
    fun `an unresolved hit counts only the placements through it`() {
        // given
        val knowledge = knowledgeAfter(hit(1, 5))

        // when
        val placementsPerCell = strategy.countPlacementsPerCell(knowledge)

        // then
        val expected = mapOf(
            Position(1, 4) to 20,
            Position(1, 6) to 20,
            Position(2, 5) to 16,
            Position(0, 5) to 10,
            Position(3, 5) to 9,
            Position(1, 3) to 10,
            Position(1, 7) to 10,
            Position(0, 4) to 0,
            Position(2, 4) to 0,
        )
        assertEquals(expected, placementsPerCell.countsAt(expected.keys))
    }

    @Test
    fun `the most covered cells beside a hit are chosen with a random tie-break`() {
        // given
        val knowledge = knowledgeAfter(hit(1, 5))
        val available = allPositionsExcept(Position(1, 5))

        // when
        val choices = (0..49).map { seed -> DensityShotStrategy(Random(seed)).chooseShot(knowledge, available) }

        // then
        assertEquals(setOf(Position(1, 4), Position(1, 6)), choices.toSet())
    }

    @Test
    fun `a miss beside the hit turns the search sideways`() {
        // given
        val knowledge = knowledgeAfter(hit(1, 5), miss(1, 4))
        val available = allPositionsExcept(Position(1, 5), Position(1, 4))

        // when
        val shot = strategy.chooseShot(knowledge, available)

        // then
        assertEquals(Position(2, 5), shot)
    }

    @Test
    fun `a most covered cell that is not available is never chosen`() {
        // given
        val knowledge = knowledgeAfter(hit(1, 5))
        val available = allPositionsExcept(Position(1, 5), Position(1, 4), Position(1, 6))

        // when
        val shot = strategy.chooseShot(knowledge, available)

        // then
        assertEquals(Position(2, 5), shot)
    }

    @Test
    fun `with no coverage left the shot is still one of the available positions`() {
        // given
        val knowledge = knowledgeAfter(hit(1, 5))
        val available = listOf(Position(9, 0), Position(9, 9))

        // when
        val shot = strategy.chooseShot(knowledge, available)

        // then
        assertTrue(shot in available)
    }

    @Test
    fun `in the sample match the hit row is finished away from the sunk ship`() {
        // given
        val shots = ShootingSampleLog.playerTwoShots(28)
        val knowledge = knowledgeAfter(*shots.toTypedArray())
        val available = allPositionsExcept(*shots.map { it.position }.toTypedArray())

        // when
        val shot = strategy.chooseShot(knowledge, available)

        // then
        assertEquals(Position(0, 6), shot)
    }

    private fun IntArray.countsAt(positions: Set<Position>): Map<Position, Int> =
        positions.associateWith { this[it.toCell()] }

    private fun allPositionsExcept(vararg excluded: Position): List<Position> =
        (0 until CELL_COUNT).map { positionOf(it) }.filterNot { it in excluded }
}
