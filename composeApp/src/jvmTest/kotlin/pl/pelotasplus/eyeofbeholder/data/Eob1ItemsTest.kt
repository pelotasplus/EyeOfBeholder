package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.ItemIconId
import pl.pelotasplus.eyeofbeholder.data.model.ItemShapes
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MenuChoice
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.WallByte
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.laidOut
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepositoryImpl
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The first game has no saved game to start from: its dungeon begins as
 * ITEM.DAT lays it out, every entry that names a level and a square.
 */
@Category(NeedsGameData::class)
class Eob1ItemsTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val definitions = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }

    /** Read straight off the file: a level, and a square other than the first. */
    private val onTheFloors = definitions.items.count { it.level > 0 && (it.location.y * 32 + it.location.x) and 0x3FF > 0 }

    @Test
    fun `a new first-game world holds what ITEM_DAT lays out`() = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened(GameTitle.EOB1.startingLevel, GameTitle.EOB1.startingAt, GameTitle.EOB1.startingFacing)
            field.until("the dungeon's items") { field.viewModel.state.value.game.items.isNotEmpty() }

            assertEquals(onTheFloors, field.viewModel.state.value.game.items.count { it.level > 0 })
        } finally {
            field.leave()
        }
    }

    /**
     * A spear, a dart, a dagger and an arrow each have a picture of their own
     * in the air, three to a column on the sheet of thrown things, and the
     * same picture whichever way they fly — the next one along is another
     * thing altogether, and after the arrow comes the fireball.
     */
    @Test
    fun `a thrown thing is drawn in the air from its own picture both ways`() {
        val pictures = mapOf(SPEAR to Cps.ThrownShape(0, 0, 32, 24), DART to Cps.ThrownShape(0, 64, 32, 24),
            DAGGER to Cps.ThrownShape(32, 0, 32, 24), ARROW to Cps.ThrownShape(32, 128, 32, 24))

        pictures.forEach { (icon, picture) ->
            listOf(false, true).forEach { comingBack ->
                assertEquals(picture, Cps.inFlightShapeOf(icon, comingBack, ItemShapes.EOB1), "icon ${icon.value}, coming back $comingBack")
            }
        }
    }

    /** Further off, the smaller copies drawn under it: 24, 16 and 8 wide. */
    @Test
    fun `a thrown thing further off is drawn from the copies under its picture`() {
        assertEquals(Cps.ThrownShape(32, 24, 24, 16), Cps.inFlightShapeOf(DAGGER, false, ItemShapes.EOB1, smaller = 1))
        assertEquals(Cps.ThrownShape(32, 40, 16, 16), Cps.inFlightShapeOf(DAGGER, false, ItemShapes.EOB1, smaller = 2))
        assertEquals(Cps.ThrownShape(32, 56, 8, 8), Cps.inFlightShapeOf(DAGGER, false, ItemShapes.EOB1, smaller = 3))
    }

    @Test
    fun `an icon with no shape draws nothing`() = runBlocking {
        val large = CpsRepositoryImpl(resources).loadCps("ITEML1.CPS").getOrThrow()

        (82..86).map(::ItemIconId).forEach { icon ->
            assertEquals(Cps.ShapeLocation.NoShape, ItemShapes.EOB1.locate(icon), "icon ${icon.value}")
            assertNull(large.getItemIcon(icon, ItemShapes.EOB1), "icon ${icon.value}")
        }
    }

    @Test
    fun `a saved first-game world keeps its items and doors`() = runBlocking {
        val saves = SavedGameRepositoryImpl(ThePlayField.SavesInMemory(), GameTitle.EOB1)
        val world = GameState(party = PartyState(position = GameTitle.EOB1.startingAt, facing = GameTitle.EOB1.startingFacing))
            .copy(items = laidOut(definitions.items))
            .wallChanged(1, DOOR, WallSide.SOUTH, HALF_OPEN)

        saves.save(saves.slots[0], "x", 0, 1, champions = emptyList(), world = world).getOrThrow()
        val back = GameState.restoredFrom(saves.load(saves.slots[0]).getOrThrow().world, on = 1)

        assertEquals(world.items, back.items)
        assertEquals(HALF_OPEN, back.wallByte(1, DOOR, WallSide.SOUTH))
    }

    /**
     * A save with no items — written before they were kept — is given the
     * first game's own, and never the second game's quick start.
     */
    @Test
    fun `a first-game save with no items is given ITEM_DAT's`() = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            val saves = SavedGameRepositoryImpl(field.saves, GameTitle.EOB1)
            val bare = GameState(party = PartyState(position = GameTitle.EOB1.startingAt, facing = GameTitle.EOB1.startingFacing))
                .wallChanged(1, DOOR, WallSide.SOUTH, HALF_OPEN)
            saves.save(saves.slots[0], "bare", 0, 1, champions = emptyList(), world = bare).getOrThrow()

            field.opened(GameTitle.EOB1.startingLevel, GameTitle.EOB1.startingAt, GameTitle.EOB1.startingFacing)
            field.choose(MenuChoice.OpenGameOptions)
            field.choose(MenuChoice.OpenSlots(saving = false))
            field.choose(MenuChoice.UseSlot(slot = 0, saving = false))
            field.until("the save to load") { field.viewModel.state.value.game.wallByte(1, DOOR, WallSide.SOUTH) == HALF_OPEN }
            field.until("the dungeon's items") { field.viewModel.state.value.game.items.isNotEmpty() }

            assertEquals(laidOut(definitions.items), field.viewModel.state.value.game.items)
        } finally {
            field.leave()
        }
    }

    /** Opens camp if it is not, then clicks the entry that makes [choice]. */
    private suspend fun ThePlayField.choose(choice: MenuChoice) {
        if (viewModel.state.value.menu == null) {
            viewModel.onEvent(Event.Camp)
            until("camp to open") { viewModel.state.value.menu != null }
        }
        until("$choice to be offered") { viewModel.state.value.menu?.entries?.any { it.choice == choice } == true }
        val menu = viewModel.state.value.menu!!
        val entry = menu.entries.first { it.choice == choice }
        viewModel.onEvent(Event.ClickedTheView(menu.left + entry.left + entry.width / 2, menu.top + entry.top + entry.height / 2))
    }

    private companion object {
        val DOOR = Location(16, 11)
        val HALF_OPEN = WallByte(5)

        /** Icons of things ITEM.DAT names so. */
        val SPEAR = ItemIconId(6)
        val DART = ItemIconId(14)
        val DAGGER = ItemIconId(15)
        val ARROW = ItemIconId(16)
    }
}
