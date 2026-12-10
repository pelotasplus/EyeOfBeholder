package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.Observation
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.FloorReach
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.PaletteIndex
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.canBeWalkedOnto
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The first game's first floor, walked: out of the corridor the party start
 * in, up to the door that shuts them in, picking up what lies on the way, the
 * lever that opens that door, and through the first door with a button.
 */
@Category(NeedsGameData::class)
class Eob1FirstStepsTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val definitions = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }

    /**
     * Rubble ahead at the start, so: east along the corridor to its end,
     * north one, and the door is straight ahead, shut. Walking into it goes
     * nowhere.
     */
    @Test
    fun `the party walk from the start to the door that shuts them in`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.started()

            val walked = listOf(
                Event.RotateRight, Event.MoveForward, Event.MoveForward, Event.MoveForward, Event.MoveForward,
                Event.RotateLeft, Event.MoveForward,
            ).map { field.stepped(it) }

            assertEquals(
                listOf(
                    Location(10, 15) to Direction.EAST,
                    Location(11, 15) to Direction.EAST,
                    Location(12, 15) to Direction.EAST,
                    Location(13, 15) to Direction.EAST,
                    Location(14, 15) to Direction.EAST,
                    Location(14, 15) to Direction.NORTH,
                    Location(14, 14) to Direction.NORTH,
                ),
                walked,
            )
            assertTrue((field.wall(SHUT_IN_BY, WallSide.SOUTH) as Maz.WallType.Door).isShut)

            field.viewModel.onEvent(Event.MoveForward)
            field.waitedOut()
            assertEquals(Location(14, 14), field.viewModel.state.value.game.party.position)
        } finally {
            field.leave()
        }
    }

    /**
     * Two things lie in the corner of 14x14 the party face as their own
     * front-right: ITEM.DAT's entries 64 and 65. A click there takes one into
     * the hand, by the name the party know it by, and leaves the other.
     */
    @Test
    fun `a thing lying on the way is taken into the hand`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, Location(14, 14), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }

            field.viewModel.onEvent(Event.ClickedTheView(OWN_RIGHT_X, OWN_RIGHT_Y))
            field.until("something in hand") { field.viewModel.state.value.game.inHand.isSomething }

            val world = field.viewModel.state.value.game
            val lying = listOf(64, 65).map { definitions.names.of(definitions.items[it], types) }
            val held = definitions.names.of(world.held!!, types)
            assertTrue(held in lying, "took $held")
            assertEquals(SquarePlace.NORTH_EAST, FloorReach.OWN_RIGHT.placeFacing(Direction.NORTH))
            assertEquals(
                lying - held,
                listOfNotNull(world.lyingAt(1, Location(14, 14), SquarePlace.NORTH_EAST)?.let { definitions.names.of(world.item(it)!!, types) }),
            )
        } finally {
            field.leave()
        }
    }

    /**
     * The door north of 16x12 carries a button. Pressing it slides the door
     * up a step at a time from shut to open, and the party walk through it
     * and on.
     */
    @Test
    fun `the first door with a button opens and lets the party through`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, Location(16, 12), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }

            val states = mutableListOf(field.doorState())
            field.viewModel.onEvent(Event.ClickedTheView(BUTTON_X, BUTTON_Y))
            field.until("the door to open") {
                field.doorState().also { if (it != states.last()) states += it } == OPEN
            }

            assertEquals(SHUT, states.first())
            assertEquals(states.sorted(), states, "the door went back on itself: $states")
            assertTrue(states.size > 2, "the door jumped open: $states")

            assertEquals(Location(16, 11) to Direction.NORTH, field.stepped(Event.MoveForward))
            assertEquals(Location(16, 10) to Direction.NORTH, field.stepped(Event.MoveForward))
        } finally {
            field.leave()
        }
    }

    /**
     * The lever on the wall west of the shut door, thrown from 13x14: the
     * door slides open, the party are paid 800 the first time, and thrown
     * back it shuts the door again for nothing.
     */
    @Test
    fun `the lever beside the door opens it`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, Location(13, 14), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }
            val before = field.viewModel.state.value.game

            val states = mutableListOf(field.doorState(SHUT_IN_BY))
            assertNull(field.viewModel.act(AgentAction.TouchWall))
            field.until("the door to open") {
                field.doorState(SHUT_IN_BY).also { if (it != states.last()) states += it } == OPEN
            }
            val opened = field.viewModel.state.value.game

            assertEquals(SHUT, states.first())
            assertEquals(states.sorted(), states, "the door went back on itself: $states")
            assertTrue(opened.isLevelFlagSet(1, FlagBit(1)))
            assertEquals(paid(before, 800), experience(opened))

            assertNull(field.viewModel.act(AgentAction.TouchWall))
            field.until("the door to shut") { field.doorState(SHUT_IN_BY) == SHUT }
            assertEquals(experience(opened), experience(field.viewModel.state.value.game))
        } finally {
            field.leave()
        }
    }

    /** Whatever is first taken from or put on 14x14 pays 400, and only once. */
    @Test
    fun `the first thing taken at 14x14 pays once`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, Location(14, 14), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }
            val before = field.viewModel.state.value.game

            field.viewModel.onEvent(Event.ClickedTheView(OWN_RIGHT_X, OWN_RIGHT_Y))
            field.until("something in hand") { field.viewModel.state.value.game.inHand.isSomething }
            field.until("the pay") { field.viewModel.state.value.game.isLevelFlagSet(1, FlagBit(4)) }
            val taken = field.viewModel.state.value.game

            assertEquals(paid(before, 400), experience(taken))

            field.viewModel.onEvent(Event.ClickedTheView(OWN_RIGHT_X, OWN_RIGHT_Y))
            field.until("the hand empty") { !field.viewModel.state.value.game.inHand.isSomething }
            field.viewModel.onEvent(Event.ClickedTheView(OWN_RIGHT_X, OWN_RIGHT_Y))
            field.until("something in hand again") { field.viewModel.state.value.game.inHand.isSomething }
            field.waitedOut()
            assertEquals(experience(taken), experience(field.viewModel.state.value.game))
        } finally {
            field.leave()
        }
    }

    /** Stepping onto 25x19 the party are told of the smell, in ink 2, the first time only. */
    @Test
    fun `a smell is told on the way in`() = runBlocking {
        val (from, facing) = wayInto(SMELLY)
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, from, facing)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }
            assertEquals(SMELLY to facing, field.stepped(Event.MoveForward))
            field.until("the smell") { field.smells().isNotEmpty() }

            assertEquals(listOf(PaletteIndex(2)), field.smells().map { it.colour })

            assertEquals(from to facing, field.stepped(Event.MoveBackwards))
            assertEquals(SMELLY to facing, field.stepped(Event.MoveForward))
            assertEquals(1, field.smells().size)
        } finally {
            field.leave()
        }
    }

    /** A square beside [to] the party can step from into [to] and back, and the way to face. */
    private suspend fun wayInto(to: Location): Pair<Location, Direction> {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, game.startingAt, game.startingFacing)
            val floor = field.viewModel.state.value.inf!!.subLevels.first()
            return Direction.entries.map { it.opposite.oneStepFrom(to) to it }.first { (from, facing) ->
                floor.canBeWalkedOnto(field.wall(to, facing.wallSideFacingBack)) &&
                    floor.canBeWalkedOnto(field.wall(from, facing.opposite.wallSideFacingBack))
            }
        } finally {
            field.leave()
        }
    }

    private val Direction.opposite get() = turnedBy(2)

    private fun ThePlayField.smells() =
        viewModel.state.value.messages.filter { it.text == "it smells terrible here." }

    private fun experience(world: GameState) =
        world.champions.filter { it.inTheParty }.map { champion -> champion.levels.map { it.experience.count } }

    /**
     * The kobolds' room, from 21x9 facing north: one stands on 21x8 in
     * front. The front rank strike until it is gone. The kobolds share
     * squares and the fight's clock is running, so another can step up onto
     * 21x8 and fall there too. Every kobold killed pays its 15 shared, and
     * what each carried lies on 21x8: always its pocket item, and its weapon
     * only if the dice let it.
     */
    @Test
    fun `a kobold comes and is beaten`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.opened(game.startingLevel, Location(21, 9), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }
            val before = field.viewModel.state.value.game
            val kobold = before.monsters.first { it.location == Location(21, 8) }

            field.until("the kobold on 21x8 to fall") {
                val world = field.viewModel.state.value.game
                if (world.monsters.none { it.index == kobold.index }) return@until true
                field.viewModel.onEvent(Event.FrontRankStrikes)
                false
            }
            field.waitedOut()

            val after = field.viewModel.state.value.game
            val fallen = before.monsters.filter { was -> after.monsters.none { it.index == was.index } }
            val standing = before.champions.filter { it.inTheParty }
            assertEquals(
                standing.map { c -> c.levels.map { it.experience.count + fallen.size * (KOBOLD_PAYS / standing.size / c.levels.size) } },
                after.champions.filter { it.inTheParty }.map { c -> c.levels.map { it.experience.count } },
            )

            val carried = fallen.flatMap { listOf(it.pocketItem, it.weapon) }.filter { it != 0 }.map { before.items[it].type }
            val lying = after.items.filter { it.level == 1 && it.location == Location(21, 8) }.map { it.type }
            assertTrue(lying.all { it in carried }, "found $lying where they carried $carried")
            fallen.filter { it.pocketItem != 0 }.forEach { assertTrue(before.items[it.pocketItem].type in lying, "pocket of $it") }
        } finally {
            field.leave()
        }
    }

    /**
     * The mage's first spell, all the way: chosen in camp, learnt over a
     * rest, and read out of the book at the kobold on 21x8. A first-level
     * caster throws one missile of 1d4+1, so the kobold loses 2 to 5 or dies.
     */
    @Test
    fun `the mage memorises, rests and casts a magic missile at a kobold`() = runBlocking {
        val field = ThePlayField(game)
        try {
            field.started()
            val mage = field.seen.party.single { it.name == "LAURANN" }

            assertNull(field.viewModel.act(AgentAction.Camp))
            field.seenUntil("the camp") { it.menu?.title == "Camp:" }
            assertNull(field.viewModel.act(AgentAction.Choose("Memorize Spells")))
            // With one mage in the party there is nobody to choose between.
            field.seenUntil("the mage's spells") { it.menu?.choices?.contains(MAGIC_MISSILE) == true }
            assertNull(field.viewModel.act(AgentAction.Choose(MAGIC_MISSILE)))
            assertNull(field.viewModel.act(AgentAction.Choose("Exit")))
            field.seenUntil("the camp again") { it.menu?.title == "Camp:" }
            assertNull(field.viewModel.act(AgentAction.Choose("Rest Party")))
            field.seenUntil("the missile learnt") { seen ->
                seen.party.single { it.slot == mage.slot }.spells.contains(MAGIC_MISSILE)
            }
            field.seenUntil("the camp after the rest") { it.menu?.title == "Camp:" }
            assertNull(field.viewModel.act(AgentAction.Choose("Exit")))
            field.seenUntil("the camp shut") { it.menu == null }

            assertNull(field.viewModel.setUp(QaSetup.Teleport(level = 1, x = 21, y = 9, facing = Direction.NORTH)))
            field.seenUntil("the kobolds' room") { it.at == Location(21, 9) }
            val kobold = field.viewModel.state.value.game.monsters.single { it.location == Location(21, 8) }

            val book = mage.hands.indexOfFirst { it.contains("book", ignoreCase = true) }
            assertNull(field.viewModel.act(AgentAction.UseHand(champion = mage.slot, hand = book)))
            field.seenUntil("the book open") { it.book != null }
            assertNull(field.viewModel.act(AgentAction.BookTab(page = 0)))
            val line = requireNotNull(field.seen.book).lines.indexOf(MAGIC_MISSILE)
            assertNull(field.viewModel.act(AgentAction.BookLine(line = line)))

            field.until("the missile to land") {
                field.viewModel.state.value.game.monsters.none {
                    it.index == kobold.index && it.hitPoints.current == kobold.hitPoints.current
                }
            }
            val struck = field.viewModel.state.value.game.monsters.singleOrNull { it.index == kobold.index }
            if (struck != null) assertTrue(kobold.hitPoints.current - struck.hitPoints.current in 2..5)
        } finally {
            field.leave()
        }
    }

    private val ThePlayField.seen get() = requireNotNull(viewModel.observation())

    /** [ThePlayField.until], saying what was on screen when it gave up. */
    private suspend fun ThePlayField.seenUntil(what: String, wanted: (Observation) -> Boolean) = try {
        until(what) { wanted(seen) }
    } catch (e: AssertionError) {
        throw AssertionError("${e.message}; menu ${seen.menu}, book ${seen.book}, messages ${seen.messages}", e)
    }

    /** An equal share for each champion standing, split again over their classes. */
    private fun paid(before: GameState, points: Long): List<List<Long>> {
        val standing = before.champions.filter { it.inTheParty }
        val share = points / standing.size
        return standing.map { champion -> champion.levels.map { it.experience.count + share / champion.levels.size } }
    }

    private suspend fun ThePlayField.started() {
        opened(game.startingLevel, game.startingAt, game.startingFacing)
        until("the party") { viewModel.state.value.game.champions.any { it.inTheParty } }
    }

    /** Takes one step or turn and says where the party then stand. */
    private suspend fun ThePlayField.stepped(event: Event): Pair<Location, Direction> {
        val before = viewModel.state.value.game.party.let { it.position to it.facing }
        viewModel.onEvent(event)
        until("$event to land") { viewModel.state.value.game.party.let { it.position to it.facing } != before }
        waitedOut()
        return viewModel.state.value.game.party.let { it.position to it.facing }
    }

    /** Long enough for a step that would be taken to have been. */
    private suspend fun ThePlayField.waitedOut() = kotlinx.coroutines.delay(STEP_MS)

    private fun ThePlayField.wall(at: Location, side: WallSide) =
        viewModel.state.value.game.wall(1, at, side)

    private fun ThePlayField.doorState(at: Location = Location(16, 11)) =
        (wall(at, WallSide.SOUTH) as Maz.WallType.Door).state

    private companion object {
        val SHUT_IN_BY = Location(14, 13)
        val SMELLY = Location(25, 19)

        /** The middle of the floor the party stand on, right of centre. */
        const val OWN_RIGHT_X = 130
        const val OWN_RIGHT_Y = 110

        /** Inside the button the door's picture carries, straight ahead. */
        const val BUTTON_X = 132
        const val BUTTON_Y = 38

        const val STEP_MS = 400L

        const val KOBOLD_PAYS = 15L

        const val MAGIC_MISSILE = "Magic Missile"

        /** How far a door has slid out of its frame: shut, and all the way open. */
        const val SHUT = 0
        const val OPEN = 4
    }
}
