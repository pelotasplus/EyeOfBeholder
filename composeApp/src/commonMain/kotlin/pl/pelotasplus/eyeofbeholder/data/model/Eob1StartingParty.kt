package pl.pelotasplus.eyeofbeholder.data.model

import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass.MAGE

/** The six slots a new game opens with, and the item table they carry from. */
data class StartingParty(val champions: List<Champion>, val items: List<Item>)

/**
 * The party a new first game starts with.
 *
 * The first game ships no ready-made party, so these are the second game's
 * four, made as the first game's character creation makes anybody: at its
 * starting levels for 5000 experience, every hit die taken at its best rather
 * than rolled, and the kit it hands each class.
 *
 * What they carry are copies of ITEM.DAT's patterns, made in its empty slots
 * first and past its end after, so every other entry keeps its index.
 */
fun eob1StartingParty(itemsDat: List<Item>, types: ItemTypes): StartingParty {
    val items = laidOut(itemsDat).toMutableList()

    fun copyOf(entry: Int): ItemIndex {
        val made = itemsDat[entry].copy(location = Item.CARRIED, level = Item.CARRIED_LEVEL)
        val free = items.indexOfFirst { !it.exists }.takeIf { it > 0 }
        if (free == null) items += made else items[free] = made
        return ItemIndex(free ?: items.lastIndex)
    }

    val carrying = FOUR.map { CarrySlot.NOTHING_IN_ANY.toMutableList() }
    carrying.first()[LETTER_SLOT] = copyOf(LETTER_OF_MARQUE)

    val four = FOUR.mapIndexed { at, recruit ->
        val slots = carrying[at]
        slots[RATIONS_SLOT] = copyOf(IRON_RATIONS)
        recruit.kit().forEach { kit -> kit.into(slots)?.let { slots[it] = copyOf(kit.entryFor(recruit)) } }

        val made = recruit.atTheirStartingLevels().copy(carrying = slots)
        made.copy(armorClass = types.armourClassOf(made, items))
    }

    return StartingParty(
        champions = four + List(Champion.PARTY_SLOTS - four.size) { Champion.NOBODY },
        items = items,
    )
}

private fun Champion.atTheirStartingLevels(): Champion {
    val cls = characterClass ?: return this
    val classes = cls.levelledIn
    val start = START_LEVELS[cls.ordinal]
    val bonus = constitutionHitPointBonus()

    val levels = classes.mapIndexed { index, _ -> ClassLevel(start[index], STARTING_EXPERIENCE / classes.size) }
    val hitPoints = classes.withIndex().sumOf { (index, one) ->
        val progression = one.progression
        (1..start[index]).sumOf { level ->
            (progression.hitPointsGained(level, progression.hitDie.sides, bonus) / classes.size).coerceAtLeast(1)
        }
    }

    return copy(
        levels = levels,
        hitPoints = HitPoints(hitPoints, hitPoints),
        knownMageSpells = if (MAGE in classes) NEW_MAGES_BOOK else emptySet(),
    )
}

/**
 * One thing a class is given, and the slot it goes in. A thing with no slot
 * goes in the first empty hand, or the third slot when both are full.
 */
private data class Kit(val entry: Int, val slot: Int? = null) {

    /** Which slot it goes in, or null where that slot is taken and it is not given. */
    fun into(slots: List<ItemIndex>): Int? {
        var at = slot ?: (0..1).firstOrNull { !slots[it].isSomething } ?: OVERFLOW_SLOT
        if (at != OVERFLOW_SLOT) return at.takeIf { !slots[it].isSomething }
        while (slots[at].isSomething) at++
        return at
    }

    fun entryFor(who: Champion): Int = if (entry == SHORT_SWORD && who.race == Race.DWARF) AXE else entry
}

private fun Champion.kit(): List<Kit> =
    characterClass?.let { CLASS_KITS[it.ordinal] }.orEmpty().map { KITS[it] }

private val STARTING_EXPERIENCE = XpPoints(5000)

private const val LETTER_SLOT = 2
private const val RATIONS_SLOT = 3
private const val OVERFLOW_SLOT = 2

private const val IRON_RATIONS = 10
private const val LETTER_OF_MARQUE = 35
private const val SHORT_SWORD = 5
private const val AXE = 36

/**
 * The spells a new mage's book holds, the first game's 0x26C: its third,
 * fourth, sixth, seventh and tenth.
 */
private val NEW_MAGES_BOOK = setOf(
    Spell.DETECT_MAGIC,
    Spell.MAGIC_MISSILE,
    Spell.SHIELD,
    Spell.SHOCKING_GRASP,
    Spell.MELFS_ACID_ARROW,
)

/*
 * The tables below are data, one row per class in CharacterClass order. A
 * digit changed by eye has nothing to catch it but the starting-party test.
 */

/** The level a new character has in each of their classes. */
private val START_LEVELS = listOf(
    listOf(3), listOf(3), listOf(3), listOf(3), listOf(3), listOf(4),
    listOf(2, 2), listOf(2, 3), listOf(2, 2), listOf(1, 1, 2), listOf(3, 2),
    listOf(2, 3), listOf(1, 2, 1), listOf(2, 2), listOf(2, 2),
)

private val KITS = listOf(
    Kit(1, 17), Kit(2, 17), Kit(46), Kit(4), Kit(SHORT_SWORD), Kit(6, 2),
    Kit(7), Kit(8), Kit(9, 21), Kit(10, 2), Kit(31, 2),
)

/** Which of [KITS] each class is given, in the order they are handed out. */
private val CLASS_KITS = listOf(
    listOf(4, 8, 0), listOf(4, 3, 0), listOf(4, 10, 0, 8), listOf(3, 6, 1), listOf(2, 7, 0),
    listOf(4, 5, 0), listOf(4, 7, 0, 8), listOf(4, 5, 0, 8), listOf(4, 6, 8, 8), listOf(4, 6, 5, 8),
    listOf(3, 6, 5), listOf(2, 7, 5, 0), listOf(4, 6, 7, 0), listOf(4, 3, 7, 0), listOf(2, 6, 7, 1),
)

private fun recruit(
    name: String,
    race: Race,
    sex: Sex,
    characterClass: CharacterClass,
    alignment: Alignment,
    portrait: Int,
    abilities: List<Int>,
): Champion {
    fun score(at: Int) = Ability(abilities[at], abilities[at])
    return Champion.NOBODY.copy(
        name = name,
        portrait = PortraitId(portrait),
        abilities = Abilities(score(0), score(1), score(2), score(3), score(4), score(5), score(6)),
        armorClass = ArmorClass(0),
        food = Food(FULL),
        race = race,
        sex = sex,
        characterClass = characterClass,
        alignment = alignment,
        flags = ChampionFlags.JUST_JOINED,
    )
}

private const val FULL = 100

/** The second game's quick start four; abilities as strength, its percentile, int, wis, dex, con, cha. */
private val FOUR = listOf(
    recruit("PERICLES", Race.HUMAN, Sex.MALE, CharacterClass.PALADIN, Alignment.LAWFUL_GOOD, 2,
        listOf(18, 80, 9, 16, 15, 17, 17)),
    recruit("\"STUMPY\"", Race.DWARF, Sex.MALE, CharacterClass.FIGHTER_THIEF, Alignment.TRUE_NEUTRAL, 24,
        listOf(18, 78, 10, 6, 17, 19, 3)),
    recruit("WOLFSPIRIT", Race.HALF_ELF, Sex.MALE, CharacterClass.CLERIC, Alignment.LAWFUL_GOOD, 0,
        listOf(15, 0, 11, 18, 16, 16, 13)),
    recruit("LAURANN", Race.ELF, Sex.FEMALE, CharacterClass.MAGE, Alignment.CHAOTIC_GOOD, 29,
        listOf(12, 0, 18, 10, 19, 11, 15)),
)
