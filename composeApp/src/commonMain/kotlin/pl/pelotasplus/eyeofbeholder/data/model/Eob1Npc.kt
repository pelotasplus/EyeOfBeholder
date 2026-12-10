package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The nine people the first game can take along, in the order its meetings
 * and its bones number them: bones worth n are the remains of the n-th.
 *
 * Every number here is data. Nothing works them out, and a digit changed by
 * eye is caught only by the test that lists them row by row.
 *
 * What one carries is named by the ITEM.DAT entry it is a copy of. Making
 * them ready copies each entry afresh, so the pattern stays where it was.
 */
enum class Eob1Npc(private val record: Champion, private val kit: List<Pair<CarrySlot, ItemIndex>> = emptyList()) {
    ANYA(
        npc("Anya", -1, HitPoints(45, 45), Race.HUMAN, Sex.FEMALE, CharacterClass.FIGHTER, Alignment.CHAOTIC_GOOD,
            level = 4, experience = 8000, scores = listOf(18, 59, 5, 11, 14, 16, 9)),
    ),
    BEOHRAM(
        npc("Beohram", -2, HitPoints(55, 55), Race.HUMAN, Sex.MALE, CharacterClass.FIGHTER, Alignment.LAWFUL_GOOD,
            level = 7, experience = 78000, scores = listOf(17, 0, 9, 15, 13, 18, 17)),
    ),
    KIRATH(
        npc("Kirath", -3, HitPoints(20, 20), Race.HALF_ELF, Sex.MALE, CharacterClass.MAGE, Alignment.TRUE_NEUTRAL,
            level = 7, experience = 70000, scores = listOf(11, 0, 17, 13, 18, 8, 12))
            .copy(knownMageSpells = mageSpellsWrittenIn(0x00B3126BL, SpellList.EOB1)),
    ),

    // A cleric has no mage's book; reading every spell into one would fill it
    // with cleric spells too, as the mage list runs on into them.
    ILERIA(
        npc("Ileria", -4, HitPoints(52, 52), Race.HALF_ELF, Sex.MALE, CharacterClass.CLERIC, Alignment.LAWFUL_GOOD,
            level = 6, experience = 20000, scores = listOf(10, 0, 12, 9, 15, 17, 17)),
    ),
    TYRRA(
        npc("Tyrra", -5, HitPoints(45, 45), Race.HUMAN, Sex.FEMALE, CharacterClass.RANGER, Alignment.CHAOTIC_GOOD,
            level = 6, experience = 53000, scores = listOf(16, 0, 14, 16, 18, 17, 7)),
    ),
    TOD_UPHILL(
        npc("Tod Uphill", -6, HitPoints(32, 32), Race.HALFLING, Sex.MALE, CharacterClass.THIEF, Alignment.CHAOTIC_NEUTRAL,
            level = 5, experience = 11583, scores = listOf(17, 0, 11, 14, 19, 18, 16)),
    ),
    TAGHOR(
        npc("Taghor", -7, HitPoints(3, 45), Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.NEUTRAL_GOOD,
            level = 5, experience = 16234, scores = listOf(17, 0, 11, 15, 15, 19, 9), food = 25),
        kit = listOf(CarrySlot(0) to AXE, CarrySlot.WORN_ARMOUR to CHAINMAIL, HEAD to DWARF_HELMET),
    ),
    DOHRUM(
        npc("Dohrum", -8, HitPoints(28, 28), Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.LAWFUL_GOOD,
            level = 3, experience = 5024, scores = listOf(18, 29, 13, 11, 16, 17, 14)),
        kit = listOf(
            CarrySlot(0) to AXE, CarrySlot(2) to POTION, CarrySlot(3) to RATIONS, CarrySlot(4) to RATIONS,
            CarrySlot.WORN_ARMOUR to CHAINMAIL, HEAD to DWARF_HELMET,
        ),
    ),
    KEIRGAR(
        npc("Keirgar", -9, HitPoints(3, 45), Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.NEUTRAL_GOOD,
            level = 5, experience = 8000, scores = listOf(18, 92, 15, 15, 12, 19, 17), food = 25),
    ),
    ;

    /** This one in [world], carrying fresh copies of their things, with their armour class worked out from them. */
    fun madeReadyIn(world: GameState, types: ItemTypes): Ready {
        var after = world
        val pack = record.carrying.toMutableList()
        kit.forEach { (slot, pattern) ->
            val made = after.itemCopiedToCarry(pattern) ?: return@forEach
            after = made.world
            pack[slot.index] = made.slot
        }
        val dressed = record.copy(carrying = pack)
        return Ready(after, dressed.copy(armorClass = types.armourClassOf(dressed, after.items)))
    }

    val calledIt: String get() = record.name

    data class Ready(val world: GameState, val champion: Champion)

    companion object {
        fun of(npc: NpcId): Eob1Npc? = entries.getOrNull(npc.value)
    }
}

fun GameState.madeReady(npc: Eob1Npc, types: ItemTypes): Eob1Npc.Ready = npc.madeReadyIn(this, types)

/**
 * The head, where a helmet fits. [CarrySlot.WORN_HELMET] is the wrists, where
 * bracers go, and it is that slot, not this one, that armour class counts.
 */
private val HEAD = CarrySlot(19)

private val AXE = ItemIndex(36)
private val CHAINMAIL = ItemIndex(41)
private val DWARF_HELMET = ItemIndex(43)
private val POTION = ItemIndex(48)
private val RATIONS = ItemIndex(55)

/** Abilities as strength, its percentile, intelligence, wisdom, dexterity, constitution, charisma. */
private fun npc(
    name: String,
    portrait: Int,
    hitPoints: HitPoints,
    race: Race,
    sex: Sex,
    characterClass: CharacterClass,
    alignment: Alignment,
    level: Int,
    experience: Long,
    scores: List<Int>,
    food: Int = 100,
): Champion {
    fun score(at: Int) = Ability(scores[at], scores[at])
    return Champion(
        name = name,
        portrait = PortraitId(portrait),
        abilities = Abilities(score(0), score(1), score(2), score(3), score(4), score(5), score(6)),
        hitPoints = hitPoints,
        armorClass = ArmorClass(10),
        food = Food(food),
        race = race,
        sex = sex,
        characterClass = characterClass,
        alignment = alignment,
        levels = listOf(ClassLevel(level, XpPoints(experience))),
        carrying = CarrySlot.NOTHING_IN_ANY,
        flags = ChampionFlags.JUST_JOINED,
    )
}
