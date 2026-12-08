package jd.mg.ships

import jd.mg.ships.game.EndReason
import jd.mg.ships.game.FixedCoin
import jd.mg.ships.game.Match
import jd.mg.ships.game.MatchEvent.MatchEnded
import jd.mg.ships.game.Player
import jd.mg.ships.game.ScriptedBot
import jd.mg.ships.game.replies
import jd.mg.ships.log.GameLog
import jd.mg.ships.log.SampleLog
import jd.mg.ships.log.SteppingClock
import jd.mg.ships.tournament.api.Position
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class SampleMatchReplayTest {
    @Test
    fun `the sample's moves played through the engine reproduce the sample log byte for byte`() {
        // given
        val output = StringBuilder()
        val log = GameLog(SteppingClock(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC), output)
        val one = ScriptedBot(replies(SampleLog.playerOneFleet), replies(shotsOf(Player.ONE)))
        val two = ScriptedBot(replies(SampleLog.playerTwoFleet), replies(shotsOf(Player.TWO)))

        // when
        val ended = Match(one, two, FixedCoin(true), nanoTime = { 0L }, log).play()

        // then
        assertEquals(MatchEnded(SampleLog.winner, EndReason.ALL_SHIPS_SUNK), ended)
        assertEquals(SampleLog.text, output.toString())
    }

    private fun shotsOf(player: Player): List<Position> =
        SampleLog.shots.filter { it.player == player }.map { it.shot.position }
}
