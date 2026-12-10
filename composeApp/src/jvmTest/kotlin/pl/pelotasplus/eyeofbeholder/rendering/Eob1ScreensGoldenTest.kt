package pl.pelotasplus.eyeofbeholder.rendering

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.RecordingStage
import pl.pelotasplus.eyeofbeholder.data.model.BookPosition
import pl.pelotasplus.eyeofbeholder.data.model.CampMenu
import pl.pelotasplus.eyeofbeholder.data.model.CharacterSheet
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Eob1Npc
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.OpenSheet
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.StartingParty
import pl.pelotasplus.eyeofbeholder.data.model.madeReady
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath
import pl.pelotasplus.eyeofbeholder.data.model.script.CreateMonster
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellBook
import pl.pelotasplus.eyeofbeholder.data.model.SpellPages
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.TheBeholderBonus
import pl.pelotasplus.eyeofbeholder.data.model.TheFirstEnding
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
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
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The first game's screen round the view, with the party it starts with,
 * where it starts them: the compass, the party's boxes, a champion's page,
 * and a menu, which is where the interface's own colours show.
 */
@Category(NeedsGameData::class)
class Eob1ScreensGoldenTest {

    @Test
    fun `the play field with camp open`() =
        Goldens.check("eob1-play-field", screen(menu = CampMenu.camp(), withTheParty = false))

    @Test
    fun `the party down the right`() = Goldens.check("eob1-party-panel", screen())

    @Test
    fun `a champion's belongings`() =
        Goldens.check("eob1-character-sheet", screen(sheetOf = 0, page = CharacterSheet.Page.BELONGINGS))

    /** The dwarf, whose two careers are listed one under the other. */
    @Test
    fun `a champion's stats`() =
        Goldens.check("eob1-character-sheet-stats", screen(sheetOf = 1, page = CharacterSheet.Page.STATS))

    /** Somebody met wears a face from the first game's own sheet of them. */
    @Test
    fun `Taghor fifth in the party`() =
        Goldens.check("eob1-party-panel-taghor", screen(withTaghor = true))

    @Test
    fun `Taghor's belongings`() =
        Goldens.check("eob1-character-sheet-taghor", screen(withTaghor = true, sheetOf = 4))

    /** Laurann's book: two magic missiles and a shield ready, the shield picked. */
    private val laurannsBook = SpellBook(
        PartySlot(3),
        Discipline.MAGE,
        listOf(
            0 to SpellSlot.Ready(Spell.MAGIC_MISSILE),
            1 to SpellSlot.Ready(Spell.MAGIC_MISSILE),
            2 to SpellSlot.Ready(Spell.SHIELD),
        ).fold(SpellPages.NONE) { pages, (at, place) -> pages.with(at, place) },
        BookPosition(line = 2),
    )

    @Test
    fun `a mage's book`() = Goldens.check("eob1-book-mage", screen(book = laurannsBook))

    /** Nothing ready on the tab, so the way out is what is picked. */
    @Test
    fun `a book with nothing ready`() =
        Goldens.check("eob1-book-nothing-ready", screen(book = laurannsBook.onTab(2)))

    /** Played from his own square on the sixth floor: the first page of what he says. */
    @Test
    fun `the dark-robed mage met`() =
        Goldens.check("eob1-met-dark-robed-mage", screen(meetingOn = 6 to Location(26, 15)))

    /** Lying wounded on the fourth floor, and the party asked what to do. */
    @Test
    fun `Taghor met`() =
        Goldens.check("eob1-met-taghor", screen(meetingOn = 4 to Location(16, 13)))

    /** Bound on the tenth floor, and the party asked what to do with him. */
    @Test
    fun `Keirgar met`() =
        Goldens.check("eob1-met-keirgar", screen(meetingOn = 10 to Location(16, 28)))

    /** Cornered on the tenth floor, begging for her life. */
    @Test
    fun `Shindia met`() =
        Goldens.check("eob1-met-shindia", screen(meetingOn = 10 to Location(21, 25)))

    /** Barring the way on the seventh floor. */
    @Test
    fun `the drow patrol met`() =
        Goldens.check("eob1-met-drow-patrol", screen(meetingOn = 7 to Location(1, 19)))

    /** Floating before the party as they step through into his chamber, which nothing turns them to face. */
    @Test
    fun `Xanathar met`() =
        Goldens.check("eob1-met-xanathar", screen(meetingOn = 12 to Location(27, 7), arriving = Direction.EAST))

    /** In the dwarves' hall on the fifth floor, with a proposal for the party. */
    @Test
    fun `Armun met`() =
        Goldens.check("eob1-met-armun", screen(meetingOn = 5 to Location(15, 10), arriving = Direction.EAST))

    /** Back with the potion once the quest is under way: Armun and the king he wakes, side by side. */
    @Test
    fun `the king woken`() =
        Goldens.check(
            "eob1-met-armun-king",
            screen(meetingOn = 5 to Location(15, 10), arriving = Direction.EAST, prepared = { it.questUnderWayWithThePotion() }),
        )

    /** Once the quest is under way, offering to heal the party. */
    @Test
    fun `the dwarven cleric met`() =
        Goldens.check("eob1-met-cleric", screen(meetingOn = 5 to Location(19, 7), prepared = { it.globalFlagSet(FlagBit(16)) }))

    /** Anya raised from the bones the party carried, beside the cleric, and asked to join. */
    @Test
    fun `Anya raised by the cleric`() =
        Goldens.check(
            "eob1-met-cleric-anya",
            screen(
                meetingOn = 5 to Location(19, 7),
                prepared = { it.globalFlagSet(FlagBit(16)).carryingAnyasBones() },
                answered = listOf(2, 1),
            ),
        )

    /**
     * Xanathar dying on the spikes, one frame per step that changes the
     * screen, numbered in play order so that paging through them is watching
     * it. Each crumbling picture is drawn twice running, the second time over
     * itself, and the rest at the end moves nothing: three steps leave no frame.
     */
    @Test
    fun `Xanathar dies`() {
        var last: BufferedImage? = null
        var frozen = 0
        XanatharsDeath.STEPS.indices.forEach { step ->
            val now = screen(dyingAt = step)
            if (last?.let { Goldens.countDifferingPixels(it, now) } == 0) return@forEach
            last = now
            Goldens.check("eob1-xanathar-dies-${(++frozen).toString().padStart(2, '0')}", now)
        }
        assertEquals(XanatharsDeath.STEPS.size - 3, frozen)
    }

    /** The ending read where the game was won, each page held up over the view and read off with MORE. */
    @Test
    fun `the first game's ending`() {
        val pages = runBlocking {
            val resources = ResourceRepositoryImpl(GameTitle.EOB1)
            TheFirstEnding.pages(
                DialogueTextRepositoryImpl(resources).text(TheFirstEnding.TEXT).getOrThrow(),
                FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow(),
            )
        }
        assertEquals(2, pages.size)
        pages.indices.forEach { page ->
            Goldens.check("eob1-ending-${page + 1}", screen(endingPage = page))
        }
    }

    /** The page after the ending for a party that found all twelve bonuses: the starting four, and their password. */
    @Test
    fun `the Beholder Bonus page`() = Goldens.check("eob1-ending-bonus", screen(bonusPage = true))

    /** Bones know whose they are by that person's number plus one; entry 33 is a pile to copy. */
    private fun GameState.carryingAnyasBones(): GameState {
        val made = itemCopiedToCarry(ItemIndex(33))!!
        val bones = made.world.items.toMutableList().also { it[made.slot.value] = it[made.slot.value].copy(value = Eob1Npc.ANYA.ordinal + 1) }
        val who = made.world.champions[0]
        val pack = who.carrying.toMutableList().also { it[it.indexOfFirst { item -> !item.isSomething }] = made.slot }
        return made.world.copy(items = bones, champions = made.world.champions.toMutableList().also { it[0] = who.copy(carrying = pack) })
    }

    private val HEALING_POTION = ItemTypeId(6)

    private fun GameState.questUnderWayWithThePotion(): GameState {
        val asked = globalFlagSet(FlagBit(15)).globalFlagSet(FlagBit(16)).globalFlagSet(FlagBit(19))
        val potion = asked.items.indexOfFirst { it.exists && it.location != Item.CARRIED && it.type == HEALING_POTION }
        val made = asked.itemCopiedToCarry(ItemIndex(potion))!!
        val who = made.world.champions[2]
        val holding = who.copy(carrying = who.carrying.toMutableList().also { it[1] = made.slot })
        return made.world.copy(champions = made.world.champions.toMutableList().also { it[2] = holding })
    }

    private fun screen(
        menu: CampMenu? = null,
        withTheParty: Boolean = true,
        sheetOf: Int? = null,
        page: CharacterSheet.Page = CharacterSheet.Page.BELONGINGS,
        book: SpellBook? = null,
        withTaghor: Boolean = false,
        meetingOn: Pair<Int, Location>? = null,
        arriving: Direction = Direction.NORTH,
        prepared: (GameState) -> GameState = { it },
        answered: List<Int> = emptyList(),
        /** A step of [XanatharsDeath], played where it is: facing south over the spikes with him on them. */
        dyingAt: Int? = null,
        /** A page of [TheFirstEnding], read on the spot where he died. */
        endingPage: Int? = null,
        /** The Beholder Bonus page, after the ending, for the starting party. */
        bonusPage: Boolean = false,
    ): BufferedImage = runBlocking {
        val game = GameTitle.EOB1
        val resources = ResourceRepositoryImpl(game)
        val cps = CpsRepositoryImpl(resources)
        val repository = ViewConeRepositoryImpl(
            infRepository = InfRepositoryImpl(
                resourceRepository = resources,
                mazRepository = MazRepositoryImpl(resources),
                vmpRepository = VmpRepositoryImpl(resources),
                vcnRepository = VcnRepositoryImpl(resources),
                palRepository = PalRepositoryImpl(resources),
                cpsRepository = cps,
                decRepository = DecRepositoryImpl(resources),
                game = game,
            ),
            cpsRepository = cps,
            dcrRepository = DcrRepositoryImpl(resources),
            itemShapes = game.itemShapes,
            monsterRules = MonsterRules.EOB1,
        )
        val wonHere = dyingAt != null || endingPage != null || bonusPage
        val level = meetingOn?.first ?: XANATHAR_DIES_ON.takeIf { wonHere }
        val inf = repository.loadLevel(level?.let { "LEVEL$it.INF" } ?: game.startingLevel).getOrThrow()
        val sublevel = inf.subLevels.single()
        val types = ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow()
        val starting = eob1StartingParty(ItemsRepositoryImpl(resources).loadItems().getOrThrow().items, types)
        val party = if (!withTaghor) starting else {
            val world = GameState(
                party = PartyState(game.startingAt, game.startingFacing),
                champions = starting.champions,
                items = starting.items,
            )
            val taghor = world.madeReady(Eob1Npc.TAGHOR, types)
            StartingParty(
                champions = starting.champions.toMutableList().also { it[4] = taghor.champion },
                items = taghor.world.items,
            )
        }

        val fonts = FontRepositoryImpl(resources)
        val font = fonts.loadFont("FONT6.FNT").getOrThrow()

        val met = meetingOn?.let { (level, square) ->
            val stage = RecordingStage(answered)
            LevelScriptRunner(inf.script, level = level, kinds = sublevel.monsters, itemTypes = types, game = game).onEvent(
                triggers = inf.triggers,
                event = ScriptEvent.PARTY_ENTERED,
                state = prepared(GameState(party = PartyState(square, arriving), champions = party.champions, items = party.items)),
                stage = stage,
                at = square,
            )
            val asked = stage.beats.withIndex().filter { it.value is RecordingStage.Beat.Asked }[answered.size].index
            val world = stage.beats.take(asked).filterIsInstance<RecordingStage.Beat.Shown>().last().world
            val question = stage.questions[answered.size]
            val figures = question.figures.map { it.drawnFrom(cps.loadCps(it.sheet).getOrThrow()) }
            val said = DialogueTextRepositoryImpl(resources).text(question.textId!!).getOrThrow().pages.joinToString("\n")
            val pages = DialogueScene.boxfulsLeft(
                said, font, DialogueScene.ReadOff.TheStripBelow, alreadyRead = 0,
                aTurnedPageStartsEmpty = game.playField.aTurnedPageStartsEmpty,
            )
            val morePages = pages.size > 1
            world to DialogueScene.layout(
                frame = null,
                portrait = figures.first(),
                text = pages.first(),
                buttonLabels = if (morePages) listOf(DialogueScene.MORE) else question.words,
                font = font,
                waitsToBeRead = morePages || question.waitsToBeRead,
                waitButton = game.playField.waitButton,
                alsoStanding = figures.drop(1),
            )
        }
        val at = met?.first?.party?.position ?: THE_TRAP.takeIf { wonHere } ?: game.startingAt
        val facing = met?.first?.party?.facing ?: Direction.SOUTH.takeIf { wonHere } ?: game.startingFacing

        val readOverTheView = endingPage?.let { page ->
            TheFirstEnding.pages(DialogueTextRepositoryImpl(resources).text(TheFirstEnding.TEXT).getOrThrow(), font)[page]
        } ?: if (bonusPage) {
            val earned = (1..12).fold(GameState(party = PartyState(at, facing), champions = party.champions)) { world, bit ->
                world.globalFlagSet(FlagBit(bit))
            }
            TheBeholderBonus.pages(earned, font).single()
        } else {
            null
        }
        val ending = readOverTheView?.let { page ->
            DialogueScene.layout(
                frame = null,
                portrait = null,
                text = page,
                buttonLabels = listOf(DialogueScene.MORE),
                font = font,
                waitsToBeRead = true,
                readOff = DialogueScene.ReadOff.APageOverTheView,
                waitButton = game.playField.waitButton,
            )
        }

        // He is made by the script once the party have met him; the trap is
        // sprung with him on the spikes, the square in front of it.
        val xanathar = dyingAt?.let {
            val made = inf.script.map { it.token }.filterIsInstance<CreateMonster>().single { it.type == XANATHAR }
            MonsterInstance.spawnedBy(made.copy(location = Location(THE_TRAP.x, THE_TRAP.y + 1)), MonsterSlot(0), level = XANATHAR_DIES_ON)
        }

        val viewPort = repository.renderPosition(
            items = met?.first?.items ?: party.items,
            monsters = listOfNotNull(xanathar),
            sublevel = sublevel,
            playerX = at.x,
            playerY = at.y,
            direction = facing,
        ).getOrThrow()

        val champions = if (withTheParty) party.champions else emptyList()

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = font,
            menuFont = fonts.loadFont("FONT8.FNT").getOrThrow(),
            invent = cps.loadCps("INVENT.CPS").getOrThrow(),
            itemIcons = cps.loadCps("ITEMICN.CPS").getOrThrow(),
            itemTypes = types,
            itemShapes = game.itemShapes,
            fieldLayout = game.playField,
            spells = game.spells,
        ).render(
            viewPort = viewPort,
            direction = facing,
            menu = menu,
            party = champions,
            portraits = cps.loadCps("CHARGENA.CPS").getOrThrow(),
            metPortraits = cps.loadCps(game.playField.metFaces.sheet).getOrThrow(),
            carrying = { slot -> party.items.getOrNull(slot.value)?.takeIf { slot.isSomething } },
            sheet = sheetOf?.let { slot ->
                val champion = party.champions[slot]
                OpenSheet(
                    page = page,
                    champion = champion,
                    carrying = champion.carrying.map { party.items.getOrNull(it.value)?.takeIf { _ -> it.isSomething } },
                )
            },
            book = book,
            dialogue = met?.second ?: ending,
            xanatharsDeath = dyingAt?.let { step ->
                val (dying, crumbling, glass) = XanatharsDeath.Sheet.entries.map { cps.loadCps(it.file).getOrThrow() }
                XanatharsDeath.Drawing(XanatharsDeath.showingAt(step), dying, crumbling, glass)
            },
        ).toImage()
    }

    private companion object {
        const val XANATHAR_DIES_ON = 12
        val THE_TRAP = Location(28, 16)
        val XANATHAR = MonsterTypeId(21)
    }

    private fun PlayField.toImage(): BufferedImage {
        val image = BufferedImage(PlayField.WIDTH, PlayField.HEIGHT, BufferedImage.TYPE_INT_ARGB)
        getRows().forEachIndexed { y, row ->
            row.forEachIndexed { x, rgb ->
                val argb = if (rgb.transparent) 0
                else (0xFF shl 24) or (rgb.red shl 16) or (rgb.green shl 8) or rgb.blue
                image.setRGB(x, y, argb)
            }
        }
        return image
    }
}
