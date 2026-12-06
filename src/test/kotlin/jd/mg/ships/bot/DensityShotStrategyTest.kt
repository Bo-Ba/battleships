package jd.mg.ships.bot

import jd.mg.ships.bot.ShootingFixtures.knowledgeAfter
import jd.mg.ships.bot.ShootingFixtures.miss
import jd.mg.ships.tournament.api.Position
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class DensityShotStrategyTest {
    private val strategy = DensityShotStrategy(Random(0))

    @Test
    fun `on an empty board a cell counts every placement of every ship over it`() {
        assertCounts(
            mapOf(
                Position(0, 0) to 20,
                Position(1, 0) to 30,
                Position(4, 0) to 40,
                Position(1, 1) to 40,
                Position(4, 4) to 60,
                Position(5, 5) to 60,
                Position(9, 9) to 20,
            ),
            OpponentKnowledge(),
        )
    }

    @Test
    fun `a miss removes every placement through it`() {
        assertCounts(
            mapOf(
                Position(4, 4) to 0,
                Position(4, 3) to 39,
                Position(3, 4) to 39,
                Position(5, 4) to 40,
                Position(4, 5) to 40,
                Position(4, 2) to 46,
                Position(6, 4) to 49,
                Position(5, 5) to 60,
            ),
            knowledgeAfter(miss(4, 4)),
        )
    }

    private fun assertCounts(expected: Map<Position, Int>, knowledge: OpponentKnowledge) {
        val counts = strategy.counts(knowledge)

        assertEquals(expected, expected.keys.associateWith { counts[it.toCell()] })
    }
}
