package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Which of the games is being played.
 *
 * @property folder where its staged data lives, under `files/`, and the name
 *   a launch asks for it by
 * @property startingLevel where a new game opens, with the party at
 *   [startingAt] facing [startingFacing]
 * @property wayOut the last of a list of names, which chooses none of them
 */
enum class GameTitle(
    val folder: String,
    val title: String,
    val startingLevel: String,
    val startingAt: Location,
    val startingFacing: Direction,
    val itemShapes: ItemShapes,
    val itemClasses: ItemClasses,
    val playField: PlayFieldLayout,
    val monsterRules: MonsterRules,
    val spells: SpellList,
    val magicWords: MagicWords,
    val spellRules: SpellRules,
    val wayOut: String,
) {
    // square 490 of the first level
    EOB1(
        "eob1", "Eye of the Beholder", "LEVEL1.INF", Location(10, 15), Direction.NORTH,
        ItemShapes.EOB1, ItemClasses.EOB1, PlayFieldLayout.EOB1, MonsterRules.EOB1, SpellList.EOB1,
        MagicWords.EOB1, SpellRules.EOB1, wayOut = "CANCEL",
    ),
    EOB2(
        "eob2", "Eye of the Beholder II", "LEVEL4.INF", Location(11, 5), Direction.SOUTH,
        ItemShapes.EOB2, ItemClasses.EOB2, PlayFieldLayout.EOB2, MonsterRules.EOB2, SpellList.EOB2,
        MagicWords.EOB2, SpellRules.EOB2, wayOut = NpcMeeting.ABORT,
    );

    companion object {
        /** The game a launch named, or null for one it did not, or named wrong. */
        fun fromName(name: String?): GameTitle? =
            entries.firstOrNull { it.folder.equals(name, ignoreCase = true) }
    }
}
