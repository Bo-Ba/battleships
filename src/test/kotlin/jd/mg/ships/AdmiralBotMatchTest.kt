package jd.mg.ships

import jd.mg.ships.bot.AdmiralBot
import jd.mg.ships.bot.FleetPlanner
import jd.mg.ships.bot.GameRules
import jd.mg.ships.bot.STOPPED_CLOCK
import jd.mg.ships.game.Board
import jd.mg.ships.game.EndReason
import jd.mg.ships.game.EventRecorder
import jd.mg.ships.game.Match
import jd.mg.ships.game.MatchEvent
import jd.mg.ships.game.MatchEvent.ShotFired
import jd.mg.ships.game.Player
import jd.mg.ships.log.GameLog
import jd.mg.ships.log.SteppingClock
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdmiralBotMatchTest {
    private val moveTimeBudgetMillis = 50.0
    private val time = """\d{2}:\d{2}:\d{2}\.\d{3}"""
    private val ship = """size=[2-5] pos=\(\d,\d\) dir=(horizontal|vertical)"""
    private val shot = """pos=\(\d,\d\) result=(miss|hit|sunk ship-size=[2-5])"""
    private val gameOverPattern =
        Regex("""$time game-over: result=(win|loss) total-shots=(\d+) enemy-total-shots=(\d+)""")
    private val linePatterns = mapOf(
        "place-ship" to Regex("$time place-ship: $ship"),
        "shot" to Regex("$time shot: $shot"),
        "enemy-shot" to Regex("$time enemy-shot: $shot"),
        "game-over" to gameOverPattern,
        "enemy-ship" to Regex("$time enemy-ship: $ship"),
    )

    @Test
    fun `seeded matches end with every ship sunk and no rejected move`() {
        // then
        rounds.flatten().forEach { played ->
            assertEquals(EndReason.ALL_SHIPS_SUNK, played.endReason, "seed ${played.seed}")
            for ((player, bot) in played.bots) {
                assertEquals(GameRules.SHIP_SIZES.size, bot.placeShipCalls, "seed ${played.seed}: ships of $player")
                assertEquals(played.shotsFiredBy(player), bot.chooseShotCalls, "seed ${played.seed}: shots of $player")
            }
        }
    }

    @Test
    fun `the slowest move of the best of three identical rounds stays within the time budget`() {
        // when
        val slowestMoveMillis = rounds.minOf { round -> round.maxOf { it.slowestMoveMillis } }

        // then
        assertTrue(slowestMoveMillis < moveTimeBudgetMillis, "the slowest move took $slowestMoveMillis ms")
    }

    @Test
    fun `the log of a real match has the shape of the sample log`() {
        // given
        val output = StringBuilder()
        val log = GameLog(SteppingClock(Instant.parse("2026-12-06T10:00:00Z"), ZoneOffset.UTC), output)

        // when
        Match(AdmiralBot(Random(7)), AdmiralBot(Random(8)), Random(7), System::nanoTime, log).play()

        // then
        val lines = output.toString().removeSuffix("\n").split("\n")
        val types = lines.map { it.substringAfter(" ").substringBefore(":") }
        lines.zip(types).forEach { (line, type) ->
            assertTrue(linePatterns[type]?.matches(line) == true, "unexpected log line: $line")
        }
        val shots = types.drop(GameRules.SHIP_SIZES.size).takeWhile { it == "shot" || it == "enemy-shot" }
        val gameOverIndex = GameRules.SHIP_SIZES.size + shots.size
        assertEquals(GameRules.SHIP_SIZES.map { "place-ship" }, types.take(GameRules.SHIP_SIZES.size))
        assertTrue(shots.zipWithNext().all { (earlier, later) -> earlier != later }, "shots do not alternate: $shots")
        assertEquals(listOf("game-over") + GameRules.SHIP_SIZES.map { "enemy-ship" }, types.drop(gameOverIndex))
        val lastShot = lines[gameOverIndex - 1]
        assertTrue("result=sunk" in lastShot, "the last shot does not sink: $lastShot")
        val (result, totalShots, enemyTotalShots) = gameOverPattern.matchEntire(lines[gameOverIndex])!!.destructured
        assertEquals(shots.count { it == "shot" }, totalShots.toInt())
        assertEquals(shots.count { it == "enemy-shot" }, enemyTotalShots.toInt())
        assertEquals(if (shots.last() == "shot") "win" else "loss", result)
    }

    @Test
    fun `the bot sinks a uniformly drawn fleet in 51 to 54 shots on average`() {
        // when
        val meanShots = (0 until 300).map { seed -> shotsToSinkFleet(seed) }.average()

        // then
        assertTrue(meanShots in 51.0..54.5, "mean shots to sink a fleet: $meanShots")
    }

    private fun shotsToSinkFleet(seed: Int): Int {
        val board = Board(FleetPlanner(Random(seed), nanoTime = STOPPED_CLOCK).plan(emptyList(), GameRules.SHIP_SIZES))
        val bot = AdmiralBot(Random(seed + 1000))
        var shots = 0
        while (!board.allSunk) {
            val position = bot.chooseShot(board.availablePositions())
            bot.onShotResult(checkNotNull(board.shoot(position)) { "The bot shot at the unavailable $position" })
            shots++
        }
        return shots
    }

    private class PlayedMatch(
        val seed: Int,
        val endReason: EndReason,
        private val events: List<MatchEvent>,
        val bots: Map<Player, TimedBot>,
    ) {
        val slowestMoveMillis: Double = bots.values.maxOf { it.slowestMoveNanos } / 1_000_000.0

        fun shotsFiredBy(player: Player): Int = events.count { it is ShotFired && it.player == player }
    }

    private class TimedBot(private val bot: Bot) : Bot {
        var placeShipCalls = 0
            private set
        var chooseShotCalls = 0
            private set
        var slowestMoveNanos = 0L
            private set

        override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
            placeShipCalls++
            return timed { bot.placeShip(ownFleet, remainingShipSizes) }
        }

        override fun chooseShot(availablePositions: List<Position>): Position {
            chooseShotCalls++
            return timed { bot.chooseShot(availablePositions) }
        }

        override fun onShotResult(shot: Shot) = bot.onShotResult(shot)

        private fun <T> timed(move: () -> T): T {
            val start = System.nanoTime()
            val answer = move()
            slowestMoveNanos = maxOf(slowestMoveNanos, System.nanoTime() - start)
            return answer
        }
    }

    private companion object {
        val rounds: List<List<PlayedMatch>> by lazy { List(3) { (0 until 30).map { seed -> play(seed) } } }

        fun play(seed: Int): PlayedMatch {
            val recorder = EventRecorder()
            val one = TimedBot(AdmiralBot(Random(seed)))
            val two = TimedBot(AdmiralBot(Random(seed + 1000)))
            val ended = Match(one, two, Random(seed), System::nanoTime, recorder).play()
            val bots = mapOf(Player.ONE to one, Player.TWO to two)
            return PlayedMatch(seed, ended.reason, recorder.events.toList(), bots)
        }
    }
}
