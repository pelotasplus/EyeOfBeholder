package pl.pelotasplus.eyeofbeholder.rendering

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.BookPosition
import pl.pelotasplus.eyeofbeholder.data.model.CampMenu
import pl.pelotasplus.eyeofbeholder.data.model.CharacterSheet
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Eob1Npc
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.OpenSheet
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.StartingParty
import pl.pelotasplus.eyeofbeholder.data.model.madeReady
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellBook
import pl.pelotasplus.eyeofbeholder.data.model.SpellPages
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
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

    private fun screen(
        menu: CampMenu? = null,
        withTheParty: Boolean = true,
        sheetOf: Int? = null,
        page: CharacterSheet.Page = CharacterSheet.Page.BELONGINGS,
        book: SpellBook? = null,
        withTaghor: Boolean = false,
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
        )
        val sublevel = repository.loadLevel(game.startingLevel).getOrThrow().subLevels.single()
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

        val viewPort = repository.renderPosition(
            items = party.items,
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = game.startingAt.x,
            playerY = game.startingAt.y,
            direction = game.startingFacing,
        ).getOrThrow()

        val fonts = FontRepositoryImpl(resources)
        val champions = if (withTheParty) party.champions else emptyList()

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = fonts.loadFont("FONT6.FNT").getOrThrow(),
            menuFont = fonts.loadFont("FONT8.FNT").getOrThrow(),
            invent = cps.loadCps("INVENT.CPS").getOrThrow(),
            itemIcons = cps.loadCps("ITEMICN.CPS").getOrThrow(),
            itemTypes = types,
            itemShapes = game.itemShapes,
            fieldLayout = game.playField,
            spells = game.spells,
        ).render(
            viewPort = viewPort,
            direction = game.startingFacing,
            menu = menu,
            party = champions,
            portraits = cps.loadCps("CHARGENA.CPS").getOrThrow(),
            metPortraits = cps.loadCps(game.playField.metFaces.sheet).getOrThrow(),
            carrying = { party.items.getOrNull(it.value) },
            sheet = sheetOf?.let { slot ->
                val champion = party.champions[slot]
                OpenSheet(
                    page = page,
                    champion = champion,
                    carrying = champion.carrying.map { party.items.getOrNull(it.value)?.takeIf { _ -> it.isSomething } },
                )
            },
            book = book,
        ).toImage()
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
