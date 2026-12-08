package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.FloorReach
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The first game's first floor, walked: out of the corridor the party start
 * in, up to the door that shuts them in, picking up what lies on the way, and
 * through the first door they can work themselves.
 *
 * The door that shuts them in has no button: what opens it is the level's
 * script, which is not read yet, so the door with a button is reached by
 * standing in front of it.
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

    private fun ThePlayField.doorState() =
        (wall(Location(16, 11), WallSide.SOUTH) as Maz.WallType.Door).state

    private companion object {
        val SHUT_IN_BY = Location(14, 13)

        /** The middle of the floor the party stand on, right of centre. */
        const val OWN_RIGHT_X = 130
        const val OWN_RIGHT_Y = 110

        /** Inside the button the door's picture carries, straight ahead. */
        const val BUTTON_X = 132
        const val BUTTON_Y = 38

        const val STEP_MS = 400L

        /** How far a door has slid out of its frame: shut, and all the way open. */
        const val SHUT = 0
        const val OPEN = 4
    }
}
