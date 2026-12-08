package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.Direction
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
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptQuestion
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
    fun `identify and steal are reported, not faked`() = runBlocking {
        listOf(IdentifyItems, StealItem(from = null, to = here, place = SquarePlace.NORTH_WEST)).forEach { token ->
            val run = ran(token)
            assertEquals(1, run.notes.size, "$token")
            assertEquals(world.items, run.world.items, "$token")
        }
    }

    /** The numbers name the second game's people; the first game's are not written yet. */
    @Test
    fun `a first-game meeting is not a second-game one`() = runBlocking {
        val run = ran(Encounter.NpcSequence(NpcId(1)))
        assertEquals(1, run.notes.size)
        assertEquals(0, run.questions)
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

    private class Ran(val world: GameState, val notes: List<String>, val questions: Int)

    private suspend fun ran(token: ScriptToken, from: GameState = world): Ran =
        ran(listOf(Script(ScriptOffset(0), token), Script(ScriptOffset(1), End)), from)

    private suspend fun ran(script: List<Script>, from: GameState): Ran {
        val notes = mutableListOf<String>()
        var questions = 0
        val stage = object : ScriptStage by ScriptStage.silent() {
            override fun notImplemented(what: String) {
                notes += what
            }

            override suspend fun ask(question: ScriptQuestion): DialogAnswer {
                questions++
                return DialogAnswer(1)
            }
        }
        val run = LevelScriptRunner(script = script, level = 1, itemTypes = types, game = game).onEvent(
            triggers = listOf(Trigger(here, TriggerFlags(0), script.first())),
            event = ScriptEvent.WALL_CLICKED,
            state = from,
            stage = stage,
        )
        return Ran(run.state, notes, questions)
    }
}
