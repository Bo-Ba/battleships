package jd.mg.ships.bot

internal val STOPPED_CLOCK: () -> Long = { 0L }

internal fun clockAdvancingBy(stepNanos: Long): () -> Long {
    var now = 0L
    return {
        val reading = now
        now += stepNanos
        reading
    }
}
