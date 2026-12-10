package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.script.Conditional
import pl.pelotasplus.eyeofbeholder.data.model.script.Eval
import pl.pelotasplus.eyeofbeholder.data.model.script.SetFlag
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptQuestion
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.ScriptStage
import pl.pelotasplus.eyeofbeholder.data.model.Trigger
import pl.pelotasplus.eyeofbeholder.data.model.TriggerFlags
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.model.script.CreateMonster
import pl.pelotasplus.eyeofbeholder.data.model.script.Encounter
import pl.pelotasplus.eyeofbeholder.data.model.script.End
import pl.pelotasplus.eyeofbeholder.data.model.script.GiveExperience
import pl.pelotasplus.eyeofbeholder.data.model.script.IdentifyItems
import pl.pelotasplus.eyeofbeholder.data.model.script.ItemDestination
import pl.pelotasplus.eyeofbeholder.data.model.script.ItemOverrides
import pl.pelotasplus.eyeofbeholder.data.model.script.NewItem
import pl.pelotasplus.eyeofbeholder.data.model.script.NoOp
import pl.pelotasplus.eyeofbeholder.data.model.script.Script
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptOffset
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptToken
import pl.pelotasplus.eyeofbeholder.data.model.script.StealItem
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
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
import kotlin.test.assertTrue

/**
 * What the first game's scripts do that the second's never asked for, and
 * what they ask for that is not written yet — said, never faked.
 */
@Category(NeedsGameData::class)
class Eob1ScriptRulesTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val party = runBlocking {
        eob1StartingParty(ItemsRepositoryImpl(resources).loadItems().getOrThrow().items, types)
    }
    private val here = Location(10, 15)
    private val world = GameState(
        party = PartyState(here, Direction.NORTH),
        champions = party.champions,
        items = party.items,
    )

    /** Every champion standing gets an equal share, split again over their classes. */
    @Test
    fun `experience from a script is shared like a kill's`() = runBlocking {
        val after = ran(GiveExperience(XpPoints(800))).world
        val standing = world.champions.filter { it.inTheParty }
        val share = 800 / standing.size

        standing.forEachIndexed { slot, before ->
            val now = after.champions.filter { it.inTheParty }[slot]
            assertEquals(
                before.levels.map { it.experience.count + share / before.levels.size },
                now.levels.map { it.experience.count },
                before.name,
            )
        }
    }

    @Test
    fun `a skipped byte says nothing`() = runBlocking {
        val run = ran(NoOp(0x17))
        assertEquals(emptyList(), run.notes)
        assertEquals(world, run.world)
    }

    @Test
    fun `identifying names what lies on its square and nothing the party carry elsewhere`() = runBlocking {
        val there = Location(24, 4)
        val before = unknown.itemLandedAt(aSmallThing, level = 1, at = there, place = SquarePlace.NORTH_WEST)
        val run = ran(IdentifyItems(there), from = before)

        assertTrue(run.notes.isEmpty())
        assertEquals(listOf(aSmallThing), run.world.items.indices.filter { run.world.items[it].identified }.map(::ItemIndex))
    }

    /** The quiver is a ring of arrows, every one named; what is on the pointer is no champion's. */
    @Test
    fun `identifying where the party stand names all they carry, but not what is held`() = runBlocking {
        val carried = unknown.champions.filter { it.inTheParty }.flatMap { it.carrying.filter(ItemIndex::isSomething) }
        val (first, second) = things.filter { it !in carried.map(ItemIndex::value) }.take(2)
        val ring = unknown.copy(
            items = unknown.items.mapIndexed { at, item ->
                when (at) {
                    first -> item.copy(prev = second)
                    second -> item.copy(prev = first)
                    else -> item
                }
            },
        ).carrying(PartySlot(0), CarrySlot.QUIVER, ItemIndex(first))
        val held = things.first { it !in carried.map(ItemIndex::value) && it != first && it != second }
        val before = ring.copy(inHand = ItemIndex(held))

        val after = ran(IdentifyItems(here), from = before).world

        val named = after.items.indices.filter { after.items[it].identified }.toSet()
        assertEquals(emptySet(), carried.map(ItemIndex::value).toSet() + first + second - named)
        assertTrue(held !in named)
    }

    @Test
    fun `identifying leaves what lies on the same square of another level unknown`() = runBlocking {
        val notCarried = things.first { at -> unknown.champions.none { ItemIndex(at) in it.carrying } }
        val before = unknown.itemLandedAt(ItemIndex(notCarried), level = 2, at = here, place = SquarePlace.NORTH_WEST)

        val after = ran(IdentifyItems(here), from = before).world

        assertTrue(!after.items[notCarried].identified)
    }

    /** Every thing in the world, none of them known for what it is. */
    private val unknown = world.copy(items = world.items.map { it.copy(flags = it.flags and IDENTIFIED.inv()) })

    @Test
    fun `a thief takes a small thing from the off hand to the square`() = runBlocking {
        val run = ran(stealFromTheFirst, from = holding(offHand to aSmallThing), dice = rolling(slot = 1))

        assertTrue(run.notes.isEmpty())
        assertEquals(ItemIndex(ItemIndex.NOTHING), run.world.champions[0].holding(offHand))
        val taken = run.world.item(aSmallThing)!!
        assertEquals(listOf(stash, SquarePlace.IN_A_NICHE), listOf(taken.location, taken.place))
    }

    @Test
    fun `a thief leaves a large thing`() = runBlocking {
        val before = holding(offHand to aLargeThing)
        assertEquals(before, ran(stealFromTheFirst, from = before, dice = rolling(slot = 1)).world)
    }

    /**
     * The roll names one of 27 places, and with no page open only the off hand
     * is within reach: a place out of reach ends the theft rather than passing
     * on round to the hands.
     */
    @Test
    fun `with no page open a thief reaches only the off hand`() = runBlocking {
        val before = holding(CarrySlot(2) to aSmallThing, CarrySlot(0) to anotherSmallThing)
        assertEquals(before, ran(stealFromTheFirst, from = before, dice = rolling(slot = 2)).world)
    }

    @Test
    fun `a thief never reaches into the quiver, nor past it`() = runBlocking {
        val before = holding(CarrySlot.QUIVER to aSmallThing, CarrySlot(17) to anotherSmallThing)
        assertEquals(
            before,
            ran(stealFromTheFirst, from = before, dice = rolling(slot = CarrySlot.QUIVER.index), pageOnShow = PartySlot(1)).world,
        )
    }

    /** From the place rolled a thief works on past large things, to the first small one. */
    @Test
    fun `with a page open a thief reaches past a large thing`() = runBlocking {
        val before = holding(CarrySlot(5) to aLargeThing, CarrySlot(6) to aSmallThing)
        val run = ran(stealFromTheFirst, from = before, dice = rolling(slot = 5), pageOnShow = PartySlot(1))

        assertEquals(before.champions[0].holding(CarrySlot(5)), run.world.champions[0].holding(CarrySlot(5)))
        assertEquals(ItemIndex(ItemIndex.NOTHING), run.world.champions[0].holding(CarrySlot(6)))
        assertEquals(stash, run.world.item(aSmallThing)!!.location)
    }

    @Test
    fun `a stolen ring stops protecting its wearer`() = runBlocking {
        val ring = CarrySlot.RINGS.first()
        val protection = ItemIndex(
            things.first {
                val item = world.items[it]
                types.kindOf(item) == ItemKind.ARMOUR && item.value > 0 && shapeOf(it) >= game.itemShapes.firstSmallShape
            },
        )
        val bare = holding().carrying(PartySlot(0), ring, ItemIndex(ItemIndex.NOTHING), types)
        val wearing = bare.carrying(PartySlot(0), ring, protection, types)
        assertTrue(wearing.champions[0].armorClass != bare.champions[0].armorClass)

        val run = ran(stealFromTheFirst, from = wearing, dice = rolling(slot = ring.index), pageOnShow = PartySlot(1))

        assertEquals(stash, run.world.item(protection)!!.location)
        assertEquals(bare.champions[0].armorClass, run.world.champions[0].armorClass)
    }

    @Test
    fun `a thief stops at an empty place`() = runBlocking {
        val before = holding(CarrySlot(6) to aSmallThing)
        assertEquals(
            before,
            ran(stealFromTheFirst, from = before, dice = rolling(slot = 5), pageOnShow = PartySlot(1)).world,
        )
    }

    @Test
    fun `the champion whose page is open is not robbed`() = runBlocking {
        val before = holding(offHand to aSmallThing)
        assertEquals(
            before,
            ran(stealFromTheFirst, from = before, dice = rolling(slot = 1), pageOnShow = PartySlot(0)).world,
        )
    }

    /**
     * With nobody named, the champion rolled is robbed if there; an empty place
     * passes to the next, and from the fifth straight back to the first,
     * passing over the sixth.
     */
    @Test
    fun `a thief with nobody named robs the champion rolled, or the next one there`() = runBlocking {
        val anyone = StealItem(from = null, to = stash, place = SquarePlace.IN_A_NICHE)
        val cases = listOf(
            Triple(2, listOf(0, 1, 2, 3), 2),
            Triple(5, listOf(0, 1, 2, 5), 5),
            Triple(3, listOf(0, 1, 2, 4), 4),
            Triple(4, listOf(0, 1, 2, 5), 0),
        )

        assertEquals(
            cases.map { (_, _, robbed) -> listOf(robbed) },
            cases.map { (rolled, present, _) ->
                val before = onlyThere(present)
                val after = ran(anyone, from = before, dice = rolling(slot = 1, champion = rolled)).world
                present.filter { after.champions[it].holding(offHand) != before.champions[it].holding(offHand) }
            },
        )
    }

    /** Moving on past a large thing, a thief still stops at a place out of reach, and at the quiver. */
    @Test
    fun `a thief moving on past a large thing stops where one rolled there would`() = runBlocking {
        val noPage = holding(offHand to aLargeThing, CarrySlot(2) to aSmallThing)
        assertEquals(noPage, ran(stealFromTheFirst, from = noPage, dice = rolling(slot = 1)).world)

        val toTheQuiver = holding(CarrySlot(15) to aLargeThing, CarrySlot.QUIVER to aSmallThing)
        assertEquals(
            toTheQuiver,
            ran(stealFromTheFirst, from = toTheQuiver, dice = rolling(slot = 15), pageOnShow = PartySlot(1)).world,
        )
    }

    /** The roll runs to one past the last place, which holds nothing, and it never names the main hand. */
    @Test
    fun `a roll past the last place takes nothing`() = runBlocking {
        val before = holding(CarrySlot(0) to aSmallThing)
        assertEquals(
            before,
            ran(stealFromTheFirst, from = before, dice = rolling(slot = CarrySlot.ALL_OF_THEM), pageOnShow = PartySlot(1)).world,
        )
    }

    @Test
    fun `with a page open a thief moves on from the last place round to the main hand`() = runBlocking {
        val before = holding(CarrySlot(26) to aLargeThing, CarrySlot(0) to aSmallThing)
        val run = ran(stealFromTheFirst, from = before, dice = rolling(slot = 26), pageOnShow = PartySlot(1))

        assertEquals(stash, run.world.item(aSmallThing)!!.location)
    }

    /** The party with only the champions in [present], each holding a small thing of their own in the off hand. */
    private fun onlyThere(present: List<Int>): GameState {
        val emptied = holding()
        val party = emptied.copy(
            champions = List(emptied.champions.size) { at ->
                if (at in present) emptied.champions[at % FILLED] else Champion.NOBODY
            },
        )
        return present.fold(party) { it, at -> it.carrying(PartySlot(at), offHand, smallThings[at]) }
    }

    private companion object {
        /** An item's identified bit, from the layout of ITEM.DAT. */
        const val IDENTIFIED = 0x40

        /** How many champions the first game's party starts with. */
        const val FILLED = 4
    }

    private val stash = Location(7, 15)
    private val stealFromTheFirst = StealItem(from = PartySlot(0), to = stash, place = SquarePlace.IN_A_NICHE)
    private val offHand = CarrySlot(1)

    private fun shapeOf(at: Int) = game.itemShapes.shapeMap[world.items[at].icon.value]
    private val things = world.items.indices.filter { ItemIndex(it).isSomething }
    private val smallThings = things.filter { shapeOf(it) >= game.itemShapes.firstSmallShape }.map(::ItemIndex)
    private val aSmallThing = smallThings[0]
    private val anotherSmallThing = smallThings[1]
    private val aLargeThing = ItemIndex(things.first { shapeOf(it) < game.itemShapes.largeShapes })

    /** The first champion carrying only [what], and nobody holding anything else on the pointer. */
    private fun holding(vararg what: Pair<CarrySlot, ItemIndex>): GameState {
        val emptied = CarrySlot.EVERY_ONE.fold(world) { it, slot ->
            it.carrying(PartySlot(0), slot, ItemIndex(ItemIndex.NOTHING))
        }
        return what.fold(emptied) { it, (slot, item) -> it.carrying(PartySlot(0), slot, item) }
    }

    /**
     * One die that shows [champion] + 1 on a d6, so champion [champion]
     * counting from zero, and [slot] on a d27, with the roll's modifier added
     * as real dice add it.
     */
    private fun rolling(slot: Int, champion: Int = 0) = Dice { times, pips, modifier ->
        check(times == 1) { "unexpected roll of ${times}d$pips" }
        modifier + when (pips) {
            6 -> champion + 1
            27 -> slot
            else -> error("unexpected roll of d$pips")
        }
    }

    /** The numbers name the second game's people as well as the first's. */
    @Test
    fun `a first-game meeting is not a second-game one`() = runBlocking {
        val run = ran(Encounter.NpcSequence(NpcId(1)))
        assertEquals(emptyList(), run.notes)
        assertEquals(DialogueTextId(3), run.firstAsked?.textId)
        assertEquals(listOf("Hear proposal", "Leave"), run.firstAsked?.words)
    }

    @Test
    fun `a first-game monster is made`() = runBlocking {
        val conjure = levelTwo.script.map { it.token }.filterIsInstance<CreateMonster>().first()
        val run = ran(conjure)
        assertEquals(emptyList(), run.notes)
        assertEquals(listOf(conjure.location), (run.world.monsters - world.monsters.toSet()).map { it.location })
    }

    @Test
    fun `a new thing for a full hand is not made`() = runBlocking {
        val holding = world.copy(inHand = party.champions.first().carrying.first { it.isSomething })
        val run = ran(NewItem(ItemIndex(1), ItemDestination.IntoTheHand, ItemOverrides()), from = holding)

        assertEquals(holding.inHand, run.world.inHand)
        assertEquals(holding.items, run.world.items)
        assertTrue(run.notes.isEmpty())
    }

    /**
     * The first game asks only the lowest bit of a square's monster count, so
     * one standing there reads as someone and two read as nobody.
     */
    @Test
    fun `the first game's monster test reads one bit of the count`() = runBlocking {
        val asked = Eval(
            tokens = listOf(
                Conditional.IsMonsterAtLocation.BlockFlags(here, Conditional.IsMonsterAtLocation.THE_LOWEST_BIT),
                Conditional.ImmediateShort(0),
                Conditional.Equals,
            ),
            goto = ScriptOffset(2),
        )
        val script = listOf(
            Script(ScriptOffset(0), asked),
            Script(ScriptOffset(1), SetFlag.LevelFlag(FlagBit(5))),
            Script(ScriptOffset(2), End),
        )

        assertEquals(
            listOf(false, true),
            listOf(1, 2).map { standing ->
                val crowded = world.copy(monsters = List(standing) { aMonster(MonsterSlot(it)) })
                ran(script, crowded).world.isLevelFlagSet(1, FlagBit(5))
            },
        )
    }

    private fun aMonster(slot: MonsterSlot) = MonsterInstance(
        index = slot,
        unit = 0,
        location = here,
        place = SquarePlace.of(slot.value),
        direction = Direction.SOUTH,
        type = MonsterTypeId(0),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
    )

    private val levelTwo = runBlocking {
        InfRepositoryImpl(
            resources,
            MazRepositoryImpl(resources),
            VmpRepositoryImpl(resources),
            VcnRepositoryImpl(resources),
            PalRepositoryImpl(resources),
            CpsRepositoryImpl(resources),
            DecRepositoryImpl(resources),
            game = game,
        ).loadInf("LEVEL2.INF").getOrThrow()
    }

    private class Ran(val world: GameState, val notes: List<String>, val questions: Int, val firstAsked: ScriptQuestion?)

    private suspend fun ran(
        token: ScriptToken,
        from: GameState = world,
        dice: Dice = Dice.random,
        pageOnShow: PartySlot? = null,
    ): Ran = ran(listOf(Script(ScriptOffset(0), token), Script(ScriptOffset(1), End)), from, dice, pageOnShow)

    private suspend fun ran(
        script: List<Script>,
        from: GameState,
        dice: Dice = Dice.random,
        pageOnShow: PartySlot? = null,
    ): Ran {
        val notes = mutableListOf<String>()
        var questions = 0
        var firstAsked: ScriptQuestion? = null
        val stage = object : ScriptStage by ScriptStage.silent() {
            override val pageOnShow: PartySlot? = pageOnShow

            override fun notImplemented(what: String) {
                notes += what
            }

            override suspend fun ask(question: ScriptQuestion): DialogAnswer {
                questions++
                if (firstAsked == null) firstAsked = question
                return DialogAnswer(1)
            }
        }
        val run = LevelScriptRunner(script = script, level = 1, itemTypes = types, dice = dice, game = game).onEvent(
            triggers = listOf(Trigger(here, TriggerFlags(0), script.first())),
            event = ScriptEvent.WALL_CLICKED,
            state = from,
            stage = stage,
        )
        return Ran(run.state, notes, questions, firstAsked)
    }
}
