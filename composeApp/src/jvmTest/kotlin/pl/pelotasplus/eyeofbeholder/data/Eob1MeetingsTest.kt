package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Holding
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.RunningSpell
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellsRunning
import pl.pelotasplus.eyeofbeholder.data.model.WhatABlowLeaves
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.MonsterMode
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.armourClassOf
import pl.pelotasplus.eyeofbeholder.data.model.Eob1Npc
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MetFigure
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.NpcMeeting
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.SheetBox
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.WhatTheGameItselfRemembers
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The first game's meetings, each played from the square whose script holds
 * it. What is said is TEXT.DAT's, numbered from one; who stands in the view
 * is a box of OUTTAKE.CPS, its middle and its feet given.
 */
@Category(NeedsGameData::class)
class Eob1MeetingsTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val types by lazy { runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() } }

    private fun level(number: Int): Inf = runBlocking {
        InfRepositoryImpl(
            resourceRepository = resources,
            mazRepository = MazRepositoryImpl(resources),
            vmpRepository = VmpRepositoryImpl(resources),
            vcnRepository = VcnRepositoryImpl(resources),
            palRepository = PalRepositoryImpl(resources),
            cpsRepository = CpsRepositoryImpl(resources),
            decRepository = DecRepositoryImpl(resources),
            game = game,
        ).loadInf("LEVEL$number.INF").getOrThrow()
    }

    private fun walkedOnto(
        number: Int,
        square: Location,
        stage: RecordingStage,
        from: GameState = GameState(party = PartyState(square, Direction.NORTH)),
        dice: Dice = Dice.random,
    ): GameState = runBlocking {
        val inf = level(number)
        LevelScriptRunner(
            inf.script,
            level = number,
            kinds = inf.subLevels.first().monsters,
            itemTypes = types,
            dice = dice,
            game = game,
        ).onEvent(
            triggers = inf.triggers,
            event = ScriptEvent.PARTY_ENTERED,
            state = from,
            stage = stage,
            at = square,
        ).state
    }

    private val magesSquare = Location(26, 15)

    @Test
    fun `the dark-robed mage says his piece, read on MORE, standing in the view`() {
        val stage = RecordingStage()
        walkedOnto(6, magesSquare, stage)

        val question = stage.questions.single()
        assertEquals(DialogueTextId(21), question.textId)
        assertEquals(listOf(DialogueScene.MORE), question.words)
        assertTrue(question.waitsToBeRead)
        assertEquals(listOf(MetFigure(OUTTAKE, SheetBox(192, 72, 48, 88), middle = 88, feet = 104)), question.figures)
    }

    @Test
    fun `the view is drawn turned to him before he appears`() {
        val stage = RecordingStage()
        walkedOnto(6, magesSquare, stage)

        val asked = stage.beats.indexOfFirst { it is RecordingStage.Beat.Asked }
        val lastShown = stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last()
        assertEquals(Direction.EAST, lastShown.world.party.facing)
    }

    @Test
    fun `meeting him is remembered, so he is met once`() {
        val first = walkedOnto(6, magesSquare, RecordingStage())
        assertTrue(first.isGlobalFlagSet(FlagBit(24)))

        val again = RecordingStage()
        walkedOnto(6, magesSquare, again, from = first)
        assertEquals(emptyList(), again.questions)
    }

    @Test
    fun `his piece is the one about the wand`() = runBlocking {
        val speech = DialogueTextRepositoryImpl(resources).text(DialogueTextId(21)).getOrThrow()
        assertTrue(speech.first.trimStart().startsWith("You interrupt a dark-robed figure"), speech.first)
    }

    @Test
    fun `once he has spoken he stands beside the party, facing them`() {
        val after = walkedOnto(6, magesSquare, RecordingStage())

        val mage = after.monsters.single { it.location == Location(27, 15) }
        assertEquals(MonsterTypeId(14), mage.type)
        assertEquals(SquarePlace.MIDDLE, mage.place)
        assertEquals(Direction.WEST, mage.direction)
    }

    /** Kirath's and Tyrra's questions fill the strip to its last line, and their answers still go under them. */
    @Test
    fun `a question that fills the strip still has its answers on screen`() = runBlocking {
        val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()
        listOf(36, 40).forEach { id ->
            val text = DialogueTextRepositoryImpl(resources).text(DialogueTextId(id)).getOrThrow().pages.joinToString("\n")
            val asked = DialogueScene.layout(frame = null, portrait = null, text = text, buttonLabels = listOf("ONE", "TWO"), font = font)
            assertEquals(10, asked.lines.size, "text $id")
            asked.buttons.forEach { assertTrue(it.top + DialogueScene.Button.HEIGHT <= PlayField.HEIGHT, "text $id: $it is off the screen") }
        }
    }

    /** The longest of them, a question that runs to several pages before its answers. */
    @Test
    fun `the last page of a long question has its answers inside the box`() = runBlocking {
        val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()
        val strip = DialogueScene.ReadOff.TheStripBelow
        val text = DialogueTextRepositoryImpl(resources).text(DialogueTextId(4)).getOrThrow().pages.joinToString("\n")

        val pages = DialogueScene.boxfulsLeft(
            text, font, strip, alreadyRead = 0,
            aTurnedPageStartsEmpty = GameTitle.EOB1.playField.aTurnedPageStartsEmpty,
        )
        val answered = DialogueScene.layout(
            frame = null, portrait = null, text = pages.last(),
            buttonLabels = listOf("ONE", "TWO", "THREE"), font = font,
        )

        assertTrue(pages.size > 1, "text 4 fitted one box, so it proves nothing about pages")
        answered.buttons.forEach { assertTrue(it.top + DialogueScene.Button.HEIGHT <= PlayField.HEIGHT, "$it is below the box") }
    }

    // --- Taghor, lying wounded on the fourth floor ------------------------------

    private val taghorsSquare = Location(16, 13)
    private val taghor = MetFigure(OUTTAKE, SheetBox(104, 0, 48, 48), middle = 88, feet = 104)

    private val starting by lazy {
        runBlocking {
            eob1StartingParty(ItemsRepositoryImpl(resources).loadItems().getOrThrow().items, types)
        }
    }

    private val party by lazy {
        GameState(
            party = PartyState(taghorsSquare, Direction.NORTH),
            champions = starting.champions,
            items = starting.items,
        )
    }

    private val partyOfSix by lazy {
        val first = starting.champions.first()
        party.copy(
            champions = starting.champions.mapIndexed { slot, who ->
                if (who.inTheParty) who else first.copy(name = "Spare$slot", carrying = first.carrying.map { ItemIndex(ItemIndex.NOTHING) })
            },
        )
    }

    private fun metTaghor(vararg answers: Int, from: GameState = party): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(4, taghorsSquare, stage, from) to stage
    }

    @Test
    fun `Taghor is found lying, and the party asked what to do`() {
        val (_, stage) = metTaghor(3)

        val question = stage.questions.first()
        assertEquals(DialogueTextId(8), question.textId)
        assertEquals(listOf("Tend his wounds", "Talk", "Leave"), question.words)
        assertEquals(listOf(taghor), question.figures)
    }

    @Test
    fun `talking to him is read, and the question comes back without Talk`() {
        val (after, stage) = metTaghor(2, 1, 2)

        assertEquals(listOf(8, 1, 8), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[1].words)
        assertEquals(listOf("Tend his wounds", "Leave"), stage.questions[2].words)
        assertTrue(after.isGlobalFlagSet(FlagBit(13)))
        assertFalse(after.isGlobalFlagSet(FlagBit(14)))
    }

    @Test
    fun `leaving him remembers nothing, so he is met again`() {
        val (after, stage) = metTaghor(3)

        assertEquals(listOf(8), stage.questions.map { it.textId?.number })
        assertFalse(after.isGlobalFlagSet(FlagBit(13)))
        assertFalse(after.isGlobalFlagSet(FlagBit(14)))
        assertEquals(after.champions.count { it.inTheParty }, party.champions.count { it.inTheParty })
    }

    @Test
    fun `tended, he asks to come along, and joins in the first free place`() {
        val (after, stage) = metTaghor(1, 1, 1)

        assertEquals(listOf(8, 12, 23), stage.questions.map { it.textId?.number })
        assertEquals(listOf(NpcMeeting.YES, NpcMeeting.NO), stage.questions[1].words)
        assertEquals(listOf(DialogueScene.MORE), stage.questions[2].words)
        val place = party.champions.indexOfFirst { !it.inTheParty }
        assertEquals("Taghor", after.champions[place].name)
        assertEquals(PortraitId(-7), after.champions[place].portrait)
        assertTrue(after.champions[place].inTheParty)
        assertTrue(after.isGlobalFlagSet(FlagBit(14)))
    }

    @Test
    fun `his joining is not the second game's somebody let along`() {
        val (after, _) = metTaghor(1, 1, 1)

        assertFalse(after.flags.has(WhatTheGameItselfRemembers.SOMEBODY_WAS_LET_ALONG))
    }

    @Test
    fun `turned down, he says so and stays, and the meeting is over`() {
        val (after, stage) = metTaghor(1, 2, 1)

        assertEquals(listOf(8, 12, 2), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[2].words)
        assertTrue(after.champions.none { it.name == "Taghor" })
        assertTrue(after.isGlobalFlagSet(FlagBit(14)))
    }

    @Test
    fun `once tended he is not met again, whatever the answer`() {
        listOf(intArrayOf(1, 1, 1), intArrayOf(1, 2, 1)).forEach { answers ->
            val (after, _) = metTaghor(*answers)
            val again = RecordingStage()
            walkedOnto(4, taghorsSquare, again, from = after)
            assertEquals(emptyList(), again.questions)
        }
    }

    @Test
    fun `having talked, he is asked about again without Talk`() {
        val (talked, _) = metTaghor(2, 1, 2)

        val (_, again) = metTaghor(2, from = talked)
        assertEquals(listOf("Tend his wounds", "Leave"), again.questions.single().words)
    }

    @Test
    fun `a party of six are asked who to drop, and can cancel`() {
        val (after, stage) = metTaghor(1, 1, 1, 7, from = partyOfSix)

        assertEquals("CANCEL", stage.questions.last().words.last())
        assertEquals(partyOfSix.champions.map { it.name }, after.champions.map { it.name })
        assertTrue(after.isGlobalFlagSet(FlagBit(14)))
    }

    /** Bones worth one more than the number he is met by: his own. */
    private fun GameState.carryingTaghorsBones(slot: Int): GameState = carryingBonesOf(Eob1Npc.TAGHOR, slot)

    /** Bones know whose they are by that person's number plus one. */
    private fun GameState.carryingBonesOf(whose: Eob1Npc, slot: Int): GameState {
        val made = itemCopiedToCarry(ItemIndex(BONES_TEMPLATE))!!
        val bones = made.world.items[made.slot.value].copy(value = whose.ordinal + 1)
        val who = made.world.champions[slot]
        val pack = who.carrying.toMutableList().also { it[it.indexOfFirst { item -> !item.isSomething }] = made.slot }
        return made.world.copy(
            items = made.world.items.toMutableList().also { it[made.slot.value] = bones },
            champions = made.world.champions.toMutableList().also { it[slot] = who.copy(carrying = pack) },
        )
    }

    /** The template new bones are copied from is worth his number too, and lies nowhere a party can reach. */
    private val GameState.taghorsBonesAnywhere
        get() = items.filterIndexed { slot, it ->
            slot != BONES_TEMPLATE && it.exists && it.type == BONES && it.value == Eob1Npc.TAGHOR.ordinal + 1
        }

    @Test
    fun `his bones, carried, go when he joins`() {
        val (after, _) = metTaghor(1, 1, 1, from = party.carryingTaghorsBones(slot = 0))

        assertEquals(emptyList(), after.taghorsBonesAnywhere)
    }

    @Test
    fun `his bones go even when the one carrying them is dropped to make room`() {
        val (after, _) = metTaghor(1, 1, 1, 6, from = partyOfSix.carryingTaghorsBones(slot = 5))

        assertEquals(emptyList(), after.taghorsBonesAnywhere)
    }

    @Test
    fun `cancelling keeps his bones`() {
        val (after, _) = metTaghor(1, 1, 1, 7, from = partyOfSix.carryingTaghorsBones(slot = 5))

        assertEquals(1, after.taghorsBonesAnywhere.size)
    }

    @Test
    fun `a party of six who drop somebody take him in their place`() {
        val (after, _) = metTaghor(1, 1, 1, 6, from = partyOfSix)

        assertEquals(partyOfSix.champions.take(5).map { it.name } + "Taghor", after.champions.map { it.name })
    }

    // --- Prince Keirgar, bound on the tenth floor -------------------------------

    private val keirgarsSquare = Location(16, 28)
    private val keirgar = MetFigure(OUTTAKE, SheetBox(192, 0, 40, 56), middle = 88, feet = 104)

    private fun metKeirgar(vararg answers: Int, from: GameState = party.copy(party = PartyState(keirgarsSquare, Direction.NORTH))): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(10, keirgarsSquare, stage, from) to stage
    }

    @Test
    fun `Keirgar is found bound, and the party asked what to do with him`() {
        val (_, stage) = metKeirgar(3)

        val question = stage.questions.single()
        assertEquals(DialogueTextId(22), question.textId)
        assertEquals(listOf("Free Him", "Kill Him", "Leave"), question.words)
        assertEquals(listOf(keirgar), question.figures)
    }

    @Test
    fun `the view is drawn turned to Keirgar before he appears`() {
        val (_, stage) = metKeirgar(3)

        val asked = stage.beats.indexOfFirst { it is RecordingStage.Beat.Asked }
        val lastShown = stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last()
        assertEquals(Direction.EAST, lastShown.world.party.facing)
    }

    @Test
    fun `freed, he asks to come along, and joins in the first free place`() {
        val (after, stage) = metKeirgar(1, 1, 1)

        assertEquals(listOf(22, 27, 44), stage.questions.map { it.textId?.number })
        assertEquals(listOf(NpcMeeting.YES, NpcMeeting.NO), stage.questions[1].words)
        assertEquals(listOf(DialogueScene.MORE), stage.questions[2].words)
        assertTrue(stage.questions.all { it.figures == listOf(keirgar) })
        val place = party.champions.indexOfFirst { !it.inTheParty }
        assertEquals("Keirgar", after.champions[place].name)
        assertEquals(PortraitId(-9), after.champions[place].portrait)
        assertTrue(after.champions[place].inTheParty)
        assertTrue(after.isGlobalFlagSet(FlagBit(26)))
    }

    @Test
    fun `freed and turned down, he wanders off`() {
        val (after, stage) = metKeirgar(1, 2, 1)

        assertEquals(listOf(22, 27, 45), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[2].words)
        assertTrue(stage.questions.all { it.figures == listOf(keirgar) })
        assertTrue(after.champions.none { it.name == "Keirgar" })
        assertTrue(after.isGlobalFlagSet(FlagBit(26)))
    }

    @Test
    fun `killing him is read, and he never joins`() {
        val (after, stage) = metKeirgar(2, 1)

        assertEquals(listOf(22, 31), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[1].words)
        assertTrue(stage.questions[1].waitsToBeRead)
        assertTrue(stage.questions.all { it.figures == listOf(keirgar) })
        assertTrue(after.champions.none { it.name == "Keirgar" })
        assertTrue(after.isGlobalFlagSet(FlagBit(26)))
    }

    @Test
    fun `leaving Keirgar remembers nothing, so he is met again`() {
        val (after, _) = metKeirgar(3)
        assertFalse(after.isGlobalFlagSet(FlagBit(26)))

        val (_, again) = metKeirgar(3, from = after)
        assertEquals(listOf(22), again.questions.map { it.textId?.number })
    }

    @Test
    fun `once freed or killed he is not met again`() {
        listOf(intArrayOf(1, 1, 1), intArrayOf(1, 2, 1), intArrayOf(2, 1)).forEach { answers ->
            val (after, _) = metKeirgar(*answers)
            val again = RecordingStage()
            walkedOnto(10, keirgarsSquare, again, from = after)
            assertEquals(emptyList(), again.questions)
        }
    }

    // --- Shindia, cornered on the tenth floor ------------------------------------

    private val shindiasSquare = Location(21, 25)
    private val shindiasCorner = Location(21, 26)
    private val shindia = MetFigure(OUTTAKE, SheetBox(272, 0, 48, 72), middle = 88, feet = 104)

    private fun metShindia(vararg answers: Int): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(10, shindiasSquare, stage, party.copy(party = PartyState(shindiasSquare, Direction.NORTH))) to stage
    }

    @Test
    fun `Shindia begs for her life, facing the party`() {
        val (_, stage) = metShindia(3)

        val question = stage.questions.single()
        assertEquals(DialogueTextId(14), question.textId)
        assertEquals(listOf("Kill her", "Hear her out", "Let her go"), question.words)
        assertEquals(listOf(shindia), question.figures)
        val asked = stage.beats.indexOfFirst { it is RecordingStage.Beat.Asked }
        assertEquals(Direction.SOUTH, stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last().world.party.facing)
    }

    @Test
    fun `killing her makes her a monster to fight`() {
        val (after, stage) = metShindia(1)

        assertEquals(listOf(14), stage.questions.map { it.textId?.number })
        assertTrue(after.isGlobalFlagSet(FlagBit(21)))
        val monster = after.monsters.single { it.location == shindiasCorner }
        assertEquals(MonsterTypeId(11), monster.type)
        assertEquals(SquarePlace.MIDDLE, monster.place)
        assertEquals(Direction.NORTH, monster.direction)
    }

    @Test
    fun `heard out, she tells of the potion and is gone`() {
        val (after, stage) = metShindia(2, 1)

        assertEquals(listOf(14, 15), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[1].words)
        assertTrue(stage.questions[1].waitsToBeRead)
        assertTrue(stage.questions.all { it.figures == listOf(shindia) })
        assertFalse(after.isGlobalFlagSet(FlagBit(21)))
        assertTrue(after.monsters.none { it.location == shindiasCorner })
    }

    @Test
    fun `let go, she says nothing more and is not fought`() {
        val (after, stage) = metShindia(3)

        assertEquals(listOf(14), stage.questions.map { it.textId?.number })
        assertFalse(after.isGlobalFlagSet(FlagBit(21)))
        assertTrue(after.monsters.none { it.location == shindiasCorner })
    }

    @Test
    fun `whatever is done with her, she is met once`() {
        listOf(intArrayOf(1), intArrayOf(2, 1), intArrayOf(3)).forEach { answers ->
            val (after, _) = metShindia(*answers)
            assertTrue(after.isGlobalFlagSet(FlagBit(23)))
            val again = RecordingStage()
            walkedOnto(10, shindiasSquare, again, from = after)
            assertEquals(emptyList(), again.questions)
        }
    }

    // --- The drow patrol, barring the way on the seventh floor ---------------------

    private val patrolsSquare = Location(1, 19)
    private val patrolLeader = MetFigure(OUTTAKE, SheetBox(0, 72, 48, 86), middle = 88, feet = 104)

    private val onTheSeventhFloor by lazy {
        party.copy(party = PartyState(patrolsSquare, Direction.EAST), monsters = level(7).monsterInstances)
    }

    private fun metThePatrol(vararg answers: Int, from: GameState = onTheSeventhFloor): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(7, patrolsSquare, stage, from) to stage
    }

    /** A kenku egg copied from ITEM.DAT, put in [champion]'s first free slot, or in the hand when null. */
    private fun GameState.carryingAnEgg(champion: Int?): GameState {
        val made = itemCopiedToCarry(ItemIndex(items.indexOfFirst { it.exists && it.type == KENKU_EGG }))!!
        if (champion == null) return made.world.copy(inHand = made.slot)
        val who = made.world.champions[champion]
        val pack = who.carrying.toMutableList().also { it[it.indexOfFirst { item -> !item.isSomething }] = made.slot }
        return made.world.copy(champions = made.world.champions.toMutableList().also { it[champion] = who.copy(carrying = pack) })
    }

    private val GameState.eggsHeld
        get() = (champions.flatMap { it.carrying } + inHand).count { item(it)?.type == KENKU_EGG }

    private val GameState.eggsAnywhere
        get() = items.count { it.exists && it.type == KENKU_EGG }

    /** Where the level's script sends the patrol once it is bribed. */
    private val patrolWalksOff = mapOf(
        Location(1, 18) to Location(8, 6),
        Location(1, 17) to Location(8, 5),
        Location(2, 18) to Location(11, 21),
    )

    private fun GameState.whereThePatrolStands(): Map<MonsterSlot, Location> =
        monsters.filter { it.location in patrolWalksOff.keys }.associate { it.index to it.location }

    @Test
    fun `the patrol bars the way, facing the party`() {
        val (_, stage) = metThePatrol(1)

        val question = stage.questions.first()
        assertEquals(DialogueTextId(18), question.textId)
        assertEquals(listOf("Attack", "Bribe"), question.words)
        assertEquals(listOf(patrolLeader), question.figures)
        val asked = stage.beats.indexOfFirst { it is RecordingStage.Beat.Asked }
        assertEquals(Direction.NORTH, stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last().world.party.facing)
    }

    @Test
    fun `attacked, everything on the floor that was waiting to see sets off`() {
        val waiting = onTheSeventhFloor.monsters.filter { it.mode == MonsterMode.WAITING_TO_SEE.asWritten }.map { it.index }
        assertTrue(waiting.isNotEmpty(), "nothing on the seventh floor waits to see, so this proves nothing")

        val (after, stage) = metThePatrol(1)

        assertEquals(listOf(18), stage.questions.map { it.textId?.number })
        assertTrue(after.isGlobalFlagSet(FlagBit(22)))
        assertTrue(after.isGlobalFlagSet(FlagBit(27)))
        after.monsters.filter { it.index in waiting }.forEach { assertEquals(MonsterMode.STRAYING_LEFT.asWritten, it.mode, "$it") }
        val others = onTheSeventhFloor.monsters.filter { it.index !in waiting }.associate { it.index to it.mode }
        after.monsters.filter { it.index in others }.forEach { assertEquals(others[it.index], it.mode, "$it") }
        assertEquals(onTheSeventhFloor.whereThePatrolStands(), after.whereThePatrolStands())
    }

    @Test
    fun `bribed, the leader takes every egg the party have, the dead's and the hand's too`() {
        val dead = onTheSeventhFloor.champions[1].let { it.copy(hitPoints = HitPoints(Champion.BEYOND_RAISING, it.hitPoints.max)) }
        val carrying = onTheSeventhFloor
            .copy(champions = onTheSeventhFloor.champions.toMutableList().also { it[1] = dead })
            .carryingAnEgg(0).carryingAnEgg(0).carryingAnEgg(1).carryingAnEgg(null)
        assertEquals(4, carrying.eggsHeld)

        val (after, stage) = metThePatrol(2, 1, from = carrying)

        assertEquals(listOf(18, 20), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[1].words)
        assertTrue(stage.questions[1].waitsToBeRead)
        assertTrue(stage.questions.all { it.figures == listOf(patrolLeader) })
        assertEquals(0, after.eggsHeld)
        assertEquals(carrying.eggsAnywhere - 4, after.eggsAnywhere, "only the carried eggs go")
        assertTrue(after.isGlobalFlagSet(FlagBit(22)))
        assertFalse(after.isGlobalFlagSet(FlagBit(27)))
    }

    @Test
    fun `an egg on the pointer alone is bribe enough`() {
        val (after, stage) = metThePatrol(2, 1, from = onTheSeventhFloor.carryingAnEgg(null))

        assertEquals(listOf(18, 20), stage.questions.map { it.textId?.number })
        assertEquals(0, after.eggsHeld)
    }

    @Test
    fun `bribed, the patrol walks off down the corridors`() {
        val before = onTheSeventhFloor.whereThePatrolStands()
        assertTrue(before.isNotEmpty(), "nobody stands where the patrol should, so this proves nothing")

        val (after, _) = metThePatrol(2, 1, from = onTheSeventhFloor.carryingAnEgg(0))

        before.forEach { (slot, from) ->
            assertEquals(patrolWalksOff.getValue(from), after.monsters.single { it.index == slot }.location)
        }
    }

    @Test
    fun `fought or bribed, the patrol is not met again`() {
        listOf(intArrayOf(1) to onTheSeventhFloor, intArrayOf(2, 1) to onTheSeventhFloor.carryingAnEgg(0)).forEach { (answers, from) ->
            val (after, _) = metThePatrol(*answers, from = from)
            val again = RecordingStage()
            walkedOnto(7, patrolsSquare, again, from = after)
            assertEquals(emptyList(), again.questions)
        }
    }

    @Test
    fun `offered nothing, the leader is insulted and the patrol stays`() {
        val (after, stage) = metThePatrol(2, 1)

        assertEquals(listOf(18, 19), stage.questions.map { it.textId?.number })
        assertTrue(stage.questions[1].waitsToBeRead)
        assertFalse(after.isGlobalFlagSet(FlagBit(22)))
        assertFalse(after.isGlobalFlagSet(FlagBit(27)))
        assertEquals(onTheSeventhFloor.whereThePatrolStands(), after.whereThePatrolStands())

        val (_, again) = metThePatrol(1, from = after)
        assertEquals(DialogueTextId(18), again.questions.first().textId)
    }

    // --- Xanathar, at the bottom of it all ----------------------------------------

    private val xanatharsSquare = Location(27, 7)
    private val xanathar = MetFigure(OUTTAKE, SheetBox(240, 72, 80, 72), middle = 88, feet = 88)

    /** Arriving facing east, whose two corners ahead are 1 and 3. */
    private val beforeXanathar by lazy { party.copy(party = PartyState(xanatharsSquare, Direction.EAST)) }
    private val aheadFacingEast = setOf(SquarePlace.of(1), SquarePlace.of(3))

    private fun metXanathar(vararg answers: Int, from: GameState = beforeXanathar): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(12, xanatharsSquare, stage, from) to stage
    }

    private val GameState.inHands
        get() = champions.flatMap { it.carrying.take(2) }.filter { it.isSomething }

    /** A copy of the first item of ITEM.DAT that [which] picks, put in [champion]'s [hand]. */
    private fun GameState.holding(champion: Int, hand: Int, which: (Item) -> Boolean): Pair<GameState, ItemIndex> {
        val made = itemCopiedToCarry(ItemIndex(items.indexOfFirst { it.exists && it.location != Item.CARRIED && which(it) }))!!
        val who = made.world.champions[champion]
        val holding = who.copy(carrying = who.carrying.toMutableList().also { it[hand] = made.slot })
        return made.world.copy(champions = made.world.champions.toMutableList().also { it[champion] = holding }) to made.slot
    }

    @Test
    fun `Xanathar floats before the party, who are not turned`() {
        val (_, stage) = metXanathar(2)

        val question = stage.questions.first()
        assertEquals(DialogueTextId(16), question.textId)
        assertEquals(listOf("Surrender", "Attack"), question.words)
        assertEquals(listOf(xanathar), question.figures)
        val asked = stage.beats.indexOfFirst { it is RecordingStage.Beat.Asked }
        assertEquals(Direction.EAST, stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last().world.party.facing)
    }

    @Test
    fun `surrendering, every hand lets go, the dead's and the cursed too, into the corners ahead`() {
        val six = partyOfSix.copy(party = beforeXanathar.party)
        val dead = six.champions[3].let { it.copy(hitPoints = HitPoints(Champion.BEYOND_RAISING, it.hitPoints.max)) }
        val (holding, cursed) = six.copy(champions = six.champions.toMutableList().also { it[3] = dead })
            .holding(champion = 5, hand = 1) { true }
        val withCurse = holding.copy(
            items = holding.items.toMutableList().also { it[cursed.value] = it[cursed.value].copy(flags = it[cursed.value].flags or CURSED) },
        )
        assertTrue(withCurse.item(cursed)!!.stuckToItsSlot)
        val (from, pointer) = withCurse.carryingAnEgg(null).let { it to it.inHand }
        val held = from.inHands
        val packed = from.champions.map { it.carrying.drop(2) }
        assertTrue(cursed in held && held.size > 4, "the party hold too little for this to prove anything")

        val (after, stage) = metXanathar(1, 1, from = from)

        assertEquals(listOf(16, 17), stage.questions.map { it.textId?.number })
        assertEquals(listOf(DialogueScene.MORE), stage.questions[1].words)
        assertTrue(stage.questions[1].waitsToBeRead)
        assertTrue(stage.questions.all { it.figures == listOf(xanathar) })
        assertEquals(emptyList(), after.inHands)
        assertEquals(packed, after.champions.map { it.carrying.drop(2) })
        held.forEach { slot ->
            val item = after.item(slot)!!
            assertEquals(xanatharsSquare, item.location, "$item")
            assertEquals(12, item.level, "$item")
            assertTrue(item.place in aheadFacingEast, "$item")
        }
        assertEquals(pointer, after.inHand)
        assertTrue(after.isGlobalFlagSet(FlagBit(25)))
    }

    @Test
    fun `a shield let go of no longer guards its bearer`() {
        val bearer = beforeXanathar.champions[0]
        val (holding, shield) = beforeXanathar.holding(champion = 0, hand = 1) { it.type == SHIELD && it.value == 0 }
        val armed = holding.copy(
            champions = holding.champions.toMutableList().also {
                it[0] = it[0].copy(armorClass = types.armourClassOf(it[0], holding.items))
            },
        )
        assertEquals(bearer.armorClass.value - 1, armed.champions[0].armorClass.value)

        val (after, _) = metXanathar(1, 1, from = armed)

        assertEquals(xanatharsSquare, after.item(shield)!!.location)
        assertEquals(bearer.armorClass, after.champions[0].armorClass)
    }

    @Test
    fun `attacking, the party keep what they hold`() {
        val (after, stage) = metXanathar(2)

        assertEquals(listOf(16), stage.questions.map { it.textId?.number })
        assertEquals(beforeXanathar.champions.map { it.carrying }, after.champions.map { it.carrying })
        assertTrue(after.isGlobalFlagSet(FlagBit(25)))
    }

    @Test
    fun `whatever the answer, he is met once and then comes for them`() {
        val hisChamber = Location(28, 7)
        listOf(intArrayOf(1, 1), intArrayOf(2)).forEach { answers ->
            val (after, _) = metXanathar(*answers)
            val him = after.monsters.single { it.location == hisChamber }
            assertEquals(MonsterTypeId(21), him.type)
            assertEquals(SquarePlace.MIDDLE, him.place)
            assertEquals(Direction.WEST, him.direction)

            val again = RecordingStage()
            val afterwards = walkedOnto(12, xanatharsSquare, again, from = after)
            assertEquals(emptyList(), again.questions)
            assertEquals(1, afterwards.monsters.count { it.location == hisChamber })
        }
    }

    // --- Armun, speaking for the dwarves of the fifth floor -----------------------

    private val armunsSquare = Location(15, 10)
    private val armun = MetFigure(OUTTAKE, SheetBox(0, 0, 48, 64), middle = 88, feet = 104)
    private val armunBesideTheKing = MetFigure(OUTTAKE, SheetBox(0, 0, 48, 64), middle = 60, feet = 104)
    private val theKingAwake = MetFigure(OUTTAKE, SheetBox(232, 0, 40, 56), middle = 116, feet = 104)

    /** Arriving facing east, which is the only way he is met; its corners ahead are 1 and 3. */
    private val beforeArmun by lazy { party.copy(party = PartyState(armunsSquare, Direction.EAST)) }

    private fun metArmun(vararg answers: Int, from: GameState = beforeArmun): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(5, armunsSquare, stage, from) to stage
    }

    /** How many copies of ITEM.DAT's [entry] lie on Armun's square, each in a corner ahead. */
    private fun GameState.copiesOnArmunsSquare(entry: ItemIndex): Int {
        val template = items[entry.value]
        return items.withIndex().count { (slot, it) ->
            slot != entry.value && it.exists && it.level == 5 && it.location == armunsSquare &&
                it.type == template.type && it.value == template.value &&
                it.place in aheadFacingEast
        }
    }

    private val questAccepted by lazy { beforeArmun.globalFlagSet(FlagBit(15)).globalFlagSet(FlagBit(16)) }

    private fun GameState.withKeirgar(): GameState {
        val keirgar = champions[0].copy(name = "Keirgar", portrait = PortraitId(-9), hitPoints = HitPoints(Champion.BEYOND_RAISING, 45))
        return copy(champions = champions.toMutableList().also { it[it.indexOfFirst { who -> !who.inTheParty }] = keirgar })
    }

    private fun GameState.withThePotion(): GameState =
        holding(champion = 2, hand = 1) { it.type == HEALING_POTION }.first

    @Test
    fun `Armun greets the party and offers to tell them more`() {
        val (after, stage) = metArmun(2, 1)

        val question = stage.questions.first()
        assertEquals(DialogueTextId(3), question.textId)
        assertEquals(listOf("Hear proposal", "Leave"), question.words)
        assertEquals(listOf(armun), question.figures)
        assertTrue(after.isGlobalFlagSet(FlagBit(15)))
    }

    @Test
    fun `helping him brings rations, the medallion, and Dohrum asking to come along`() {
        val (after, stage) = metArmun(1, 1, 1, 1, 1)

        assertEquals(listOf(3, 4, 6, 7, 29), stage.questions.map { it.textId?.number })
        assertEquals(listOf("Help him", "Leave"), stage.questions[1].words)
        assertEquals(listOf(DialogueScene.MORE), stage.questions[2].words)
        assertEquals(listOf(NpcMeeting.YES, NpcMeeting.NO), stage.questions[3].words)
        assertTrue(stage.questions.all { it.figures == listOf(armun) })
        assertEquals(beforeArmun.copiesOnArmunsSquare(RATIONS) + 6, after.copiesOnArmunsSquare(RATIONS))
        assertEquals(beforeArmun.copiesOnArmunsSquare(STONE_MEDALLION) + 1, after.copiesOnArmunsSquare(STONE_MEDALLION))
        assertTrue(after.champions.any { it.inTheParty && it.name == "Dohrum" })
        assertTrue(after.isGlobalFlagSet(FlagBit(16)))
    }

    @Test
    fun `Dohrum turned down stays with his people, and the gifts are given all the same`() {
        val (after, stage) = metArmun(1, 1, 1, 2, 1)

        assertEquals(listOf(3, 4, 6, 7, 30), stage.questions.map { it.textId?.number })
        assertTrue(after.champions.none { it.name == "Dohrum" })
        assertEquals(beforeArmun.copiesOnArmunsSquare(STONE_MEDALLION) + 1, after.copiesOnArmunsSquare(STONE_MEDALLION))
        assertTrue(after.isGlobalFlagSet(FlagBit(16)))
    }

    @Test
    fun `leaving at either question disappoints him, and nothing is given`() {
        listOf(intArrayOf(2, 1) to listOf(3, 5), intArrayOf(1, 2, 1) to listOf(3, 4, 5)).forEach { (answers, said) ->
            val (after, stage) = metArmun(*answers)

            assertEquals(said, stage.questions.map { it.textId?.number })
            assertTrue(stage.questions.last().waitsToBeRead)
            assertEquals(beforeArmun.copiesOnArmunsSquare(STONE_MEDALLION), after.copiesOnArmunsSquare(STONE_MEDALLION))
            assertTrue(after.isGlobalFlagSet(FlagBit(15)))
            assertFalse(after.isGlobalFlagSet(FlagBit(16)))
        }
    }

    @Test
    fun `turned down once, he asks again whether they have reconsidered`() {
        val (refused, _) = metArmun(2, 1)

        val (after, stage) = metArmun(1, 1, 2, 1, from = refused)

        assertEquals(listOf(13, 6, 7, 30), stage.questions.map { it.textId?.number })
        assertEquals(listOf("Help him", "Leave"), stage.questions[0].words)
        assertTrue(after.isGlobalFlagSet(FlagBit(16)))
    }

    @Test
    fun `with the quest taken and nothing to show, he wishes them luck`() {
        val (after, stage) = metArmun(1, from = questAccepted)

        val luck = stage.questions.single()
        assertEquals(null, luck.textId)
        assertEquals("\n     I wish you luck in your travels.", luck.spoken)
        assertEquals(listOf(DialogueScene.MORE), luck.words)
        assertTrue(luck.waitsToBeRead)
        assertEquals(listOf(armun), luck.figures)
        assertEquals(questAccepted.flags, after.flags)
    }

    @Test
    fun `Keirgar brought back, even dead, is welcomed home and stays with the party`() {
        val (after, stage) = metArmun(1, 1, from = questAccepted.withKeirgar())

        assertEquals(listOf(25, 26), stage.questions.map { it.textId?.number })
        assertTrue(stage.questions.all { it.waitsToBeRead && it.figures == listOf(armun) })
        assertTrue(after.champions.any { it.name == "Keirgar" })
        assertTrue(after.isGlobalFlagSet(FlagBit(19)))

        val (_, again) = metArmun(1, from = after)
        assertEquals(null, again.questions.single().textId)
    }

    @Test
    fun `the potion wakes the king, who gives the wand`() {
        val carrying = questAccepted.withThePotion()
        assertEquals(1, carrying.champions.sumOf { who -> who.carrying.count { carrying.item(it)?.type == HEALING_POTION } })

        val (after, stage) = metArmun(1, from = carrying)

        val woken = stage.questions.single()
        assertEquals(DialogueTextId(28), woken.textId)
        assertTrue(woken.waitsToBeRead)
        assertEquals(listOf(armunBesideTheKing, theKingAwake), woken.figures)
        assertTrue(after.champions.none { who -> who.carrying.any { after.item(it)?.type == HEALING_POTION } })
        assertEquals(carrying.copiesOnArmunsSquare(WAND_OF_SLIVIAS) + 1, after.copiesOnArmunsSquare(WAND_OF_SLIVIAS))
        assertTrue(after.isGlobalFlagSet(FlagBit(20)))

        val (_, again) = metArmun(1, from = after)
        assertEquals(null, again.questions.single().textId)
    }

    @Test
    fun `the prince and the potion in one visit are both answered, in that order`() {
        val (after, stage) = metArmun(1, 1, 1, from = questAccepted.withKeirgar().withThePotion())

        assertEquals(listOf(25, 26, 28), stage.questions.map { it.textId?.number })
        assertTrue(after.isGlobalFlagSet(FlagBit(19)))
        assertTrue(after.isGlobalFlagSet(FlagBit(20)))
    }

    @Test
    fun `the quest and the prince in one visit run on from each other`() {
        val (_, stage) = metArmun(1, 1, 1, 2, 1, 1, 1, from = beforeArmun.withKeirgar())

        assertEquals(listOf(3, 4, 6, 7, 30, 25, 26), stage.questions.map { it.textId?.number })
    }

    // --- The dwarven cleric, on the fifth floor --------------------------------------

    private val clericsSquare = Location(19, 7)
    private val cleric = MetFigure(OUTTAKE, SheetBox(152, 0, 40, 56), middle = 88, feet = 104)
    private val clericBesideTheRaised = MetFigure(OUTTAKE, SheetBox(152, 0, 40, 56), middle = 60, feet = 104)

    private val highest = Dice { times, pips, modifier -> times * pips + modifier }
    private val lowest = Dice { times, _, modifier -> times + modifier }

    private fun GameState.questUnderWay() = globalFlagSet(FlagBit(16))

    private fun metCleric(vararg answers: Int, from: GameState, dice: Dice = highest): Pair<GameState, RecordingStage> {
        val stage = RecordingStage(answers.toList())
        return walkedOnto(5, clericsSquare, stage, from.copy(party = PartyState(clericsSquare, Direction.WEST)), dice) to stage
    }

    private fun GameState.hurt(slot: Int, to: Int) =
        withChampion(PartySlot(slot)) { it.copy(hitPoints = it.hitPoints.copy(current = to)) }

    private fun GameState.hp(slot: Int) = champions[slot].hitPoints.current

    private fun GameState.mostOf(slot: Int, healed: Int) = minOf(hp(slot) + healed, champions[slot].hitPoints.max)

    @Test
    fun `before the quest the cleric only says a word, turned to face him`() {
        val (after, stage) = metCleric(1, from = party)

        val said = stage.questions.single()
        assertEquals(DialogueTextId(24), said.textId)
        assertTrue(said.waitsToBeRead)
        assertEquals(listOf(cleric), said.figures)
        assertEquals(Direction.NORTH, after.party.facing)
        assertFalse(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `once he has helped he says he is resting`() {
        val (_, stage) = metCleric(1, from = party.questUnderWay().globalFlagSet(FlagBit(17)))

        val said = stage.questions.single()
        assertEquals(DialogueTextId(11), said.textId)
        assertTrue(said.waitsToBeRead)
    }

    @Test
    fun `with nobody to raise he offers healing alone, and leaving asks nothing of him`() {
        val before = party.questUnderWay()
        val (after, stage) = metCleric(2, from = before)

        val offer = stage.questions.single()
        assertEquals(DialogueTextId(9), offer.textId)
        assertEquals(listOf("Heal Party", "Leave"), offer.words)
        assertEquals(listOf(cleric), offer.figures)
        assertEquals(before.champions, after.champions)
        assertFalse(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `healing cures and mends the living, passing the dead and the stone`() {
        val held = PartySlot(1)
        val before = partyOfSix.questUnderWay()
            .hurt(0, to = 1)
            .withChampion(held) { it.poisoned(true).paralysed(true) }
            .hurt(2, to = Champion.BEYOND_RAISING).withChampion(PartySlot(2)) { it.poisoned(true) }
            .hurt(3, to = 1).withChampion(PartySlot(3)) { it.turnedToStone() }
            .hurt(4, to = -5)
            .hurt(5, to = 1)
            .let {
                it.copy(
                    holding = listOf(Holding(held, WhatABlowLeaves.PARALYSIS, ticksLeft = 100)),
                    running = SpellsRunning(listOf(RunningSpell(Spell.SLOW_POISON, castBy = PartySlot(0), ticksLeft = 100, on = held))),
                )
            }

        val (after, _) = metCleric(1, from = before, dice = highest)

        // five may be mended, each by 1d8+9 at most 17
        assertEquals(before.mostOf(0, 17), after.hp(0))
        assertFalse(after.champions[1].poisoned)
        assertFalse(after.champions[1].paralysed)
        assertEquals(emptyList(), after.holding)
        assertFalse(after.running.isOn(Spell.SLOW_POISON, held))
        assertEquals(before.hp(1), after.hp(1))
        assertEquals(before.champions[2], after.champions[2])
        assertEquals(before.champions[3], after.champions[3])
        assertEquals(before.mostOf(4, 17), after.hp(4))
        assertEquals(before.mostOf(5, 17), after.hp(5))
        assertTrue(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `healing stops once as many as it allows are mended`() {
        val before = (0..5).fold(partyOfSix.questUnderWay()) { world, slot ->
            world.hurt(slot, to = 1).withChampion(PartySlot(slot)) { it.poisoned(true) }
        }

        val (after, _) = metCleric(1, from = before, dice = lowest)

        // three, each by 10
        (0..2).forEach { slot ->
            assertEquals(before.mostOf(slot, 10), after.hp(slot))
            assertFalse(after.champions[slot].poisoned)
        }
        (3..5).forEach { slot ->
            assertEquals(1, after.hp(slot))
            assertTrue(after.champions[slot].poisoned)
        }
    }

    @Test
    fun `the dead are raised whole`() {
        val before = partyOfSix.questUnderWay().hurt(2, to = Champion.BEYOND_RAISING)

        val (after, stage) = metCleric(2, 1, from = before)

        assertEquals(listOf("Heal Party", "Resurrect Dead", "Leave"), stage.questions[0].words)
        val which = stage.questions[1]
        assertEquals(null, which.textId)
        assertEquals("Which should be resurrected?", which.spoken)
        assertEquals(listOf(before.champions[2].name), which.words)
        assertEquals(listOf(cleric), which.figures)
        assertEquals(before.champions[2].hitPoints.max, after.hp(2))
        assertTrue(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `bones are raised into somebody who is asked to join`() {
        val before = party.questUnderWay().carryingBonesOf(Eob1Npc.ANYA, slot = 0)

        val (after, stage) = metCleric(2, 1, 1, 1, from = before)

        assertEquals(listOf(9, null, 32, null), stage.questions.map { it.textId?.number })
        assertEquals(listOf("Anya"), stage.questions[1].words)
        val asked = stage.questions[2]
        assertEquals(listOf(NpcMeeting.YES, NpcMeeting.NO), asked.words)
        assertEquals(
            listOf(
                clericBesideTheRaised,
                MetFigure(OUTTAKE, SheetBox(88, 72, 40, 64), middle = 116, feet = 104),
                MetFigure(OUTTAKE, SheetBox(96, 136, 24, 24), middle = 116, feet = 52),
            ),
            asked.figures,
        )
        assertEquals("Anya joins the party.", stage.questions[3].spoken)
        assertTrue(stage.questions[3].waitsToBeRead)
        assertTrue(after.champions.any { it.inTheParty && it.name == "Anya" })
        assertEquals(emptyList(), after.bonesCarried)
        assertTrue(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `turned down, the raised walk off and their bones are gone`() {
        val before = party.questUnderWay().carryingBonesOf(Eob1Npc.ANYA, slot = 0)

        val (after, stage) = metCleric(2, 1, 2, 1, from = before)

        assertEquals(listOf(9, null, 32, 33), stage.questions.map { it.textId?.number })
        assertTrue(stage.questions.last().waitsToBeRead)
        assertTrue(after.champions.none { it.name == "Anya" })
        assertEquals(emptyList(), after.bonesCarried)
        assertTrue(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `the dead come first, then bones, and Taghor's are never offered`() {
        val before = partyOfSix.questUnderWay()
            .hurt(1, to = Champion.BEYOND_RAISING)
            .carryingBonesOf(Eob1Npc.TAGHOR, slot = 0)
            .carryingBonesOf(Eob1Npc.TYRRA, slot = 0)

        val (_, stage) = metCleric(2, 2, 2, 1, from = before)

        assertEquals(listOf(before.champions[1].name, "Tyrra"), stage.questions[1].words)
        val asked = stage.questions[2]
        assertEquals(DialogueTextId(40), asked.textId)
        assertEquals(
            listOf(
                clericBesideTheRaised,
                MetFigure(OUTTAKE, SheetBox(88, 72, 40, 64), middle = 116, feet = 104),
                MetFigure(OUTTAKE, SheetBox(144, 136, 24, 24), middle = 116, feet = 52),
            ),
            asked.figures,
        )
        assertEquals(DialogueTextId(41), stage.questions[3].textId)
    }

    @Test
    fun `a full party drops somebody for the raised, who stays in view while they choose`() {
        val before = partyOfSix.questUnderWay().carryingBonesOf(Eob1Npc.ANYA, slot = 0)
        val dropped = before.champions[5].name

        val (after, stage) = metCleric(2, 1, 1, 1, 6, from = before)

        val whoGoes = stage.questions[4]
        assertEquals(NpcMeeting.ONLY_SIX, whoGoes.spoken)
        assertEquals(stage.questions[2].figures, whoGoes.figures)
        assertTrue(after.champions.any { it.inTheParty && it.name == "Anya" })
        assertTrue(after.champions.none { it.inTheParty && it.name == dropped })
        assertEquals(emptyList(), after.bonesCarried)
    }

    @Test
    fun `a full party that keeps its six loses the raised, bones and all`() {
        val before = partyOfSix.questUnderWay().carryingBonesOf(Eob1Npc.ANYA, slot = 0)

        val (after, _) = metCleric(2, 1, 1, 1, 7, from = before)

        assertEquals(before.champions.map { it.name }, after.champions.map { it.name })
        assertEquals(emptyList(), after.bonesCarried)
        assertTrue(after.isGlobalFlagSet(FlagBit(17)))
    }

    @Test
    fun `each of the six is raised as their own body and head`() {
        val body = mapOf(8 to SheetBox(48, 72, 40, 64), 9 to SheetBox(88, 72, 40, 64), 10 to SheetBox(128, 72, 40, 48))
        val head = (11..16).associateWith { SheetBox(48 + (it - 11) * 24, 136, 24, 24) }
        val expected = listOf(
            Eob1Npc.ANYA to Triple(9, 13, 52),
            Eob1Npc.BEOHRAM to Triple(8, 11, 49),
            Eob1Npc.KIRATH to Triple(8, 12, 49),
            Eob1Npc.ILERIA to Triple(9, 14, 52),
            Eob1Npc.TYRRA to Triple(9, 15, 52),
            Eob1Npc.TOD_UPHILL to Triple(10, 16, 69),
        )
        expected.forEach { (who, shape) ->
            val (_, stage) = metCleric(2, 1, 2, 1, from = party.questUnderWay().carryingBonesOf(who, slot = 0))

            val asked = stage.questions[2]
            assertEquals(DialogueTextId(32 + 2 * who.ordinal), asked.textId, who.name)
            assertEquals(
                listOf(
                    clericBesideTheRaised,
                    MetFigure(OUTTAKE, body.getValue(shape.first), middle = 116, feet = 104),
                    MetFigure(OUTTAKE, head.getValue(shape.second), middle = 116, feet = shape.third),
                ),
                asked.figures,
                who.name,
            )
        }
    }

    @Test
    fun `bones in the hand are offered after those in packs, and go when raised`() {
        val made = party.questUnderWay().carryingBonesOf(Eob1Npc.TYRRA, slot = 0).itemCopiedToCarry(ItemIndex(BONES_TEMPLATE))!!
        val before = made.world.copy(
            items = made.world.items.toMutableList().also { it[made.slot.value] = it[made.slot.value].copy(value = Eob1Npc.ANYA.ordinal + 1) },
            inHand = made.slot,
        )

        val (after, stage) = metCleric(2, 2, 1, 1, from = before)

        assertEquals(listOf("Tyrra", "Anya"), stage.questions[1].words)
        assertTrue(after.champions.any { it.inTheParty && it.name == "Anya" })
        assertEquals(listOf(NpcId(Eob1Npc.TYRRA.ordinal)), after.bonesCarried)
    }

    @Test
    fun `no more than nine are offered`() {
        val allDead = (0..5).fold(partyOfSix.questUnderWay()) { world, slot -> world.hurt(slot, to = Champion.BEYOND_RAISING) }
        val before = (1..4).fold(allDead) { world, _ -> world.carryingBonesOf(Eob1Npc.ANYA, slot = 0) }

        val (_, stage) = metCleric(2, 1, from = before)

        assertEquals(allDead.champions.map { it.name } + List(3) { "Anya" }, stage.questions[1].words)
    }

    private companion object {
        const val OUTTAKE = "OUTTAKE.CPS"
        const val BONES_TEMPLATE = 33
        val BONES = ItemTypeId(33)
        val KENKU_EGG = ItemTypeId(49)
        val SHIELD = ItemTypeId(27)
        const val CURSED = 0x20
        val HEALING_POTION = ItemTypeId(6)

        /** ITEM.DAT's entries for what Armun and the king hand over. */
        val WAND_OF_SLIVIAS = ItemIndex(32)
        val RATIONS = ItemIndex(55)
        val STONE_MEDALLION = ItemIndex(62)
    }
}
