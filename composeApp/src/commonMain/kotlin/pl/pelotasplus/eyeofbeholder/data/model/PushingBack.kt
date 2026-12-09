package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The world with every monster on the square ahead of the party moved one
 * square further on, each keeping its place on the square and its facing —
 * or null, for "no effect", when nothing stands ahead, something already
 * stands beyond, or the side of the square beyond facing the party would
 * stop a monster walking onto it.
 */
fun GameState.pushedBack(level: Int, subLevel: SubLevel): GameState? {
    val way = party.facing
    val ahead = way.oneStepFrom(party.position)
    val beyond = way.oneStepFrom(ahead)

    val pushed = monsters.filter { it.location == ahead }
    if (pushed.isEmpty()) return null
    if (monsters.any { it.location == beyond }) return null
    if (!subLevel.canBeWalkedOntoByAMonster(wall(level, beyond, way.wallSideFacingBack))) return null

    return pushed.fold(this) { world, monster -> world.monsterMoved(monster.index, beyond, monster.direction, monster.place) }
}
