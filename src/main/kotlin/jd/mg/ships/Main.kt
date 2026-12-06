package jd.mg.ships

import jd.mg.ships.bot.AdmiralBot
import jd.mg.ships.game.Match
import jd.mg.ships.log.GameLog
import jd.mg.ships.log.formatLogFileName
import java.io.File
import java.time.Clock
import kotlin.random.Random

fun main() {
    val clock = Clock.systemDefaultZone()
    val logFile = File(formatLogFileName(clock))
    val ended = logFile.bufferedWriter().use { log ->
        Match(AdmiralBot(), AdmiralBot(), Random.Default, System::nanoTime, GameLog(clock, log)).play()
    }
    println("Player ${ended.winner} won (${ended.reason}). Match log: ${logFile.name}")
}
