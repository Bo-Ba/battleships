package jd.mg.ships.bot

import jd.mg.ships.bot.ShootingFixtures.cellsAt
import jd.mg.ships.bot.ShootingFixtures.hit
import jd.mg.ships.bot.ShootingFixtures.horizontal
import jd.mg.ships.bot.ShootingFixtures.knowledgeAfter
import jd.mg.ships.bot.ShootingFixtures.miss
import jd.mg.ships.bot.ShootingFixtures.sunk
import jd.mg.ships.bot.ShootingFixtures.vertical
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpponentKnowledgeTest {
    @Test
    fun `a miss is recorded`() {
        // when
        val knowledge = knowledgeAfter(miss(4, 4))

        // then
        assertEquals(cellsAt(Position(4, 4)), knowledge.misses)
        assertEquals(CellSet.EMPTY, knowledge.unresolvedHits)
        assertEquals(CellSet.EMPTY, knowledge.sunkCells)
    }

    @Test
    fun `a hit is recorded as unresolved`() {
        // when
        val knowledge = knowledgeAfter(hit(1, 5))

        // then
        assertEquals(cellsAt(Position(1, 5)), knowledge.unresolvedHits)
        assertEquals(CellSet.EMPTY, knowledge.misses)
        assertEquals(CellSet.EMPTY, knowledge.sunkCells)
    }

    @Test
    fun `a sink moves the ship's cells from unresolved hits to sunk cells`() {
        // when
        val knowledge = knowledgeAfter(hit(0, 0), hit(3, 3), sunk(4, 3, horizontal(2, 3, 3)))

        // then
        assertEquals(cellsAt(Position(0, 0)), knowledge.unresolvedHits)
        assertEquals(cellsAt(Position(3, 3), Position(4, 3)), knowledge.sunkCells)
    }

    @Test
    fun `a sink removes one ship of its size from the remaining fleet`() {
        // when
        val knowledge = knowledgeAfter(sunk(4, 3, horizontal(2, 3, 3)))

        // then
        assertEquals(listOf(5, 4, 4, 3, 3, 3, 2, 2, 2), knowledge.remainingSizes)
    }

    @Test
    fun `a shot leaves the earlier knowledge unchanged`() {
        // given
        val before = knowledgeAfter(hit(1, 5))

        // when
        before.updatedWith(miss(4, 4))

        // then
        assertEquals(knowledgeAfter(hit(1, 5)), before)
    }

    @Test
    fun `a sink without the sunk ship is rejected`() {
        // given
        val knowledge = OpponentKnowledge()

        // when & then
        assertFailsWith<IllegalArgumentException> { knowledge.updatedWith(Shot(Position(4, 3), ShotResult.SUNK)) }
    }

    @Test
    fun `a sink of a size that is no longer remaining is rejected`() {
        // given
        val knowledge = knowledgeAfter(sunk(0, 0, horizontal(5, 0, 0)))

        // when & then
        assertFailsWith<IllegalArgumentException> { knowledge.updatedWith(sunk(0, 9, horizontal(5, 0, 9))) }
    }

    @Test
    fun `a placement over a miss is impossible`() {
        // given
        val knowledge = knowledgeAfter(miss(4, 4))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(3, 3, 4)))

        // then
        assertFalse(possible)
    }

    @Test
    fun `a placement over a sunk cell is impossible`() {
        // given
        val sunkShip = horizontal(2, 3, 3)
        val knowledge = knowledgeAfter(hit(3, 3), sunk(4, 3, sunkShip))

        // when
        val possible = knowledge.isPossible(Placement(sunkShip))

        // then
        assertFalse(possible)
    }

    @Test
    fun `a placement sharing an edge with a sunk ship is impossible`() {
        // given
        val knowledge = knowledgeAfter(hit(3, 3), sunk(4, 3, horizontal(2, 3, 3)))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(2, 5, 3)))

        // then
        assertFalse(possible)
    }

    @Test
    fun `a placement touching a sunk ship only at a corner is possible`() {
        // given
        val knowledge = knowledgeAfter(hit(3, 3), sunk(4, 3, horizontal(2, 3, 3)))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(2, 5, 4)))

        // then
        assertTrue(possible)
    }

    @Test
    fun `a vertical placement through one of two adjacent hits is impossible`() {
        // given
        val knowledge = knowledgeAfter(hit(5, 5), hit(6, 5))

        // when
        val possible = knowledge.isPossible(Placement(vertical(3, 5, 4)))

        // then
        assertFalse(possible)
    }

    @Test
    fun `a placement covering only one of two adjacent hits is impossible`() {
        // given
        val knowledge = knowledgeAfter(hit(5, 5), hit(6, 5))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(2, 6, 5)))

        // then
        assertFalse(possible)
    }

    @Test
    fun `a placement covering both adjacent hits is possible`() {
        // given
        val knowledge = knowledgeAfter(hit(5, 5), hit(6, 5))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(3, 4, 5)))

        // then
        assertTrue(possible)
    }

    @Test
    fun `a placement touching a hit only at a corner is possible`() {
        // given
        val knowledge = knowledgeAfter(hit(5, 5), hit(6, 5))

        // when
        val possible = knowledge.isPossible(Placement(horizontal(2, 7, 6)))

        // then
        assertTrue(possible)
    }
}
