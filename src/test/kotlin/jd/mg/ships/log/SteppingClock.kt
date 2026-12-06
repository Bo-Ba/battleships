package jd.mg.ships.log

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

internal class SteppingClock(private var next: Instant, private val zone: ZoneId) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = SteppingClock(next, zone)

    override fun instant(): Instant {
        val current = next
        next = next.plus(Duration.ofMillis(1))
        return current
    }
}
