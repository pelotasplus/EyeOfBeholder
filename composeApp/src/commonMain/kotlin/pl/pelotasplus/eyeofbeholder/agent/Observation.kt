package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.serialization.Serializable
import pl.pelotasplus.eyeofbeholder.data.model.CampMenu
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.Decoration
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.ItemNames
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypes
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.doesWhenClicked
import pl.pelotasplus.eyeofbeholder.data.model.MenuChoice
import pl.pelotasplus.eyeofbeholder.data.model.MenuEntry
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.SpellBook
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.SubLevel
import pl.pelotasplus.eyeofbeholder.data.model.WallSet
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.inSight
import pl.pelotasplus.eyeofbeholder.data.model.levelledClassNames
import pl.pelotasplus.eyeofbeholder.data.model.showsWhatIsOnIt
import pl.pelotasplus.eyeofbeholder.data.model.viewWindows
import pl.pelotasplus.eyeofbeholder.data.model.visibleBlocks
import pl.pelotasplus.eyeofbeholder.data.model.SpellList

/**
 * What an agent playing the game is told: what a player at the screen could
 * know, in words, and nothing they could not.
 *
 * Only what is in sight, as it looks. A wall is described by its picture and
 * not by what it does, so an illusory wall is a wall and a button is a
 * picture until somebody presses it; a monster that cannot be seen is not
 * here; a thing the party have not identified is called what it looks like.
 */
@Serializable
data class Observation(
    val level: Int,
    val at: Location,
    val facing: Direction,
    val inSight: List<SeenSquare>,
    val party: List<SeenChampion>,
    /** What is on the pointer, picked up and not yet put anywhere. */
    val holding: String?,
    val messages: List<String>,
    val menu: SeenMenu?,
    val book: SeenBook? = null,
    val dialogue: SeenDialogue? = null,
    /** Why a step would be turned away now — the last step still being taken, a script moving the party — or nothing. */
    val busy: String? = null,
)

/**
 * A conversation over the play field, which nothing else gets done until it
 * is answered.
 *
 * [buttons] are what `answer` counts from 0. A speech being read rather than
 * answered has one button that turns the page, and [moreToRead] says the
 * speaker has not finished.
 */
@Serializable
data class SeenDialogue(
    val says: List<String>,
    val buttons: List<String>,
    val moreToRead: Boolean = false,
)

/**
 * The book open over the compass: whose, which tab, the six lines as shown
 * (an empty one is a place still being learned or not chosen), which line is
 * picked, and whether it is resting after a casting.
 */
@Serializable
data class SeenBook(
    val champion: Int,
    val tab: Int,
    val lines: List<String?>,
    val picked: Int?,
    val resting: Boolean,
    /** Whether the lines are the second half of the page; `book_scroll` turns to the other. */
    val secondHalf: Boolean = false,
    /** Whether the other half has a spell on it, which `book_scroll` shows. */
    val canScroll: Boolean = false,
)

/**
 * One square in sight, [ahead] squares in front of the party and [across]
 * to the side (negative to the left). The party's own square is 0, 0; the
 * squares at 0, ±1 are told only for a monster standing there. A square off
 * the line of sight carries no faces, and is told only when something is on it.
 *
 * The faces are named as the party see them: [near] is the one turned
 * towards them, [left], [right] and [far] the others. A face with nothing on
 * it is left out.
 */
@Serializable
data class SeenSquare(
    val ahead: Int,
    val across: Int,
    val near: String? = null,
    val left: String? = null,
    val right: String? = null,
    val far: String? = null,
    /** Something painted on the floor of the square — a plate, a stain. */
    val floor: String? = null,
    val monsters: List<SeenMonster> = emptyList(),
    val items: List<SeenItem> = emptyList(),
)

@Serializable
data class SeenMonster(
    /** The name of the picture it is drawn with. */
    val looksLike: String,
    /** Which way it faces as the party see it: towards them, away, to the left or right. */
    val facing: String,
    /** Where on its square, as the party see it. */
    val standing: String,
)

@Serializable
data class SeenItem(val name: String, val lying: String)

@Serializable
data class SeenChampion(
    val slot: Int,
    val name: String,
    val hitPoints: String,
    val food: Int,
    /** Each class levelled in, as the sheet shows it: name, level and experience. */
    val levels: List<String> = emptyList(),
    val conditions: List<String>,
    /**
     * What each hand holds, and for a moment after a swing what it came to as
     * the hand shows it — a number for a hit, MISS, CAN'T REACH. Once that
     * fades the last blow is still told, as `last:`, until the hand swings again.
     */
    val hands: List<String>,
    /** A blow just taken, as the number splashed over the portrait. */
    val struckFor: Int? = null,
    /** What is in the pack's pockets, as the party know it. Empty pockets are left out. */
    val pack: List<String>,
    /** What is on the body: armour, helmet, bracers, amulet, boots, rings. */
    val worn: List<String> = emptyList(),
    /** Ready to cast, by the name the book shows them under. */
    val spells: List<String>,
)

@Serializable
data class SeenMenu(val title: String, val says: List<String>, val choices: List<String>)

/**
 * What a line of a menu is called: its words, or for a line with none drawn
 * on it — a spell in a list, a champion's portrait — what it stands for.
 * `choose` goes by the same name, so whatever is told can be chosen.
 */
fun MenuEntry.toldAs(world: GameState): String {
    if (label.isNotBlank()) return label.trim()
    spoken?.let { return it }
    val whose = (choice as? MenuChoice.ThisOneDoesIt)?.whose ?: return ""
    return world.championIn(whose)?.name ?: ""
}

/** How far ahead the party can see, which is as far as the view draws. */
private const val SIGHT = 3

private const val QUARTER_RIGHT = 1
private const val HALF_TURN = 2

fun observe(
    world: GameState,
    level: Int,
    sublevel: SubLevel,
    names: ItemNames?,
    types: ItemTypes?,
    messages: List<String>,
    menu: CampMenu?,
    book: SpellBook? = null,
    bookResting: Boolean = false,
    dialogue: SeenDialogue? = null,
    busy: String? = null,
    spells: SpellList = SpellList.EOB2,
): Observation {
    val facing = world.party.facing
    fun squareAt(across: Int, ahead: Int): Location {
        val (dx, dy) = facing.transformCoordinates(across, -ahead)
        return world.party.position.movedBy(dx, dy)
    }
    fun face(at: Location, side: WallSide) = world.wall(level, at, facing.transformWallSide(side))

    val visibleMonsters = world.monsters.inSight(sublevel.monsters, world.seesTheHidden)
    fun contentsOf(at: Location) = Pair(
        visibleMonsters.filter { it.x == at.x && it.y == at.y }.map { it.seenFrom(facing, sublevel) },
        world.items
            .filter { it.level == level && it.location == at }
            .map { SeenItem(names?.of(it, types) ?: "something", it.place.asSeenFacing(facing)?.name?.lowercase() ?: "in a niche") },
    )

    val squares = mutableListOf<SeenSquare>()
    for (ahead in 0..SIGHT) {
        val here = squareAt(0, ahead)
        val near = face(here, WallSide.SOUTH)

        // A doorway shows what is past it, but a shut door is a solid panel.
        val shutDoor = near is Maz.WallType.Door && near.isShut
        if (ahead > 0 && (!sublevel.showsWhatIsOnIt(near) || shutDoor)) {
            squares += SeenSquare(ahead, 0, near = describe(near, sublevel))
            break
        }

        // Every face is the one the square beyond it turns towards the party's
        // line of sight, which is the one drawn: the corridor's own side of a
        // wall can be bare where the square next door shows trees.
        val leftFace = face(squareAt(-1, ahead), WallSide.EAST)
        val rightFace = face(squareAt(1, ahead), WallSide.WEST)

        val (monsters, items) = contentsOf(here)
        squares += SeenSquare(
            ahead = ahead,
            across = 0,
            near = if (ahead > 0) describe(near, sublevel) else null,
            left = describe(leftFace, sublevel),
            right = describe(rightFace, sublevel),
            // the next square says it as its near face, unless there is none
            far = if (ahead == SIGHT) describe(face(squareAt(0, ahead + 1), WallSide.SOUTH), sublevel) else null,
            floor = if (ahead > 0) onTheFloor(near, sublevel) else null,
            monsters = monsters,
            items = items,
        )

        // Beside the party the view draws nothing, but whatever stands there
        // can strike that side of the party, so it is told through an open
        // side; what lies there is not.
        if (ahead == 0) {
            for ((across, side) in listOf(-1 to leftFace, 1 to rightFace)) {
                if (!sublevel.showsWhatIsOnIt(side)) continue
                val beside = contentsOf(squareAt(across, 0)).first
                if (beside.isNotEmpty()) squares += SeenSquare(0, across, monsters = beside)
            }
        }
    }

    // The squares off the line of sight are told as the view draws them: a
    // square shows what is on it when some of it is left once the walls in
    // front have covered theirs, and the face it turns to the party shows it.
    val windows = sublevel.viewWindows(world.party.position, facing) { at, side -> world.wall(level, at, side) }
    visibleBlocks.forEachIndexed { index, block ->
        val ahead = -block.relativeY
        if (block.relativeX == 0 || ahead == 0 || windows[index].closed) return@forEachIndexed
        val there = squareAt(block.relativeX, ahead)
        val faceToUs = face(there, WallSide.SOUTH)
        if (!sublevel.showsWhatIsOnIt(faceToUs)) return@forEachIndexed
        val (monsters, items) = contentsOf(there)
        val floor = onTheFloor(faceToUs, sublevel)
        if (monsters.isNotEmpty() || items.isNotEmpty() || floor != null) {
            squares += SeenSquare(ahead, block.relativeX, floor = floor, monsters = monsters, items = items)
        }
    }

    return Observation(
        level = level,
        at = world.party.position,
        facing = facing,
        inSight = squares,
        party = world.champions.mapIndexedNotNull { slot, who ->
            if (!who.inTheParty) null else who.seen(slot, world, names, types, spells)
        },
        holding = world.held?.let { names?.of(it, types) },
        messages = messages,
        menu = menu?.let { open ->
            SeenMenu(
                title = open.title,
                says = (open.says + open.notes.map { it.text }).map { it.trim() }.filter { it.isNotEmpty() },
                choices = open.entries.map { it.toldAs(world) }.filter { it.isNotBlank() },
            )
        },
        book = book?.let { open ->
            SeenBook(
                champion = open.whose.index,
                tab = open.at.page,
                lines = open.lines.map { spell -> spell?.let { spells.menuNameOf(it) } },
                picked = if (open.onAbort) null else open.at.line,
                resting = bookResting,
                secondHalf = open.at.scrolledBy > 0,
                canScroll = open.canScroll,
            )
        },
        dialogue = dialogue,
        busy = busy,
    )
}

/** A face as it looks, or null for none at all. */
private fun describe(wall: Maz.WallType, sublevel: SubLevel): String? = when (wall) {
    Maz.WallType.NoWall -> null
    is Maz.WallType.FixedWall -> "wall"
    is Maz.WallType.Door -> buildString {
        append(
            when {
                wall.isOpen -> "open door"
                wall.isShut -> "shut door"
                else -> "half-open door"
            },
        )
        if (wall.hasButton) append(" with a button")
    }
    Maz.WallType.StairUp -> "stairs up"
    Maz.WallType.StairDown -> "stairs down"
    is Maz.WallType.Decoration -> {
        val painted = sublevel.decorations.firstOrNull { it.decorationWallIndex == wall.decorationWallIndex }
        when {
            painted == null -> "wall"
            painted.liesFlat -> null
            // drawn as a door sitting a little above its threshold; whether it
            // can be forced or is jammed for good does not show
            painted.doesWhenClicked.isShoved -> "stuck door"
            else -> {
                val base = if (painted.wallSetBehind == WallSet.DOOR_FRAME.vmpIndex) "doorway" else "wall"
                if (painted.decorationID >= 0) "$base with picture ${painted.decorationID}" else base
            }
        }
    }
}

/**
 * What is painted on the floor of the square whose near face is [near], if
 * anything: such a decoration is kept on a face but drawn lying flat.
 */
private fun onTheFloor(near: Maz.WallType, sublevel: SubLevel): String? {
    if (near !is Maz.WallType.Decoration) return null
    val painted = sublevel.decorations.firstOrNull { it.decorationWallIndex == near.decorationWallIndex }
    if (painted == null || !painted.liesFlat || painted.decorationID < 0) return null
    return "picture ${painted.decorationID}"
}

// A picture with no wall behind it is a floor plate when the party walk over
// it, and a barrier hanging across the way — the wall of souls — when it stops them.
private val Decoration.liesFlat: Boolean get() = lyingOnTheFloor && flags.letThePartyThrough

private fun MonsterInstance.seenFrom(facing: Direction, sublevel: SubLevel) = SeenMonster(
    looksLike = sublevel.monsterGfx.getOrNull(gfxIndex)?.name ?: "something",
    facing = when (direction) {
        facing -> "away"
        facing.turnedBy(HALF_TURN) -> "towards you"
        facing.turnedBy(QUARTER_RIGHT) -> "to your right"
        else -> "to your left"
    },
    standing = place.asSeenFacing(facing)?.name?.lowercase() ?: "middle",
)

private fun Champion.seen(slot: Int, world: GameState, names: ItemNames?, types: ItemTypes?, spellList: SpellList) = SeenChampion(
    slot = slot,
    name = name,
    hitPoints = "${hitPoints.current}/${hitPoints.max}",
    food = food.value,
    levels = levelledClassNames.zip(levels) { title, it -> "$title ${it.level}, ${it.experience.count} EXP" },
    conditions = buildList {
        if (deadForGood) add("dead") else if (dead) add("down")
        if (poisoned) add("poisoned")
        if (paralysed) add("paralysed")
        if (petrified) add("stone")
        if (heldFast) add("held")
    },
    hands = CarrySlot.BOTH_HANDS.map { hand ->
        val whose = pl.pelotasplus.eyeofbeholder.data.model.PartySlot(slot)
        val held = world.item(holding(hand))?.let { names?.of(it, types) } ?: "empty"
        val report = world.reportIn(whose, hand)
        val last = world.lastBlowOf(whose, hand)?.lines?.joinToString(" ")
        when {
            // a result shows only while its hand comes back to rest
            report != null -> "$held (${report.lines.joinToString(" ")}, recovering)"
            world.isRecovering(whose, hand) -> if (last != null) "$held (recovering, last: $last)" else "$held (recovering)"
            last != null -> "$held (last: $last)"
            else -> held
        }
    },
    struckFor = world.damageShownOn(pl.pelotasplus.eyeofbeholder.data.model.PartySlot(slot))?.points,
    pack = CarrySlot.THE_PACK.mapNotNull { pocket ->
        world.item(holding(pocket))?.let { names?.of(it, types) ?: "something" }
    },
    worn = CarrySlot.EVERY_ONE.filter { it.isWornOnTheBody }.mapNotNull { place ->
        world.item(holding(place))?.let { names?.of(it, types) ?: "something" }
    },
    spells = Discipline.entries.flatMap { discipline ->
        spellsOf(discipline).slots
            .filterIsInstance<SpellSlot.Ready>()
            .map { spellList.menuNameOf(it.spell) }
    },
)
