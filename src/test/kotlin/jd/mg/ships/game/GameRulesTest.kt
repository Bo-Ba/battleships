package jd.mg.ships.game

import kotlin.test.Test
import kotlin.test.assertEquals

class GameRulesTest {
    @Test
    fun `the fleet has one 5, two 4, three 3 and four 2 cell ships`() {
        // when
        val shipSizes = GameRules.SHIP_SIZES

        // then
        assertEquals(listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2), shipSizes)
    }
}
