package jd.mg.ships.bot

import jd.mg.ships.bot.ShootingFixtures.cellsAt
import jd.mg.ships.bot.ShootingFixtures.hit
import jd.mg.ships.bot.ShootingFixtures.horizontal
import jd.mg.ships.bot.ShootingFixtures.knowledgeAfter
import jd.mg.ships.bot.ShootingFixtures.miss
import jd.mg.ships.bot.ShootingFixtures.sunk
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OpponentKnowledgeTest {
    @Test
    fun `a miss is recorded`() {
        val knowledge = knowledgeAfter(miss(4, 4))

        assertEquals(cellsAt(Position(4, 4)), knowledge.misses)
        assertEquals(CellSet.EMPTY, knowledge.unresolvedHits)
        assertEquals(CellSet.EMPTY, knowledge.sunkCells)
    }

    @Test
    fun `a hit is recorded as unresolved`() {
        val knowledge = knowledgeAfter(hit(1, 5))

        assertEquals(cellsAt(Position(1, 5)), knowledge.unresolvedHits)
        assertEquals(CellSet.EMPTY, knowledge.misses)
        assertEquals(CellSet.EMPTY, knowledge.sunkCells)
    }

    @Test
    fun `a sink moves the ship's cells from unresolved hits to sunk cells`() {
        val knowledge = knowledgeAfter(hit(0, 0), hit(3, 3), sunk(4, 3, horizontal(2, 3, 3)))

        assertEquals(cellsAt(Position(0, 0)), knowledge.unresolvedHits)
        assertEquals(cellsAt(Position(3, 3), Position(4, 3)), knowledge.sunkCells)
    }

    @Test
    fun `a sink removes one ship of its size from the remaining fleet`() {
        val knowledge = knowledgeAfter(sunk(4, 3, horizontal(2, 3, 3)))

        assertEquals(listOf(5, 4, 4, 3, 3, 3, 2, 2, 2), knowledge.remainingSizes)
    }

    @Test
    fun `a sink without the sunk ship is rejected`() {
        val knowledge = OpponentKnowledge()

        assertFailsWith<IllegalArgumentException> { knowledge.record(Shot(Position(4, 3), ShotResult.SUNK)) }
    }

    @Test
    fun `a sink of a size that is no longer remaining is rejected`() {
        val knowledge = knowledgeAfter(sunk(0, 0, horizontal(5, 0, 0)))

        assertFailsWith<IllegalArgumentException> { knowledge.record(sunk(0, 9, horizontal(5, 0, 9))) }
    }
}
