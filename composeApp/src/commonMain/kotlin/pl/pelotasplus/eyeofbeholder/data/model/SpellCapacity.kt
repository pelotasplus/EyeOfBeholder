package pl.pelotasplus.eyeofbeholder.data.model

/**
 * How many spells of each level a champion may have chosen at once, and which
 * spells they may choose from, read off a game's [SpellList.SlotTables].
 */
object SpellCapacity {

    /**
     * Places on each of the eight pages of [discipline] for [champion].
     *
     * A mage's come from their mage level, doubled on the fourth and fifth
     * pages by a ring of wizardry. A cleric's come from their cleric level,
     * with a wisdom bonus on any page that already has a place. A paladin
     * prays from a table of their own, and only for a few spells — see
     * [mayChoose]. Anybody else has none.
     */
    fun of(
        champion: Champion,
        discipline: Discipline,
        wearingWizardry: Boolean = false,
        list: SpellList = SpellList.EOB2,
    ): List<Int> {
        val tables = list.slots
        return when (discipline) {
            Discipline.MAGE -> {
                val level = champion.levelIn(CharacterClass.MAGE)
                val row = tables.rowOf(tables.mage, level)
                if (!wearingWizardry) row
                else row.mapIndexed { page, places -> if (page in WIZARDRY_DOUBLES) places * 2 else places }
            }

            Discipline.CLERIC -> {
                val cleric = champion.levelIn(CharacterClass.CLERIC)
                val paladin = champion.levelIn(CharacterClass.PALADIN)
                when {
                    cleric != null -> {
                        val bonus = tables.wisdomBonus(champion.abilities.wisdom.current)
                        tables.rowOf(tables.cleric, cleric).mapIndexed { page, places ->
                            if (places == 0) 0 else places + bonus[page]
                        }
                    }

                    paladin != null -> tables.rowOf(tables.paladin, paladin)
                    else -> NONE
                }
            }
        }
    }

    /**
     * Whether [champion] may choose [spell] at all, whatever room they have.
     *
     * A mage chooses only from what is written in their book. A cleric or a
     * paladin prays from their own mask over the cleric's list.
     */
    fun mayChoose(champion: Champion, discipline: Discipline, spell: Spell, list: SpellList = SpellList.EOB2): Boolean {
        if (pageOf(spell, discipline, list) == null) return false

        val bit = 1L shl (discipline.numberOf(spell, list) - 1)
        return when (discipline) {
            Discipline.MAGE -> spell in champion.knownMageSpells
            Discipline.CLERIC -> when {
                champion.levelIn(CharacterClass.CLERIC) != null -> list.slots.clericMayPrayFor and bit != 0L
                champion.levelIn(CharacterClass.PALADIN) != null -> list.slots.paladinMayPrayFor and bit != 0L
                else -> false
            }
        }
    }

    /**
     * Which page [spell] goes on — its level, counted from nought — or none
     * for a spell that is never chosen: turn undead, which is always there.
     */
    fun pageOf(spell: Spell, discipline: Discipline, list: SpellList = SpellList.EOB2): Int? {
        val levels = when (discipline) {
            Discipline.MAGE -> list.mageLevels
            Discipline.CLERIC -> list.clericLevels
        }
        val level = levels.getOrNull(discipline.numberOf(spell, list) - 1) ?: return null
        return (level - 1).takeIf { it >= 0 }
    }

    /** A level's row, eight pages wide; past the table's end the last row holds. */
    private fun SpellList.SlotTables.rowOf(table: List<Int>, level: Int?): List<Int> {
        if (level == null || level < 1) return NONE
        val row = minOf(level, table.size / columns) - 1
        return List(SpellPages.PAGES) { page -> if (page < columns) table[row * columns + page] else 0 }
    }

    /**
     * The bonus row for a wisdom: none below thirteen, and the last row the
     * table has for anything above it.
     */
    private fun SpellList.SlotTables.wisdomBonus(wisdom: Int): List<Int> {
        val row = (wisdom - WISDOM_WITH_NO_BONUS).coerceIn(0, wisdomBonus.size / columns - 1)
        return List(SpellPages.PAGES) { page -> if (page < columns) wisdomBonus[row * columns + page] else 0 }
    }

    private val NONE = List(SpellPages.PAGES) { 0 }

    /** The pages a ring of wizardry doubles: the fourth and fifth levels. */
    private val WIZARDRY_DOUBLES = setOf(3, 4)

    private const val WISDOM_WITH_NO_BONUS = 12
}
