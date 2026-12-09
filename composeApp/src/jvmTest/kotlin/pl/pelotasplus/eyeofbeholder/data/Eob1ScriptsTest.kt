package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.TriggerFlags
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.script.Conditional
import pl.pelotasplus.eyeofbeholder.data.model.script.End
import pl.pelotasplus.eyeofbeholder.data.model.script.Eval
import pl.pelotasplus.eyeofbeholder.data.model.script.GiveExperience
import pl.pelotasplus.eyeofbeholder.data.model.script.IdentifyItems
import pl.pelotasplus.eyeofbeholder.data.model.script.Message
import pl.pelotasplus.eyeofbeholder.data.model.script.NoOp
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptOffset
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptToken
import pl.pelotasplus.eyeofbeholder.data.model.script.SetFlag
import pl.pelotasplus.eyeofbeholder.data.model.script.Sound
import pl.pelotasplus.eyeofbeholder.data.model.script.Teleport
import pl.pelotasplus.eyeofbeholder.data.model.script.ToggleWall
import pl.pelotasplus.eyeofbeholder.data.model.script.Turn
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The first game's levels read as scripts: every offset counted from the
 * start of the file, each message written where it is said, and a trigger
 * table of five-byte entries where the script ends.
 */
@Category(NeedsGameData::class)
class Eob1ScriptsTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val levels = InfRepositoryImpl(
        resources,
        MazRepositoryImpl(resources),
        VmpRepositoryImpl(resources),
        VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources),
        CpsRepositoryImpl(resources),
        DecRepositoryImpl(resources),
        game = GameTitle.EOB1,
    )

    private fun level(number: Int): Inf = runBlocking { levels.loadInf("LEVEL$number.INF").getOrThrow() }

    @Test
    fun `every level reads to its trigger table`() {
        (1..12).forEach { number ->
            val inf = level(number)
            assertTrue(inf.script.isNotEmpty(), "level $number has no script")
            assertTrue(inf.triggers.isNotEmpty(), "level $number has no triggers")

            val unread = inf.script.map { it.token }.filter { it.isUnread() }
            assertEquals(emptyList(), unread, "level $number")
        }
    }

    @Test
    fun `level 1 has 38 triggers`() = assertEquals(38, level(1).triggers.size)

    /**
     * The lever on the wall of 13x13: it rattles, works the door of 14x13,
     * and pays once — the flag it sets is the one it asks about first.
     */
    @Test
    fun `the lever square runs a door switch that pays once`() {
        val inf = level(1)
        val trigger = inf.triggers.single { it.location == Location(13, 13) }

        assertEquals(TriggerFlags(0), trigger.flags)
        assertEquals(ScriptOffset(0x03CB), trigger.script.offset)
        assertEquals(
            listOf(
                Sound(soundId = 1, location = Location(13, 13)),
                ToggleWall.DoorSwitch(Location(14, 13)),
                Eval(
                    tokens = listOf(
                        Conditional.GetLevelFlag(FlagBit(1)),
                        Conditional.ImmediateShort(0),
                        Conditional.Equals,
                    ),
                    goto = ScriptOffset(0x03E2),
                ),
                GiveExperience(XpPoints(800)),
                SetFlag.LevelFlag(FlagBit(1)),
                End,
            ),
            inf.script.from(0x03CB).take(6),
        )
    }

    @Test
    fun `a message is written where it is said`() {
        val inf = level(1)
        val message = inf.script.single { it.offset == ScriptOffset(0x02EA) }.token as Message

        assertEquals("going down...", inf.messages[message.messageId.index])
        assertEquals(5, message.color)
    }

    /** The byte after a message's ink is its background, and on every level it is black. */
    @Test
    fun `every message has a black background`() = runBlocking {
        (1..12).forEach { number ->
            val bytes = resources.decompressResource("files/LEVEL$number.INF").bytes
            level(number).script.filter { it.token is Message }.forEach { said ->
                var end = said.offset.value + 1
                while (bytes[end].toInt() != 0) end++
                val background = bytes[end + 2].toInt()
                assertEquals(0, background, "level $number at ${said.offset.value}")
            }
        }
    }

    /**
     * Identifying reads its square without taking the bytes, so they are read
     * again as two bytes that are no command, and passed over.
     */
    @Test
    fun `a byte that is no command is skipped`() {
        assertEquals(
            listOf(
                IdentifyItems(Location(24, 4)),
                NoOp(0x98),
                NoOp(0x00),
                Sound(soundId = 80, location = Location(24, 4)),
            ),
            level(4).script.from(0x17F3).take(4),
        )
    }

    /** A level's header turns its step script on; the first level's does not. */
    @Test
    fun `the step script is on only where the header says`() {
        assertEquals(
            mapOf(1 to 0, 2 to 80, 5 to 50, 11 to 50),
            listOf(1, 2, 5, 11).associateWith { level(it).subLevels.single().stepsUntilScriptCall },
        )
    }

    private fun List<pl.pelotasplus.eyeofbeholder.data.model.script.Script>.from(offset: Int): List<ScriptToken> =
        dropWhile { it.offset != ScriptOffset(offset) }.map { it.token }

    private fun ScriptToken.isUnread(): Boolean = when (this) {
        is Teleport.Unknown, is Turn.Unknown, is ToggleWall.Unknown, is SetFlag.Unknown -> true
        is Eval -> tokens.any { it is Conditional.Unknown }
        else -> false
    }
}
