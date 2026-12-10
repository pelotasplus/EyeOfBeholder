package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Champion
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
import pl.pelotasplus.eyeofbeholder.data.model.Eob1Npc
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MetFigure
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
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
    ): GameState = runBlocking {
        val inf = level(number)
        LevelScriptRunner(
            inf.script,
            level = number,
            kinds = inf.subLevels.first().monsters,
            itemTypes = ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow(),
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
        assertTrue(speech.first.startsWith("You interrupt a dark-robed figure"), speech.first)
    }

    @Test
    fun `once he has spoken he stands beside the party, facing them`() {
        val after = walkedOnto(6, magesSquare, RecordingStage())

        val mage = after.monsters.single { it.location == Location(27, 15) }
        assertEquals(MonsterTypeId(14), mage.type)
        assertEquals(SquarePlace.MIDDLE, mage.place)
        assertEquals(Direction.WEST, mage.direction)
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
            val types = ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow()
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
    private fun GameState.carryingTaghorsBones(slot: Int): GameState {
        val made = itemCopiedToCarry(ItemIndex(BONES_TEMPLATE))!!
        val bones = made.world.items[made.slot.value].copy(value = Eob1Npc.TAGHOR.ordinal + 1)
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

    private companion object {
        const val OUTTAKE = "OUTTAKE.CPS"
        const val BONES_TEMPLATE = 33
        val BONES = ItemTypeId(33)
        val KENKU_EGG = ItemTypeId(49)
    }
}
