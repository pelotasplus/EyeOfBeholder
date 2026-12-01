package pl.pelotasplus.eyeofbeholder.rendering

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.CampMenu
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.CharacterSheet
import pl.pelotasplus.eyeofbeholder.data.model.OpenSheet
import pl.pelotasplus.eyeofbeholder.data.model.Preferences
import pl.pelotasplus.eyeofbeholder.data.model.Damage
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.asByte
import pl.pelotasplus.eyeofbeholder.data.model.CampSpellMessages
import pl.pelotasplus.eyeofbeholder.data.model.CampSpellWork
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.SpellChoosing
import pl.pelotasplus.eyeofbeholder.data.model.BookPosition
import pl.pelotasplus.eyeofbeholder.data.model.SpellBook
import pl.pelotasplus.eyeofbeholder.data.model.SpellPages
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.WhoDoesIt
import pl.pelotasplus.eyeofbeholder.data.model.WhoDoesTheWork
import pl.pelotasplus.eyeofbeholder.data.model.MonsterProperty
import pl.pelotasplus.eyeofbeholder.data.model.inSight
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSpell
import pl.pelotasplus.eyeofbeholder.data.model.SparksInTheRoom
import pl.pelotasplus.eyeofbeholder.data.model.SparksOverTheParty
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.MonsterPose
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.NpcMeeting
import pl.pelotasplus.eyeofbeholder.data.model.WallByte
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.canBeWalkedOnto
import pl.pelotasplus.eyeofbeholder.data.model.getWall
import pl.pelotasplus.eyeofbeholder.data.model.wallsInSight
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.FleshToStone
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.FloorReach
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Flight
import pl.pelotasplus.eyeofbeholder.data.model.MessageId
import pl.pelotasplus.eyeofbeholder.data.model.OnAParchment
import pl.pelotasplus.eyeofbeholder.data.model.Naming
import pl.pelotasplus.eyeofbeholder.data.model.PaletteIndex
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.Burst
import pl.pelotasplus.eyeofbeholder.data.model.AFanOfFlame
import pl.pelotasplus.eyeofbeholder.data.model.AVortex
import pl.pelotasplus.eyeofbeholder.data.model.ALightningColumn
import pl.pelotasplus.eyeofbeholder.data.model.ConjuredBolt
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.ThrownSpell
import pl.pelotasplus.eyeofbeholder.data.model.THROWN_CPS
import pl.pelotasplus.eyeofbeholder.data.model.WhatTheBlowCameTo
import pl.pelotasplus.eyeofbeholder.data.RecordingStage
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.TeleporterPulse
import pl.pelotasplus.eyeofbeholder.data.model.ViewPort
import pl.pelotasplus.eyeofbeholder.data.model.toImageBitmap
import pl.pelotasplus.eyeofbeholder.data.model.CutScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Golden-image tests for the 3D viewport renderer.
 *
 * Each test renders a known player position using the real game assets and
 * compares the resulting 176×120 frame against a reference PNG checked in
 * under src/jvmTest/goldens/. Any pixel difference fails the test and writes
 * the actual frame plus a diff mask to build/golden-failures/ for inspection.
 *
 * To accept an intentional rendering change (or bootstrap missing goldens):
 *   UPDATE_GOLDENS=1 ./gradlew :composeApp:jvmTest
 */
@Category(NeedsGameData::class)
class ViewPortGoldenTest {

    /**
     * The items the dungeon is laid out with. A played game keeps its own
     * table of them, the party having moved things about; these scenes are of
     * levels as their files describe them, so the file is what they render.
     */
    private val dungeonItems: List<Item> by lazy {
        runBlocking {
            ItemsRepositoryImpl(ResourceRepositoryImpl()).loadItems().getOrThrow().items
        }
    }

    /** The mage's spellbook, which nobody but a mage has any use for. */
    private val SPELLBOOK = ItemIndex(462)

    /** The one the party meet on level 1, whose scene is the one drawn here. */
    private val INSAL = NpcMeeting.called(NpcId(0))!!

    @Test
    fun `level7 start position`() =
        checkGolden("level7-start", "LEVEL7.INF", x = 29, y = 15, direction = Direction.SOUTH)

    @Test
    fun `level7 silver tower entrance`() =
        checkGolden("level7-silver-tower", "LEVEL7.INF", x = 15, y = 6, direction = Direction.EAST)

    @Test
    fun `level6 temple`() =
        checkGolden("level6-temple", "LEVEL6.INF", x = 27, y = 29, direction = Direction.NORTH)

    /**
     * A face that is seen through but cannot be reached through, which is
     * what showed that the two are not the same question.
     */
    @Test
    fun `level6 16x2 north`() =
        checkGolden("level6-16x2-north", "LEVEL6.INF", x = 16, y = 2, direction = Direction.NORTH)

    @Test
    fun `level1 stairs down`() =
        checkGolden("level1-stairs", "LEVEL1.INF", x = 10, y = 12, direction = Direction.SOUTH)

    @Test
    fun `level1 door with button up close`() =
        checkGolden("level1-door", "LEVEL1.INF", x = 9, y = 13, direction = Direction.WEST)

    @Test
    fun `level1 four guards two rows ahead`() =
        checkGolden("level1-guards", "LEVEL1.INF", x = 10, y = 18, direction = Direction.SOUTH)

    /** Standing in a doorway, a monster is in front of the frame it stands in. */
    @Test
    fun `level1 16x17 east guard in doorway`() = checkGolden(
        "level1-16x17-east-guard-in-doorway",
        renderFrame(
            "LEVEL1.INF", x = 16, y = 17, direction = Direction.EAST,
            monsters = { monsters ->
                monsters.map { if (it.location == GUARDS_BEHIND_17X17) it.copy(location = DOOR_17X17) else it }
            },
        ) { at, side ->
            when {
                at != DOOR_17X17 -> null
                side == WallSide.WEST -> OPEN_WITHOUT_BUTTON
                side == WallSide.EAST -> OPEN_WITH_BUTTON
                else -> null
            }
        },
    )

    /** The pair that speak on level 5, seen from the square they speak from. */
    @Test
    fun `level5 encounter one square ahead`() =
        checkGolden("level5-encounter", "LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH)

    /**
     * A wall index the level maps nothing for, which is a wall all the same:
     * 16x6's south face is index 55 and level 5 names no wall set for it, so
     * nothing is drawn there and the party cannot walk through it either.
     */
    @Test
    fun `level5 a wall the level maps nothing for`() =
        checkGolden("level5-unmapped-wall", "LEVEL5.INF", x = 16, y = 7, direction = Direction.NORTH)

    /**
     * The nearer cleric the moment it is hit, drawn as its own silhouette in
     * one colour while the other stands beside it in its own.
     *
     * A flash is a thing that passes, so it is frozen at the phase that shows
     * it and rendered from that rather than from a clock.
     */
    @Test
    fun `level5 a monster the moment it is struck`() =
        checkGolden(
            "level5-monster-struck",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.map { it.copy(struck = it.place == SquarePlace.SOUTH_WEST) }
            },
        )

    /**
     * The nearer cleric turned to stone: every shade of it kept, in grey,
     * beside the other in its own colours.
     */
    @Test
    fun `level5 a monster turned to stone`() =
        checkGolden(
            "level5-monster-stone",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.map { if (it.place == SquarePlace.SOUTH_WEST) it.turnedToStone() else it }
            },
        )

    /**
     * A power word from two squares off, really spoken: the nearer of the
     * clerics on the far square turned, which is further than flesh to stone
     * reaches.
     */
    @Test
    fun `level5 a monster turned to stone by a word from two squares off`() =
        checkGolden(
            "level5-power-word-two-squares-off",
            renderFrame("LEVEL5.INF", x = 13, y = 10, direction = Direction.NORTH) { monsters ->
                val sublevel = runBlocking { repository().loadLevel("LEVEL5.INF").getOrThrow() }.subLevels[0]
                val noEscape = Dice { _, pips, _ -> if (pips == 100) 100 else 1 }
                val facingBack = Direction.NORTH.wallSideFacingBack

                FleshToStone(sublevel.monsters, noEscape).spokenBy(
                    GameState(
                        party = PartyState(Location(13, 10), Direction.NORTH),
                        monsters = monsters.map { it.copy(hitPoints = HitPoints(50, 50)) },
                    ),
                    PartySlot(0),
                ) { at -> sublevel.canBeWalkedOnto(sublevel.maz.square(at).getWall(facingBack)) }.world.monsters
            },
        )

    /**
     * Statues across the dungeon, chosen for range: kinds that were grey to
     * begin with, bright ones, and dark-robed ones, which stay dark because
     * stone keeps a colour's brightness.
     */
    @Test
    fun `stone - guards that were grey to begin with`() =
        checkGolden("stone-level1-guards", withKindStoned("LEVEL1.INF", 5, 7, Direction.WEST, kind = 0))

    @Test
    fun `stone - grey hoods beside a green one`() =
        checkGolden("stone-level6-hoods", withKindStoned("LEVEL6.INF", 2, 22, Direction.EAST, kind = 2))

    @Test
    fun `stone - a shelled beast`() =
        checkGolden("stone-level11-shelled", withKindStoned("LEVEL11.INF", 13, 23, Direction.NORTH, kind = 0))

    @Test
    fun `stone - a furred beast`() =
        checkGolden("stone-level12-furred", withKindStoned("LEVEL12.INF", 2, 30, Direction.NORTH, kind = 0))

    @Test
    fun `stone - a medusa`() =
        checkGolden("stone-level13-medusa", withKindStoned("LEVEL13.INF", 21, 9, Direction.SOUTH, kind = 0))

    @Test
    fun `stone - a dark robe`() =
        checkGolden("stone-level15-dark-robe", withKindStoned("LEVEL15.INF", 0, 12, Direction.NORTH, kind = 2))

    @Test
    fun `stone - a beholder`() =
        checkGolden("stone-level9-beholder", withKindStoned("LEVEL9.INF", 24, 1, Direction.NORTH, kind = 2))

    /**
     * And struck, the flash shows over the stone: a statue hit lights up the
     * way anything does. Checked against the frame that already exists for a
     * living cleric struck — identical to the byte is the claim.
     */
    @Test
    fun `level5 a statue struck flashes as anything does`() =
        checkGolden(
            "level5-monster-struck",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.map {
                    if (it.place == SquarePlace.SOUTH_WEST) it.turnedToStone().copy(struck = true) else it
                }
            },
        )

    /**
     * The same two clerics as a kind nobody can see, with nothing running to
     * see them by — so the corridor is drawn empty.
     *
     * No kind on the sixteen floors is hidden, so the mark is put on these
     * by hand: what is under test is the drawing, not the data.
     */
    @Test
    fun `level5 monsters of a hidden kind are not drawn`() =
        checkGolden(
            "level5-hidden-monsters",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.inSight(level5KindsAllHidden(), partySeesTheHidden = false)
            },
        )

    /**
     * And the one moment such a thing shows without a spell: struck, it lights
     * up for as long as the flash lasts, while the one beside it stays unseen.
     */
    @Test
    fun `level5 a hidden monster shows the moment it is struck`() =
        checkGolden(
            "level5-hidden-monster-struck",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters
                    .map { it.copy(struck = it.place == SquarePlace.SOUTH_WEST) }
                    .inSight(level5KindsAllHidden(), partySeesTheHidden = false)
            },
        )

    /**
     * With a seeing spell running a hidden kind is drawn exactly as any other.
     * Checked against the frame that already exists for the same moment,
     * rather than frozen as a new one: identical to the byte is the claim.
     */
    @Test
    fun `level5 a seeing spell draws hidden monsters as if they were not`() =
        checkGolden(
            "level5-monster-struck",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters
                    .map { it.copy(struck = it.place == SquarePlace.SOUTH_WEST) }
                    .inSight(level5KindsAllHidden(), partySeesTheHidden = true)
            },
        )

    /**
     * The fifth floor's kinds, every one marked as a kind nobody can see. The
     * bit is the game's number for it, written out here rather than borrowed
     * so that the test does not agree with the code by construction.
     */
    private fun level5KindsAllHidden(): List<MonsterProperty> = runBlocking {
        repository().loadLevel("LEVEL5.INF").getOrThrow().subLevels
            .flatMap { it.monsters }
            .map { it.copy(capsFlags = it.capsFlags or A_HIDDEN_KIND) }
    }

    /**
     * The nearer cleric swinging at the party: the arm going back, and then
     * coming down. Two frames, and a monster is only drawn in them from the
     * square right in front — one further off and it stands as it stood.
     *
     * A swing is a thing that passes, so each phase is frozen and rendered
     * from an explicit one rather than from a clock.
     */
    @Test
    fun `level5 a monster winding up to strike`() =
        checkGolden(
            "level5-monster-winding-up",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.map { it.striking(MonsterPose.ATTACK_A) }
            },
        )

    @Test
    fun `level5 a monster bringing the blow down`() =
        checkGolden(
            "level5-monster-striking",
            renderFrame("LEVEL5.INF", x = 13, y = 9, direction = Direction.NORTH) { monsters ->
                monsters.map { it.striking(MonsterPose.ATTACK_B) }
            },
        )

    /** Only the one in the near corner swings; the other keeps its own pose. */
    private fun MonsterInstance.striking(pose: MonsterPose) =
        if (place == SquarePlace.SOUTH_WEST) copy(striking = pose) else this

    /** The same pair on the diagonal square, walking away to the left. */
    @Test
    fun `level5 encounter on the left diagonal`() =
        checkGolden("level5-encounter-diagonal", "LEVEL5.INF", x = 12, y = 9, direction = Direction.EAST)

    /** The pair straight ahead but side-on, one cleric overlapping the other. */
    @Test
    fun `level5 encounter side on`() =
        checkGolden("level5-encounter-side", "LEVEL5.INF", x = 12, y = 8, direction = Direction.EAST)

    /** The same side pose mirrored, with the near wall cutting the pair in half. */
    @Test
    fun `level5 encounter side on mirrored`() =
        checkGolden("level5-encounter-mirrored", "LEVEL5.INF", x = 14, y = 9, direction = Direction.WEST)

    /** The pair three rows back, shrunk twice. */
    @Test
    fun `level5 encounter three rows ahead`() =
        checkGolden("level5-encounter-far", "LEVEL5.INF", x = 13, y = 11, direction = Direction.NORTH)

    /**
     * The priest level 6 conjures behind the party as they walk east, seen
     * after its script spins them round to face it.
     */
    @Test
    fun `level6 priest blocks the way back`() =
        checkGolden(
            "level6-priest",
            renderAfterStepping("LEVEL6.INF", number = 6, x = 10, y = 2, direction = Direction.EAST),
        )

    /**
     * Where the woman by level 4's temple door leaves the party after walking
     * them up the corridor: four squares north of where they were, which the
     * script draws one step at a time.
     */
    @Test
    fun `level4 escorted to the temple door`() =
        checkGolden(
            "level4-escort",
            renderAfterStepping(
                "LEVEL4.INF",
                number = 4,
                x = 12,
                y = 11,
                direction = Direction.NORTH,
                answers = listOf(1, 1),
                frame = LAST_FRAME,
            ),
        )

    @Test
    fun `level7 sword at the party's feet`() =
        checkGolden("level7-sword-at-feet", "LEVEL7.INF", x = 29, y = 16, direction = Direction.SOUTH)

    /**
     * An item on the front-left diagonal square draws partly on top of the wall
     * that should hide it. Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level4 item behind the wall to the left`() =
        checkGolden("level4-item-behind-wall", "LEVEL4.INF", x = 12, y = 5, direction = Direction.SOUTH)

    /** A dagger on a square whose tree trunk stands between it and the party. */
    @Test
    fun `level4 dagger behind the middle tree`() =
        checkGolden("level4-dagger-behind-tree", "LEVEL4.INF", x = 16, y = 12, direction = Direction.SOUTH)

    /** The same dagger one square further away. */
    @Test
    fun `level4 dagger behind the middle tree from further back`() =
        checkGolden("level4-dagger-behind-tree-far", "LEVEL4.INF", x = 16, y = 11, direction = Direction.SOUTH)

    /** The scene the sprite-versus-wall work is being fixed against. */
    @Test
    fun `level4 item against the wall facing west`() =
        checkGolden("level4-item-west", "LEVEL4.INF", x = 18, y = 14, direction = Direction.WEST)

    /** A wolf side-on from the square in front of it, whole. */
    @Test
    fun `level4 18x14 south`() =
        checkGolden("level4-18x14-south", "LEVEL4.INF", x = 18, y = 14, direction = Direction.SOUTH)

    /**
     * The same wolf a square further back, where the side wall it walks past
     * used to take its tail off.
     */
    @Test
    fun `level4 18x13 south`() =
        checkGolden("level4-18x13-south", "LEVEL4.INF", x = 18, y = 13, direction = Direction.SOUTH)

    /**
     * The same wolf with another of its kind sharing the square, which is as
     * many as that size goes: the two stand on opposite corners and the pack
     * arrives in pairs. Seen side-on they are lined up down the middle, one
     * behind the other.
     */
    @Test
    fun `level4 two wolves on one square`() =
        checkGolden("level4-wolves-bunched", twoWolvesOnOneSquare())

    /** And turned to face the party, when the same two stand side by side. */
    @Test
    fun `level4 two wolves on one square, facing the party`() =
        checkGolden("level4-wolves-facing", twoWolvesOnOneSquare(facing = Direction.NORTH))

    private fun twoWolvesOnOneSquare(facing: Direction? = null) =
        renderFrame("LEVEL4.INF", x = 18, y = 14, direction = Direction.SOUTH) { monsters ->
            val joined = monsters.first { it.x == 18 && it.y == 15 }
            val turned = facing?.let { joined.copy(direction = it) } ?: joined

            monsters.map {
                if (it.index == joined.index) turned.copy(place = SquarePlace.NORTH_WEST) else it
            } + turned.copy(index = MonsterSlot(29), place = SquarePlace.SOUTH_EAST)
        }

    /** And two squares back, where the same cut was made a size smaller. */
    @Test
    fun `level4 18x12 south`() =
        checkGolden("level4-18x12-south", "LEVEL4.INF", x = 18, y = 12, direction = Direction.SOUTH)

    /**
     * A monster stands at 21x26, with the solid block at 22x26 between it and
     * the party and the button wall two squares ahead beside it. The two walls
     * close its band between them, so none of it is drawn.
     */
    @Test
    fun `level3 monster two ahead and one left`() =
        checkGolden("level3-monster-through-the-block", "LEVEL3.INF", x = 23, y = 25, direction = Direction.WEST)

    /**
     * The same monster from a step nearer, where the button wall now stands one
     * square ahead and closes its band on its own.
     */
    @Test
    fun `level3 monster one ahead and one left`() =
        checkGolden("level3-monster-on-the-diagonal", "LEVEL3.INF", x = 22, y = 25, direction = Direction.WEST)

    /**
     * The corridor north of 12x4, which is where more than one kind of monster
     * has been seen sharing a square. This is the level as its file lays it
     * out, so it says what is standing there before anything has walked.
     */
    @Test
    fun `level3 the corridor north of 12x4`() =
        checkGolden("level3-north-of-12x4", "LEVEL3.INF", x = 12, y = 4, direction = Direction.NORTH)

    /**
     * Looking east into the margoyle trap from 14x13. Five of them are placed
     * along 15x12 to 15x15 and 16x13, penned in by the two walls the trap
     * takes down, so this is what springing it should leave in sight.
     */
    @Test
    fun `level3 into the margoyle trap`() =
        checkGolden("level3-margoyle-trap", "LEVEL3.INF", x = 14, y = 13, direction = Direction.EAST)

    /**
     * Rooms belonging to level 3's second sublevel, which the party can walk
     * into without a script sending them. Drawn with the sublevel its own walls
     * name, so bytes 61 and 64 have the appearance only that sublevel gives
     * them instead of the red that says nobody does.
     */
    @Test
    fun `level3 rooms of the second sublevel`() =
        checkGolden("level3-second-sublevel", "LEVEL3.INF", x = 7, y = 14, direction = Direction.NORTH)

    /**
     * The far corner of this view is a face of the level's other half, which
     * this one has no appearance for and so leaves blank.
     */
    @Test
    fun `level3 a wall of the other half in the far corner`() =
        checkGolden("level3-boundary-wall", "LEVEL3.INF", x = 3, y = 10, direction = Direction.SOUTH)

    /** The same corridor a square west, where that corner falls off the maze. */
    @Test
    fun `level3 a step west of the boundary wall`() =
        checkGolden("level3-boundary-wall-stepped", "LEVEL3.INF", x = 2, y = 10, direction = Direction.SOUTH)

    /**
     * A door to either side, looking straight at the boundary: nearly
     * everything beyond them belongs to the sublevel the party are not in, and
     * the doors alongside are all that says so.
     */
    @Test
    fun `level3 doors either side facing the boundary`() =
        checkGolden("level3-doors-facing-the-boundary", "LEVEL3.INF", x = 3, y = 10, direction = Direction.EAST)

    /**
     * The door at 4x9 seen two squares off and one to the side, where its panel
     * sits wrongly in its frame: the wall byte says the door stands open, and
     * the panel is drawn as though it were shut.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level3 2x10 east`() = checkGolden(
        "level3-2x10-east",
        // both doors a step down from the open the level holds them at, so the
        // two positions off to a side each have a panel to place
        renderFrame("LEVEL3.INF", x = 2, y = 10, direction = Direction.EAST) { at, side ->
            ALMOST_OPEN.takeIf { side == WallSide.WEST && at in DOORS_BESIDE_2X10 }
        },
    )

    /** The same door straight ahead from 3x9, for comparison. */
    @Test
    fun `level3 3x9 east`() =
        checkGolden("level3-3x9-east", "LEVEL3.INF", x = 3, y = 9, direction = Direction.EAST)

    /**
     * The doors either side of 2x10 held half open, which level 3 never does —
     * its own are open to the last step, and an open door has no panel to look
     * at. Half way there is one, in both of the positions off to a side at
     * once, which is where a panel is hardest to place.
     */
    @Test
    fun `level3 doors either side held half open`() = checkGolden(
        "level3-doors-half-open",
        renderFrame("LEVEL3.INF", x = 2, y = 10, direction = Direction.EAST) { at, side ->
            HALF_OPEN.takeIf { side == WallSide.WEST && at in DOORS_BESIDE_2X10 }
        },
    )

    /**
     * The end of a corridor with its walls to either side, which is what a
     * square back from it ought to look like too.
     */
    @Test
    fun `level3 4x11 east`() =
        checkGolden("level3-4x11-east", "LEVEL3.INF", x = 4, y = 11, direction = Direction.EAST)

    /**
     * A square further back, where the sides of the same corridor are missing.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level3 3x11 east`() =
        checkGolden("level3-3x11-east", "LEVEL3.INF", x = 3, y = 11, direction = Direction.EAST)

    /**
     * The same corridor looked back along, where a wall has no appearance and
     * is painted red.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level3 5x11 west`() =
        checkGolden("level3-5x11-west", "LEVEL3.INF", x = 5, y = 11, direction = Direction.WEST)

    /**
     * A door on the front-left square, which is where one used to be drawn a
     * size too small and pulled in towards the middle with it.
     */
    @Test
    fun `level3 14x11 north`() =
        checkGolden("level3-14x11-north", "LEVEL3.INF", x = 14, y = 11, direction = Direction.NORTH)

    /** A square nearer the same doors, where they sit where they belong. */
    @Test
    fun `level3 13x11 north`() =
        checkGolden("level3-13x11-north", "LEVEL3.INF", x = 13, y = 11, direction = Direction.NORTH)

    /** The rooms further west, which have no door in sight at all. */
    @Test
    fun `level3 11x12 north`() =
        checkGolden("level3-11x12-north", "LEVEL3.INF", x = 11, y = 12, direction = Direction.NORTH)

    /** The corridor a square back from them. */
    @Test
    fun `level3 14x12 north`() =
        checkGolden("level3-14x12-north", "LEVEL3.INF", x = 14, y = 12, direction = Direction.NORTH)

    /** The same corridor from its western end. */
    @Test
    fun `level3 12x12 north`() =
        checkGolden("level3-12x12-north", "LEVEL3.INF", x = 12, y = 12, direction = Direction.NORTH)

    /**
     * A spider's web drawn over the wall standing in front of it rather than
     * on the wall it hangs from.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level1 28x4 south`() =
        checkGolden("level1-28x4-south", "LEVEL1.INF", x = 28, y = 4, direction = Direction.SOUTH)

    /**
     * The same web a square further back.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level1 28x5 south`() =
        checkGolden("level1-28x5-south", "LEVEL1.INF", x = 28, y = 5, direction = Direction.SOUTH)

    /** The same web from a square that shows it where it belongs. */
    @Test
    fun `level1 26x6 south`() =
        checkGolden("level1-26x6-south", "LEVEL1.INF", x = 26, y = 6, direction = Direction.SOUTH)

    /*
     * A decoration is cut down to what the walls in front of it leave showing,
     * and dropped when they leave nothing. These stand one in a window of every
     * shape — shut, a sliver, half a view, at each depth a front wall is drawn
     * at, and on a side wall — and none of them moved when the cutting was put
     * in, which is what they are here to keep saying. A narrowed window is not
     * the same as a decoration that overruns it, and only the second is a
     * change anyone should see.
     */

    /** Straight ahead with the way to it shut, so none of it should show. */
    @Test
    fun `level3 5x3 north`() =
        checkGolden("level3-5x3-north", "LEVEL3.INF", x = 5, y = 3, direction = Direction.NORTH)

    /** The same decoration and the same position, left half in view. */
    @Test
    fun `level3 10x3 north`() =
        checkGolden("level3-10x3-north", "LEVEL3.INF", x = 10, y = 3, direction = Direction.NORTH)

    /** The furthest row a front wall is drawn at, down to six columns. */
    @Test
    fun `level3 29x13 north`() =
        checkGolden("level3-29x13-north", "LEVEL3.INF", x = 29, y = 13, direction = Direction.NORTH)

    /** The same far row on another level, seen along a corridor. */
    @Test
    fun `level4 19x10 west`() =
        checkGolden("level4-19x10-west", "LEVEL4.INF", x = 19, y = 10, direction = Direction.WEST)

    /** A decoration on a side wall beside the party, cut to three columns. */
    @Test
    fun `level4 16x12 north`() =
        checkGolden("level4-16x12-north", "LEVEL4.INF", x = 16, y = 12, direction = Direction.NORTH)

    /** The row between, on the level whose decorations are the biggest. */
    @Test
    fun `level7 10x4 north`() =
        checkGolden("level7-10x4-north", "LEVEL7.INF", x = 10, y = 4, direction = Direction.NORTH)

    /** Another shut window, where the same decoration should not be drawn. */
    @Test
    fun `level7 7x11 south`() =
        checkGolden("level7-7x11-south", "LEVEL7.INF", x = 7, y = 11, direction = Direction.SOUTH)

    /**
     * The corridor down the seventh floor's second sublevel, looking at a
     * square something is standing on behind a wall. Whatever is on the far
     * side of masonry should not be drawn through it, and these two are the
     * pair that say whether it is: one down the length of the corridor, and
     * one with the wall a single step ahead.
     */
    @Test
    fun `level7 7x20 south`() =
        checkGolden("level7-7x20-south", "LEVEL7.INF", x = 7, y = 20, direction = Direction.SOUTH)

    @Test
    fun `level7 8x22 south`() =
        checkGolden("level7-8x22-south", "LEVEL7.INF", x = 8, y = 22, direction = Direction.SOUTH)

    /**
     * The same wall, with something standing on the far side of it.
     *
     * The two above are of an empty corridor, because a floor's own monsters
     * are the ones it was shipped with and this floor ships none down here —
     * whatever walks these squares is conjured while it is played. So one is
     * put there by hand: a square the party cannot see into should not show
     * what is standing on it, however it came to be there.
     */
    @Test
    fun `level7 8x22 south with something behind the wall`() =
        checkGolden(
            "level7-8x22-south-behind-the-wall",
            renderFrame("LEVEL7.INF", x = 8, y = 22, direction = Direction.SOUTH) { monsters ->
                monsters.map {
                    it.copy(location = Location(8, 23), subLevel = 1, place = SquarePlace.NORTH_WEST)
                }
            },
        )

    /**
     * A square with as many on it as it can hold: four, one to each corner.
     *
     * There are four sets of screen coordinates and no fifth, which is why a
     * square cannot usefully hold more — put two on a corner and the second
     * is drawn over the first, pixel for pixel, biting from inside a picture
     * of one. That is what [GameState.monsterCreated] refuses, and this is
     * the arrangement it refuses anything beyond.
     */
    @Test
    fun `level7 7x20 south with four on one square`() =
        checkGolden(
            "level7-7x20-south-four-on-a-square",
            renderFrame("LEVEL7.INF", x = 7, y = 20, direction = Direction.SOUTH) {
                waspsOn7x21(
                    SquarePlace.NORTH_WEST,
                    SquarePlace.NORTH_EAST,
                    SquarePlace.SOUTH_WEST,
                    SquarePlace.SOUTH_EAST,
                )
            },
        )

    private fun waspsOn7x21(vararg corners: SquarePlace) =
        corners.toList().mapIndexed { slot, corner ->
            MonsterInstance(
                index = MonsterSlot(slot),
                unit = 0,
                location = Location(7, 21),
                place = corner,
                direction = Direction.NORTH,
                type = MonsterTypeId(0),
                gfxIndex = 0,
                mode = 0,
                pause = 0,
                weapon = 0,
                pocketItem = 0,
                subLevel = 1,
            )
        }

    /**
     * The eighth floor, which is the first this suite has looked at.
     */
    @Test
    fun `level8 12x1 north`() =
        checkGolden("level8-12x1-north", "LEVEL8.INF", x = 12, y = 1, direction = Direction.NORTH)

    /**
     * The same corridor with what the floor actually puts at the end of it.
     *
     * This floor ships no monsters at all — everything on it is conjured by a
     * script, so the empty frame above is the whole of what the file says is
     * there. Walking onto 16x3 is what fills it: a gas spore straight ahead on
     * 12x0, and a flying snake off on 14x1. The spore is the one worth a
     * picture, being the first thing drawn that has one hit point and bursts
     * rather than dies.
     */
    @Test
    fun `level8 12x1 north with the spore it is sent`() =
        checkGolden(
            "level8-12x1-north-a-gas-spore",
            renderFrame("LEVEL8.INF", x = 12, y = 1, direction = Direction.NORTH) {
                listOf(
                    MonsterInstance(
                        index = MonsterSlot(0),
                        unit = 0,
                        location = Location(12, 0),
                        place = SquarePlace.MIDDLE,
                        direction = Direction.SOUTH,
                        type = MonsterTypeId(5),
                        gfxIndex = 1,
                        mode = 0,
                        pause = 0,
                        weapon = 0,
                        pocketItem = 0,
                    ),
                )
            },
        )

    /** A decoration close on the party's own row, clipped to its left edge. */
    @Test
    fun `level1 27x3 south`() =
        checkGolden("level1-27x3-south", "LEVEL1.INF", x = 27, y = 3, direction = Direction.SOUTH)

    /**
     * The party on the top row of the maze looking off the edge of it, where a
     * wall is missing.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level1 25x0 north`() =
        checkGolden("level1-25x0-north", "LEVEL1.INF", x = 25, y = 0, direction = Direction.NORTH)

    /** The web across the corridor, which is a wall until it is cut down. */
    @Test
    fun `level1 27x9 north`() =
        checkGolden("level1-27x9-north", "LEVEL1.INF", x = 27, y = 9, direction = Direction.NORTH)

    /**
     * The same web after a blow, which is where it goes rather than what it
     * looks like: it is torn rather than taken away, so a good deal of it is
     * still hanging there once the party can walk through.
     */
    @Test
    fun `level1 27x9 north with the web cut down`() {
        val inf = runBlocking { repository().loadLevel("LEVEL1.INF").getOrThrow() }
        val sublevel = inf.subLevels[inf.subLevelAt(0, 27, 9, Direction.NORTH)]

        val cut = GameState(party = PartyState(Location(27, 9), Direction.NORTH))
            .arrivingAt(level = 1, places = emptyList(), maz = sublevel.maz)
            .websCutOn(1, Location(27, 8), sublevel.wallsThatGiveWay)

        checkGolden(
            "level1-27x9-north-cut",
            renderFrame(
                level = "LEVEL1.INF",
                x = 27,
                y = 9,
                direction = Direction.NORTH,
                instead = { at, side -> cut.wallByte(1, at, side) },
            ),
        )
    }

    /**
     * A keyhole wall with a scroll hanging in the air in front of it.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level3 29x6 east`() =
        checkGolden("level3-29x6-east", "LEVEL3.INF", x = 29, y = 6, direction = Direction.EAST)

    /** The same square looked north from, where no scroll shows. */
    @Test
    fun `level3 29x6 north`() =
        checkGolden("level3-29x6-north", "LEVEL3.INF", x = 29, y = 6, direction = Direction.NORTH)

    /**
     * The locked shelf straight ahead, four scrolls on the square behind it.
     * A wall keeps what is on its square to itself unless it is marked as one
     * that shows it, and a shelf that locks is not: nothing should hang there
     * until a key turns.
     */
    @Test
    fun `level3 29x5 east`() =
        checkGolden("level3-29x5-east", "LEVEL3.INF", x = 29, y = 5, direction = Direction.EAST)

    /**
     * A door jammed in its frame, which rests a little higher than a shut one
     * and by less the further off it is. Level 2 has the nearest of the four
     * the game keeps.
     */
    @Test
    fun `level2 the jammed door at 8x3`() =
        checkGolden("level2-jammed-door", "LEVEL2.INF", x = 8, y = 4, direction = Direction.NORTH)


    /**
     * A door of the kind that has something fixed behind it — here the forest
     * of the level above, seen through the opening. Only the panel over it
     * slides, and we draw neither: the opening comes out black.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level5 14x9 east`() =
        checkGolden("level5-14x9-east", "LEVEL5.INF", x = 14, y = 9, direction = Direction.EAST)

    /**
     * The door at 11x9 seen off to one side, where its panel spills past the
     * frame it hangs in.
     *
     * Frozen while broken so the fix shows up as a diff.
     */
    @Test
    fun `level5 13x8 west`() =
        checkGolden("level5-13x8-west", "LEVEL5.INF", x = 13, y = 8, direction = Direction.WEST)

    /** The same door off the other side, where it stays inside its frame. */
    @Test
    fun `level5 13x10 west`() =
        checkGolden("level5-13x10-west", "LEVEL5.INF", x = 13, y = 10, direction = Direction.WEST)

    /**
     * The same door one square off to the side, where the wall straight ahead
     * is what the party actually see. The button belongs to the doorway and
     * goes where the doorway went, which here is past the edge of the view.
     */
    @Test
    fun `level5 10x8 east`() =
        checkGolden("level5-10x8-east", "LEVEL5.INF", x = 10, y = 8, direction = Direction.EAST)

    /** A door with a button, straight ahead, where the button is written to go. */
    @Test
    fun `level5 10x9 east`() =
        checkGolden("level5-10x9-east", "LEVEL5.INF", x = 10, y = 9, direction = Direction.EAST)

    /** A monster two squares off, seen down the corridor it stands in. */
    @Test
    fun `level3 monster at 3x12 facing south`() =
        checkGolden("level3-monster-south", "LEVEL3.INF", x = 3, y = 12, direction = Direction.SOUTH)

    /**
     * The same monster from the same square after turning right, where the
     * faces of the level's other half come into view. It is the same creature:
     * a monster's graphic is an index into its sublevel's own list, so being in
     * the wrong one draws a different animal entirely.
     */
    @Test
    fun `level3 monster at 3x12 facing west`() = checkGolden(
        "level3-monster-west",
        // the door at 1x13 is held open by the level, and an open door is not
        // drawn — a step down from that puts a panel in the frame beside the
        // monster, where a sprite and a door have to agree about the same square
        renderFrame("LEVEL3.INF", x = 3, y = 12, direction = Direction.WEST) { at, side ->
            ALMOST_OPEN.takeIf { side == WallSide.EAST && at == Location(1, 13) }
        },
    )

    /**
     * Two doors seen while the party are still carrying level 3's second
     * sublevel, which defines no doors whatever. Its own rooms have none, so
     * being able to see one is what says the party have left them.
     */
    @Test
    fun `level3 doors seen while carrying the other sublevel`() =
        checkGolden(
            "level3-doors-from-the-other-sublevel",
            "LEVEL3.INF",
            x = 3,
            y = 8,
            direction = Direction.SOUTH,
            arrivedIn = 1,
        )

    @Test
    fun `toImageBitmap matches the raw pixel buffer`() {
        val viewPort = renderFrame("LEVEL7.INF", x = 29, y = 15, direction = Direction.SOUTH)
        sameAsTheBuffer(
            fromBuffer = viewPort.toImage(),
            fromBitmap = viewPort.toImageBitmap(),
            what = "the view",
        )
    }

    /**
     * The whole screen the same way. This is the one the app puts up, and the
     * goldens do not go through it — they rasterize the buffer themselves — so
     * without this nothing would notice the rasterizer losing a pixel.
     */
    @Test
    fun `the screen's toImageBitmap matches the raw pixel buffer`() {
        val screen = screenOver(menu = null)
        sameAsTheBuffer(
            fromBuffer = screen.toImage(),
            fromBitmap = screen.toImageBitmap(),
            what = "the screen",
        )
    }

    private fun sameAsTheBuffer(
        fromBuffer: BufferedImage,
        fromBitmap: ImageBitmap,
        what: String,
    ) {
        val pixels = fromBitmap.toPixelMap()

        var differing = 0
        for (y in 0 until fromBuffer.height) {
            for (x in 0 until fromBuffer.width) {
                val expected = fromBuffer.getRGB(x, y)
                val actual = pixels[x, y].toArgb()
                // compare only visible pixels; both encode transparent as alpha 0
                val same = if ((expected ushr 24) == 0) (actual ushr 24) == 0 else expected == actual
                if (!same) differing++
            }
        }
        if (differing > 0) {
            fail("toImageBitmap differs from $what's pixel buffer at $differing pixels")
        }
    }

    /**
     * @param arrivedIn the sublevel the party are carrying, which is whichever
     *   one they were last put in rather than anything the square knows.
     */
    private fun checkGolden(
        name: String,
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        arrivedIn: Int = 0,
    ) = checkGolden(name, renderFrame(level, x, y, direction, arrivedIn))

    private fun checkGolden(name: String, viewPort: ViewPort) =
        checkGolden(name, viewPort.toImage())

    /** The view from there with every monster of [kind] turned to stone. */
    private fun withKindStoned(level: String, x: Int, y: Int, direction: Direction, kind: Int) =
        renderFrame(level, x, y, direction) { monsters ->
            monsters.map { if (it.type.value == kind) it.turnedToStone() else it }
        }

    private fun checkGolden(name: String, actual: BufferedImage) = Goldens.check(name, actual)

    /**
     * The two places a script can put a picture: a speaker framed at the top
     * left with the speech beside and below, and a plate across the whole
     * width, which is drawn instead of the frame rather than inside it.
     */
    @Test
    fun `dialogue with a speaker in the frame`() =
        checkGolden(
            "dialogue-speaker",
            dialogueOver(
                level = "LEVEL6.INF", x = 10, y = 2,
                picture = "SOUT2.CPS", sourceLeft = 160, sourceTop = 0,
                goes = DialogueScene.PictureFrame.SPEAKER,
                textId = 28, buttons = listOf("leave", "attack"),
            ),
        )

    /**
     * The widest question the game asks: which of a full party leaves to make
     * room for somebody met in the dungeon. Seven answers do not fit a row, so
     * they are laid three to a row and wrap onto a second and a third.
     *
     * Two answers stand side by side and any more go into the grid, so this is
     * also where a fourth answer crowding the first row would show.
     */
    @Test
    fun `dialogue asking which of six champions to drop`() =
        checkGolden(
            "dialogue-who-leaves",
            dialogueOver(
                level = "LEVEL2.INF", x = 13, y = 26,
                textId = 4,
                buttons = listOf(
                    "Pericles", "\"Stumpy\"", "Wolfspirit",
                    "Laurann", "Insal", "Shorn",
                    NpcMeeting.ABORT,
                ),
            ),
        )

    /**
     * Its four cuts, each once, and the last beat with its button. The line
     * stands from the first beat, so each is drawn with it.
     */
    @Test
    fun `the nightmare on the third floor`() {
        val beats = CutScene.THE_NIGHTMARE.beats
        val shown = beats.distinctBy { it.shows.x to it.shows.y }.withIndex().map { "nightmare-${it.index}" to it.value }
        (shown + ("nightmare-read" to beats.last())).forEach { (name, it) ->
            checkGolden(
                name,
                dialogueOver(
                    level = "LEVEL3.INF", x = 15, y = 15,
                    picture = "${it.shows.pictureName}.CPS",
                    sourceLeft = it.shows.x * ViewPort.TILE_SIZE,
                    sourceTop = it.shows.y,
                    goes = DialogueScene.PictureFrame.SPEAKER,
                    textId = beats.first().says?.number,
                    buttons = listOfNotNull(it.readOn),
                    waitsToBeRead = it.readOn != null,
                ),
            )
        }
    }

    /**
     * Every beat of the scene a party get for taking the twelfth floor's
     * advice, in the order they are played.
     *
     * Four cuts of one sheet, and the only place in the game they are ever
     * seen. Which corner is cut for which beat is transcribed, and cutting the
     * wrong one gives a picture that is still a picture — the sort of mistake
     * only a rendered frame catches.
     */
    @Test
    fun `the scene that answers a party who take the twelfth's advice`() {
        CutScene.THE_TRICK_ON_THE_TWELFTH.beats.forEachIndexed { beat, it ->
            checkGolden(
                "kheldran-$beat",
                dialogueOver(
                    level = "LEVEL12.INF", x = 14, y = 31,
                    picture = "${it.shows.pictureName}.CPS",
                    sourceLeft = it.shows.x * ViewPort.TILE_SIZE,
                    sourceTop = it.shows.y,
                    goes = DialogueScene.PictureFrame.SPEAKER,
                    textId = it.says?.number,
                    buttons = listOfNotNull(it.readOn),
                    waitsToBeRead = it.readOn != null,
                ),
            )
        }
    }

    /**
     * Every beat of the scene the party are shown when the thing at the end of
     * the dungeon is cut down and gets up again, in the order they are played.
     *
     * Four cuts of one sheet, seen nowhere else, and the same sort of mistake
     * is possible here as on the twelfth: a wrongly cut corner is still a
     * picture, and only a rendered frame says which one it is.
     */
    @Test
    fun `the scene the last one turns into`() {
        CutScene.WHAT_THE_LAST_ONE_TURNS_INTO.beats.forEachIndexed { beat, it ->
            checkGolden(
                "dranx-$beat",
                dialogueOver(
                    level = "LEVEL16.INF", x = 28, y = 3, subLevel = 1,
                    picture = "${it.shows.pictureName}.CPS",
                    sourceLeft = it.shows.x * ViewPort.TILE_SIZE,
                    sourceTop = it.shows.y,
                    goes = DialogueScene.PictureFrame.SPEAKER,
                    textId = it.says?.number,
                    buttons = listOfNotNull(it.readOn),
                    waitsToBeRead = it.readOn != null,
                ),
            )
        }
    }

    @Test
    fun `dialogue with a picture across the top`() =
        checkGolden(
            "dialogue-across-the-top",
            dialogueOver(
                level = "LEVEL4.INF", x = 15, y = 10,
                picture = "DARKMOON.CPS", sourceLeft = 0, sourceTop = 0,
                goes = DialogueScene.PictureFrame.ACROSS_THE_TOP,
                textId = 18, buttons = listOf("yes", "no"),
            ),
        )

    /**
     * A page read off something that was picked up rather than said by anyone:
     * the orders the old woman on level 4 was carrying. It goes up over the
     * view rather than in the strip a script speaks from, so the party's side
     * of the screen stays in sight and the word that closes it sits in the
     * page's own corner.
     */
    @Test
    fun `a parchment being read`() =
        checkGolden(
            "parchment-read",
            dialogueOver(
                level = "LEVEL4.INF", x = 12, y = 11,
                textId = 15, buttons = listOf(DialogueScene.OK), waitsToBeRead = true,
                readOff = DialogueScene.ReadOff.APageOverTheView,
            ),
        )

    /**
     * How a parchment is actually reached: off an open page, since that is
     * where a thing being carried is clicked. The page stays in sight beside
     * what is being read — it is the only way to put the parchment down again.
     */
    @Test
    fun `a parchment read off an open page`() =
        checkGolden(
            "parchment-read-from-the-page",
            sheetOver(
                "LEVEL4.INF", x = 15, y = 11, slot = 0,
                reading = OnAParchment.Writing(DialogueTextId(15)),
            ),
        )

    /**
     * And a map off the same page. A map is wider than the page it is read
     * from is narrow — its frame reaches eight pixels past where the champion's
     * panel starts — so this is what says the panel is drawn over it and not
     * under it.
     */
    @Test
    fun `a map looked at off an open page`() =
        checkGolden(
            "parchment-map-from-the-page",
            sheetOver(
                "LEVEL4.INF", x = 15, y = 11, slot = 0,
                reading = OnAParchment.Map(0, 0),
            ),
        )

    /**
     * The other thing a parchment can be: the map lying on level 1 at 23x11.
     * A picture is looked at rather than read — the frame a speaker would be
     * in, nothing written under it, and nothing to press.
     */
    @Test
    fun `a map being looked at`() =
        checkGolden(
            "parchment-map",
            mapOver("LEVEL1.INF", x = 23, y = 12, map = OnAParchment.Map(0, 0)),
        )

    /**
     * A question asked with nobody drawn: the grave on level 4, which the
     * party stand in front of and click. The dungeon stays up and the box that
     * would have framed a speaker is not drawn at all.
     */
    @Test
    fun `dialogue asked by nobody`() =
        checkGolden(
            "dialogue-nobody",
            dialogueOver(
                level = "LEVEL4.INF", x = 17, y = 5,
                message = 8, buttons = listOf("yes", "no"),
            ),
        )

    /** A script writing a line and holding the screen, with nothing to click. */
    @Test
    fun `dialogue with a line and nothing to click`() =
        checkGolden(
            "dialogue-said",
            dialogueOver(
                level = "LEVEL6.INF", x = 10, y = 2,
                picture = "SOUT2.CPS", sourceLeft = 160, sourceTop = 0,
                goes = DialogueScene.PictureFrame.SPEAKER,
                message = 5,
            ),
        )

    /**
     * A line written with no box open goes on the bar beside the camp button,
     * in the ink the script asked for — "going down..." is written in 5.
     */
    @Test
    fun `a message on the bar along the bottom`() =
        checkGolden(
            "message-bar",
            messagesOver(level = "LEVEL6.INF", x = 10, y = 3, messages = listOf(1 to 5)),
        )

    /** Three short lines fill the bar, each keeping the ink it was written in. */
    @Test
    fun `three messages stack up the bar`() =
        checkGolden(
            "message-bar-three",
            messagesOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                messages = listOf(0 to 5, 1 to 15, 2 to 9),
            ),
        )

    /**
     * The bar is 18 pixels of a 6 pixel font, so a long line fills three of
     * them and whatever will not fit is dropped.
     */
    @Test
    fun `a message long enough to fill the bar`() =
        checkGolden(
            "message-bar-full",
            messagesOver(level = "LEVEL4.INF", x = 15, y = 11, messages = listOf(11 to 9)),
        )

    /**
     * The party the game ships with, down the right of the screen: four
     * champions and two slots nobody has rolled up.
     */
    @Test
    fun `the quick start party on the panel`() =
        checkGolden("party-panel", partyOver(level = "LEVEL4.INF", x = 15, y = 11))

    /**
     * One item put down in each piece of floor the party can reach, so that
     * where a click puts a thing can be checked against where the renderer
     * draws it. Facing east, so that none of the four corners is its own
     * quadrant and a table written out backwards would show.
     */
    @Test
    fun `an item in each corner the party can reach`() =
        checkGolden("floor-reach", itemsInReach(level = "LEVEL4.INF", x = 15, y = 11))

    /**
     * Things lying on the squares diagonally ahead, with the walls of those
     * squares standing between them and the party.
     *
     * The wall wins: what is behind one is not seen through it. This is the
     * scene a step sideways makes — a thing that was lying in front of the
     * party is suddenly round a corner — and it is where measuring a wall at
     * its square rather than at the wall itself gives out, since the square is
     * further off than the very thing the wall has to hide.
     */
    @Test
    fun `a thing round the corner is behind the wall`() =
        checkGolden(
            "item-behind-a-side-wall",
            anItemOnTheNextSquareOver(level = "LEVEL12.INF", x = 14, y = 30),
        )

    /**
     * The same monster beyond the same open door, walked back and then stepped
     * sideways from. Nothing moves between the three but the party.
     *
     * A doorway is a hole to look through rather than a gap to look past, and
     * these are the three standpoints that say so. Square on to it the monster
     * is straight ahead; a step back leaves it straight ahead and smaller; a
     * step to the side takes it away altogether, because the way to its square
     * from there is a dogleg — up the corridor, across, and only then through
     * the door — and nothing is in line any more.
     *
     * The last of the three is the one worth keeping. It looks like a monster
     * that has gone missing and is a monster correctly out of sight, so it is
     * exactly what a change to how far a square is seen would break first.
     */
    @Test
    fun `a monster beyond a door, from three standpoints`() {
        listOf(
            "level12-through-a-door-15x30" to Location(15, 30),
            "level12-through-a-door-15x31" to Location(15, 31),
            "level12-through-a-door-14x31" to Location(14, 31),
        ).forEach { (name, standingOn) ->
            checkGolden(
                name,
                aMonsterThroughADoorway(
                    level = "LEVEL12.INF",
                    standingOn = standingOn,
                    facing = Direction.NORTH,
                    doorway = Location(15, 29),
                    doorOn = WallSide.SOUTH,
                    monsterOn = Location(15, 28),
                ),
            )
        }
    }

    /**
     * A monster filling the whole of an open doorway's square, drawn over the
     * frame around it. The frame stands across the middle of its square, and
     * only what stands in the far half of it is behind the frame.
     */
    @Test
    fun `a monster filling a doorway is drawn over the frame`() =
        checkGolden(
            "level12-monster-past-a-doorway",
            aMonsterThroughADoorway(
                level = "LEVEL12.INF",
                standingOn = Location(14, 31),
                facing = Direction.NORTH,
                doorway = Location(15, 29),
                doorOn = WallSide.SOUTH,
                monsterOn = Location(15, 29),
            ),
        )

    /**
     * The fourteenth floor's riddle, which is two rooms and a comparison.
     *
     * The west room's squares are cut into the ceiling and the east room's
     * into the floor — two decorations of the same shape hung at opposite
     * ends of the view, and the only difference between them in the file is
     * where their shapes sit: one set at the top of the frame, the other at
     * the bottom. Rendering one and not the other is a thing that can happen
     * without any of it looking wrong, so both are frozen.
     */
    @Test
    fun `the riddle rooms are cut into the ceiling and the floor`() {
        checkGolden("level14-ceiling-holes-11x2-south", "LEVEL14.INF", 11, 2, Direction.SOUTH)
        checkGolden("level14-floor-holes-21x2-south", "LEVEL14.INF", 21, 2, Direction.SOUTH)
    }

    /**
     * The curtain a wall of force fills its doorway with, on the fifteenth
     * floor at 26x18.
     *
     * The level names no appearance for the byte at all, so before this the
     * square was an empty doorway that could not be walked through. Both
     * halves of its weave are frozen: the pair of tiles swaps over on the
     * pulse, and nothing else on the two frames may differ.
     */
    @Test
    fun `a wall of force hangs a curtain in its doorway`() {
        checkGolden(
            "level15-wall-of-force-26x18-south",
            renderFrame("LEVEL15.INF", 26, 18, Direction.SOUTH),
        )
        checkGolden(
            "level15-wall-of-force-traded",
            renderFrame("LEVEL15.INF", 26, 18, Direction.SOUTH, pulse = TeleporterPulse.TRADED),
        )
    }

    /**
     * One the party put there themselves, in an ordinary corridor rather than
     * a doorway a level prepared for it.
     *
     * The curtain is the same curtain; what this says that the floor's own
     * one cannot is that the spell writes the walls somewhere the renderer
     * goes on to read. The four sides are set through the same call the
     * casting makes, so a wall raised in a corner of the model that the view
     * never looks at would show here as an empty corridor.
     */
    @Test
    fun `a wall of force the party raised stands in a corridor`() {
        val standing = GameState(party = PartyState(Location(3, 11), Direction.NORTH))
            .wallOfForceRaised(level = 2, at = Location(3, 10), casterLevel = 9)

        checkGolden(
            "wall-of-force-cast-ahead",
            renderFrame("LEVEL2.INF", 3, 11, Direction.NORTH) { at, side ->
                assertNotNull(standing).wallByte(2, at, side).takeIf { it.value != 0 }
            },
        )
    }

    /**
     * A hole in the floor of the square the party are standing on, drawn along
     * the bottom edge of the view.
     *
     * Their own square has no wall in the view and is drawn for this alone, so
     * anything painted on its floor was invisible until it was given a
     * position of its own: a plate underfoot, and a pit that a script opens
     * under the party before dropping them through it. That warning is the
     * whole of what they get, and losing it turns a trap into a teleport.
     *
     * The square before it is frozen beside it, where the same hole is seen
     * ahead rather than underneath.
     */
    @Test
    fun `a hole underfoot is drawn as well as one ahead`() {
        checkGolden("level14-hole-ahead-21x3-south", "LEVEL14.INF", 21, 3, Direction.SOUTH)
        checkGolden("level14-hole-underfoot-21x4-south", "LEVEL14.INF", 21, 4, Direction.SOUTH)
    }

    /**
     * A monster standing on a plate set into the floor, walked up to a square
     * at a time.
     *
     * The plate is under it and stays under it. A floor decoration is kept as
     * a face of its square like any wall is, but it is not one: it lies flat
     * on the ground rather than standing across the view, and whatever is on
     * that square is on top of it. Three squares because the mistake is a
     * matter of how far off the square is, and shows at some distances and
     * not others.
     */
    /**
     * A secret button on the west wall of 7x19, the first picture of its set.
     * It is drawn as one more stone low in the wall — the bottom middle one,
     * a shade proud of the rest — which is what keeps it secret.
     */
    @Test
    fun `a secret button is drawn as a stone of its wall`() {
        checkGolden("level12-secret-button-7x19-west", "LEVEL12.INF", 7, 19, Direction.WEST)
    }

    @Test
    fun `a monster stands on the plate rather than under it`() {
        listOf(14, 13, 12).forEach { y ->
            checkGolden("level12-plate-7x$y-north", "LEVEL12.INF", 7, y, Direction.NORTH)
        }
    }

    /**
     * A hand its champion cannot strike with is drawn over with a grid. The
     * paladin has been handed the mage's spellbook, which is for a class he
     * is not; the mage keeps hers, where it is no trouble at all.
     */
    @Test
    fun `a hand its champion cannot use`() =
        checkGolden(
            "party-panel-unusable",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                lendingTo = 0 to SPELLBOOK,
            ),
        )

    /**
     * What the slot says a blow came to, which is the only report of it there
     * is: a number on a splash of blood for one that landed, the same for a
     * miss, and a warning box for the arm that never went anywhere.
     *
     * All three at once here, on the three champions who have one, so that the
     * two backgrounds and the one and two line layouts are all in one frame.
     */
    @Test
    fun `what the slots say a blow came to`() =
        checkGolden(
            "party-panel-blows",
            partyOver(
                level = "LEVEL4.INF", x = 15, y = 11,
                reported = mapOf(
                    (0 to 0) to WhatTheBlowCameTo.TookOff(Damage(7)),
                    (1 to 0) to WhatTheBlowCameTo.Missed,
                    (2 to 0) to WhatTheBlowCameTo.CannotReach,
                ),
            ),
        )

    /**
     * A hand that has just swung, drawn over with the same grid as a hand
     * holding something its champion cannot use. The two are not told
     * the two apart, and neither does this — the weapon is still shown under
     * it, and shown to be no use for the moment.
     *
     * The first champion's weapon hand here; the shield hand beside it and
     * everybody else's are untouched, which is the half worth seeing.
     */
    @Test
    fun `a hand that has just swung`() =
        checkGolden(
            "party-panel-swung",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, swung = listOf(0 to 0)),
        )

    /**
     * A blow just taken, splashed over the portrait with the number on it.
     *
     * One digit, two digits and the biggest a champion can be hit for at once,
     * so the way the number is centred can be seen to hold. The fourth is left
     * clean for comparison.
     */
    @Test
    fun `a blow just taken shows on the portrait`() =
        checkGolden(
            "party-panel-splattered",
            partyOver(
                level = "LEVEL4.INF", x = 15, y = 11,
                splattered = mapOf(0 to Damage(3), 1 to Damage(12), 2 to Damage(127)),
            ),
        )

    /**
     * The same panel with the party hurt, so the bars show all three of their
     * colours at once: well, down to a third, and out cold.
     */
    @Test
    fun `hit point bars as a party takes damage`() =
        checkGolden(
            "party-panel-hurt",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                hurtTo = listOf(78, 20, 1, -6),
            ),
        )

    /**
     * A champion's own page, which stands where the party boxes were: the
     * quick start party's cleric, with what the save says he is carrying.
     */
    @Test
    fun `a champion's belongings`() =
        checkGolden("character-sheet", sheetOver("LEVEL4.INF", x = 15, y = 11, slot = 0))

    /**
     * The same page with a detect magic running: the whole pack at once, and
     * the one place a party can see what is worth carrying to somebody who
     * can identify it.
     *
     * The page is where the spell earns its level — the two hand boxes show
     * two things, and this shows twenty-seven slots.
     */
    @Test
    fun `a champion's belongings under a detect magic`() =
        checkGolden(
            "character-sheet-detect-magic",
            sheetOver("LEVEL4.INF", x = 15, y = 11, slot = 0, magicShowing = true),
        )

    /** And that the page's slots are tinted too, not only the hand boxes. */
    @Test
    fun `a detect magic changes what the open page looks like`() {
        val plain = sheetOver("LEVEL4.INF", x = 15, y = 11, slot = 0)
        val showing = sheetOver("LEVEL4.INF", x = 15, y = 11, slot = 0, magicShowing = true)

        val moved = (0 until plain.height).sumOf { y ->
            (0 until plain.width).count { x -> plain.getRGB(x, y) != showing.getRGB(x, y) }
        }

        assertTrue(moved > 0, "a detect magic changed nothing on the open page")
    }

    /**
     * The same page with bar graphs turned off. Only the hit points change:
     * how full a champion is has no numbers to be written as, so the food bar
     * stays a bar.
     */
    @Test
    fun `a champion's belongings with hit points written out`() =
        checkGolden(
            "character-sheet-written",
            sheetOver(
                "LEVEL4.INF",
                x = 15,
                y = 11,
                slot = 0,
                preferences = Preferences(barGraphs = false),
            ),
        )

    /**
     * The other side of the same page: what the champion is. The party's
     * dwarf is a fighter and a thief at once, so his two careers are listed
     * one under the other with a level and an experience each.
     */
    @Test
    fun `a champion's stats`() =
        checkGolden(
            "character-sheet-stats",
            sheetOver("LEVEL4.INF", x = 15, y = 11, slot = 1, page = CharacterSheet.Page.STATS),
        )

    /**
     * The same page under a shield, which is the only place the spell can be
     * seen to have done anything at all: the armour class on it reads four
     * rather than the six the mage's robe is worth.
     *
     * The mage and not the dwarf, because the dwarf is in plate and a shield
     * is a ceiling rather than a bonus — cast over him it would change the
     * page not at all, and a picture of it would say nothing.
     *
     * The spell is really cast rather than the number being handed in, so
     * what the page shows is the spell's own.
     */
    @Test
    fun `a champion's stats under a shield`() =
        checkGolden(
            "character-sheet-stats-shielded",
            sheetOver(
                "LEVEL4.INF",
                x = 15,
                y = 11,
                slot = THE_MAGE,
                page = CharacterSheet.Page.STATS,
                under = Spell.SHIELD,
            ),
        )

    /**
     * And the same page under a vestment, which reads five.
     *
     * Five rather than six because the mage prays as a novice, and a
     * vestment is worth *less* the better its wearer prays — so the one
     * champion in this party it does anything for is the one who could never
     * have prayed for it. That is the rule the picture is here to show, and
     * it is the one thing in these three spells that looks like a mistake.
     */
    @Test
    fun `a champion's stats under a magical vestment`() =
        checkGolden(
            "character-sheet-stats-vested",
            sheetOver(
                "LEVEL4.INF",
                x = 15,
                y = 11,
                slot = THE_MAGE,
                page = CharacterSheet.Page.STATS,
                under = Spell.MAGICAL_VESTMENT,
            ),
        )

    /** And the same page bare, so the three are read against each other. */
    @Test
    fun `the same champion's stats without one`() =
        checkGolden(
            "character-sheet-stats-mage",
            sheetOver("LEVEL4.INF", x = 15, y = 11, slot = THE_MAGE, page = CharacterSheet.Page.STATS),
        )

    /**
     * Camp → Preferences, each line saying which way its setting stands.
     * Sounds is on and bar graphs off, so both readings show at once.
     */
    @Test
    fun `the preferences menu`() =
        checkGolden(
            "camp-preferences",
            menuOver(CampMenu.preferences(Preferences(sounds = true, barGraphs = false))),
        )

    /**
     * The same party with bar graphs turned off: the boxes write out what each
     * champion has left instead of drawing it, and the word HP goes with the
     * bar it was there to name.
     */
    @Test
    fun `hit points written out rather than drawn`() =
        checkGolden(
            "party-panel-written",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                hurtTo = listOf(78, 20, 1, -6),
                preferences = Preferences(barGraphs = false),
            ),
        )

    /** Camp → the menu it opens, over the view. */
    @Test
    fun `the camp menu`() = checkGolden("camp-menu", menuOver(CampMenu.camp()))

    @Test
    fun `the game options menu`() =
        checkGolden("camp-game-options", menuOver(CampMenu.gameOptions()))

    /**
     * The party asleep. It fills the panel like a menu and has nothing on it
     * to click, since anything the player does wakes them.
     */
    @Test
    fun `the resting party box`() =
        checkGolden("camp-resting", menuOver(CampMenu.resting(hours = 16)))

    /**
     * The questions a rest asks, each a smaller box set into the resting one
     * with the two answers side by side under it — the hours stay legible
     * above, which is what says the party are still asleep behind it.
     */
    @Test
    fun `the starving question`() =
        checkGolden("camp-starving", menuOver(CampMenu.starving(hours = 16)))

    @Test
    fun `the still injured question`() =
        checkGolden("camp-still-injured", menuOver(CampMenu.stillInjured(hours = 0)))

    /** Three slots used and three not, the way the list reads. */
    @Test
    fun `the load game slots`() =
        checkGolden(
            "camp-load-game",
            menuOver(
                CampMenu.slots(saving = false) { slot ->
                    listOf("01", "02", "LEVEL5", null, null, null)[slot]
                }
            ),
        )

    /** A slot being named, with the caret where the next letter lands. */
    @Test
    fun `naming a save slot`() =
        checkGolden(
            "camp-naming-a-slot",
            menuOver(
                CampMenu.slots(saving = true) { slot ->
                    listOf("01", "02", null, null, null, null)[slot]
                }.copy(naming = Naming(slot = 2, typed = "LEVEL4 15x11")),
            ),
        )

    private fun menuOver(menu: CampMenu, withTheParty: Boolean = false): BufferedImage =
        screenOver(menu, withTheParty).toImage()

    /** @param withTheParty the quick start party down the right, as a menu asking about them needs. */
    private fun screenOver(
        menu: CampMenu?,
        withTheParty: Boolean = false,
        book: SpellBook? = null,
        bookResting: Boolean = false,
    ): PlayField = runBlocking {
        val resources = ResourceRepositoryImpl()
        val cps = CpsRepositoryImpl(resources)
        val repository = repository()
        val inf = repository.loadLevel("LEVEL4.INF").getOrThrow()
        val sublevel = inf.subLevels[0]

        val viewPort = repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = 15,
            playerY = 11,
            direction = Direction.NORTH,
        ).getOrThrow()

        val saved = if (!withTheParty) null else OriginalSaveRepositoryImpl(resources)
            .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .getOrThrow()
        val world = saved?.let { GameState(party = it.standing, items = it.items) }

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow(),
            menuFont = FontRepositoryImpl(resources).loadFont("FONT8.FNT").getOrThrow(),
            itemIcons = if (withTheParty) cps.loadCps("ITEMICN.CPS").getOrThrow() else null,
            itemTypes = if (withTheParty) ItemTypesRepositoryImpl(resources).loadItemTypes().getOrThrow() else null,
        ).render(
            viewPort = viewPort,
            direction = Direction.NORTH,
            menu = menu,
            party = saved?.party.orEmpty(),
            portraits = if (withTheParty) cps.loadCps("CHARGENA.CPS").getOrThrow() else null,
            metPortraits = if (withTheParty) cps.loadCps(NpcMeeting.FACES).getOrThrow() else null,
            carrying = { slot -> world?.item(slot) },
            book = book,
            bookResting = bookResting,
        )
    }

    /** [book] open over the compass, with the quick start party beside it. */
    private fun bookOver(book: SpellBook, resting: Boolean = false): BufferedImage =
        screenOver(menu = null, withTheParty = true, book = book, bookResting = resting).toImage()

    private fun spellPages(vararg places: Pair<Int, SpellSlot>) =
        places.fold(SpellPages.NONE) { pages, (at, place) -> pages.with(at, place) }

    /**
     * Laurann's book on her first level: two magic missiles and a shield
     * ready, a detect magic still being learned closed up behind them, and the
     * shield picked.
     */
    private val laurannsBook get() = SpellBook(
        PartySlot(3),
        Discipline.MAGE,
        spellPages(
            0 to SpellSlot.Ready(Spell.MAGIC_MISSILE),
            1 to SpellSlot.Learning(Spell.DETECT_MAGIC),
            2 to SpellSlot.Ready(Spell.MAGIC_MISSILE),
            3 to SpellSlot.Ready(Spell.SHIELD),
            10 to SpellSlot.Ready(Spell.MELFS_ACID_ARROW),
        ),
        BookPosition(line = 2),
    )

    @Test
    fun `book - a mage's first level`() = checkGolden("book-mage", bookOver(laurannsBook))

    @Test
    fun `book - another tab`() = checkGolden("book-second-tab", bookOver(laurannsBook.onTab(1)))

    /** Nothing ready on the tab, so the way out is what is picked. */
    @Test
    fun `book - nothing ready`() = checkGolden("book-nothing-ready", bookOver(laurannsBook.onTab(3)))

    @Test
    fun `book - resting after a casting`() = checkGolden("book-resting", bookOver(laurannsBook.cast(), resting = true))

    /** Eight ready, scrolled to the last three of the nine shown. */
    @Test
    fun `book - scrolled`() = checkGolden(
        "book-scrolled",
        bookOver(
            laurannsBook.copy(
                pages = spellPages(*Array(8) { it to SpellSlot.Ready(if (it % 2 == 0) Spell.MAGIC_MISSILE else Spell.SHIELD) }),
                at = BookPosition(),
            ).scrolled(),
        ),
    )

    /** Wolfspirit's holy symbol, turn undead in its first place as a cleric always has it. */
    @Test
    fun `book - a cleric's`() = checkGolden(
        "book-cleric",
        bookOver(
            SpellBook(
                PartySlot(2),
                Discipline.CLERIC,
                spellPages(
                    0 to SpellSlot.Ready(Spell.TURN_UNDEAD),
                    1 to SpellSlot.Ready(Spell.BLESS),
                    2 to SpellSlot.Ready(Spell.CURE_LIGHT_WOUNDS),
                ),
                BookPosition(line = 2),
            ),
        ),
    )

    /** The quick start party, for the menus that open on one of them. */
    private val quickStart by lazy {
        runBlocking {
            OriginalSaveRepositoryImpl(ResourceRepositoryImpl())
                .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
                .getOrThrow()
                .party
        }
    }

    /**
     * Laurann's Memorize Spells as it opens, with two magic missiles and a
     * shield chosen and the magic missile line picked: four places a page of
     * her seventh level, three of them taken.
     */
    @Test
    fun `camp - memorizing`() = checkGolden(
        "camp-memorizing",
        menuOver(
            CampMenu.choosingSpells(
                SpellChoosing.opening(quickStart[3], PartySlot(3), Discipline.MAGE)
                    .onLine(3).added()
                    .onLine(2).added().added(),
                greyed = WhoDoesTheWork.greyed(CampSpellWork.MEMORIZE, quickStart),
            ),
            withTheParty = true,
        ),
    )

    /** And on her second page, two spells, nothing chosen. */
    @Test
    fun `camp - memorizing the second level`() = checkGolden(
        "camp-memorizing-second-level",
        menuOver(CampMenu.choosingSpells(SpellChoosing.opening(quickStart[3], PartySlot(3), Discipline.MAGE).onPage(1))),
    )

    /** Wolfspirit's Pray for Spells: five places on her first page, turn undead never offered. */
    @Test
    fun `camp - praying`() = checkGolden(
        "camp-praying",
        menuOver(CampMenu.choosingSpells(SpellChoosing.opening(quickStart[2], PartySlot(2), Discipline.CLERIC))),
    )

    /**
     * Who is to pray: the cleric and the paladin may be clicked, the fighter
     * and the mage are checkered over.
     */
    @Test
    fun `camp - who prays`() = checkGolden(
        "camp-who-prays",
        menuOver(
            CampMenu.whoDoesIt(
                WhoDoesTheWork.asked(CampSpellWork.PRAY, quickStart) as WhoDoesIt.Ask,
                greyed = WhoDoesTheWork.greyed(CampSpellWork.PRAY, quickStart),
            ),
            withTheParty = true,
        ),
    )

    @Test
    fun `camp - scribing`() = checkGolden(
        "camp-scribing",
        menuOver(CampMenu.scribing(names = listOf("Armor", "Blur", "Imp Identify"), picked = 0)),
    )

    /** A message box over the camp, as a party with no mage are told. */
    @Test
    fun `camp - no mage`() = checkGolden(
        "camp-no-mage",
        menuOver(CampMenu.message(CampSpellMessages.NO_MAGE, over = CampMenu.camp())),
    )

    /**
     * @param hurtTo current hit points per champion, or empty to leave them well
     * @param lendingTo which party slot to put which item in the second hand of
     */
    private fun partyOver(
        level: String,
        x: Int,
        y: Int,
        hurtTo: List<Int> = emptyList(),
        preferences: Preferences = Preferences(),
        lendingTo: Pair<Int, ItemIndex>? = null,
        /** Whose hands have just swung, and so are drawn over with the grid. */
        swung: List<Pair<Int, Int>> = emptyList(),
        /** And what a hand's swing came to, while its slot is still saying. */
        reported: Map<Pair<Int, Int>, WhatTheBlowCameTo> = emptyMap(),
        /** What a champion has just been hit for, while it still shows. */
        splattered: Map<Int, Damage> = emptyMap(),
        /** Somebody met in the dungeon, and which place they take. */
        joinedBy: Champion? = null,
        joiningAt: Int = 5,
        /** Which of them the venom has hold of, by the place they stand in. */
        poisoned: List<Int> = emptyList(),
        /** Who is waiting to change places, on the half the word is showing. */
        swapping: Int? = null,
        shielded: Boolean = false,
        /** Which of them carry a blur, which frames their box on its own. */
        blurred: List<Int> = emptyList(),
        /** And which are hastened, which frames theirs yellow. */
        framedYellow: List<Int> = emptyList(),
        /**
         * A spell actually cast over the party, which decides the frames
         * itself rather than being told which boxes to draw.
         *
         * The frames are the same ones [framedYellow] asks for by slot. What
         * this adds is the half above them: that the spell reaches every box
         * without being handed a list, which a scene drawn from a list cannot
         * say.
         */
        cast: List<Spell> = emptyList(),
        /** And which cannot be seen, which darkens their face nearly away. */
        unseen: List<Int> = emptyList(),
        /**
         * Which hands are charged, by champion and hand, and by which spell —
         * really cast, so what the hand shows is the spell's own and not a
         * picture the scene was told to draw.
         */
        charged: Map<Pair<Int, Int>, Spell> = emptyMap(),
        /** Whether a detect magic is running, which draws what is magical blue. */
        magicShowing: Boolean = false,
        sparks: SparksOverTheParty? = null,
    ): BufferedImage = runBlocking {
        val resources = ResourceRepositoryImpl()
        val cps = CpsRepositoryImpl(resources)
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[0]

        val saved = OriginalSaveRepositoryImpl(resources)
            .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .getOrThrow()

        // The roster goes into the world and not only into the drawing, so
        // that a spell cast on each of them separately has somebody to find.
        val world = GameState(party = saved.standing, items = saved.items, champions = saved.party)
            .let { standing ->
                cast.fold(standing) { world, spell ->
                    world.spellBegunWhereItSettles(spell, by = PartySlot(0), casterLevel = 9) ?: world
                }
            }
            .let { standing ->
                charged.entries.fold(standing) { world, (whose, spell) ->
                    val (slot, hand) = whose
                    world.handCharged(PartySlot(slot), CarrySlot(hand), spell, casterLevel = 9) ?: world
                }
            }

        var hurt = 0
        val party = saved.party.mapIndexed { slot, champion ->
            if (!champion.inTheParty) return@mapIndexed champion

            val hurtChampion = if (hurtTo.isEmpty()) champion else champion.copy(
                hitPoints = champion.hitPoints.copy(current = hurtTo[hurt++]),
            )

            val lent = if (lendingTo?.first != slot) hurtChampion else hurtChampion.copy(
                carrying = hurtChampion.carrying.toMutableList()
                    .also { it[1] = lendingTo.second },
            )

            if (slot in poisoned) lent.poisoned(true) else lent
        }.let { standing ->
            if (joinedBy == null) standing
            else standing.mapIndexed { slot, champion ->
                when {
                    slot < joiningAt -> champion
                    slot == joiningAt -> joinedBy
                    else -> Champion.NOBODY
                }
            }
        }

        val viewPort = repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = Direction.NORTH,
        ).getOrThrow()

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow(),
            itemIcons = cps.loadCps("ITEMICN.CPS").getOrThrow(),
            itemTypes = ItemTypesRepositoryImpl(resources).loadItemTypes().getOrThrow(),
            thrown = cps.loadCps(THROWN_CPS).getOrThrow(),
            preferences = preferences,
        ).render(
            viewPort = viewPort,
            direction = Direction.NORTH,
            party = party,
            portraits = cps.loadCps("CHARGENA.CPS").getOrThrow(),
            metPortraits = cps.loadCps(NpcMeeting.FACES).getOrThrow(),
            carrying = { slot -> world.item(slot) },
            recovering = { whose, hand -> (whose.index to hand.index) in swung },
            charged = { whose, hand -> world.running.chargeOn(whose, hand)?.looksLike },
            reporting = { whose, hand -> reported[whose.index to hand.index] },
            hurt = { whose -> splattered[whose.index] },
            swapping = swapping?.let(::PartySlot),
            shielded = shielded,
            underASpell = { whom -> whom.index in blurred || world.running.framedRed(whom) },
            framedYellow = { whom ->
                whom.index in framedYellow || world.running.framedYellow(whom)
            },
            unseen = { whom -> whom.index in unseen },
            magicShowing = magicShowing,
            sparksOverTheParty = sparks,
        ).toImage()
    }

    /**
     * The level as it stands with one item put into each corner the party can
     * reach into from where they are.
     */
    private fun itemsInReach(level: String, x: Int, y: Int): BufferedImage = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[0]
        val facing = Direction.EAST

        val here = Location(x, y)
        val (dx, dy) = facing.transformCoordinates(0, -1)
        val ahead = Location(x + dx, y + dy)

        val dagger = dungeonItems.first { it.icon.value > 0 }
        val putDown = FloorReach.entries.map { reach ->
            dagger.copy(
                level = sublevel.level,
                location = if (reach.aheadOfTheParty) ahead else here,
                place = reach.placeFacing(facing),
            )
        }

        repository.renderPosition(
            items = dungeonItems + putDown,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = facing,
        ).getOrThrow().toImage()
    }

    /**
     * The level with one of its doors slid open and a monster on the square
     * behind it, which is the pair of things a doorway is for looking at.
     *
     * The door is opened here rather than found open: every door in the file
     * starts shut, and a shut one is a wall like any other.
     */
    private fun aMonsterThroughADoorway(
        level: String,
        standingOn: Location,
        facing: Direction,
        doorway: Location,
        doorOn: WallSide,
        monsterOn: Location,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel =
            inf.subLevels[inf.subLevelAt(0, standingOn.x, standingOn.y, facing)]

        val shut = sublevel.maz.square(doorway).getWall(doorOn) as Maz.WallType.Door
        val open = shut.copy(state = Maz.WallType.Door.TRAVEL).asByte()

        repository.renderPosition(
            items = dungeonItems,
            monsters = listOf(
                inf.monsterInstances.first().copy(
                    subLevel = sublevel.index,
                    location = monsterOn,
                    place = SquarePlace.MIDDLE,
                ),
            ),
            sublevel = sublevel,
            playerX = standingOn.x,
            playerY = standingOn.y,
            direction = facing,
            wallAt = { at, side ->
                if (at == doorway && side == doorOn) {
                    Maz.WallType.of(open)
                } else {
                    sublevel.maz.square(at).getWall(side)
                }
            },
        ).getOrThrow()
    }

    /**
     * The level with an item in every corner of both squares diagonally ahead.
     *
     * Every corner rather than one, because nothing chose these: a thing a
     * monster dropped where it died lies wherever it fell, so each of the eight
     * is a place the party can find one. The two squares are asked together so
     * that the left and the right of the view answer in the same frame — a
     * table of corners written out mirrored shows here and nowhere else.
     */
    private fun anItemOnTheNextSquareOver(level: String, x: Int, y: Int): BufferedImage =
        runBlocking {
            val repository = repository()
            val inf = repository.loadLevel(level).getOrThrow()
            val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, Direction.NORTH)]

            // A key, because that is what the scene is about: the small bright
            // thing a monster leaves behind, which is exactly the size that
            // shows through a wall without anybody noticing.
            val itemTypes = ItemTypesRepositoryImpl(ResourceRepositoryImpl())
                .loadItemTypes().getOrThrow()
            val key = dungeonItems.first { itemTypes.kindOf(it) == ItemKind.KEY }

            val dropped = listOf(x - 1, x + 1).flatMap { acrossFrom ->
                SquarePlace.entries.filter { it.onTheFloor }.map { corner ->
                    key.copy(
                        level = sublevel.level,
                        location = Location(acrossFrom, y - 1),
                        place = corner,
                    )
                }
            }

            repository.renderPosition(
                items = dungeonItems + dropped,
                monsters = emptyList(),
                sublevel = sublevel,
                playerX = x,
                playerY = y,
                direction = Direction.NORTH,
            ).getOrThrow().toImage()
        }

    /** @param slot which of the six the page belongs to. */
    private fun sheetOver(
        level: String,
        x: Int,
        y: Int,
        slot: Int,
        page: CharacterSheet.Page = CharacterSheet.Page.BELONGINGS,
        preferences: Preferences = Preferences(),
        /** A parchment held up over the view, which is how one is read: off the open page. */
        reading: OnAParchment? = null,
        /** Whether a detect magic is running, which draws what is magical blue. */
        magicShowing: Boolean = false,
        /** And a spell really cast over that champion, for the ones that show on the page. */
        under: Spell? = null,
    ): BufferedImage = runBlocking {
        val resources = ResourceRepositoryImpl()
        val cps = CpsRepositoryImpl(resources)
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[0]

        val saved = OriginalSaveRepositoryImpl(resources)
            .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .getOrThrow()
        val standing = GameState(
            party = saved.standing,
            items = saved.items,
            champions = saved.party,
        )
        val world = under
            ?.let { standing.spellBegunOn(it, PartySlot(slot), PartySlot(slot), casterLevel = 9) }
            ?: standing
        val champion = saved.party[slot]

        val viewPort = repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = Direction.NORTH,
        ).getOrThrow()

        val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = font,
            invent = cps.loadCps("INVENT.CPS").getOrThrow(),
            itemIcons = cps.loadCps("ITEMICN.CPS").getOrThrow(),
            itemTypes = ItemTypesRepositoryImpl(resources).loadItemTypes().getOrThrow(),
            preferences = preferences,
        ).render(
            viewPort = viewPort,
            direction = Direction.NORTH,
            party = saved.party,
            portraits = cps.loadCps("CHARGENA.CPS").getOrThrow(),
            sheet = OpenSheet(
                page = page,
                champion = champion,
                carrying = champion.carrying.map { world.item(it) },
                armourClass = world.armourClassOf(PartySlot(slot)),
            ),
            framedYellow = { whom -> world.running.framedYellow(whom) },
            dialogue = when (reading) {
                null -> null

                is OnAParchment.Writing -> DialogueScene.layout(
                    frame = null,
                    portrait = null,
                    text = DialogueTextRepositoryImpl(resources)
                        .text(reading.page).getOrThrow().first,
                    buttonLabels = listOf(DialogueScene.OK),
                    font = font,
                    waitsToBeRead = true,
                    readOff = DialogueScene.ReadOff.APageOverTheView,
                )

                is OnAParchment.Map -> DialogueScene.aPicture(
                    frame = cps.loadCps("BORDER.CPS").getOrThrow(),
                    picture = DialogueScene.Picture(
                        cps = cps.loadCps(OnAParchment.Map.SHEET).getOrThrow(),
                        sourceLeft = reading.sourceLeft,
                        sourceTop = reading.sourceTop,
                        goes = DialogueScene.PictureFrame.SPEAKER,
                    ),
                )
            },
            magicShowing = magicShowing,
        ).toImage()
    }

    /**
     * The person waiting on level 1, standing in the view as they ask to come
     * along. They are not framed the way a speaker a script names is: they are
     * cut from the sheet the meetings share, at their own size, and stand on
     * the floor of the view.
     */
    @Test
    fun `level1 the person met in the crypt`() =
        checkGolden(
            "level1-met-in-the-crypt",
            dialogueOver(
                level = "LEVEL1.INF",
                x = 15,
                y = 11,
                direction = Direction.WEST,
                picture = NpcMeeting.SHEET,
                sourceTop = INSAL.standing.sourceTop,
                goes = INSAL.standing.inTheView(),
                textId = INSAL.asks.number,
                buttons = listOf(NpcMeeting.YES, NpcMeeting.NO),
            ),
        )

    /**
     * The party with the person met on level 1 in the last place, whose face
     * is not on the sheet the made ones come from.
     */
    @Test
    fun `party panel with somebody met in it`() =
        checkGolden(
            "party-panel-joined",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, joinedBy = INSAL.joiningAs),
        )

    /**
     * And a party of four he makes five of: the place he takes is the first
     * one free, which is the left of the bottom row rather than the right.
     */
    @Test
    fun `party panel with somebody met in the fifth place`() =
        checkGolden(
            "party-panel-joined-fifth",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                joinedBy = INSAL.joiningAs,
                joiningAt = 4,
            ),
        )

    @Test
    fun `level5 the plaque that raises the dead`() =
        checkGolden("level5-raising-plaque", "LEVEL5.INF", x = 2, y = 2, direction = Direction.WEST)

    /** The dead and the bones share one list, so more than two names go into the grid. */
    @Test
    fun `dialogue asking who the plaque should raise`() =
        checkGolden(
            "dialogue-who-to-raise",
            dialogueOver(
                level = "LEVEL5.INF", x = 2, y = 2, direction = Direction.WEST,
                message = WHO_TO_RAISE,
                buttons = listOf("Laurann", "Shorn", "San-raal", NpcMeeting.ABORT),
                withTheParty = true,
            ),
        )

    /** Five dead and all three sets of bones the dungeon holds: the most it can ever ask. */
    @Test
    fun `dialogue asking who the plaque should raise at its longest`() =
        checkGolden(
            "dialogue-who-to-raise-longest",
            dialogueOver(
                level = "LEVEL5.INF", x = 2, y = 2, direction = Direction.WEST,
                message = WHO_TO_RAISE,
                buttons = listOf(
                    "Pericles", "\"Stumpy\"", "Wolfspirit",
                    "Laurann", "Insal", "Shorn",
                    "San-raal", "Amber", NpcMeeting.ABORT,
                ),
                withTheParty = true,
            ),
        )

    @Test
    fun `dialogue asking who the plaque should raise with nobody to raise`() =
        checkGolden(
            "dialogue-who-to-raise-nobody",
            dialogueOver(
                level = "LEVEL5.INF", x = 2, y = 2, direction = Direction.WEST,
                message = WHO_TO_RAISE,
                buttons = listOf(NpcMeeting.ABORT),
                withTheParty = true,
            ),
        )

    @Test
    fun `party panel with San-raal raised from his bones`() =
        checkGolden(
            "party-panel-joined-san-raal",
            partyOver(level = "LEVEL5.INF", x = 2, y = 2, joinedBy = NpcMeeting.joiningAs(NpcId(3))),
        )

    @Test
    fun `party panel with Amber raised from her bones`() =
        checkGolden(
            "party-panel-joined-amber",
            partyOver(level = "LEVEL5.INF", x = 2, y = 2, joinedBy = NpcMeeting.joiningAs(NpcId(5))),
        )

    @Test
    fun `party panel with a champion past raising`() =
        checkGolden(
            "party-panel-past-raising",
            partyOver(level = "LEVEL5.INF", x = 2, y = 2, hurtTo = listOf(50, Champion.BEYOND_RAISING, 50, 50)),
        )

    @Test
    fun `party panel with that champion raised`() =
        checkGolden(
            "party-panel-raised",
            partyOver(level = "LEVEL5.INF", x = 2, y = 2, hurtTo = listOf(50, Champion.RAISED_WITH, 50, 50)),
        )

    /**
     * The three ways a champion is shown: on their feet, down under a grid,
     * and past raising with another picture in place of the face. The rest of
     * the box stays in all three, which is the half worth seeing.
     */
    @Test
    fun `a party with one down and one past raising`() =
        checkGolden(
            "party-panel-down",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                hurtTo = listOf(78, -3, 20, Champion.BEYOND_RAISING),
            ),
        )

    /**
     * A champion named to change places says so where their name goes, and the
     * strip flickers between the two. This is the half the word is on; the
     * other half is the ordinary panel.
     */
    @Test
    fun `a champion waiting to change places`() =
        checkGolden(
            "party-panel-swapping",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, swapping = 2),
        )

    /**
     * A poisoned champion is written in red, which is the only sign of it on
     * the party's boxes: the same red the game gives all three of the troubles
     * it draws that way, and the reason the second and fourth names here look
     * unlike the first and third.
     */
    @Test
    fun `party panel with two of them poisoned`() =
        checkGolden(
            "party-panel-poisoned",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, poisoned = listOf(1, 3)),
        )

    /** A mystic defence up: every box framed in light green until it is spent or ends. */
    @Test
    fun `party panel under a mystic defence`() =
        checkGolden(
            "party-panel-shielded",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, shielded = true),
        )

    /**
     * A detect magic running: the things with magic on them drawn blue.
     *
     * The party the game ships with are carrying enchanted gear in the hands
     * the panel shows, so what the spell picks out is the difference between
     * this and the ordinary panel — and the plain steel beside it, left as it
     * was, is as much the point as the blue.
     */
    @Test
    fun `party panel under a detect magic`() =
        checkGolden(
            "party-panel-detect-magic",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, magicShowing = true),
        )

    /**
     * And that it reaches the screen at all, which a golden on its own cannot
     * say: a tint that never fired would freeze just as happily as one that
     * did, and look exactly like the panel it was meant to differ from.
     */
    @Test
    fun `a detect magic changes what the panel looks like`() {
        val plain = partyOver(level = "LEVEL4.INF", x = 15, y = 11)
        val showing = partyOver(level = "LEVEL4.INF", x = 15, y = 11, magicShowing = true)

        val moved = (0 until plain.height).sumOf { y ->
            (0 until plain.width).count { x -> plain.getRGB(x, y) != showing.getRGB(x, y) }
        }

        assertTrue(moved > 0, "a detect magic changed nothing on the panel")
    }

    /**
     * A cone of cold going off, walked through its swirl.
     *
     * The sparks come in at the edges and are dragged towards the middle of
     * the view, turning as they go and changing colour as they travel, until
     * the last of them goes out — a little over two hundred steps. Four of
     * them spread across that, rather than one, because a single frame says
     * nothing about whether it moves the way it should: arriving, full,
     * turning colour, and thinning out to the last few.
     *
     * The swirl is over the whole view and not somewhere in the room — the
     * cold comes off the caster's own hands — so nothing in the corridor
     * stands in front of it, which is the half of this worth a picture.
     */
    @Test
    fun `a cone of cold swirling over the view`() {
        listOf(10, 60, 120, 180).forEach { frame ->
            checkGolden(
                "cone-of-cold-$frame",
                aVortexOver("LEVEL2.INF", 3, 11, Direction.NORTH, afterFrames = frame),
            )
        }
    }

    /**
     * The sigil's lightning column on the twelfth floor, struck over the view
     * from 5x21. Its pieces stack down the middle, each the mirror of the one
     * above, and a frame starts from either way round.
     */
    @Test
    fun `a lightning column struck down the middle of the view`() {
        listOf(false, true).forEach { firstMirrored ->
            checkGolden(
                "lightning-column-" + if (firstMirrored) "mirrored-first" else "plain-first",
                aLightningColumnOver("LEVEL12.INF", 5, 21, Direction.NORTH, ALightningColumn(firstMirrored)),
            )
        }
    }

    /**
     * A burning hands going off: six shapes across the bottom of the view,
     * three of them cut from the sheet and each drawn twice.
     *
     * One picture rather than a sequence, the fan having no frames — it is
     * drawn, held for two ticks, and taken off. What it is worth a picture for
     * is that the six abut: the outer pair reach the edges of the view and the
     * inner pair meet in the middle of it, so a coordinate a pixel out shows
     * here as a seam and nowhere else.
     */
    @Test
    fun `a burning hands flaring over a corridor`() =
        checkGolden("burning-hands", theFlamesOver("LEVEL2.INF", 3, 11, Direction.NORTH))

    /**
     * And over a monster, which the flame covers rather than standing behind:
     * it comes off the caster's own hands, so nothing in the room is in front
     * of it.
     */
    @Test
    fun `a burning hands flaring over a monster`() =
        checkGolden("burning-hands-over-a-monster", theFlamesOver("LEVEL3.INF", 3, 12, Direction.SOUTH))

    /**
     * Two champions carrying a blur, framed in red while the other two are
     * not — which is the whole of what a blur can be seen to do.
     *
     * Red rather than the mystic defence's green: the colour goes with the
     * party rather than with the spell, and turns green for every frame on
     * screen the moment a mystic defence is up. Two are framed and two are
     * bare so the picture says which champions carry it, not merely that
     * somebody does.
     */
    @Test
    fun `party panel with two of them blurred`() =
        checkGolden(
            "party-panel-blurred",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, blurred = listOf(0, 3)),
        )

    /**
     * A hastened party, every box framed yellow — haste reaches all six, so
     * unlike a blur there is nobody left bare to compare against.
     */
    @Test
    fun `party panel with all of them hastened`() =
        checkGolden(
            "party-panel-hastened",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, framedYellow = listOf(0, 1, 2, 3)),
        )

    /**
     * A bless, cast rather than drawn from a list: every box framed yellow
     * because the spell is over the party, with nothing naming the boxes.
     *
     * The picture is the hastened one — the frame is the same frame, and
     * saying so is the point, since a bless and a haste are a champion's own
     * spell and a spell over all of them and look identical. What this scene
     * guards is the path to it: cast the spell, and the four boxes come out
     * framed without anybody being told which.
     */
    @Test
    fun `party panel under a bless`() =
        checkGolden(
            "party-panel-blessed",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, cast = listOf(Spell.BLESS)),
        )

    /**
     * And the moment a prayer is read: the frames are up and its sparks have
     * not yet gone out, which is the only picture either spell has of its
     * own.
     */
    @Test
    fun `party panel the moment a prayer is cast`() =
        checkGolden(
            "party-panel-prayer-cast",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                cast = listOf(Spell.PRAYER),
                sparks = SparksOverTheParty(frame = 12),
            ),
        )

    /**
     * A shield up over the champion who read it: their box is framed and the
     * other five are not, which is the whole of what the spell can be seen to
     * do from the panel.
     *
     * Really cast rather than the frame being asked for by slot, so that the
     * picture says the spell reaches one box and no others.
     */
    @Test
    fun `party panel with a shield up`() =
        checkGolden(
            "party-panel-shield-spell",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, cast = listOf(Spell.SHIELD)),
        )

    /**
     * And the moment a suit of conjured armour is laid on somebody: the
     * sparks of the casting over their portrait and nobody else's.
     *
     * Frozen at a frame rather than rendered from a clock, as the other
     * casting is — these are the same thirty-two frames a spell over the
     * whole party uses, shown over one box.
     */
    @Test
    fun `party panel the moment a suit of armour is laid on`() =
        checkGolden(
            "party-panel-armour-laid-on",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                cast = listOf(Spell.ARMOUR),
                sparks = SparksOverTheParty(frame = 12, over = PartySlot(0)),
            ),
        )

    /**
     * A protection from evil over all six: every box framed the defensive
     * colour, where the single-target one frames the one it was laid on.
     *
     * The pair are worth a picture each. Six boxes and one box is the whole
     * visible difference between the two spells — they are the same two off
     * the roll for the same length of time — so the two scenes side by side
     * are what says which was cast.
     */
    @Test
    fun `party panel under a protection from evil over all six`() =
        checkGolden(
            "party-panel-protection-ten-feet",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                cast = listOf(Spell.PROTECTION_FROM_EVIL_TEN_FEET),
            ),
        )

    /** And the one it is laid on alone, which is the other half of that pair. */
    @Test
    fun `party panel under a protection from evil on one champion`() =
        checkGolden(
            "party-panel-protection-one",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                cast = listOf(Spell.PROTECTION_FROM_EVIL),
            ),
        )

    /**
     * A slow poison on a poisoned champion: the name still red, because they
     * are not cured, and the box framed yellow, because the bites have stopped.
     * The second champion is poisoned with nothing on them, to read it against.
     */
    @Test
    fun `party panel with a slow poison on one of two poisoned`() =
        checkGolden(
            "party-panel-slow-poison",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                poisoned = listOf(0, 1),
                cast = listOf(Spell.SLOW_POISON),
            ),
        )

    /**
     * One champion under a shield and a haste at once: the two frames are
     * wanted together and neither wins, so the border alternates between the
     * defensive colour and the other one.
     *
     * Both really cast rather than the frames being asked for by slot, which
     * is what makes this say the two spells land on the same box — and the
     * two are chosen from opposite sides of the list, so a spell moved to the
     * wrong frame shows here as a plain border rather than a dashed one.
     */
    @Test
    fun `party panel with a shield and a haste on the same champion`() =
        checkGolden(
            "party-panel-shield-and-haste",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                cast = listOf(Spell.SHIELD, Spell.HASTE),
            ),
        )

    /**
     * And a champion under both at once, whose border alternates between the
     * two rather than one winning.
     *
     * The first is blurred and hastened, the second only hastened, the third
     * only blurred — so the picture says what each of the three looks like
     * side by side, which is the only way to tell that the dashed one is a
     * third thing and not a bad draw of one of the others.
     */
    @Test
    fun `party panel with one of them under two spells`() =
        checkGolden(
            "party-panel-two-spells",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                blurred = listOf(0, 2),
                framedYellow = listOf(0, 1),
            ),
        )

    /**
     * The first champion's second hand charged by a shocking grasp: the hand
     * is empty, as a charged hand always is, and shows the charge glowing
     * where the empty hand would be.
     */
    @Test
    fun `party panel with a hand charged`() =
        checkGolden(
            "party-panel-charged-hand",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                lendingTo = 0 to ItemIndex(ItemIndex.NOTHING),
                charged = mapOf((0 to 1) to Spell.SHOCKING_GRASP),
            ),
        )

    /**
     * And the same hand charged by a flame blade, which is a weapon rather
     * than a touch and shows a different thing in the hand for it.
     */
    @Test
    fun `party panel with a hand holding a flame blade`() =
        checkGolden(
            "party-panel-flame-blade",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                lendingTo = 0 to ItemIndex(ItemIndex.NOTHING),
                charged = mapOf((0 to 1) to Spell.FLAME_BLADE),
            ),
        )

    /**
     * A party with two of their number hidden, which darkens the face rather
     * than framing the box: the only one of the spells on a champion that is
     * shown inside their portrait instead of around it.
     *
     * Two hidden and two bare, side by side, because a face dragged most of
     * the way to black is the sort of change that looks like a bad palette
     * until there is an untouched face next to it.
     */
    @Test
    fun `party panel with two of them hidden`() =
        checkGolden(
            "party-panel-hidden",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, unseen = listOf(0, 2)),
        )

    /**
     * And a hidden champion who is also blurred, to show the two do not get
     * in each other's way: the box is framed and the face inside it is gone.
     */
    @Test
    fun `party panel with a hidden champion under another spell`() =
        checkGolden(
            "party-panel-hidden-and-blurred",
            partyOver(
                level = "LEVEL4.INF",
                x = 15,
                y = 11,
                unseen = listOf(0, 1),
                blurred = listOf(1),
            ),
        )

    /** The sparks a spell on the whole party throws over the portraits, midway through. */
    @Test
    fun `party panel sparkling from a spell on all of them`() =
        checkGolden(
            "party-panel-sparks-over-the-party",
            partyOver(level = "LEVEL4.INF", x = 15, y = 11, sparks = SparksOverTheParty(frame = 12)),
        )

    /**
     * The same sparks held over one box — a mending laid on one champion —
     * walked through the whole of their burning.
     *
     * Thirty-two frames, but only eight pictures: which of the four sparks is
     * lit and how brightly is two bits of one word per four frames, so a frame
     * out of each word is the whole animation and the ones between are the
     * same picture again. Frozen at one a word, these are every state the
     * sparks have, in order, with the five boxes beside them staying dark
     * throughout.
     */
    @Test
    fun `the sparks over one champion, at each of their phases`() {
        (0 until SparksOverTheParty.FRAMES step SparksOverTheParty.FRAMES_A_WORD)
            .forEach { frame ->
                checkGolden(
                    "party-panel-sparks-phase-$frame",
                    partyOver(
                        level = "LEVEL4.INF", x = 15, y = 11,
                        sparks = SparksOverTheParty(frame = frame, over = PartySlot(3)),
                    ),
                )
            }
    }

    /**
     * A fireball going off two squares up the corridor, frozen at three
     * moments of its burning.
     *
     * The sparks are thrown by dice, so the dice here are fixed rather than
     * rolled: a burst rendered from a clock would be a different picture every
     * run and could never be compared with anything.
     */
    private fun aBurst(
        afterTurns: Int,
        burning: List<Int> = Burst.LIKE_FIRE,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel("LEVEL2.INF").getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, 3, 12, Direction.NORTH)]

        var burst = Burst.of(Location(3, 10), seededDice(), burning = burning)
        repeat(afterTurns) { burst = burst.onward(steps = 1) }

        repository.renderPosition(
            items = dungeonItems,
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = 3,
            playerY = 12,
            direction = Direction.NORTH,
            bursting = listOf(burst),
        ).getOrThrow()
    }

    /**
     * Dice that roll differently every time but the same on every run.
     *
     * A burst is thirty-five sparks thrown at random, so real dice would draw
     * a different picture each run and there would be nothing to compare; dice
     * that always land the same would throw all thirty-five to one pixel and
     * there would be nothing to look at. These are neither.
     */
    private fun seededDice(): Dice {
        var seed = 1L
        return Dice { times, pips, modifier ->
            var total = modifier
            repeat(times) {
                seed = (seed * 6364136223846793005L + 1442695040888963407L)
                total += ((seed ushr 33) % pips).toInt() + 1
            }
            total
        }
    }

    /** So the goldens sort into the order the animation runs in. */
    private fun Int.twoDigits() = toString().padStart(2, '0')

    /**
     * And one that went off on the party themselves, which is a different
     * throw: half again as many sparks, three times as hard, and much less of
     * it upward — so it sprays across the view rather than arcing down it.
     */
    private fun aBurstOnTheParty(afterTurns: Int): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel("LEVEL2.INF").getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, 3, 12, Direction.NORTH)]

        var burst = Burst.of(Location(3, 12), seededDice(), inYourFace = true)
        repeat(afterTurns) { burst = burst.onward(steps = 1) }

        repository.renderPosition(
            items = dungeonItems,
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = 3,
            playerY = 12,
            direction = Direction.NORTH,
            bursting = listOf(burst),
        ).getOrThrow()
    }

    /**
     * A fireball going off down the corridor, every step of it.
     *
     * Sampling a burst at three moments says the three moments are right and
     * nothing about the arc between them, which is the whole of what a burst
     * is: thirty-five sparks thrown out and up, slowing, falling back
     * steeper, bouncing off the floor at half the speed, and going out
     * through thirteen colours as they go. A frame wrong in the middle of
     * that is invisible to any test that only looks at the ends.
     *
     * It goes out after fifty-eight steps and the last is drawn dark, which
     * is why the range runs one past it.
     */
    @Test
    fun `a fireball down the corridor, every step`() {
        (0..BURNS_FOR).forEach { step ->
            checkGolden("burst-step-${step.twoDigits()}", aBurst(step))
        }
    }

    /**
     * And one going off on the party themselves, which is thrown differently:
     * half again as many sparks, three times as hard, and much less of it
     * upward.
     */
    @Test
    fun `a fireball in your face, every step`() {
        (0..BURNS_IN_YOUR_FACE_FOR).forEach { step ->
            checkGolden("burst-near-step-${step.twoDigits()}", aBurstOnTheParty(step))
        }
    }

    /**
     * A bolt of lightning going off, which looks nothing like a fireball.
     *
     * The colours a burst runs through are a table, and there are three of
     * them: lightning and ice take the one that goes white, blue and pale
     * rather than red and orange, and it is three colours shorter — so this
     * burst is not only another colour but a shorter one, out in
     * forty-four steps against the fireball's fifty-eight.
     */
    @Test
    fun `lightning going off, every step`() {
        (0..LIGHTNING_BURNS_FOR).forEach { step ->
            checkGolden(
                "burst-lightning-step-${step.twoDigits()}",
                aBurst(step, Burst.LIKE_LIGHTNING),
            )
        }
    }

    /** And the third of them, dimmer than either and what a magic missile leaves. */
    @Test
    fun `a magic missile going off, every step`() {
        (0..A_MISSILE_BURNS_FOR).forEach { step ->
            checkGolden(
                "burst-missile-step-${step.twoDigits()}",
                aBurst(step, Burst.LIKE_A_MISSILE),
            )
        }
    }

    /**
     * A trap's bolt coming up the corridor, one square away and three.
     *
     * It is drawn down the middle of the square at the height of the party's
     * eyes rather than stood on the floor, and only its size says how far off
     * it is — so the pair of these is what shows it approaching.
     */
    @Test
    fun `a bolt in the air one square off`() =
        checkGolden("bolt-one-square-off", aBoltInFlight("LEVEL2.INF", 3, 11, Direction.NORTH, 1))

    /**
     * And one crossing the view rather than coming down it. There is one
     * picture of a burst and it is drawn the same way round whichever way it
     * is going, so what says it is passing is where it is, not how it looks.
     */
    @Test
    fun `a bolt crossing the view from the side`() =
        checkGolden(
            "bolt-from-the-side",
            aBoltInFlight(
                "LEVEL2.INF", 3, 12, Direction.NORTH,
                boltAt = Location(4, 10),
                going = Direction.WEST,
            ),
        )

    @Test
    fun `a bolt in the air three squares off`() =
        checkGolden("bolt-three-squares-off", aBoltInFlight("LEVEL2.INF", 3, 11, Direction.NORTH, 3))

    /**
     * A flame strike as a champion throws one, which is a fireball to look at
     * and differs only in what it rolls where it lands.
     *
     * Worth a picture even so. It is the spell's own bolt being looked up
     * rather than a bolt handed over, so this is what would catch a flame
     * strike quietly becoming motes or lightning.
     */
    @Test
    fun `a flame strike cast down the corridor`() {
        (2 downTo 1).forEach { squaresOff ->
            checkGolden(
                "spell-flame-strike-$squaresOff",
                aSpellInFlight(Spell.FLAME_STRIKE, squaresOff),
            )
        }
    }

    /** And an acid arrow, which is the one spell drawn as a thing rather than a light. */
    @Test
    fun `an acid arrow cast down the corridor`() {
        (2 downTo 1).forEach { squaresOff ->
            checkGolden(
                "spell-acid-arrow-$squaresOff",
                aSpellInFlight(Spell.MELFS_ACID_ARROW, squaresOff),
            )
        }
    }

    /**
     * An arrow going away down the corridor, which is what the party see of
     * one they have just loosed: the fletching, and nothing else.
     */
    @Test
    fun `an arrow flying away`() =
        checkGolden("arrow-flying-away", anArrowInFlight(going = Direction.NORTH))

    /** And one coming back at them, which is the head rather than the feathers. */
    @Test
    fun `an arrow coming at the party`() =
        checkGolden("arrow-coming-back", anArrowInFlight(going = Direction.SOUTH))

    /**
     * One crossing the view instead, which has no shape of its own: nobody
     * drew an arrow side-on in the air, so the picture of it lying on a floor
     * is what serves, and this is the scene that says so.
     */
    @Test
    fun `an arrow crossing the view`() =
        checkGolden("arrow-crossing", anArrowInFlight(going = Direction.EAST))

    /**
     * The champion on the left of the rank looses one, which is drawn down
     * the left of the corridor and the way round the sheet has it.
     */
    @Test
    fun `an arrow loosed from the left`() =
        checkGolden(
            "arrow-from-the-left",
            anArrowInFlight(going = Direction.NORTH, from = SquarePlace.NORTH_WEST),
        )

    /**
     * And the one on the right, whose arrow is the same picture turned over:
     * there is one of each shape and it is drawn leaning the one way, so the
     * side it is on is what decides which way it leans.
     */
    @Test
    fun `an arrow loosed from the right`() =
        checkGolden(
            "arrow-from-the-right",
            anArrowInFlight(going = Direction.NORTH, from = SquarePlace.NORTH_EAST),
        )

    /**
     * One shot back at the party from a corner, which is what a monster with
     * a bow does and the case the rule is easiest to get backwards on: the
     * side that turns the picture over is the side of its own line of travel,
     * so a thing coming at the party leans the opposite way to one leaving on
     * the same side of the corridor.
     */
    @Test
    fun `an arrow shot back at the party from a corner`() =
        checkGolden(
            "arrow-coming-back-from-a-corner",
            anArrowInFlight(going = Direction.SOUTH, from = SquarePlace.NORTH_WEST),
        )

    /**
     * A dart, which keeps its own pair of shapes rather than sharing the
     * arrow's. Here is one going away, which is what a champion throwing it
     * sees.
     */
    @Test
    fun `a dart flying away`() =
        checkGolden("dart-flying-away", aDartInFlight(going = Direction.NORTH))

    /**
     * And one coming the other way, which is what the party see of a dart
     * thrown at them — the one of these two that a monster does.
     */
    @Test
    fun `a dart thrown at the party`() =
        checkGolden("dart-coming-back", aDartInFlight(going = Direction.SOUTH))

    /** And one thrown from the right of the rank, turned over like the arrow. */
    @Test
    fun `a dart thrown from the right`() =
        checkGolden(
            "dart-from-the-right",
            aDartInFlight(going = Direction.NORTH, from = SquarePlace.NORTH_EAST),
        )

    /**
     * A bolt and a monster on the same square, which is the only picture that
     * says which of them is in front.
     *
     * The game draws a row in a fixed order — what lies on the floor, the
     * door, the monsters, then whatever is flying, then the teleporter — so a
     * bolt about to strike something is drawn over it and reads as about to
     * strike it. Drawn the other way round it reads as already past, or as
     * not there at all where the monster fills the square.
     *
     * Nothing else here has both on one square, so nothing else could catch
     * that order going wrong.
     */
    @Test
    fun `a bolt passes in front of what it is about to hit`() =
        checkGolden(
            "bolt-over-a-monster",
            aBoltInFlight(
                "LEVEL2.INF", 3, 11, Direction.NORTH,
                squaresOff = 1,
                looksLike = ConjuredBolt.LIKE_ICE,
                standing = listOf(aMonsterOn(Location(3, 10))),
            ),
        )

    /** One of the second floor's own, stood where the test wants it. */
    private fun aMonsterOn(where: Location) = MonsterInstance(
        index = MonsterSlot(0),
        unit = 0,
        location = where,
        place = SquarePlace.MIDDLE,
        direction = Direction.SOUTH,
        type = MonsterTypeId(0),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
    )

    /**
     * The other three conjured bolts coming down the same corridor.
     *
     * Four of them sit in a column of their own on the sheet everything in
     * flight is cut from, and which spell takes which is a table in the game.
     * Drawing one for another is the kind of mistake nothing but a picture
     * catches: a bolt of lightning is not a fireball, and the ice storm is
     * the fireball's shape in the colours of the lightning.
     */
    @Test
    fun `each of the conjured bolts coming down the corridor`() {
        ConjuredBolt.entries.filter { it != ConjuredBolt.LIKE_FIRE }.forEach { bolt ->
            val called = bolt.name.removePrefix("LIKE_").removePrefix("A_").lowercase()

            (3 downTo 0).forEach { squaresOff ->
                checkGolden(
                    "bolt-$called-$squaresOff",
                    aBoltInFlight(
                        "LEVEL2.INF", 3, 11, Direction.NORTH,
                        squaresOff = squaresOff,
                        looksLike = bolt,
                    ),
                )
            }
        }
    }

    /**
     * A bolt coming the length of the corridor, every step of the way.
     *
     * It crosses a square in two: in at the near end and on to the far one,
     * and the two are drawn at different sizes because how big it is is the
     * only thing that says how far off it is. Three squares of corridor and
     * the party's own square make eight positions, and a bolt that grows
     * wrongly between any two of them is a bolt that reads as jumping.
     *
     * This is the shot a monster takes, drawn from the far end of what it can
     * reach — three squares — down onto the party.
     */
    @Test
    fun `a bolt down the whole corridor, every step`() {
        (3 downTo 0).forEach { squaresOff ->
            // the far end of the square is the end it leaves by, and going
            // south that is the near side of it as the party see it
            listOf(SquarePlace.NORTH_WEST to "far", SquarePlace.SOUTH_WEST to "near")
                .forEach { (end, which) ->
                    checkGolden(
                        "bolt-corridor-$squaresOff-$which",
                        aBoltInFlight(
                            "LEVEL2.INF", 3, 11, Direction.NORTH,
                            squaresOff = squaresOff,
                            over = end,
                        ),
                    )
                }
        }
    }

    /**
     * A beholder's ray crossing an empty square to reach the party.
     *
     * The scene is the one that is hard to read while playing: something too
     * big for a corner two squares off, one empty square between, and the ray
     * coming down it. Every step of the crossing is frozen — both ends of the
     * beholder's own square, both ends of the empty one, and the party's.
     *
     * What the pictures are for is the size. A row has one size and the whole
     * of a square is drawn at it, so the ray is seen small over the beholder,
     * a size larger over the gap, and larger again on the party's own square.
     *
     * One frame a square is enough, and that is the point of it: a ray is
     * drawn down the middle whatever quarter it is really on, so the two ends
     * of a square are the same picture and freezing both would prove nothing.
     * The last of the three never happens in play either — a ray aimed at the
     * party hits on arrival and is gone before anything draws it — so it is
     * here as the size that is missing rather than as a thing anybody sees.
     */
    @Test
    fun `a beholder's ray coming across an empty square`() {
        (2 downTo 0).forEach { squaresOff ->
            checkGolden(
                "ray-across-a-gap-$squaresOff",
                aBoltInFlight(
                    "LEVEL2.INF", 3, 11, Direction.NORTH,
                    squaresOff = squaresOff,
                    looksLike = ConjuredBolt.LIKE_MOTES,
                    standing = listOf(aMonsterOn(Location(3, 9))),
                ),
            )
        }
    }

    /**
     * And the one spell that is not drawn down the middle, at both ends of a
     * square, which is where the difference shows.
     *
     * Two of the fourteen keep the quarter they are really crossing — the two
     * drawn as a line rather than as a ball — and a lightning bolt is the one
     * a monster ever fires. These two frames are the only proof that the
     * centring is applied to some and not all: everything else in flight
     * renders the same at both ends of a square, so nothing else can tell a
     * rule that centres selectively from one that centres everything.
     */
    @Test
    fun `a lightning bolt keeps the side of the square it is crossing`() {
        listOf(SquarePlace.NORTH_WEST to "near", SquarePlace.SOUTH_WEST to "far")
            .forEach { (end, which) ->
                checkGolden(
                    "bolt-lightning-side-$which",
                    aBoltInFlight(
                        "LEVEL2.INF", 3, 11, Direction.NORTH,
                        squaresOff = 1,
                        over = end,
                        spell = MonsterSpell.LIGHTNING_BOLT,
                    ),
                )
            }
    }

    /**
     * An acid arrow the party cast, every place it is over on its way down
     * the corridor, from a champion on each side of the party.
     *
     * Flown rather than placed: the arrow is loosed the way a casting looses
     * it and moved by the same steps as in play, and a frame is frozen each
     * time it comes over a new quarter. It keeps the side it was cast from,
     * so the frames are the only thing that shows it crossing to the other
     * side or drawn down the middle on the way.
     */
    @Test
    fun `an acid arrow cast down the corridor, every step`() {
        listOf(PartySlot(0) to "left", PartySlot(3) to "right").forEach { (caster, side) ->
            theFlightOf(Spell.MELFS_ACID_ARROW, caster).forEachIndexed { step, frame ->
                checkGolden("acid-arrow-$side-$step", frame)
            }
        }
    }

    /** One frame for each quarter the spell comes over, as [caster] casts it from the party's square. */
    private fun theFlightOf(spell: Spell, caster: PartySlot): List<ViewPort> = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel("LEVEL2.INF").getOrThrow()
        val at = Location(3, 11)
        val sublevel = inf.subLevels[inf.subLevelAt(0, at.x, at.y, Direction.NORTH)]
        val thrown = requireNotNull(spell.throws)

        var world = GameState(party = PartyState(at, Direction.NORTH))
            .arrivingAt(level = 2, places = emptyList(), maz = sublevel.maz)
            .copy(
                monsters = emptyList(),
                inFlight = listOf(
                    Projectile(
                        what = null,
                        at = at,
                        place = caster.standsIn.onASquareFacing(Direction.NORTH),
                        going = Direction.NORTH,
                        squaresLeft = thrown.flies.reach,
                        thrownBy = Projectile.Thrower.AChampion(caster),
                        harm = thrown.dealtBy(ThrownSpell.AS_READ_FROM_A_SCROLL),
                        spell = thrown.flies,
                    ),
                ),
            )
        val flight = Flight(sublevel = sublevel, level = 2)

        val frames = mutableListOf<ViewPort>()
        var last: Pair<Location, SquarePlace>? = null
        repeat(FLIGHT_STEPS) {
            val flying = world.inFlight.singleOrNull() ?: return@repeat
            val over = flying.at to flying.place
            if (over != last && frames.size < FLIGHT_FRAMES) {
                frames += repository.renderPosition(
                    items = dungeonItems,
                    monsters = emptyList(),
                    sublevel = sublevel,
                    playerX = at.x,
                    playerY = at.y,
                    direction = Direction.NORTH,
                    inFlight = world.inFlight,
                ).getOrThrow()
                last = over
            }
            world = flight.onward(world).world
        }
        frames
    }

    /**
     * The sparks a casting throws about the room, at four points of their life.
     *
     * Sixteen places, fixed in the view rather than anywhere in the corridor,
     * each showing one of three pictures or none. They light in a spreading
     * wave and go out the same way, so the four frames here are a beginning,
     * two middles and an end — one frame alone would say nothing about whether
     * the wave moves.
     */
    @Test
    fun `the sparks of a casting`() {
        listOf(0, 8, 20, 36).forEach { frame ->
            checkGolden(
                "sparks-$frame",
                sparkling("LEVEL2.INF", 3, 11, Direction.NORTH, frame),
            )
        }
    }

    private fun sparkling(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        frame: Int,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()

        repository.renderPosition(
            items = dungeonItems,
            monsters = emptyList(),
            sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)],
            playerX = x,
            playerY = y,
            direction = direction,
            sparkling = SparksInTheRoom(frame),
        ).getOrThrow()
    }

    /** @param messages the level's own message ids, each with the ink to write it in. */
    private fun messagesOver(
        level: String,
        x: Int,
        y: Int,
        messages: List<Pair<Int, Int>>,
    ): BufferedImage =
        runBlocking {
            val resources = ResourceRepositoryImpl()
            val cps = CpsRepositoryImpl(resources)
            val repository = repository()
            val inf = repository.loadLevel(level).getOrThrow()
            val sublevel = inf.subLevels[0]

            val viewPort = repository.renderPosition(
                items = dungeonItems,
                monsters = inf.monsterInstances,
                sublevel = sublevel,
                playerX = x,
                playerY = y,
                direction = Direction.NORTH,
            ).getOrThrow()

            PlayField(
                background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
                decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
                palette = sublevel.palette,
                font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow(),
            ).render(
                viewPort = viewPort,
                direction = Direction.NORTH,
                messages = messages.mapNotNull { (id, ink) ->
                    inf.message(MessageId(id))?.let { PlayField.Message(it, PaletteIndex(ink)) }
                },
            ).toImage()
        }

    private fun dialogueOver(
        level: String,
        x: Int,
        y: Int,
        picture: String? = null,
        sourceLeft: Int = 0,
        sourceTop: Int = 0,
        goes: DialogueScene.PictureFrame = DialogueScene.PictureFrame.SPEAKER,
        textId: Int? = null,
        message: Int? = null,
        buttons: List<String> = emptyList(),
        direction: Direction = Direction.NORTH,
        waitsToBeRead: Boolean = false,
        readOff: DialogueScene.ReadOff.Written = DialogueScene.ReadOff.TheStripBelow,
        subLevel: Int = 0,
        withTheParty: Boolean = false,
    ): BufferedImage = runBlocking {
        val resources = ResourceRepositoryImpl()
        val cps = CpsRepositoryImpl(resources)
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[subLevel]

        val viewPort = repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
        ).getOrThrow()

        val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()

        // a question's words come from the shared text file; a line a script
        // writes into the box is one of the level's own messages
        val text = textId
            ?.let { DialogueTextRepositoryImpl(resources).text(DialogueTextId(it)).getOrThrow().first }
            ?: message?.let { inf.message(MessageId(it)) }
            ?: ""

        val saved = if (!withTheParty) null else OriginalSaveRepositoryImpl(resources)
            .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .getOrThrow()
        val world = saved?.let { GameState(party = it.standing, items = it.items) }

        PlayField(
            background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
            decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
            palette = sublevel.palette,
            font = font,
            itemIcons = if (withTheParty) cps.loadCps("ITEMICN.CPS").getOrThrow() else null,
            itemTypes = if (withTheParty) ItemTypesRepositoryImpl(resources).loadItemTypes().getOrThrow() else null,
        ).render(
            viewPort = viewPort,
            direction = Direction.NORTH,
            party = saved?.party.orEmpty(),
            portraits = if (withTheParty) cps.loadCps("CHARGENA.CPS").getOrThrow() else null,
            metPortraits = if (withTheParty) cps.loadCps(NpcMeeting.FACES).getOrThrow() else null,
            carrying = { slot -> world?.item(slot) },
            dialogue = DialogueScene.layout(
                frame = cps.loadCps("BORDER.CPS").getOrThrow(),
                portrait = picture?.let {
                    DialogueScene.Picture(
                        cps = cps.loadCps(it).getOrThrow(),
                        sourceLeft = sourceLeft,
                        sourceTop = sourceTop,
                        goes = goes,
                    )
                },
                text = text,
                buttonLabels = buttons,
                font = font,
                waitsToBeRead = waitsToBeRead,
                readOff = readOff,
            ),
        ).toImage()
    }

    /** A map held up: the sheet's own corner, in the frame, with nothing written. */
    private fun mapOver(level: String, x: Int, y: Int, map: OnAParchment.Map): BufferedImage =
        runBlocking {
            val resources = ResourceRepositoryImpl()
            val cps = CpsRepositoryImpl(resources)
            val repository = repository()
            val inf = repository.loadLevel(level).getOrThrow()
            val sublevel = inf.subLevels[0]

            val viewPort = repository.renderPosition(
                items = dungeonItems,
                monsters = inf.monsterInstances,
                sublevel = sublevel,
                playerX = x,
                playerY = y,
                direction = Direction.NORTH,
            ).getOrThrow()

            PlayField(
                background = cps.loadCps("PLAYFLD.CPS").getOrThrow(),
                decorations = cps.loadCps("DECORATE.CPS").getOrThrow(),
                palette = sublevel.palette,
                font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow(),
            ).render(
                viewPort = viewPort,
                direction = Direction.NORTH,
                dialogue = DialogueScene.aPicture(
                    frame = cps.loadCps("BORDER.CPS").getOrThrow(),
                    picture = DialogueScene.Picture(
                        cps = cps.loadCps(OnAParchment.Map.SHEET).getOrThrow(),
                        sourceLeft = map.sourceLeft,
                        sourceTop = map.sourceTop,
                        goes = DialogueScene.PictureFrame.SPEAKER,
                    ),
                ),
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

    /**
     * The wall with the button on it, and the same wall after the button has
     * been clicked: the script opens it into a teleporter.
     */
    @Test
    fun `level5 wall with a button`() =
        checkGolden(
            "level5-button",
            renderAfterClicking("LEVEL5.INF", number = 5, x = 10, y = 8, clicked = null),
        )

    @Test
    fun `level5 wall opened by its button`() =
        checkGolden(
            "level5-button-clicked",
            renderAfterClicking(
                "LEVEL5.INF",
                number = 5,
                x = 10,
                y = 8,
                clicked = Location(9, 8),
            ),
        )

    /**
     * The other half of the teleporter's flicker. Nothing but the sparks may
     * differ between this and `level5-button-clicked`.
     */
    @Test
    fun `level5 teleporter on the other half of its pulse`() =
        checkGolden(
            "level5-teleporter-traded",
            renderAfterClicking(
                "LEVEL5.INF",
                number = 5,
                x = 10,
                y = 8,
                clicked = Location(9, 8),
                pulse = TeleporterPulse.TRADED,
            ),
        )

    /**
     * The same teleporter a square further back, where it wears the middle of
     * the three hazes. The corridor turns before the third, so the smallest
     * haze has nowhere on this level to be seen from.
     */
    @Test
    fun `level5 teleporter two squares back`() =
        checkGolden(
            "level5-teleporter-two-back",
            renderAfterClicking(
                "LEVEL5.INF",
                number = 5,
                x = 11,
                y = 8,
                clicked = Location(9, 8),
            ),
        )

    /**
     * Renders what the party see, having clicked the wall of [clicked] if
     * anything — the click runs that square's script, which is what changes
     * the wall.
     */
    private fun renderAfterClicking(
        level: String,
        number: Int,
        x: Int,
        y: Int,
        clicked: Location?,
        pulse: TeleporterPulse = TeleporterPulse.AS_LAID_OUT,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[0]

        val standing = GameState(
            party = PartyState(Location(x, y), Direction.WEST),
            monsters = inf.monsterInstances,
        ).arrivingAt(number, inf.monsterInstances, sublevel.maz)

        val world = if (clicked == null) {
            standing
        } else {
            LevelScriptRunner(inf.script, level = number).onEvent(
                triggers = inf.triggers,
                event = ScriptEvent.WALL_CLICKED,
                state = standing,
                at = clicked,
            ).state
        }

        repository.renderPosition(
            items = dungeonItems,
            monsters = world.monsters,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = Direction.WEST,
            wallAt = { at, side -> world.wall(number, at, side) },
            pulse = pulse,
        ).getOrThrow()
    }

    private fun repository(): ViewConeRepositoryImpl {
        val resources = ResourceRepositoryImpl()
        val palRepository = PalRepositoryImpl(resources)
        val cpsRepository = CpsRepositoryImpl(resources)
        return ViewConeRepositoryImpl(
            infRepository = InfRepositoryImpl(
                resourceRepository = resources,
                mazRepository = MazRepositoryImpl(resources),
                vmpRepository = VmpRepositoryImpl(resources),
                vcnRepository = VcnRepositoryImpl(resources),
                palRepository = palRepository,
                cpsRepository = cpsRepository,
                decRepository = DecRepositoryImpl(resources),
            ),
            cpsRepository = cpsRepository,
            dcrRepository = DcrRepositoryImpl(resources),
        )
    }

    /**
     * Renders the frame a square's trigger script puts up rather than the level
     * as loaded, so a scene the party is walked into — a monster conjured, the
     * party spun round to face it — is drawn the way the player meets it.
     *
     * A script says when it wants to be seen, so the frame drawn here is the
     * one it drew first. Everything after that is the conversation, which a
     * golden has no way to click through.
     */
    private fun renderAfterStepping(
        level: String,
        number: Int,
        x: Int,
        y: Int,
        direction: Direction,
        /** The buttons to click, in order, for a script that asks its way along. */
        answers: List<Int> = emptyList(),
        /** Which frame the script drew to render; [LAST_FRAME] takes its final one. */
        frame: Int = 0,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()

        val stage = RecordingStage(answers)
        val stepped = LevelScriptRunner(inf.script, level = number).onEvent(
            triggers = inf.triggers,
            event = ScriptEvent.PARTY_ENTERED,
            state = GameState(
                party = PartyState(Location(x, y), direction),
                monsters = inf.monsterInstances,
            ),
            stage = stage,
        )
        val wanted = if (frame == LAST_FRAME) stage.shown.lastIndex else frame
        val world = stage.shown.getOrNull(wanted) ?: stepped.state

        repository.renderPosition(
            items = dungeonItems,
            monsters = world.monsters,
            sublevel = inf.subLevels[0],
            playerX = world.party.position.x,
            playerY = world.party.position.y,
            direction = world.party.facing,
        ).getOrThrow()
    }

    /**
     * The same view with some faces set to a byte the level does not hold, so a
     * door a level keeps fully open can be seen as a panel.
     *
     * @param instead the byte to use at a face, or null to take the level's own
     */
    private fun renderFrame(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        monsters: (List<MonsterInstance>) -> List<MonsterInstance> = { it },
        instead: (Location, WallSide) -> WallByte?,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        repository.renderPosition(
            items = dungeonItems,
            monsters = monsters(inf.monsterInstances.arrivingIn(sublevel.index)),
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
            wallAt = { at, side ->
                instead(at, side)?.let { Maz.WallType.of(it) }
                    ?: sublevel.maz.square(at).getWall(side)
            },
        ).getOrThrow()
    }

    /**
     * The cone of cold's swirl over a corridor, stepped to an explicit frame.
     *
     * Thrown from a seeded draw rather than a random one, so the same hundred
     * and fifty sparks land in the same places every run — a swirl made from
     * chance cannot be frozen as a picture otherwise.
     */
    private fun aLightningColumnOver(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        column: ALightningColumn,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
            lightning = column,
        ).getOrThrow()
    }

    private fun aVortexOver(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        afterFrames: Int,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        val viewPort = repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
        ).getOrThrow()

        var vortex = AVortex.thrown(Random(A_KNOWN_THROW))
        repeat(afterFrames) { vortex = vortex.stepped() }

        viewPort.drawVortex(vortex)
        viewPort
    }

    /**
     * The fan of flame a burning hands throws up, which has one frame and so
     * needs no moment choosing.
     */
    private fun theFlamesOver(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        repository.renderPosition(
            items = dungeonItems,
            monsters = inf.monsterInstances,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
            flames = AFanOfFlame,
        ).getOrThrow()
    }

    /**
     * A bolt in the air on the square [squaresOff] ahead of the party, which
     * is the only thing this draws that is not standing on a floor.
     */
    private fun aBoltInFlight(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        squaresOff: Int = 0,
        boltAt: Location? = null,
        going: Direction? = null,
        over: SquarePlace = SquarePlace.MIDDLE,
        looksLike: ConjuredBolt = ConjuredBolt.LIKE_FIRE,
        standing: List<MonsterInstance> = emptyList(),
        // Given only where the scene is about a spell being one rather than
        // about the picture: it is what says whether the thing is drawn down
        // the middle or over the quarter it is on.
        spell: MonsterSpell? = null,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        val at = boltAt ?: run {
            var walked = Location(x, y)
            repeat(squaresOff) { walked = direction.oneStepFrom(walked) }
            walked
        }

        repository.renderPosition(
            items = dungeonItems,
            monsters = standing,
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
            inFlight = listOf(
                Projectile(
                    what = null,
                    at = at,
                    place = over,
                    going = going
                        ?: Direction.entries[(direction.ordinal + 2) % Direction.entries.size],
                    thrownBy = Projectile.Thrower.TheLevel,
                    spell = spell,
                    looksLike = spell?.looksLike ?: looksLike,
                ),
            ),
        ).getOrThrow()
    }

    /**
     * An arrow in the air one square up the corridor, travelling [going].
     *
     * The party look north down it, so the three ways an arrow can be going
     * are away from them, at them, and across — which is the whole of what
     * decides the picture it is drawn with.
     */
    private fun anArrowInFlight(going: Direction, from: SquarePlace = SquarePlace.MIDDLE) =
        aThingInFlight(ARROWS, going, from)

    private fun aDartInFlight(going: Direction, from: SquarePlace = SquarePlace.MIDDLE) =
        aThingInFlight(DARTS, going, from)

    private fun aThingInFlight(
        kind: ItemTypeId,
        going: Direction,
        from: SquarePlace = SquarePlace.MIDDLE,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel("LEVEL2.INF").getOrThrow()
        val facing = Direction.NORTH
        val standingOn = Location(3, 11)
        val sublevel = inf.subLevels[inf.subLevelAt(0, standingOn.x, standingOn.y, facing)]

        repository.renderPosition(
            items = dungeonItems,
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = standingOn.x,
            playerY = standingOn.y,
            direction = facing,
            inFlight = listOf(
                Projectile(
                    what = theFirst(kind),
                    at = facing.oneStepFrom(standingOn),
                    place = from,
                    going = going,
                    thrownBy = Projectile.Thrower.AChampion(PartySlot(0)),
                ),
            ),
        ).getOrThrow()
    }

    /** Whichever of the dungeon's is the first of its kind; one is like another. */
    private fun theFirst(kind: ItemTypeId) =
        ItemIndex(dungeonItems.indexOfFirst { it.type == kind })

    /**
     * A spell in the air, built the way a champion casting one builds it.
     *
     * Every other bolt here is drawn from a [ConjuredBolt] handed straight to
     * the renderer, which says what a picture looks like and nothing about
     * which spell wears it. This goes the whole way round instead — the spell
     * names what it throws, that names the bolt, and the bolt is looked up —
     * so a spell pointed at the wrong picture is caught here and nowhere else.
     */
    private fun aSpellInFlight(spell: Spell, squaresOff: Int): ViewPort = runBlocking {
        val thrown = spell.throws ?: error("${spell.name} throws nothing")
        val repository = repository()
        val inf = repository.loadLevel("LEVEL2.INF").getOrThrow()
        val facing = Direction.NORTH
        val standingOn = Location(3, 11)
        val sublevel = inf.subLevels[inf.subLevelAt(0, standingOn.x, standingOn.y, facing)]

        var at = standingOn
        repeat(squaresOff) { at = facing.oneStepFrom(at) }

        repository.renderPosition(
            items = dungeonItems,
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = standingOn.x,
            playerY = standingOn.y,
            direction = facing,
            inFlight = listOf(
                Projectile(
                    what = null,
                    at = at,
                    place = PartySlot(0).standsIn.onASquareFacing(facing),
                    going = facing,
                    squaresLeft = thrown.flies.reach,
                    thrownBy = Projectile.Thrower.AChampion(PartySlot(0)),
                    harm = thrown.dealtBy(ThrownSpell.AS_READ_FROM_A_SCROLL),
                    spell = thrown.flies,
                ),
            ),
        ).getOrThrow()
    }

    /** What the party entering a sublevel does to the monsters the file lists. */
    private fun List<MonsterInstance>.arrivingIn(subLevel: Int) =
        map { it.copy(subLevel = subLevel) }

    /** @param monsters the level's own, put into whatever state is being shown. */
    private fun renderFrame(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        monsters: (List<MonsterInstance>) -> List<MonsterInstance>,
    ): ViewPort = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = inf.subLevels[inf.subLevelAt(0, x, y, direction)]

        repository.renderPosition(
            items = dungeonItems,
            monsters = monsters(inf.monsterInstances.arrivingIn(sublevel.index)),
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
        ).getOrThrow()
    }

    private fun renderFrame(
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        arrivedIn: Int = 0,
        pulse: TeleporterPulse = TeleporterPulse.AS_LAID_OUT,
    ): ViewPort =
        runBlocking {
            val repository = repository()
            val inf = repository.loadLevel(level).getOrThrow()
            val sublevel = inf.subLevels[inf.subLevelAt(arrivedIn, x, y, direction)]
            repository.renderPosition(
                items = dungeonItems,
                monsters = inf.monsterInstances.arrivingIn(sublevel.index),
                sublevel = sublevel,
                playerX = x,
                playerY = y,
                direction = direction,
                pulse = pulse,
            ).getOrThrow()
        }

    /** The same choice the game makes when no script has said which sublevel. */
    private fun Inf.subLevelAt(showing: Int, x: Int, y: Int, direction: Direction): Int {
        val maz = subLevels[showing].maz
        return subLevelShowing(
            showing = showing,
            sight = wallsInSight(Location(x, y), direction) { at, side ->
                maz.square(at).getWall(side)
            },
        )
    }

    private fun ViewPort.toImage(): BufferedImage {
        val image = BufferedImage(ViewPort.COLS, ViewPort.ROWS, BufferedImage.TYPE_INT_ARGB)
        getRows().forEachIndexed { y, row ->
            row.forEachIndexed { x, rgb ->
                val argb = if (rgb.transparent) {
                    0
                } else {
                    (0xFF shl 24) or (rgb.red shl 16) or (rgb.green shl 8) or rgb.blue
                }
                image.setRGB(x, y, argb)
            }
        }
        return image
    }

    companion object {
        /** The fifth floor's line asking who the plaque should bring back. */
        private const val WHO_TO_RAISE = 28

        /** Render the last frame a script drew rather than its first. */
        private const val LAST_FRAME = -1

        /** Turns of the clock a flight is followed for, and how many of its quarters are frozen. */
        private const val FLIGHT_STEPS = 200
        private const val FLIGHT_FRAMES = 8

        /** The capability bit that marks a kind as one nobody can see. */
        private const val A_HIDDEN_KIND = 0x100

        /**
         * The draw the vortex goldens were frozen from. Any number would do;
         * what matters is that it is the same one every run, because a swirl
         * made from chance has no picture to be compared against.
         */
        /** Which of the saved party wears little enough for a shield to be worth something. */
        private const val THE_MAGE = 3

        private const val A_KNOWN_THROW = 20260919L

        private val ARROWS = ItemTypeId(16)
        private val DARTS = ItemTypeId(15)

        /**
         * How many steps a burst lasts before every spark of it is dark.
         *
         * Measured rather than transcribed: the sparks fade at a rate rolled
         * between two bounds, so how long one lives depends on the dice, and
         * the seeded dice these goldens use always give this.
         */
        private const val BURNS_FOR = 58
        private const val BURNS_IN_YOUR_FACE_FOR = 60

        /** A shorter table is a shorter burst: these go out sooner. */
        private const val LIGHTNING_BURNS_FOR = 44
        private const val A_MISSILE_BURNS_FOR = 49

        /** Door 1 without a button, two steps of five out of its frame. */
        private val HALF_OPEN = WallByte(10)

        /** Door 1 without a button, three steps of five out of its frame. */
        private val ALMOST_OPEN = WallByte(11)

        private val DOORS_BESIDE_2X10 = listOf(Location(4, 9), Location(4, 11))

        private val OPEN_WITH_BUTTON = WallByte(7)
        private val OPEN_WITHOUT_BUTTON = WallByte(12)
        private val DOOR_17X17 = Location(17, 17)
        private val GUARDS_BEHIND_17X17 = Location(18, 17)

    }
}
