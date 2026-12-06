package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position
import kotlin.random.Random

internal interface ShotStrategy {
    fun chooseShot(knowledge: OpponentKnowledge, availablePositions: List<Position>): Position
}

internal fun densestAvailablePosition(counts: IntArray, availablePositions: List<Position>, random: Random): Position {
    var highestCount = Int.MIN_VALUE
    val densest = mutableListOf<Position>()
    for (position in availablePositions) {
        val count = counts[position.toCell()]
        if (count > highestCount) {
            highestCount = count
            densest.clear()
        }
        if (count == highestCount) densest.add(position)
    }
    return densest.random(random)
}
