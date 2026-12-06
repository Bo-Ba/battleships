package jd.mg.ships.bot

import kotlin.random.Random

internal class DensityShotStrategy(private val random: Random) {
    fun counts(knowledge: OpponentKnowledge): IntArray {
        val counts = IntArray(CELL_COUNT)
        for (size in knowledge.remainingSizes) {
            for (placement in PlacementCatalog.forSize(size)) {
                if (knowledge.isPossible(placement)) {
                    for (cell in placement.cells) counts[cell]++
                }
            }
        }
        return counts
    }
}
