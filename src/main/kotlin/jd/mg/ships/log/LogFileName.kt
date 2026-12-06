package jd.mg.ships.log

import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fileTimestampFormat = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

internal fun formatLogFileName(clock: Clock): String =
    "ships-game-${fileTimestampFormat.format(LocalDateTime.now(clock))}.log"
