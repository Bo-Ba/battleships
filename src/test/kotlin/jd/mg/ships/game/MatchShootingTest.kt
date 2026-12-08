package jd.mg.ships.game

import jd.mg.ships.game.MatchEvent.MatchEnded
import jd.mg.ships.game.MatchEvent.ShotFired
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals

class MatchShootingTest {
    private val recorder = EventRecorder()
    private val corner = Position(0, 0)

    private val oneSinksTheDestroyerAtNineFour = ScriptedBot(
        replies(FLEET_ONE),
        replies(listOf(Position(9, 4), Position(9, 5), corner)) + FORFEIT_BY_INVALID_SHOTS,
    )
    private val twoSinksTheDestroyerAtNineZero = ScriptedBot(
        replies(FLEET_TWO),
        replies(listOf(Position(9, 0), Position(9, 1), corner)),
    )

    @Test
    fun `player one shoots first when the coin toss comes up true`() {
        // given
        val coin = FixedCoin(true)

        // when
        matchBetween(oneShotThenForfeit(), oneShotThenForfeit(), recorder, coin = coin).play()

        // then
        assertEquals(listOf(Player.ONE, Player.TWO), shotsFired().map { it.player })
    }

    @Test
    fun `player two shoots first when the coin toss comes up false`() {
        // given
        val coin = FixedCoin(false)

        // when
        matchBetween(oneShotThenForfeit(), oneShotThenForfeit(), recorder, coin = coin).play()

        // then
        assertEquals(listOf(Player.TWO, Player.ONE), shotsFired().map { it.player })
    }

    @Test
    fun `the turn passes after every valid shot, also after a hit or a sink`() {
        // when
        matchBetween(oneSinksTheDestroyerAtNineFour, twoSinksTheDestroyerAtNineZero, recorder).play()

        // then
        assertEquals(
            listOf(
                ShotFired(Player.ONE, Shot(Position(9, 4), ShotResult.HIT)),
                ShotFired(Player.TWO, Shot(Position(9, 0), ShotResult.HIT)),
                ShotFired(Player.ONE, Shot(Position(9, 5), ShotResult.SUNK, TWO_DESTROYER_AT_NINE_FOUR)),
                ShotFired(Player.TWO, Shot(Position(9, 1), ShotResult.SUNK, ONE_DESTROYER_AT_NINE_ZERO)),
                ShotFired(Player.ONE, Shot(corner, ShotResult.MISS)),
                ShotFired(Player.TWO, Shot(corner, ShotResult.MISS)),
            ),
            shotsFired(),
        )
    }

    @Test
    fun `each bot learns the result of its own valid shots only`() {
        // when
        matchBetween(oneSinksTheDestroyerAtNineFour, twoSinksTheDestroyerAtNineZero, recorder).play()

        // then
        assertEquals(
            listOf(
                Shot(Position(9, 4), ShotResult.HIT),
                Shot(Position(9, 5), ShotResult.SUNK, TWO_DESTROYER_AT_NINE_FOUR),
                Shot(corner, ShotResult.MISS),
            ),
            oneSinksTheDestroyerAtNineFour.shotResults,
        )
        assertEquals(
            listOf(
                Shot(Position(9, 0), ShotResult.HIT),
                Shot(Position(9, 1), ShotResult.SUNK, ONE_DESTROYER_AT_NINE_ZERO),
                Shot(corner, ShotResult.MISS),
            ),
            twoSinksTheDestroyerAtNineZero.shotResults,
        )
    }

    @Test
    fun `each bot is offered the positions it has not shot at on the opponent's board`() {
        // when
        matchBetween(oneSinksTheDestroyerAtNineFour, twoSinksTheDestroyerAtNineZero, recorder).play()

        // then
        assertEquals(
            listOf(
                ALL_POSITIONS_ROW_BY_ROW,
                ALL_POSITIONS_ROW_BY_ROW - Position(9, 4),
                ALL_POSITIONS_ROW_BY_ROW - Position(9, 4) - Position(9, 5),
            ),
            oneSinksTheDestroyerAtNineFour.offeredPositions.take(3),
        )
        assertEquals(
            listOf(
                ALL_POSITIONS_ROW_BY_ROW,
                ALL_POSITIONS_ROW_BY_ROW - Position(9, 0),
                ALL_POSITIONS_ROW_BY_ROW - Position(9, 0) - Position(9, 1),
            ),
            twoSinksTheDestroyerAtNineZero.offeredPositions.take(3),
        )
    }

    @Test
    fun `only valid shots are fired and a valid shot resets the invalid move count`() {
        // given
        val one = ScriptedBot(
            replies(FLEET_ONE),
            replies(listOf(OFF_BOARD, corner, corner, Position(10, 0), Position(0, 1))),
        )
        val two = ScriptedBot(replies(FLEET_TWO), replies(listOf(corner)) + FORFEIT_BY_INVALID_SHOTS)

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(
            listOf(
                ShotFired(Player.ONE, Shot(corner, ShotResult.MISS)),
                ShotFired(Player.TWO, Shot(corner, ShotResult.MISS)),
                ShotFired(Player.ONE, Shot(Position(0, 1), ShotResult.MISS)),
            ),
            shotsFired(),
        )
        assertEquals(MatchEnded(Player.ONE, EndReason.INVALID_MOVES), ended)
    }

    @Test
    fun `a repeated shot is invalid and three invalid shots in a row lose the match`() {
        // given
        val one = ScriptedBot(replies(FLEET_ONE), replies(List(4) { corner }))
        val two = ScriptedBot(replies(FLEET_TWO), replies(listOf(corner)))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(
            listOf(
                ShotFired(Player.ONE, Shot(corner, ShotResult.MISS)),
                ShotFired(Player.TWO, Shot(corner, ShotResult.MISS)),
                ended,
            ),
            recorder.events.drop(20),
        )
    }

    @Test
    fun `an exception from chooseShot counts as an invalid move`() {
        // given
        val failing: Reply<Position> = { throw IllegalStateException("bot bug") }
        val one = ScriptedBot(replies(FLEET_ONE), listOf(failing, { OFF_BOARD }, failing))
        val two = ScriptedBot(replies(FLEET_TWO))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(3, one.offeredPositions.size)
    }

    @Test
    fun `an error from chooseShot counts as an invalid move`() {
        // given
        val crashing: Reply<Position> = { throw NotImplementedError("bot bug") }
        val one = ScriptedBot(replies(FLEET_ONE), listOf(crashing, crashing, crashing))
        val two = ScriptedBot(replies(FLEET_TWO))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.TWO, EndReason.INVALID_MOVES), ended)
        assertEquals(3, one.offeredPositions.size)
    }

    @Test
    fun `the shot that sinks the last ship wins the match and nothing follows it`() {
        // given
        val shotsOfOne = cellsOf(FLEET_TWO).size
        val shotsOfTwo = shotsOfOne - 1
        val one = ScriptedBot(replies(FLEET_ONE), replies(cellsOf(FLEET_TWO)))
        val two = ScriptedBot(replies(FLEET_TWO), replies(waterAround(FLEET_ONE).take(shotsOfTwo)))

        // when
        val ended = matchBetween(one, two, recorder).play()

        // then
        assertEquals(MatchEnded(Player.ONE, EndReason.ALL_SHIPS_SUNK), ended)
        assertEquals(ended, recorder.events.last())
        assertEquals(1, recorder.events.count { it is MatchEnded })
        assertEquals(shotsOfOne + shotsOfTwo, shotsFired().size)
        assertEquals(Shot(Position(4, 0), ShotResult.SUNK, FLEET_TWO.last()), one.shotResults.last())
        assertEquals(shotsOfOne, one.offeredPositions.size)
        assertEquals(shotsOfTwo, two.offeredPositions.size)
    }

    private fun oneShotThenForfeit(): ScriptedBot =
        ScriptedBot(replies(FLEET_ONE), replies(listOf(corner)) + FORFEIT_BY_INVALID_SHOTS)

    private fun shotsFired(): List<ShotFired> = recorder.events.filterIsInstance<ShotFired>()
}
