package jd.mg.ships.log

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class LogFileNameTest {
    @Test
    fun `file name carries the date and time of the match start`() {
        val clock = Clock.fixed(Instant.parse("2026-11-19T19:59:48Z"), ZoneOffset.UTC)

        assertEquals("ships-game-20261119-195948.log", formatLogFileName(clock))
    }

    @Test
    fun `file name zero pads every date and time field`() {
        val clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC)

        assertEquals("ships-game-20260102-030405.log", formatLogFileName(clock))
    }

    @Test
    fun `file name uses the local time in the clock's zone`() {
        val clock = Clock.fixed(Instant.parse("2026-11-19T18:59:48Z"), ZoneId.of("Europe/Warsaw"))

        assertEquals("ships-game-20261119-195948.log", formatLogFileName(clock))
    }
}
