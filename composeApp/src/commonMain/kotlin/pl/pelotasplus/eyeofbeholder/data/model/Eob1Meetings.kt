package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The first game's meetings, by the number a script names them with. Each is
 * its own short exchange, put through the same questions any script asks.
 *
 * The view is drawn before anyone appears in it: the script usually turns the
 * party to face them just before, and they stand in the view that turn leaves.
 */
internal object Eob1Meetings {

    /** Putting somebody met into the party, room made for them first while [figures] stay in view. */
    fun interface Joining {
        suspend fun join(world: GameState, who: Eob1Npc, figures: List<MetFigure>): GameState
    }

    class Floor(val level: Int, val dice: Dice, val types: ItemTypes?)

    /** The world after meeting [npc], or null for a meeting not written yet. */
    suspend fun held(npc: NpcId, state: GameState, stage: ScriptStage, floor: Floor, joining: Joining): GameState? {
        val meeting = MEETINGS[npc] ?: return null
        stage.show(state)
        return Held(stage, floor, joining).meeting(state)
    }

    private class Held(val stage: ScriptStage, val floor: Floor, val joining: Joining) {

        /** A speech that is only read, on MORE. */
        suspend fun reads(text: DialogueTextId, vararg figures: MetFigure) {
            stage.ask(question(text, listOf(DialogueScene.MORE), figures.toList(), waitsToBeRead = true))
        }

        /** The same, for words that are not one of the dungeon's speeches. */
        suspend fun reads(spoken: String, vararg figures: MetFigure) {
            stage.ask(question(null, listOf(DialogueScene.MORE), figures.toList(), waitsToBeRead = true, spoken = spoken))
        }

        /** A copy of ITEM.DAT's [entry] put down in one of the corners ahead of the party. */
        fun given(world: GameState, entry: ItemIndex): GameState =
            world.itemCopied(entry, floor.level, world.party.position, world.letGoOf(world.party.facing, floor.dice))

        /** Which of [words] was chosen, counted from zero. */
        suspend fun asks(text: DialogueTextId, words: List<String>, vararg figures: MetFigure): Int =
            stage.ask(question(text, words, figures.toList(), waitsToBeRead = false)).number - 1

        suspend fun asks(spoken: String, words: List<String>, vararg figures: MetFigure): Int =
            stage.ask(question(null, words, figures.toList(), waitsToBeRead = false, spoken = spoken)).number - 1

        /**
         * Somebody raised from their bones, who stands beside the cleric and
         * is asked to join. Their bones are gone before the question, so
         * turning them down loses them.
         */
        suspend fun raisedFromBones(world: GameState, who: Eob1Npc): GameState {
            val n = who.ordinal
            val beside = arrayOf(
                standing(CLERIC, middle = LEFT_OF_TWO),
                standing(RAISED_BODY[n], middle = RIGHT_OF_TWO),
                standing(RAISED_HEAD[n], middle = RIGHT_OF_TWO, feet = RAISED_HEAD_FEET[n]),
            )
            val left = world.withoutBonesOf(NpcId(n))
            val yes = asks(DialogueTextId(32 + 2 * n), listOf(NpcMeeting.YES, NpcMeeting.NO), *beside) == 0
            if (!yes) {
                reads(DialogueTextId(33 + 2 * n), *beside)
                return left
            }
            reads("${who.calledIt} joins the party.", *beside)
            return joining.join(left, who, beside.toList())
        }

        suspend fun offeredAPlace(
            world: GameState,
            who: Eob1Npc,
            asks: DialogueTextId,
            agreed: DialogueTextId,
            refused: DialogueTextId,
            vararg figures: MetFigure,
        ): GameState {
            val yes = asks(asks, listOf(NpcMeeting.YES, NpcMeeting.NO), *figures) == 0
            reads(if (yes) agreed else refused, *figures)
            return if (yes) joining.join(world, who, figures.toList()) else world
        }

        private fun question(
            text: DialogueTextId?,
            words: List<String>,
            figures: List<MetFigure>,
            waitsToBeRead: Boolean,
            spoken: String? = null,
        ) =
            ScriptQuestion(
                textId = text,
                buttons = emptyList(),
                words = words,
                scene = emptyList(),
                spoken = spoken,
                waitsToBeRead = waitsToBeRead,
                figures = figures,
            )
    }

    private val MEETINGS: Map<NpcId, suspend Held.(GameState) -> GameState> = mapOf(
        // Asked again for as long as the party only talk.
        NpcId(0) to { state ->
            val taghor = standing(WOUNDED_DWARF)
            var world = state
            var tended = false
            while (!tended) {
                val talked = world.isGlobalFlagSet(TALKED_TO_TAGHOR)
                val choice = asks(DialogueTextId(8), if (talked) TEND_OR_LEAVE else TEND_TALK_OR_LEAVE, taghor)
                when {
                    choice == 0 -> {
                        world = offeredAPlace(
                            world,
                            Eob1Npc.TAGHOR,
                            asks = DialogueTextId(12),
                            agreed = DialogueTextId(23),
                            refused = DialogueTextId(2),
                            taghor,
                        ).globalFlagSet(TAGHOR_TENDED)
                        tended = true
                    }
                    choice == 1 && !talked -> {
                        reads(DialogueTextId(1), taghor)
                        world = world.globalFlagSet(TALKED_TO_TAGHOR)
                    }
                    else -> break
                }
            }
            world
        },
        // The quest, the prince's return and the king's potion are each taken
        // up in the same visit, in that order; only a visit that brings none
        // of them ends in a wish of luck.
        NpcId(1) to { state ->
            val armun = standing(ARMUN)
            var world = state
            var answered = false

            if (!world.isGlobalFlagSet(QUEST_ACCEPTED)) {
                val reconsidering = world.isGlobalFlagSet(OFFER_HEARD)
                world = world.globalFlagSet(OFFER_HEARD)
                val heard = reconsidering || asks(DialogueTextId(3), HEAR_OR_LEAVE, armun) == 0
                val offer = if (reconsidering) DialogueTextId(13) else DialogueTextId(4)
                if (heard && asks(offer, HELP_OR_LEAVE, armun) == 0) {
                    repeat(RATIONS_GIVEN) { world = given(world, RATIONS) }
                    world = given(world, STONE_MEDALLION).globalFlagSet(QUEST_ACCEPTED)
                    reads(DialogueTextId(6), armun)
                    world = offeredAPlace(
                        world,
                        Eob1Npc.DOHRUM,
                        asks = DialogueTextId(7),
                        agreed = DialogueTextId(29),
                        refused = DialogueTextId(30),
                        armun,
                    )
                } else {
                    reads(DialogueTextId(5), armun)
                }
                answered = true
            }

            if (!world.isGlobalFlagSet(PRINCE_WELCOMED) && world.champions.any { it.inTheParty && it.portrait == KEIRGARS_FACE }) {
                reads(DialogueTextId(25), armun)
                reads(DialogueTextId(26), armun)
                world = world.globalFlagSet(PRINCE_WELCOMED)
                answered = true
            }

            if (!world.isGlobalFlagSet(KING_WOKEN)) {
                val relieved = world.partyRelievedOf(HEALING_POTION, GameState.ANYTHING)
                if (relieved != world) {
                    reads(DialogueTextId(28), standing(ARMUN, middle = LEFT_OF_TWO), standing(THE_KING_AWAKE, middle = RIGHT_OF_TWO))
                    world = given(relieved, WAND_OF_SLIVIAS).globalFlagSet(KING_WOKEN)
                    answered = true
                }
            }

            if (!answered) reads(GOOD_LUCK, armun)
            world
        },
        // Helps once, and only once the quest is under way.
        NpcId(2) to { state ->
            val cleric = standing(CLERIC)
            when {
                !state.isGlobalFlagSet(QUEST_ACCEPTED) -> state.also { reads(DialogueTextId(24), cleric) }
                state.isGlobalFlagSet(CLERIC_HELPED) -> state.also { reads(DialogueTextId(11), cleric) }
                else -> {
                    val raisable = state.raisable()
                    val choice = if (raisable.isEmpty()) {
                        if (asks(DialogueTextId(9), HEAL_OR_LEAVE, cleric) == 0) ClericAsked.HEAL else ClericAsked.LEAVE
                    } else {
                        ClericAsked.entries[asks(DialogueTextId(9), HEAL_RAISE_OR_LEAVE, cleric)]
                    }
                    when (choice) {
                        ClericAsked.HEAL -> state.healedByTheCleric(floor.dice).globalFlagSet(CLERIC_HELPED)
                        ClericAsked.RAISE -> when (val chosen = raisable.getOrNull(asks(WHICH_RAISED, raisable.map { it.name }, cleric))) {
                            is Raisable.Dead -> state.withChampion(chosen.slot) {
                                it.copy(hitPoints = it.hitPoints.copy(current = it.hitPoints.max))
                            }
                            is Raisable.Bones -> raisedFromBones(state, chosen.who)
                            null -> state
                        }.globalFlagSet(CLERIC_HELPED)
                        ClericAsked.LEAVE -> state
                    }
                }
            }
        },
        // Attacking sets everything on the floor that was waiting to see
        // straying, drow or not. Bribing with nothing leaves them to be met again.
        NpcId(3) to { state ->
            val leader = standing(PATROL_LEADER)
            if (asks(DialogueTextId(18), ATTACK_OR_BRIBE, leader) == 0) {
                state.globalFlagSet(PATROL_DEALT_WITH).globalFlagSet(PATROL_FOUGHT).copy(
                    monsters = state.monsters.map {
                        if (it.standingBy) it.copy(mode = MonsterMode.STRAYING_LEFT.asWritten) else it
                    },
                )
            } else {
                val relieved = state.partyRelievedOf(KENKU_EGG, GameState.ANYTHING)
                val bribed = relieved != state
                reads(if (bribed) DialogueTextId(20) else DialogueTextId(19), leader)
                if (bribed) relieved.globalFlagSet(PATROL_DEALT_WITH) else state
            }
        },
        NpcId(4) to { state ->
            val shindia = standing(SHINDIA)
            val world = when (asks(DialogueTextId(14), KILL_HEAR_OR_LET_GO, shindia)) {
                0 -> state.globalFlagSet(SHINDIA_TO_BE_FOUGHT)
                1 -> state.also { reads(DialogueTextId(15), shindia) }
                else -> state
            }
            world.globalFlagSet(SHINDIA_MET)
        },
        NpcId(5) to { state ->
            val xanathar = standing(XANATHAR, feet = FLOATING)
            val world = if (asks(DialogueTextId(16), SURRENDER_OR_ATTACK, xanathar) == 0) {
                reads(DialogueTextId(17), xanathar)
                state.handsEmptied(floor.level, floor.dice, floor.types)
            } else {
                state
            }
            world.globalFlagSet(XANATHAR_MET)
        },
        NpcId(6) to { state ->
            reads(DialogueTextId(21), standing(DARK_ROBED_MAGE))
            state.globalFlagSet(FlagBit(24))
        },
        // Only leaving him bound lets him be met again.
        NpcId(7) to { state ->
            val keirgar = standing(BOUND_PRINCE)
            when (asks(DialogueTextId(22), FREE_KILL_OR_LEAVE, keirgar)) {
                0 -> offeredAPlace(
                    state,
                    Eob1Npc.KEIRGAR,
                    asks = DialogueTextId(27),
                    agreed = DialogueTextId(44),
                    refused = DialogueTextId(45),
                    keirgar,
                ).globalFlagSet(KEIRGAR_SEEN_TO)
                1 -> {
                    reads(DialogueTextId(31), keirgar)
                    state.globalFlagSet(KEIRGAR_SEEN_TO)
                }
                else -> state
            }
        },
    )

    private sealed interface Raisable {
        val name: String

        data class Dead(val slot: PartySlot, override val name: String) : Raisable

        data class Bones(val who: Eob1Npc) : Raisable {
            override val name: String get() = who.calledIt
        }
    }

    /** The dead among the party, then whoever's bones they carry, nine at most. */
    private fun GameState.raisable(): List<Raisable> {
        val dead = champions.withIndex()
            .filter { (_, who) -> who.inTheParty && who.deadForGood }
            .map { (slot, who) -> Raisable.Dead(PartySlot(slot), who.name) }
        val bones = bonesCarried
            .mapNotNull { whose -> Eob1Npc.of(whose)?.takeIf { it.ordinal < RAISED_BODY.size } }
            .map(Raisable::Bones)
        return (dead + bones).take(MOST_OFFERED)
    }

    /**
     * Up to 1d3+2 of the hurt mended by 1d8+9 each, in party order. Everyone
     * living passed on the way is freed of poison and of being held, hurt or
     * not; the dead and the stone are passed over.
     */
    private fun GameState.healedByTheCleric(dice: Dice): GameState {
        var left = dice.roll(1, 3, 2)
        var world = this
        for (index in champions.indices) {
            if (left == 0) break
            val who = world.champions[index]
            if (!who.inTheParty || who.deadForGood || who.petrified) continue

            val slot = PartySlot(index)
            world = world.championPoisoned(slot, false).poisonNoLongerSlowed(slot).withChampion(slot) { it.paralysed(false) }
            world = world.copy(holding = world.holding.filterNot { it.whose == slot })

            val hp = world.champions[index].hitPoints
            if (hp.current >= hp.max) continue
            left--
            world = world.withChampion(slot) {
                it.copy(hitPoints = hp.copy(current = minOf(hp.current + dice.roll(1, 8, 9), hp.max)))
            }
        }
        return world
    }

    /** In the order of [HEAL_RAISE_OR_LEAVE]. */
    private enum class ClericAsked { HEAL, RAISE, LEAVE }

    private const val MOST_OFFERED = 9
    private val HEAL_OR_LEAVE = listOf("Heal Party", "Leave")
    private val HEAL_RAISE_OR_LEAVE = listOf("Heal Party", "Resurrect Dead", "Leave")
    private const val WHICH_RAISED = "Which should be resurrected?"

    private val TALKED_TO_TAGHOR = FlagBit(13)
    private val TAGHOR_TENDED = FlagBit(14)
    private val OFFER_HEARD = FlagBit(15)
    private val QUEST_ACCEPTED = FlagBit(16)
    private val CLERIC_HELPED = FlagBit(17)
    private val PRINCE_WELCOMED = FlagBit(19)
    private val KING_WOKEN = FlagBit(20)
    private val SHINDIA_TO_BE_FOUGHT = FlagBit(21)
    private val PATROL_DEALT_WITH = FlagBit(22)
    private val SHINDIA_MET = FlagBit(23)
    private val XANATHAR_MET = FlagBit(25)
    private val KEIRGAR_SEEN_TO = FlagBit(26)
    private val PATROL_FOUGHT = FlagBit(27)

    private val TEND_TALK_OR_LEAVE = listOf("Tend his wounds", "Talk", "Leave")
    private val TEND_OR_LEAVE = listOf("Tend his wounds", "Leave")
    private val FREE_KILL_OR_LEAVE = listOf("Free Him", "Kill Him", "Leave")
    private val KILL_HEAR_OR_LET_GO = listOf("Kill her", "Hear her out", "Let her go")
    private val ATTACK_OR_BRIBE = listOf("Attack", "Bribe")
    private val SURRENDER_OR_ATTACK = listOf("Surrender", "Attack")

    private val HEAR_OR_LEAVE = listOf("Hear proposal", "Leave")
    private val HELP_OR_LEAVE = listOf("Help him", "Leave")
    private const val GOOD_LUCK = "\n     I wish you luck in your travels."

    private val KENKU_EGG = ItemTypeId(49)
    private val HEALING_POTION = ItemTypeId(6)
    private val KEIRGARS_FACE = PortraitId(-9)

    /** ITEM.DAT's entries for what Armun and the king hand over, copied each time. */
    private val WAND_OF_SLIVIAS = ItemIndex(32)
    private val RATIONS = ItemIndex(55)
    private val STONE_MEDALLION = ItemIndex(62)
    private const val RATIONS_GIVEN = 6

    private fun standing(shape: Int, middle: Int = MIDDLE, feet: Int = FLOOR) =
        MetFigure(SHEET, SHAPES[shape], middle, feet)

    private const val SHEET = "OUTTAKE.CPS"
    private const val MIDDLE = 88
    private const val FLOOR = 104
    private const val FLOATING = 88
    private const val LEFT_OF_TWO = 60
    private const val RIGHT_OF_TWO = 116

    /**
     * Who is raised from bones, as a body and a head, by the number of whose
     * they are. Data, like [SHAPES]: a head's feet that are off show as a
     * head floating loose of its shoulders.
     */
    private val RAISED_BODY = listOf(9, 8, 8, 9, 9, 10)
    private val RAISED_HEAD = listOf(13, 11, 12, 14, 15, 16)
    private val RAISED_HEAD_FEET = listOf(52, 49, 49, 52, 52, 69)
    private const val CLERIC = 3

    private const val ARMUN = 0
    private const val WOUNDED_DWARF = 2
    private const val BOUND_PRINCE = 4
    private const val THE_KING_AWAKE = 5
    private const val SHINDIA = 6
    private const val PATROL_LEADER = 7
    private const val DARK_ROBED_MAGE = 17
    private const val XANATHAR = 18

    /**
     * Every figure on the sheet, in the order the meetings number them. This
     * is data: nothing works the boxes out, and a number changed by eye shows
     * only as somebody cut off or wearing a strip of a neighbour.
     */
    private val SHAPES = listOf(
        SheetBox(0, 0, 48, 64), SheetBox(48, 0, 56, 72), SheetBox(104, 0, 48, 48), SheetBox(152, 0, 40, 56),
        SheetBox(192, 0, 40, 56), SheetBox(232, 0, 40, 56), SheetBox(272, 0, 48, 72), SheetBox(0, 72, 48, 86),
        SheetBox(48, 72, 40, 64), SheetBox(88, 72, 40, 64), SheetBox(128, 72, 40, 48),
        SheetBox(48, 136, 24, 24), SheetBox(72, 136, 24, 24), SheetBox(96, 136, 24, 24),
        SheetBox(120, 136, 24, 24), SheetBox(144, 136, 24, 24), SheetBox(168, 136, 24, 24),
        SheetBox(192, 72, 48, 88), SheetBox(240, 72, 80, 72),
    )
}
