package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Position

internal interface ShotStrategy {
    fun chooseShot(knowledge: OpponentKnowledge, availablePositions: List<Position>): Position
}
