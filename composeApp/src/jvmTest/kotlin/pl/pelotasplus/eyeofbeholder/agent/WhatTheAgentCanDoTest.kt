package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.ThePlayField
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Naming
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * An agent doing what a player does, by name, and being answered as the
 * player's own click or key would be.
 */
@Category(NeedsGameData::class)
class WhatTheAgentCanDoTest {

    private fun field(level: String, at: Location, facing: Direction): ThePlayField = runBlocking {
        ThePlayField().apply {
            opened(level, at, facing)
            until("the party") { viewModel.state.value.game.champions.isNotEmpty() }
        }
    }

    private val ThePlayField.told get() = requireNotNull(viewModel.observation())

    /** A clear stretch of the twelfth floor, looking down it. */
    @Test
    fun `a step moves the party`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))
        field.until("a step south") { field.told.at == Location(19, 16) }
    }

    @Test
    fun `a turn turns the party`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT)))
        field.until("a turn to the west") { field.told.facing == Direction.WEST }
    }

    /**
     * A party take four ticks over a step, and nothing else moves them
     * until it is done. Told rather than dropped; and on the agent's time,
     * the step ends when the agent lets the time pass — and not before,
     * however long it takes to decide.
     */
    @Test
    fun `what cannot be done yet is said, and done once time has passed`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        field.agentTime.takeOver()

        assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))
        val refused = field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT))
        assertEquals("Not done: the last step is still being taken.", refused)

        delay(1_000)
        assertEquals(refused, field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT)), "the step ended on the wall's time")

        field.agentTime.advance(500)
        assertNull(field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT)))
        field.until("a turn to the west") { field.told.facing == Direction.WEST }
    }

    /** Laurann holds her spellbook in her lower hand; using it opens it, and the way out shuts it. */
    @Test
    fun `using a hand that holds a book opens it`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book to open") { field.told.book != null }
        assertEquals(3, field.told.book?.champion)

        assertNull(field.viewModel.act(AgentAction.BookAbort))
        field.until("the book to shut") { field.told.book == null }
    }

    @Test
    fun `a spell picked while the last is still being cast is refused, not dropped`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        repeat(2) { assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = "magic missile"))) }
        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book to open") { field.told.book != null }

        assertNull(field.viewModel.act(AgentAction.BookLine(0)))
        val again = field.viewModel.act(AgentAction.BookLine(0))

        assertTrue(again?.contains("a spell is still being cast") == true, "a second spell was taken mid-casting: $again")
    }

    @Test
    fun `the camp waits for a spell to land, so a save cannot keep the spending without the spell`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = "detect magic")))
        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book to open") { field.told.book != null }

        assertNull(field.viewModel.act(AgentAction.BookLine(0)))
        val camp = field.viewModel.act(AgentAction.Camp)
        assertTrue(camp?.contains("a spell is still being cast") == true, "the camp opened mid-casting: $camp")

        field.until("the camp to be taken, once the spell has landed") { field.viewModel.act(AgentAction.Camp) == null }
        field.until("the camp") { field.told.menu?.title == "Camp:" }
    }

    @Test
    fun `a menu line is chosen by its words`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.Camp))
        field.until("the camp") { field.told.menu?.title == "Camp:" }

        assertNull(field.viewModel.act(AgentAction.Choose("Game Options")))
        field.until("the game options") { field.told.menu?.title == "Game Options:" }

        assertNotNull(field.viewModel.act(AgentAction.Choose("Fly away")), "a line that is not there was chosen")
    }

    @Test
    fun `two champions change places by naming them`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        val first = field.told.party.single { it.slot == 0 }.name
        val third = field.told.party.single { it.slot == 2 }.name

        assertNull(field.viewModel.act(AgentAction.Swap(champion = 0, with = 2)))

        assertEquals(third, field.told.party.single { it.slot == 0 }.name)
        assertEquals(first, field.told.party.single { it.slot == 2 }.name)
        assertNotNull(field.viewModel.act(AgentAction.Swap(champion = 1, with = 1)))
    }

    /** Laurann, in the fourth place, moves into the first. */
    @Test
    fun `a book resting when its owner changes places goes on resting with her, and then stops`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        repeat(2) { assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = "detect magic"))) }
        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book to open") { field.told.book != null }
        assertNull(field.viewModel.act(AgentAction.BookLine(0)))
        field.until("the book to rest") { field.told.book?.resting == true }

        assertNull(field.viewModel.act(AgentAction.Swap(champion = 3, with = 0)))
        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 0, hand = 1)))
        field.until("the book to open") { field.told.book?.champion == 0 }
        assertTrue(field.told.book?.resting == true, "the rest was left behind in the place she left")

        field.until("the rest to end") { field.told.book?.resting == false }
    }

    /** Scribe Scrolls with no scroll in the party: a box with no words to click, read away by choosing OK. */
    @Test
    fun `a message box is read away by choosing OK`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.Camp))
        field.until("the camp") { field.told.menu?.title == "Camp:" }
        assertNull(field.viewModel.act(AgentAction.Choose("Scribe Scrolls")))
        field.until("the box") { field.told.menu?.says?.lastOrNull() == "this Mage needs." }
        assertEquals(listOf("OK"), field.told.menu?.choices)

        assertNull(field.viewModel.act(AgentAction.Choose("OK")))
        field.until("the camp again") { field.told.menu?.title == "Camp:" }
    }

    /**
     * A save asks for a name and waits for return, so an agent that cannot
     * type cannot save at all — and a run that cannot save cannot be picked
     * up from where it went wrong.
     */
    @Test
    fun `a save is named by typing and accepted by return`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNotNull(field.viewModel.act(AgentAction.Type("start")), "typed where nothing was being named")

        assertNull(field.viewModel.act(AgentAction.Camp))
        field.until("the camp") { field.told.menu?.title == "Camp:" }
        assertNull(field.viewModel.act(AgentAction.Choose("Game Options")))
        field.until("the game options") { field.told.menu?.title == "Game Options:" }
        assertNull(field.viewModel.act(AgentAction.Choose("Save Game")))
        field.until("the slots") { field.told.menu?.choices?.any { it.contains("Slot") } == true }

        assertNull(field.viewModel.act(AgentAction.Choose("Empty Slot")))
        field.until("a name to type into") { field.viewModel.state.value.menu?.naming != null }

        assertNull(field.viewModel.act(AgentAction.Press(AgentAction.Stroke.RUBOUT, times = Naming.LONGEST)))
        field.until("the suggested name gone") { field.viewModel.state.value.menu?.naming?.typed == "" }

        assertNull(field.viewModel.act(AgentAction.Type("start")))
        field.until("the name typed") { field.viewModel.state.value.menu?.naming?.typed == "start" }

        assertNull(field.viewModel.act(AgentAction.Press(AgentAction.Stroke.ACCEPT)))
        field.until("the save to be written") { field.viewModel.state.value.menu?.naming == null }
    }

    /**
     * Picking something up fills the pointer, and nothing else can be picked
     * up until it is empty again. Without somewhere to put things an agent
     * carries one item at a time, which is no way to clear a floor.
     */
    @Test
    fun `what is on the pointer goes into the pack`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertEquals(
            "Nothing is on the pointer.",
            field.viewModel.act(AgentAction.PutInPack(champion = 0)),
            "an empty pointer was packed",
        )

        assertNull(field.viewModel.act(AgentAction.TakeHand(champion = 3, hand = 0)))
        field.until("the dagger on the pointer") { field.told.holding != null }
        val taken = requireNotNull(field.told.holding)

        assertNull(field.viewModel.act(AgentAction.PutInPack(champion = 0)))
        field.until("the pointer empty") { field.told.holding == null }

        assertTrue(
            taken in field.told.party.single { it.slot == 0 }.pack,
            "what was packed is not in the pack it went into",
        )
    }

    /**
     * The first floor's hidden button, eight pixels wide and low on the
     * wall, wholly over floor the party could reach into. With nothing held
     * and nothing lying there the floor lets a click through to the wall, so
     * the button is pressed, and pressing it takes the wall away.
     */
    @Test
    fun `a button low on a wall over empty floor is pressed`(): Unit = runBlocking {
        val field = field("LEVEL1.INF", Location(15, 5), Direction.EAST)
        val wallAhead = { field.told.inSight.single { it.ahead == 1 && it.across == 0 }.near }
        assertTrue(wallAhead() != null, "there was no wall to take away")

        assertNull(field.viewModel.act(AgentAction.TouchWall))
        field.until("the wall gone") { wallAhead() == null }
    }

    @Test
    fun `a strike with every front hand still recovering is refused, not lost`(): Unit = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 1)))

        assertNull(field.viewModel.act(AgentAction.FrontRankStrikes))
        val again = field.viewModel.act(AgentAction.FrontRankStrikes)

        assertTrue(again?.startsWith("No hand in the front rank went") == true, "a strike that could do nothing was taken: $again")
    }

    @Test
    fun `a hand showing what its blow did says it is still recovering`(): Unit = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 1)))

        assertNull(field.viewModel.act(AgentAction.FrontRankStrikes))
        val hands = field.viewModel.observation()!!.party.take(2).flatMap { it.hands }

        val showing = hands.filter { it.endsWith(")") && "last:" !in it && !it.endsWith("(recovering)") }
        assertTrue(showing.isNotEmpty(), "no hand showed what its blow did: $hands")
        assertTrue(showing.all { it.endsWith(", recovering)") }, "a hand showed its blow as if at rest: $hands")
    }

    /**
     * The triangular shelf on the seventh floor, north of 22x12, takes a rock
     * held up to it. Touched with one on the pointer it is the shelf's, not
     * thrown at the wall and dropped at the party's feet.
     */
    @Test
    fun `a thing held to a shelf is the shelf's, not thrown`(): Unit = runBlocking {
        val field = field("LEVEL7.INF", Location(22, 12), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.GiveItem("Rock")))
        val onTheFloor = { field.viewModel.state.value.game.items.count { it.location == Location(22, 12) } }
        val lyingBefore = onTheFloor()

        assertNull(field.viewModel.act(AgentAction.TouchWall))
        field.until("the rock off the pointer") { field.told.holding == null }

        repeat(10) { delay(50) }
        assertTrue(field.viewModel.state.value.game.inFlight.isEmpty(), "the rock was thrown")
        assertEquals(lyingBefore, onTheFloor(), "the rock was dropped at the party's feet")
    }

    /**
     * What is packed has to come out again — a holy symbol to pray with, a
     * key for a lock, a rock for a plate — and it comes out by the name the
     * pack is told with.
     */
    @Test
    fun `a thing in the pack is taken out by its name`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        val symbol = "Cleric Holy symbol"
        val wolfspirit = { field.told.party.single { it.slot == 2 } }

        assertEquals(
            "WOLFSPIRIT has no \"Rock\" in the pack.",
            field.viewModel.act(AgentAction.TakeFromPack(champion = 2, item = "Rock")),
        )

        assertNull(field.viewModel.act(AgentAction.TakeFromPack(champion = 2, item = symbol)))
        field.until("the symbol on the pointer") { field.told.holding == symbol }
        assertTrue(symbol !in wolfspirit().pack, "the symbol is still in the pack it was taken from")

        assertNull(field.viewModel.act(AgentAction.TakeHand(champion = 2, hand = 1)))
        field.until("the symbol in hand") { symbol in wolfspirit().hands }
    }

    /**
     * A champion who joins carries her armour in a pack, and it does her no
     * good there. Stumpy's plate comes off by its name, will not go on a mage,
     * and goes back on the fighter it came off.
     */
    @Test
    fun `armour is taken off and put on by name`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        val plate = "Plate Mail"
        val stumpy = { field.told.party.single { it.slot == 1 } }
        val laurann = { field.told.party.single { it.slot == 3 } }

        assertEquals("Nothing is on the pointer.", field.viewModel.act(AgentAction.Wear(champion = 1)))
        assertEquals(
            "LAURANN is not wearing \"$plate\".",
            field.viewModel.act(AgentAction.TakeOff(champion = 3, item = plate)),
        )

        assertNull(field.viewModel.act(AgentAction.TakeOff(champion = 1, item = plate)))
        field.until("the plate on the pointer") { field.told.holding == plate }
        assertTrue(plate !in stumpy().worn, "the plate is still worn after it was taken off")

        assertEquals("$plate will not go on LAURANN.", field.viewModel.act(AgentAction.Wear(champion = 3)))
        assertTrue(plate !in laurann().worn, "a mage was put in plate")

        assertNull(field.viewModel.act(AgentAction.Wear(champion = 1)))
        field.until("the plate worn again") { plate in stumpy().worn }
        assertNull(field.told.holding, "the pointer still holds something after the plate went on")
    }

    /** A shield goes in a hand, and there is no place on the body to wear one. */
    @Test
    fun `a thing that is not worn is not put on`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.TakeHand(champion = 2, hand = 1)))
        field.until("the shield on the pointer") { field.told.holding == "Shield" }

        assertEquals("Shield is not worn.", field.viewModel.act(AgentAction.Wear(champion = 2)))
        assertEquals("Shield", field.told.holding)
    }

    /**
     * The forest's first rock, which `observe` tells as lying on the party's
     * own square at the far right corner. Reaching there with an empty hand
     * takes it, and reaching again with it held puts it back.
     */
    @Test
    fun `a thing on the floor is picked up and put back by naming the corner`(): Unit = runBlocking {
        val field = field("LEVEL4.INF", Location(13, 6), Direction.SOUTH)
        val rockHere = { field.told.inSight.single { it.ahead == 0 && it.across == 0 }.items.any { it.name == "Rock" } }
        assertTrue(rockHere(), "the rock is not where the test expects it")
        assertEquals(
            "far_right",
            field.told.inSight.single { it.ahead == 0 && it.across == 0 }.items.single { it.name == "Rock" }.lying,
        )

        assertNull(field.viewModel.act(AgentAction.Reach(ahead = 0, side = AgentAction.Side.RIGHT)))
        assertEquals("Rock", field.told.holding)
        assertTrue(!rockHere(), "the rock was taken and is still on the floor")

        assertNull(field.viewModel.act(AgentAction.Reach(ahead = 0, side = AgentAction.Side.RIGHT)))
        assertNull(field.told.holding)
        assertTrue(rockHere(), "the rock was put down and is not on the floor")

        assertNotNull(
            field.viewModel.act(AgentAction.Reach(ahead = 0, side = AgentAction.Side.LEFT)),
            "reaching into a bare corner with an empty hand came to something",
        )
    }

    /** Memorize Spells as the agent is told it: the spells by name, chosen by name, and the places left. */
    @Test
    fun `spells are memorized by name`(): Unit = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.act(AgentAction.Camp))
        field.until("the camp") { field.told.menu?.title == "Camp:" }
        assertNull(field.viewModel.act(AgentAction.Choose("Memorize Spells")))
        field.until("the spells") { field.told.menu?.choices?.contains("Magic Missile") == true }

        val before = field.told.menu!!.says
        assertTrue(before.any { it.startsWith("4 of 4 Remaining") }, "the places left were not told: $before")

        assertNull(field.viewModel.act(AgentAction.Choose("Magic Missile")))
        field.until("one place taken") { field.told.menu!!.says.any { it.startsWith("3 of 4 Remaining") } }
        assertTrue(
            field.told.menu!!.says.any { it.startsWith("Magic Missile") && it.endsWith("1") },
            "the spell chosen does not show as chosen once: ${field.told.menu!!.says}",
        )
    }

    @Test
    fun `the frame is the screen as a picture`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        field.until("a frame") { field.viewModel.frame() != null }

        val picture = ImageIO.read(requireNotNull(field.viewModel.frame()).inputStream())

        assertEquals(320, picture.width)
        assertEquals(200, picture.height)
    }
}
