package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MetFigure
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.SheetBox
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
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
        LevelScriptRunner(inf.script, level = number, kinds = inf.subLevels.first().monsters, game = game).onEvent(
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

    private companion object {
        const val OUTTAKE = "OUTTAKE.CPS"
    }
}
