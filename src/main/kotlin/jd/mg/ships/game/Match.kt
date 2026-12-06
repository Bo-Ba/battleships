package jd.mg.ships.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

private const val INVALID_MOVES_TO_LOSE = 3
private val MOVE_TIME_LIMIT = 500.milliseconds

internal val Player.opponent: Player
    get() = when (this) {
        Player.ONE -> Player.TWO
        Player.TWO -> Player.ONE
    }

internal class Match(
    private val playerOne: Bot,
    private val playerTwo: Bot,
    private val random: Random,
    private val nanoTime: () -> Long,
    private val listener: MatchListener,
) {
    fun play(): MatchEvent.MatchEnded {
        val ended = placeFleetsAndShoot()
        listener.onEvent(ended)
        return ended
    }

    private fun placeFleetsAndShoot(): MatchEvent.MatchEnded {
        val boards = mutableMapOf<Player, Board>()
        for (player in Player.entries) {
            when (val placement = placeFleet(player)) {
                is Outcome.Completed -> boards[player] = Board(placement.value)
                is Outcome.Forfeited -> return MatchEvent.MatchEnded(player.opponent, placement.reason)
            }
        }
        return shootUntilAllSunk(boards)
    }

    private fun placeFleet(player: Player): Outcome<List<ShipPlacement>> {
        val bot = botOf(player)
        val fleet = mutableListOf<ShipPlacement>()
        val remainingSizes = FleetRules.SHIP_SIZES.toMutableList()
        while (remainingSizes.isNotEmpty()) {
            val move = requestMove(
                ask = { bot.placeShip(fleet.toList(), remainingSizes.sortedDescending()) },
                accept = { ship -> ship.takeIf { FleetRules.violationOf(it, fleet, remainingSizes) == null } },
            )
            when (move) {
                is Outcome.Completed -> {
                    fleet += move.value
                    remainingSizes.remove(move.value.size)
                    listener.onEvent(MatchEvent.ShipPlaced(player, move.value))
                }
                is Outcome.Forfeited -> return move
            }
        }
        return Outcome.Completed(fleet.toList())
    }

    private fun shootUntilAllSunk(boards: Map<Player, Board>): MatchEvent.MatchEnded {
        var shooter = tossCoin()
        while (true) {
            val bot = botOf(shooter)
            val target = boards.getValue(shooter.opponent)
            val move = requestMove(
                ask = { bot.chooseShot(target.availablePositions()) },
                accept = target::shoot,
            )
            when (move) {
                is Outcome.Completed -> {
                    listener.onEvent(MatchEvent.ShotFired(shooter, move.value))
                    if (!deliverResult(bot, move.value)) {
                        return MatchEvent.MatchEnded(shooter.opponent, EndReason.BOT_FAILURE)
                    }
                    if (target.allSunk) return MatchEvent.MatchEnded(shooter, EndReason.ALL_SHIPS_SUNK)
                }
                is Outcome.Forfeited -> return MatchEvent.MatchEnded(shooter.opponent, move.reason)
            }
            shooter = shooter.opponent
        }
    }

    private fun tossCoin(): Player = if (random.nextBoolean()) Player.ONE else Player.TWO

    private fun <T : Any, R : Any> requestMove(ask: () -> T, accept: (T) -> R?): Outcome<R> {
        repeat(INVALID_MOVES_TO_LOSE) {
            val startedAt = nanoTime()
            val answer = requestAnswerOrNull(ask)
            val elapsed = (nanoTime() - startedAt).nanoseconds
            if (elapsed > MOVE_TIME_LIMIT) return Outcome.Forfeited(EndReason.TIME_LIMIT)
            val accepted = answer?.let(accept)
            if (accepted != null) return Outcome.Completed(accepted)
        }
        return Outcome.Forfeited(EndReason.INVALID_MOVES)
    }

    private fun <T : Any> requestAnswerOrNull(ask: () -> T): T? =
        try {
            ask()
        } catch (e: Exception) {
            null
        }

    private fun deliverResult(bot: Bot, shot: Shot): Boolean =
        try {
            bot.onShotResult(shot)
            true
        } catch (e: Exception) {
            false
        }

    private fun botOf(player: Player): Bot =
        when (player) {
            Player.ONE -> playerOne
            Player.TWO -> playerTwo
        }
}

private sealed interface Outcome<out T> {
    class Completed<out T>(val value: T) : Outcome<T>
    class Forfeited(val reason: EndReason) : Outcome<Nothing>
}
