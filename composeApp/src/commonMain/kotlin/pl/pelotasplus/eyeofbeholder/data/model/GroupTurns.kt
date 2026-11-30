package pl.pelotasplus.eyeofbeholder.data.model

/**
 * How often each of a level's four monster groups takes a turn.
 *
 * A level names these in pairs — the first two groups share one wait, the last
 * two another — and a pair it leaves out keeps twenty ticks. So two monsters
 * of the same kind can move at different speeds on different floors, and a
 * floor's slow guardian is slow because its group is, not because of anything
 * about the creature.
 */
data class GroupTurns(private val every: List<Ticks> = List(GROUPS) { UNLESS_SAID }) {

    init {
        require(every.size == GROUPS) { "There are $GROUPS groups, not ${every.size}" }
    }

    fun of(group: Int): Ticks = every[group and 3]

    /** The same, with the pair of groups [pair] named in the file waiting [wait]. */
    fun withPair(pair: Int, wait: Ticks): GroupTurns {
        require(pair in 0 until GROUPS / 2) { "No pair $pair: there are ${GROUPS / 2}" }
        return GroupTurns(
            every.mapIndexed { group, was -> if (group / 2 == pair) wait else was },
        )
    }

    companion object {
        const val GROUPS = 4
        val UNLESS_SAID = Ticks(20)
    }
}
