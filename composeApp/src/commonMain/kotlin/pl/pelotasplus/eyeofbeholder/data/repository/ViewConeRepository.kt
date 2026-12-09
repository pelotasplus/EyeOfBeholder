package pl.pelotasplus.eyeofbeholder.data.repository

import co.touchlab.kermit.Logger
import pl.pelotasplus.eyeofbeholder.data.model.AFanOfFlame
import pl.pelotasplus.eyeofbeholder.data.model.ALightningColumn
import pl.pelotasplus.eyeofbeholder.data.model.AVortex
import pl.pelotasplus.eyeofbeholder.data.model.Burst
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIconId
import pl.pelotasplus.eyeofbeholder.data.model.ItemShapes
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.DistanceFromParty
import pl.pelotasplus.eyeofbeholder.data.model.FloorReach
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSheet
import pl.pelotasplus.eyeofbeholder.data.model.named
import pl.pelotasplus.eyeofbeholder.data.model.Door
import pl.pelotasplus.eyeofbeholder.data.model.DoorIndex
import pl.pelotasplus.eyeofbeholder.data.model.SubLevel
import pl.pelotasplus.eyeofbeholder.data.model.TeleporterPulse
import pl.pelotasplus.eyeofbeholder.data.model.ViewBlock
import pl.pelotasplus.eyeofbeholder.data.model.ViewPlace
import pl.pelotasplus.eyeofbeholder.data.model.ViewSlot
import pl.pelotasplus.eyeofbeholder.data.model.BlockOffset
import pl.pelotasplus.eyeofbeholder.data.model.WallSight
import pl.pelotasplus.eyeofbeholder.data.model.ViewSquare
import pl.pelotasplus.eyeofbeholder.data.model.InFlightSight
import pl.pelotasplus.eyeofbeholder.data.model.MonsterPose
import pl.pelotasplus.eyeofbeholder.data.model.MonsterColors
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSize
import pl.pelotasplus.eyeofbeholder.data.model.ViewPort
import pl.pelotasplus.eyeofbeholder.data.model.ViewWindow
import pl.pelotasplus.eyeofbeholder.data.model.WallSet
import pl.pelotasplus.eyeofbeholder.data.model.getWall
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.ScaleSteps
import pl.pelotasplus.eyeofbeholder.data.model.ScreenX
import pl.pelotasplus.eyeofbeholder.data.model.ScreenY
import pl.pelotasplus.eyeofbeholder.data.model.SparksInTheRoom
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.itemScaleStepsAt
import pl.pelotasplus.eyeofbeholder.data.model.nudgeOf
import pl.pelotasplus.eyeofbeholder.data.model.showsWhatIsOnIt
import pl.pelotasplus.eyeofbeholder.data.model.sightThrough
import pl.pelotasplus.eyeofbeholder.data.model.teleportersInView
import pl.pelotasplus.eyeofbeholder.data.model.wallsOfForceInView
import pl.pelotasplus.eyeofbeholder.data.model.viewBlockRows
import pl.pelotasplus.eyeofbeholder.data.model.viewWindows
import pl.pelotasplus.eyeofbeholder.data.model.monsterFacing
import pl.pelotasplus.eyeofbeholder.data.model.monsterSheet
import pl.pelotasplus.eyeofbeholder.data.model.WallAction
import pl.pelotasplus.eyeofbeholder.data.model.doesWhenClicked
import pl.pelotasplus.eyeofbeholder.data.model.viewSlots

/**
 * Orchestrates level loading and 3D viewport rendering.
 *
 * This is the highest-level repository, combining data from all other
 * repositories to produce the final rendered viewport image.
 *
 * ## Level loading flow
 * [loadLevel] delegates to [InfRepository], which cascades to MAZ, VMP, VCN,
 * PAL, DEC, CPS repositories.
 *
 * ## Rendering flow ([renderPosition])
 * Given a player position (x, y), facing direction, and sublevel:
 * 1. Draw the backdrop (floor/ceiling) from VMP+VCN
 * 2. For each of 25 wall positions (back-to-front):
 *    a. Transform relative coordinates by player direction
 *    b. Look up the maze square and wall type
 *    c. Draw wall/door/stairs/decoration as appropriate
 *    d. Draw any items at that location
 * 3. Return the completed ViewPort pixel buffer
 *
 * ## Wall type dispatch
 * - NoWall → skip (open passage)
 * - FixedWall → draw VCN wall tiles
 * - Door → draw door frame + CPS door panel (± button)
 * - StairUp/Down → draw stair tiles
 * - Decoration → look up decoration, optionally draw base wall, then overlay
 *   (specialType 5 = stuck door gets special treatment)
 */
interface ViewConeRepository {
    suspend fun loadLevel(name: String): Result<Inf>

    /**
     * @param wallAt what a square's side is now, which is not what the file
     *   says once a script has changed it. Defaults to the file.
     * @param pulse which half of their flicker any teleporters in view show
     * @param fromTheBottomUp which of two things in one corner is under the
     *   other, drawn in that order so the top of a pile is the one on screen.
     *   Defaults to the order of the table, which is how a file lays a level
     *   out before anything has been moved.
     */
    suspend fun renderPosition(
        items: List<Item>,
        monsters: List<MonsterInstance>,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        wallAt: (Location, WallSide) -> Maz.WallType = { at, side ->
            sublevel.maz.square(at).getWall(side)
        },
        pulse: TeleporterPulse = TeleporterPulse.AS_LAID_OUT,
        fromTheBottomUp: List<ItemIndex> = items.indices.map(::ItemIndex),
        /** What the party carry, so the view can say where putting it would leave it. */
        holding: ItemIndex? = null,
        /** Whatever is crossing the floor rather than lying on it. */
        inFlight: List<Projectile> = emptyList(),
        /** And whatever is going off on one. */
        bursting: List<Burst> = emptyList(),
        sparkling: SparksInTheRoom? = null,
        /** And the swirl of a cone of cold, while one is going off. */
        vortex: AVortex? = null,
        /** And the fan of a burning hands, while one is going off. */
        flames: AFanOfFlame? = null,
        lightning: ALightningColumn? = null,
    ): Result<ViewPort>
}

class ViewConeRepositoryImpl(
    private val infRepository: InfRepository,
    private val cpsRepository: CpsRepository,
    private val dcrRepository: DcrRepository,
    private val itemShapes: ItemShapes,
    private val monsterRules: MonsterRules = MonsterRules.EOB2,
) : ViewConeRepository {

    private var smallItemIcons: Cps? = null
    private var largeItemIcons: Cps? = null
    private var decorationShapes: Cps? = null
    private var thrownShapes: Cps? = null
    private val monsterSheetCache = mutableMapOf<String, MonsterSheet>()

    private suspend fun getSmallItemIcons(): Cps {
        return smallItemIcons ?: cpsRepository.loadCps("ITEMS1.CPS").getOrThrow().also {
            smallItemIcons = it
        }
    }

    private suspend fun getLargeItemIcons(): Cps {
        return largeItemIcons ?: cpsRepository.loadCps("ITEML1.CPS").getOrThrow().also {
            largeItemIcons = it
        }
    }

    /**
     * The sheet everything in flight is cut from: thrown weapons in rows along
     * one side of it, and the four conjured bolts in a column of their own.
     */
    private suspend fun getThrownShapes(): Cps {
        return thrownShapes ?: cpsRepository.loadCps("THROWN.CPS").getOrThrow().also {
            thrownShapes = it
        }
    }

    /**
     * The sparks of a casting, all sixteen places asked what they show now.
     *
     * The three pictures sit side by side on the sheet the interface art comes
     * from, sixteen pixels square and sixteen apart.
     */
    private fun drawSparks(viewPort: ViewPort, sparks: SparksInTheRoom, sheet: Cps) {
        val pictures = List(SparksInTheRoom.PICTURES) {
            sheet.cut(FIRST_SPARK + it * SPARK_SIDE, 0, SPARK_SIDE, SPARK_SIDE)
        }

        repeat(SparksInTheRoom.HOW_MANY) { which ->
            val showing = sparks.showing(which)
            if (showing == 0) return@repeat

            pictures.getOrNull(showing - 1)?.let {
                viewPort.drawSpark(it, ScreenX(sparks.x(which)), ScreenY(sparks.y(which)))
            }
        }
    }

    /** The sheet the interface art is cut from, which also holds the teleporter blobs. */
    private suspend fun getDecorations(): Cps {
        return decorationShapes ?: cpsRepository.loadCps("DECORATE.CPS").getOrThrow().also {
            decorationShapes = it
        }
    }

    override suspend fun renderPosition(
        items: List<Item>,
        monsters: List<MonsterInstance>,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        wallAt: (Location, WallSide) -> Maz.WallType,
        pulse: TeleporterPulse,
        fromTheBottomUp: List<ItemIndex>,
        holding: ItemIndex?,
        inFlight: List<Projectile>,
        bursting: List<Burst>,
        sparkling: SparksInTheRoom?,
        vortex: AVortex?,
        flames: AFanOfFlame?,
        lightning: ALightningColumn?,
    ): Result<ViewPort> {
        val viewPort = ViewPort(
            vmp = sublevel.vmp,
            vcn = sublevel.vcn,
            palette = sublevel.palette
        )
        viewPort.drawBackdrop()

        val smallIcons = getSmallItemIcons()
        val largeIcons = getLargeItemIcons()
        val monsterSheets = loadMonsterSheets(sublevel)
        val teleporters = teleportersInView(Location(playerX, playerY), direction, wallAt)
        val forceWalls = wallsOfForceInView(Location(playerX, playerY), direction, wallAt)
        val decorations = if (teleporters.isEmpty() && forceWalls.isEmpty()) {
            null
        } else {
            getDecorations()
        }

        // Only fetched when there is something to draw with it: nothing is in
        // the air on most frames, and the sheet is a whole screen of pixels.
        val bolts = if (inFlight.any { it.what == null }) getThrownShapes() else null
        // The same sheet, on the same terms, for the things somebody threw:
        // an arrow and a dart are drawn from it rather than from their floor
        // icons when they are going away or coming back.
        val thrownIcons = inFlight.firstOrNull { it.what != null }?.let { getThrownShapes() }

        val windows = sublevel.viewWindows(Location(playerX, playerY), direction, wallAt)

        // Data-driven wall rendering using the viewSlots table
        viewSlots.forEachIndexed { wallPosition, slot ->
            // Items and monsters of a depth row draw after that row's walls
            // and before the next (nearer) row's walls, so closer walls
            // occlude them. Items draw first so monsters stand in front, and
            // a teleporter's sparks hang in front of both.
            when (wallPosition) {
                11, 18, 23 -> {
                    val relY = if (wallPosition == 11) -3 else if (wallPosition == 18) -2 else -1
                    drawItemsAtRow(
                        relY, viewPort, items, fromTheBottomUp, smallIcons, largeIcons,
                        sublevel, playerX, playerY, direction, windows, wallAt,
                    )
                    drawMonstersAtRow(
                        relY, viewPort, monsters, monsterSheets, sublevel,
                        playerX, playerY, direction, windows, wallAt,
                    )
                    drawWallsOfForceAtRow(relY, viewPort, forceWalls, decorations, pulse, windows)
                    drawWhatIsFlyingAtRow(
                        relY, viewPort, items, smallIcons, largeIcons, thrownIcons, sublevel,
                        playerX, playerY, direction, windows, wallAt,
                        inFlight = inFlight, bolts = bolts, bursting = bursting,
                    )
                    drawTeleportersAtRow(relY, viewPort, teleporters, decorations, pulse, windows)
                }
            }
            // Transform coordinates based on player direction
            val (dx, dy) = direction.transformCoordinates(
                slot.relativeX,
                slot.relativeY
            )

            // Calculate actual maze position
            val mazX = playerX + dx
            val mazY = playerY + dy

            // Transform wall side based on player direction
            val actualWallSide = direction.transformWallSide(slot.wallSide)
            val wallType = wallAt(Location(mazX, mazY), actualWallSide)

            // The square underfoot has no wall, no door and no flight of
            // stairs to show: what is painted on its floor is the whole of it,
            // and it is nearer than anything else on screen.
            if (slot.wall == null) {
                val underfoot = (wallType as? Maz.WallType.Decoration)?.let { here ->
                    sublevel.decorations
                        .find { it.decorationWallIndex == here.decorationWallIndex }
                }
                if (underfoot != null) {
                    viewPort.at(
                        DistanceFromParty.paintedOnTheFloorOf(slot.relativeX, slot.relativeY),
                        within = windows[slot.block],
                    ) {
                        viewPort.drawDecoration(
                            decoration = underfoot,
                            wallPosition = wallPosition,
                        )
                    }
                }
                return@forEachIndexed
            }

            val measuredAt = doorwayFramedBy(slot, sublevel, playerX, playerY, direction, wallAt)
                ?.let { DistanceFromParty.frameOfTheDoorwayOn(it.relativeX, it.relativeY) }
                ?: slot.howFarOff

            viewPort.at(measuredAt) {
                when (wallType) {
                    is Maz.WallType.Decoration -> {
                        val levelDecoration = sublevel.decorations
                            .find { it.decorationWallIndex == wallType.decorationWallIndex }
//                        Logger.d(TAG) { "Wall wallPosition $wallPosition matching decoration $levelDecoration" }
                        // A level names a wall set only for the indices it uses,
                        // and one it says nothing about is drawn as nothing —
                        // which is a wall all the same, and one the party
                        // cannot walk through. Level 5 has four faces like this
                        // and they are ordinary parts of the level, not a hole
                        // in what was read.
                        if (levelDecoration == null) return@at

                        if (levelDecoration.doesWhenClicked == WallAction.STUCK_DOOR) {
                            sublevel.door(DoorIndex(0), mazX, mazY)?.let { door ->
                                viewPort.drawDoor(
                                    wallPosition = wallPosition,
                                    door = door,
                                    geometry = sublevel.doorGeometry,
                                    secondLayer = sublevel.doors.getOrNull(1),
                                    showButton = false,
                                    stuckDoor = true,
                                )
                            } ?: viewPort.drawUndrawableWall(wallPosition)
                        } else {
                            levelDecoration.wallSetBehind?.let { viewPort.drawWall(it, wallPosition) }
                        }

                        // The wall a decoration is on is drawn whole, the way
                        // every wall is; the decoration on it is a shape and is
                        // cut to what the walls in front leave of its square —
                        // to nothing at all where they leave nothing. A face
                        // the party see side-on is cut by its own square too.
                        //
                        // One that lies on the floor is measured where it lies
                        // rather than where its face would be, so that what
                        // stands on the square stands on top of it.
                        val painted = if (levelDecoration.lyingOnTheFloor) {
                            DistanceFromParty.paintedOnTheFloorOf(slot.relativeX, slot.relativeY)
                        } else {
                            measuredAt
                        }

                        viewPort.at(painted, within = windows[slot.block]) {
                            viewPort.drawDecoration(
                                decoration = levelDecoration,
                                wallPosition = wallPosition,
                            )
                        }
                    }

                    is Maz.WallType.Door -> {
                        sublevel.door(wallType.doorIndex, mazX, mazY)?.let { door ->
                            viewPort.drawDoor(
                                wallPosition = wallPosition,
                                door = door,
                                geometry = sublevel.doorGeometry,
                                secondLayer = sublevel.doors.getOrNull(wallType.doorIndex.value + 1),
                                showButton = wallType.hasButton,
                                opened = wallType.state,
                            )
                        } ?: viewPort.drawWall(WallSet.DOOR_FRAME, wallPosition)
                    }

                    is Maz.WallType.FixedWall -> {
                        viewPort.drawWall(wallType.wallType, wallPosition)
                    }

                    Maz.WallType.NoWall -> {
                        // no-wall to render
                    }

                    Maz.WallType.StairDown -> {
                        viewPort.drawWall(WallSet.STAIRS_DOWN, wallPosition)
                    }

                    Maz.WallType.StairUp -> {
                        viewPort.drawWall(WallSet.STAIRS_UP, wallPosition)
                    }
                }
            }
        }

        // Items on the party's own square (visible block 16, dim 3): only the
        // two quadrants ahead of the party are visible; rear quadrants are
        // behind the camera and niche items beside it are never drawn.
        drawItemsAtBlock(
            viewPort, items, fromTheBottomUp, smallIcons, largeIcons, sublevel,
            mazX = playerX, mazY = playerY,
            square = ViewSquare.THE_PARTYS_OWN, dim = 3,
            partyFacing = direction,
            shelved = DistanceFromParty.shelvedInThatFace(0, 0),
        )

        // And whatever is in the air over it, which is where a thing the party
        // have just let go of spends its first moment. Nothing drew it there,
        // so a throw was heard and then not seen until it had left the square
        // it was thrown from.
        drawWhatIsInTheAir(
            viewPort, items, smallIcons, largeIcons, thrownIcons, inFlight, direction,
            at = Location(playerX, playerY),
            square = ViewSquare.THE_PARTYS_OWN,
            dim = 3,
        )

        // A conjured bolt on that square as well, which is the moment before
        // one coming down the corridor arrives — and the last moment one the
        // party loosed is theirs. Drawing only the things somebody threw left
        // a bolt invisible for exactly the square that matters most.
        inFlight.filter { it.what == null && it.at.x == playerX && it.at.y == playerY }
            .forEach { flying ->
                val (over, shrunk) = seenOver(flying, direction, ViewSquare.THE_PARTYS_OWN, ScaleSteps(0))
                    ?: return@forEach
                drawBolt(viewPort, bolts ?: return@forEach, flying, ViewSquare.THE_PARTYS_OWN, over, shrunk)
            }

        // A burst on the party's own square is not on any of the squares they
        // are looking at, so it is not drawn with them: it goes in front of
        // the whole view, dead centre and at its full size, because it is
        // going off around them rather than somewhere down the corridor.
        bursting
            .filter { it.inYourFace }
            .forEach { viewPort.drawBurst(it, square = ViewSquare.THE_PARTYS_OWN, howFarOff = HERE, shrunkBy = 0) }

        holding?.let { slot ->
            items.getOrNull(slot.value)?.let { held ->
                whereItWouldLand(viewPort, held, slot, smallIcons, largeIcons, direction)
            }
        }

        // A casting's sparks go over everything, last of all. They belong to
        // the spell rather than to the room, so nothing in the corridor hides
        // them and no wall is nearer than they are.
        sparkling?.let { drawSparks(viewPort, it, getDecorations()) }

        // The cold comes off the caster's own hands rather than standing
        // anywhere in the room, so it goes over the whole view like the
        // sparks do and nothing in the corridor is in front of it.
        vortex?.let { viewPort.drawVortex(it) }

        // And the flame, for the same reason.
        flames?.let { viewPort.drawFlames(getThrownShapes()) }

        lightning?.let {
            val piece = getDecorations().cut(
                ALightningColumn.SHEET_LEFT, ALightningColumn.SHEET_TOP, ALightningColumn.WIDTH, ALightningColumn.HEIGHT,
            )
            viewPort.drawLightningColumn(it, piece)
        }

        return Result.success(viewPort)
    }

    override suspend fun loadLevel(
        name: String,
    ): Result<Inf> = infRepository.loadInf(name.replace(".MAZ", ".INF"))

    /**
     * Loads and caches the near-size poses for each of the sublevel's sprite
     * sheets.
     *
     * Only a sheet that actually loaded is kept. A frame is drawn on the way
     * to somewhere else and the one before it is cancelled part way through,
     * so a read can end without the file being at fault — and a blank sheet
     * cached under a creature's name is that creature invisible for the rest
     * of the game, still solid and still fighting, with nothing to say why.
     */
    internal suspend fun loadMonsterSheets(sublevel: SubLevel): List<MonsterSheet> {
        return sublevel.monsterGfx.map { gfx ->
            val baseName = gfx.name.filter { it.code in 33..126 }.uppercase()

            monsterSheetCache[baseName]?.let { return@map it }

            val dcr = if (gfx.hasDecorations) {
                dcrRepository.loadDcr("$baseName.DCR")
                    .onFailure { Logger.e(TAG) { "Failed to load overlays for $baseName: $it" } }
                    .getOrNull()
            } else {
                null
            }

            // Some sheets are written with a 1 after their name.
            cpsRepository.loadCps("$baseName.CPS")
                .recoverCatching { cpsRepository.loadCps("${baseName}1.CPS").getOrThrow() }
                .map { cps -> cps.monsterSheet(gfx, dcr) }
                .onSuccess { monsterSheetCache[baseName] = it }
                .onFailure { Logger.w(TAG) { "No sheet for $baseName this frame: $it" } }
                .getOrDefault(MonsterSheet.EMPTY)
        }
    }


    private fun drawTeleportersAtRow(
        relativeY: Int,
        viewPort: ViewPort,
        teleporters: List<ViewBlock>,
        decorations: Cps?,
        pulse: TeleporterPulse,
        windows: List<ViewWindow>,
    ) {
        if (decorations == null) return

        val dim = when (relativeY) {
            -3 -> 0
            -2 -> 1
            else -> 2
        }

        for (block in teleporters.filter { it.relativeY == relativeY }) {
            val window = windows[block.square.index]
            if (window.closed) continue

            viewPort.at(
                DistanceFromParty.standingOnSquare(block.relativeX, block.relativeY),
                hiddenByCloserThings = true,
                within = window,
            ) {
                viewPort.drawTeleporter(decorations, block.square, dim, pulse)
            }
        }
    }

    /**
     * The curtains hanging in the doorways of one depth row.
     *
     * Measured at the face rather than at the square, a curtain being a wall
     * and not something standing on the floor behind one: what is on that
     * square is behind it and is covered by it.
     */
    private fun drawWallsOfForceAtRow(
        relativeY: Int,
        viewPort: ViewPort,
        forceWalls: List<ViewBlock>,
        decorations: Cps?,
        pulse: TeleporterPulse,
        windows: List<ViewWindow>,
    ) {
        if (decorations == null) return

        val dim = when (relativeY) {
            -3 -> 0
            -2 -> 1
            else -> 2
        }

        for (block in forceWalls.filter { it.relativeY == relativeY }) {
            val window = windows[block.square.index]
            if (window.closed) continue

            viewPort.at(
                DistanceFromParty.faceTowardsTheParty(block.relativeX, block.relativeY),
                hiddenByCloserThings = true,
                within = window,
            ) {
                viewPort.drawWallOfForce(decorations, block.square, dim, pulse)
            }
        }
    }

    private fun drawItemsAtRow(
        relativeY: Int,
        viewPort: ViewPort,
        items: List<Item>,
        fromTheBottomUp: List<ItemIndex>,
        smallIcons: Cps,
        largeIcons: Cps,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        windows: List<ViewWindow>,
        wallAt: (Location, WallSide) -> Maz.WallType,
    ) {
        val dim = when (relativeY) {
            -3 -> 0
            -2 -> 1
            else -> 2
        }

        val facingUs = direction.transformWallSide(WallSide.SOUTH)

        for (block in viewBlockRows.getValue(relativeY)) {
            val window = windows[block.square.index]
            if (window.closed) continue

            val (dx, dy) = direction.transformCoordinates(block.relativeX, block.relativeY)

            // What a square holds is behind the wall it turns towards the
            // party, and stays there unless that wall is one that shows it: an
            // alcove open to the room, a doorway, or no wall at all. A shelf
            // that locks keeps its scrolls until something unlocks it.
            val face = wallAt(Location(playerX + dx, playerY + dy), facingUs)
            if (!sublevel.showsWhatIsOnIt(face)) continue

            viewPort.at(
                DistanceFromParty.standingOnSquare(block.relativeX, block.relativeY),
                hiddenByCloserThings = true,
                within = window,
            ) {
                drawItemsAtBlock(
                    viewPort, items, fromTheBottomUp, smallIcons, largeIcons, sublevel,
                    mazX = playerX + dx, mazY = playerY + dy,
                    square = block.square, dim = dim,
                    partyFacing = direction,
                    shelved = DistanceFromParty.shelvedInThatFace(
                        block.relativeX,
                        block.relativeY,
                    ),
                    pastTheFrame = DistanceFromParty.pastTheFrameOf(block.relativeX, block.relativeY)
                        .takeIf { sublevel.isAnOpenDoorway(face) },
                    window = window,
                )

            }
        }
    }

    /**
     * Everything in the air over a row, drawn after that row's monsters.
     *
     * A thing in flight passes in front of whatever is standing on the square
     * it crosses, which is how a bolt about to strike a monster reads as
     * about to strike it rather than as already behind it. The order is the
     * game's: what lies on the floor, then the door, then the monsters, then
     * whatever is flying, then the teleporter.
     */
    private fun drawWhatIsFlyingAtRow(
        relativeY: Int,
        viewPort: ViewPort,
        items: List<Item>,
        smallIcons: Cps,
        largeIcons: Cps,
        thrownIcons: Cps?,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        windows: List<ViewWindow>,
        wallAt: (Location, WallSide) -> Maz.WallType,
        inFlight: List<Projectile>,
        bolts: Cps?,
        bursting: List<Burst>,
    ) {
        val dim = when (relativeY) {
            -3 -> 0
            -2 -> 1
            else -> 2
        }

        val facingUs = direction.transformWallSide(WallSide.SOUTH)

        for (block in viewBlockRows.getValue(relativeY)) {
            val window = windows[block.square.index]
            if (window.closed) continue

            val (dx, dy) = direction.transformCoordinates(block.relativeX, block.relativeY)

            val face = wallAt(Location(playerX + dx, playerY + dy), facingUs)
            if (!sublevel.showsWhatIsOnIt(face)) continue

            viewPort.at(
                DistanceFromParty.standingOnSquare(block.relativeX, block.relativeY),
                hiddenByCloserThings = true,
                within = window,
            ) {
                inFlight.filter {
                    it.what == null &&
                        it.at.x == playerX + dx &&
                        it.at.y == playerY + dy
                }.forEach { flying ->
                    val (over, shrunk) = seenOver(flying, direction, block.square, ScaleSteps(NEAREST_DIM - dim))
                        ?: return@forEach

                    drawBolt(viewPort, bolts ?: return@forEach, flying, block.square, over, shrunk)
                }

                drawWhatIsInTheAir(
                    viewPort, items, smallIcons, largeIcons, thrownIcons, inFlight, direction,
                    at = Location(playerX + dx, playerY + dy),
                    square = block.square,
                    dim = dim,
                )

                // And a burst on it, which is in front of everything on the
                // square and behind every wall nearer than it.
                bursting
                    .filter {
                        !it.inYourFace &&
                            it.at.x == playerX + dx &&
                            it.at.y == playerY + dy
                    }
                    .forEach { burst ->
                        viewPort.drawBurst(
                            burst,
                            square = block.square,
                            howFarOff = DistanceFromParty.standingOnSquare(
                                block.relativeX,
                                block.relativeY,
                            ),
                            shrunkBy = NEAREST_DIM - dim,
                        )
                    }
            }
        }
    }

    /**
     * Works out, for each piece of floor the party can reach into, where the
     * thing they carry would be drawn if they put it there — so that a click
     * putting it down can be answered by the floor it points at rather than by
     * the strip of screen it fell in.
     */
    private fun whereItWouldLand(
        viewPort: ViewPort,
        held: Item,
        slot: ItemIndex,
        smallIcons: Cps,
        largeIcons: Cps,
        direction: Direction,
    ) {
        val sheet = sheetFor(held.icon, smallIcons, largeIcons) ?: return

        FloorReach.entries.forEach { reach ->
            val place = reach.placeFacing(direction).asSeenFacing(direction) ?: return@forEach
            val square = if (reach.aheadOfTheParty) ViewSquare.AHEAD else ViewSquare.THE_PARTYS_OWN
            val dim = if (reach.aheadOfTheParty) 2 else 3
            val scaleSteps = itemScaleStepsAt(dim, place)
            if (!scaleSteps.isVisible) return@forEach

            viewPort.landingSpot(
                largeIcons = sheet,
                iconIdx = held.icon,
                slot = slot,
                reach = reach,
                square = square,
                place = place,
                scaleSteps = scaleSteps,
                nudge = nudgeOf(slot),
                shapes = itemShapes,
            )
        }
    }

    /**
     * Whatever somebody threw that is over [at] now, drawn as itself and at
     * the height of it rather than lying among what is on that floor.
     *
     * A bolt nobody threw has a shape of its own and is drawn elsewhere; this
     * is for the things that are real items, and it draws them wherever they
     * are — the square the party stand on included, which is where one spends
     * its first moment after being let go of.
     */
    private fun drawWhatIsInTheAir(
        viewPort: ViewPort,
        items: List<Item>,
        smallIcons: Cps,
        largeIcons: Cps,
        thrownIcons: Cps?,
        inFlight: List<Projectile>,
        direction: Direction,
        at: Location,
        square: ViewSquare,
        dim: Int,
    ) {
        inFlight
            .filter { it.what != null && it.at.x == at.x && it.at.y == at.y }
            .forEach { flying ->
                val what = items.getOrNull(flying.what?.value ?: return@forEach) ?: return@forEach

                val (over, shrunk) = seenOver(flying, direction, square, ScaleSteps(NEAREST_DIM - dim))
                    ?: return@forEach
                inTheAir(flying, what, direction, thrownIcons, smallIcons, largeIcons, shrunk)?.let {
                    viewPort.drawInFlight(
                        it.shape,
                        square,
                        scaleSteps = if (itemShapes.preScaled) ScaleSteps(0) else shrunk,
                        over = over,
                        mirrored = it.mirrored,
                        fadeSteps = itemShapes.fadeFor(shrunk),
                        evenColumnsOnly = itemShapes.preScaled,
                    )
                }
            }
    }

    /**
     * Whether a thing in the air is on the right of its own line of travel,
     * which is what turns its picture over: the pictures are drawn for the
     * left, and one on the right is the same thing seen from the other side.
     * A conjured bolt follows the rule as much as a thrown dagger does.
     */
    private val Projectile.onTheRightOfItsWay: Boolean
        get() = place.asSeenFacing(going)?.isOnTheRight == true

    /**
     * Where on the square at [square] a thing in the air is drawn and how
     * small, or null where that quarter shows nothing — see [InFlightSight].
     *
     * Nearly every conjured thing is drawn down the middle whatever quarter
     * it is really crossing, so a mage on the left of the party still sends a
     * fireball down the centre of the corridor; but whether it is seen at all,
     * and its size, are still the quarter's. One with no quarter of its own
     * keeps the size of the row it is on.
     */
    private fun seenOver(
        flying: Projectile,
        direction: Direction,
        square: ViewSquare,
        rowSize: ScaleSteps,
    ): Pair<ViewPlace, ScaleSteps>? {
        val corner = flying.place.asSeenFacing(direction) ?: ViewPlace.MIDDLE
        if (corner == ViewPlace.MIDDLE) return ViewPlace.MIDDLE to rowSize
        val shrunk = InFlightSight.shrunkBy(square, corner) ?: return null
        return (if (flying.downTheMiddle) ViewPlace.MIDDLE else corner) to shrunk
    }

    /**
     * A conjured bolt, cut at the size it is seen at where the sheet keeps
     * smaller copies, and shrunk here where it does not. It gives its own
     * light, so distance never fades it.
     */
    private fun drawBolt(
        viewPort: ViewPort,
        sheet: Cps,
        flying: Projectile,
        square: ViewSquare,
        over: ViewPlace,
        steps: ScaleSteps,
    ) {
        val cut = itemShapes.locate(flying.looksLike, smaller = steps.value)
        viewPort.drawInFlight(
            sheet.cut(cut.x, cut.y, cut.w, cut.h),
            square,
            scaleSteps = itemShapes.stillToShrink(flying.looksLike, steps),
            over = over,
            mirrored = flying.onTheRightOfItsWay,
            fadeSteps = ScaleSteps(0),
            evenColumnsOnly = itemShapes.preScaled,
        )
    }

    /** A thing in the air: the picture of it, and which way round it goes. */
    private data class InTheAir(val shape: Cps.ItemIcon, val mirrored: Boolean)

    /**
     * What a thing in the air is drawn as.
     *
     * An arrow is a line seen from the side and little more than a dot seen
     * end-on, so one coming down a corridor at the party cannot be drawn with
     * the picture of it lying on a floor. Two shapes cover that, one from
     * behind and one from in front, and which is wanted is all the party's own
     * facing decides. Most things have neither and are drawn as they lie.
     *
     * Either way the picture is drawn one way round and has to be turned over
     * for the other, which is two different questions. A thing with a shape of
     * its own is coming or going, and what turns it over is being on the right
     * of its own line of travel rather than the left. A thing drawn from its
     * floor icon is seen side-on, and what turns it over is crossing the view
     * rightwards rather than leftwards.
     */
    private fun inTheAir(
        flying: Projectile,
        what: Item,
        facing: Direction,
        thrown: Cps?,
        small: Cps,
        large: Cps,
        steps: ScaleSteps,
    ): InTheAir? {
        val comingBack = when (flying.going) {
            facing -> false
            facing.turnedBy(HALF_TURN) -> true
            else -> null
        }
        // On a sheet with smaller copies the picture is cut at its size here.
        val smaller = if (itemShapes.preScaled) steps.value else 0

        if (comingBack != null && thrown != null) {
            Cps.inFlightShapeOf(what.icon, comingBack, itemShapes, smaller)?.let { where ->
                return InTheAir(
                    shape = thrown.cut(where.x, where.y, where.w, where.h),
                    mirrored = flying.onTheRightOfItsWay,
                )
            }
        }

        val shape = sheetFor(what.icon, small, large)?.getItemIcon(what.icon, itemShapes, smaller) ?: return null

        return InTheAir(shape, mirrored = flying.going == facing.turnedBy(QUARTER_RIGHT))
    }

    private fun drawItemsAtBlock(
        viewPort: ViewPort,
        items: List<Item>,
        fromTheBottomUp: List<ItemIndex>,
        smallIcons: Cps,
        largeIcons: Cps,
        sublevel: SubLevel,
        mazX: Int,
        mazY: Int,
        square: ViewSquare,
        dim: Int,
        partyFacing: Direction,
        /** How far off a thing set into this square's face is, rather than lying on it. */
        shelved: DistanceFromParty,
        pastTheFrame: DistanceFromParty? = null,
        window: ViewWindow = ViewWindow.WHOLE_VIEW,
    ) {
        // the slot is the item's place in the world's table, which is what its
        // nudge is taken from, so it is carried along with it
        val itemsHere = fromTheBottomUp.mapNotNull { slot ->
            items.getOrNull(slot.value)
                ?.takeIf {
                    it.level == sublevel.level &&
                        it.location.x == mazX &&
                        it.location.y == mazY
                }
                ?.let { slot to it }
        }

        for ((slot, item) in itemsHere) {
            val nudge = nudgeOf(slot)

            when {
                item.place == SquarePlace.IN_A_NICHE -> {
                    // niche items are hidden when too far (dim 0) or on the own square (dim 3)
                    if (dim == 1 || dim == 2) {
                        sheetFor(item.icon, smallIcons, largeIcons)?.let { sheet ->
                            // Set into the wall rather than standing on the
                            // floor behind it, so it is measured at the wall.
                            viewPort.at(shelved, hiddenByCloserThings = true) {
                                viewPort.drawNicheItem(sheet, item.icon, square, dim, nudge, itemShapes)
                            }
                        }
                    }
                }

                item.place.onTheFloor -> {
                    val seenAt = item.place.asSeenFacing(partyFacing) ?: continue
                    val scaleSteps = itemScaleStepsAt(dim, seenAt)
                    if (scaleSteps.isVisible) {
                        sheetFor(item.icon, smallIcons, largeIcons)?.let { sheet ->
                            val draw = {
                                viewPort.drawFloorItem(
                                    largeIcons = sheet,
                                    iconIdx = item.icon,
                                    slot = slot,
                                    square = square,
                                    place = seenAt,
                                    scaleSteps = scaleSteps,
                                    nudge = nudge,
                                    shapes = itemShapes,
                                )
                            }
                            if (pastTheFrame != null && seenAt.isInTheFarHalf) {
                                viewPort.at(pastTheFrame, hiddenByCloserThings = true, within = window) { draw() }
                            } else {
                                draw()
                            }
                        }
                    }
                }

                // in the middle of a square is where a thing in the air is,
                // and what is in the air is not drawn lying on the floor
                else -> Logger.d(TAG) { "Not on the floor: ${item.place}, skipping" }
            }
        }
    }

    /**
     * Which sprite sheet an icon's shape lives in. The shape map decides
     * whether an icon is a small or a large item, and the two sizes are packed
     * into different files — cutting a small shape out of the large sheet
     * yields whatever else happens to sit at those coordinates.
     */
    private fun sheetFor(icon: ItemIconId, small: Cps, large: Cps): Cps? =
        when (itemShapes.locate(icon)) {
            is Cps.ShapeLocation.SmallItem -> small
            is Cps.ShapeLocation.LargeItem -> large
            Cps.ShapeLocation.NoShape -> null
        }

    private fun drawMonstersAtRow(
        relativeY: Int,
        viewPort: ViewPort,
        monsters: List<MonsterInstance>,
        monsterSheets: List<MonsterSheet>,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        windows: List<ViewWindow>,
        wallAt: (Location, WallSide) -> Maz.WallType,
    ) {
        val facingUs = direction.transformWallSide(WallSide.SOUTH)

        for (block in viewBlockRows.getValue(relativeY)) {
            val window = windows[block.square.index]
            if (window.closed) continue

            val (dx, dy) = direction.transformCoordinates(block.relativeX, block.relativeY)
            val mazX = playerX + dx
            val mazY = playerY + dy

            // Whatever stands on a square is behind the wall that square turns
            // towards the party, exactly as whatever lies on it is. A square
            // walled off from them shows them nothing of what is on it, and a
            // thing that walked in there while they were not looking does not
            // become visible by being alive.
            val face = wallAt(Location(mazX, mazY), facingUs)
            if (!sublevel.showsWhatIsOnIt(face)) continue

            // A monster of another sublevel is not somewhere else, it is
            // nowhere: its type and graphic index mean whatever that sublevel's
            // tables say, and this one's would make it a different creature.
            val monstersHere = monsters
                .filter { it.x == mazX && it.y == mazY && it.subLevel == sublevel.index }
                .sortedBy { it.place.asSeenFacing(direction) }

            for (monster in monstersHere) {
                val seenAt = monster.place.asSeenFacing(direction) ?: continue
                val sheet = monsterSheets.getOrNull(monster.gfxIndex) ?: continue
                val facing = monsterFacing(direction, monster.direction)

                // A monster swinging at the party is drawn mid-swing instead
                // of in the pose it faces them in, and only from the square
                // right in front — one further off and its arm is not in the
                // fight, so it stands as it stood.
                val pose = monster.striking
                    ?.takeIf { relativeY == NEXT_TO_THE_PARTY }
                    ?: facing.pose
                val colors = if (monsterRules.recoloursBySlot) monster.colors else MonsterColors.AS_DRAWN
                val frame = sheet.pose(pose, colors) ?: continue

                // the overlays go with the species, not with the instance
                val kind = sublevel.monsters.firstOrNull { it.id == monster.type.value }
                val decorations = kind?.decorations.orEmpty().mapNotNull { sheet.decoration(it, pose) }
                val medium = kind?.size == MonsterSize.TWO_TO_A_SQUARE
                val faceOn = pose != MonsterPose.SIDE_A && pose != MonsterPose.SIDE_B
                val lower = monsterRules.mediumStandsLower

                viewPort.at(
                    sublevel.standingAt(BlockOffset(block.relativeX, block.relativeY), seenAt, face),
                    hiddenByCloserThings = true,
                    within = window,
                ) {
                    viewPort.drawMonster(
                        frame = frame,
                        decorations = decorations,
                        square = block.square,
                        place = seenAt,
                        mirrored = facing.mirrored && monster.striking == null,
                        scaleSteps = block.scaleSteps,
                        look = monster.look,
                        named = monster.named(sublevel),
                        halfASquare = medium && lower == null,
                        faceOn = faceOn,
                        lower = if (medium && faceOn) lower?.getOrNull(block.scaleSteps.value) ?: 0 else 0,
                        evenColumnsOnly = monsterRules.evenColumnsOnly,
                    )
                }
            }
        }
    }

    /**
     * The open doorway this face is the frame of, if any: the doorway's own
     * face towards the party, or a face seen side-on that runs along a
     * doorway's square — which is where the posts of a frame are kept.
     */
    private fun doorwayFramedBy(
        slot: ViewSlot,
        sublevel: SubLevel,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        wallAt: (Location, WallSide) -> Maz.WallType,
    ): BlockOffset? {
        val own = BlockOffset(slot.relativeX, slot.relativeY)
        val alongside = when (slot.wallSide) {
            WallSide.EAST -> listOf(own, BlockOffset(slot.relativeX + 1, slot.relativeY))
            WallSide.WEST -> listOf(own, BlockOffset(slot.relativeX - 1, slot.relativeY))
            else -> listOf(own)
        }
        return alongside.firstOrNull {
            sublevel.isAnOpenDoorway(faceTowardsTheParty(it, playerX, playerY, direction, wallAt))
        }
    }

    private fun faceTowardsTheParty(
        square: BlockOffset,
        playerX: Int,
        playerY: Int,
        direction: Direction,
        wallAt: (Location, WallSide) -> Maz.WallType,
    ): Maz.WallType {
        val (dx, dy) = direction.transformCoordinates(square.relativeX, square.relativeY)
        return wallAt(Location(playerX + dx, playerY + dy), direction.transformWallSide(WallSide.SOUTH))
    }

    // A door part way open still has its panel in the opening, and that panel
    // is at the face.
    private fun SubLevel.isAnOpenDoorway(face: Maz.WallType): Boolean = when (face) {
        is Maz.WallType.Door -> face.isOpen
        else -> sightThrough(face) == WallSight.OPEN_FRAME
    }

    /** How far off something standing at [place] on [square] is, given what the square turns towards the party. */
    private fun SubLevel.standingAt(square: BlockOffset, place: ViewPlace, face: Maz.WallType) =
        if (place.isInTheFarHalf && isAnOpenDoorway(face)) {
            DistanceFromParty.pastTheFrameOf(square.relativeX, square.relativeY)
        } else {
            DistanceFromParty.standingOnSquare(square.relativeX, square.relativeY)
        }

    /**
     * The door definition a square's wall asks for, or null where the sublevel
     * has none.
     *
     * A sublevel defines up to two doors, and a maze is a fixed 32x32 whose
     * unreachable parts keep whatever bytes were left in them — so a wall
     * asking for a door nobody defined is expected. Most stay out of sight,
     * but some stand open in plain view with no door ever to close them, and
     * are drawn as the empty frame they are.
     */
    private fun SubLevel.door(index: DoorIndex, mazX: Int, mazY: Int): Door? =
        doors.getOrNull(index.value).also {
            if (it == null) {
                Logger.w(TAG) {
                    "Door ${index.value} at ($mazX,$mazY) is not defined by this level"
                }
            }
        }

    companion object {
        private const val TAG = "ViewConeRepository"

        /** The dim of the row the party stand on, which everything shrinks from. */
        private const val NEAREST_DIM = 3

        /** Quarter turns: about-face, and a turn to the right. */
        private const val HALF_TURN = 2
        private const val QUARTER_RIGHT = 1

        /** Where the three spark pictures begin on the sheet, and how big. */
        private const val FIRST_SPARK = 232
        private const val SPARK_SIDE = 16

        /** Nothing is nearer than the square you are standing on. */
        private val HERE = DistanceFromParty.standingOnSquare(0, 0)

        /** The row a monster has to be on for its arm to be in the fight. */
        private const val NEXT_TO_THE_PARTY = -1
    }
}
