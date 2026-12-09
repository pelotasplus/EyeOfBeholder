package pl.pelotasplus.eyeofbeholder.data.model

import co.touchlab.kermit.Logger
import kotlinx.collections.immutable.ImmutableList

/**
 * The 3D dungeon viewport renderer — the heart of the visual engine.
 *
 * Produces a 176×120 pixel image (22×15 tiles of 8×8) that simulates a
 * first-person 3D view of the dungeon.
 *
 * ## Rendering pipeline (called from ViewConeRepository.renderPosition)
 * 1. **Backdrop** — fill the viewport with floor/ceiling tiles from the VMP backdrop
 * 2. **Walls** — for each of the 25 wall positions (back-to-front, 4 layers):
 *    - Transform position from player-relative to maze-absolute coordinates
 *    - Determine wall type at that maze position
 *    - Draw the appropriate tiles: solid wall, door, stairs, or decoration
 * 3. **Items** — draw item icons at visible positions (scaled by distance)
 *
 * ## Wall position system
 * The viewport shows walls at 25 positions organized in 4 depth layers:
 * ```
 * Layer 4 (3 tiles ahead):  positions 0-10  (7 columns: A B C D E F G)
 * Layer 3 (2 tiles ahead):  positions 11-17 (5 columns: H I J K L)
 * Layer 2 (1 tile ahead):   positions 18-22 (3 columns: M N O)
 * Layer 1 (current row):    positions 23-24 (2 side walls: P Q)
 * ```
 * Each position is fully described by one [ViewSlot] row in [viewSlots]:
 * maze mapping, wall/door render config, and decoration slot. Positions are
 * rendered back-to-front so closer walls naturally occlude farther ones.
 *
 * ## Item rendering
 * Items in wall niches (pos=8) are drawn at positions 21, 15-17 with
 * distance-based scaling (closer = larger). Items on the floor (pos 0-3)
 * are not yet rendered.
 *
 * ## Decoration rendering
 * Decorations follow a linked list via [Dec.Decoration.linkToNextDecoration]
 * to draw multi-part overlays (e.g. an alcove frame + shelf + items).
 * Position mapping uses [ViewSlot.decoration] which maps each view position
 * to one of 10 "decoration wall slots" with mirroring and horizontal offset.
 */
@OptIn(ExperimentalUnsignedTypes::class)
class ViewPort(
    private val vmp: Vmp,
    private val vcn: Vcn,
    private val palette: Palette,
) {
    private val pixels = MutableList(ROWS * COLS) {
        RGB(0, 0, 0, true)
    }

    /** How far away whatever last painted each pixel was. */
    private val distances = MutableList(ROWS * COLS) { DistanceFromParty.BEYOND_EVERYTHING }

    private val drawnFloorItems = mutableListOf<DrawnItem>()

    private val landings = mutableListOf<Landing>()

    /** Where whatever is in hand would land, per piece of floor within reach. */
    val landingSpots: List<Landing> get() = landings

    /** One piece of floor, and where a thing put on it would be drawn. */
    data class Landing(val reach: FloorReach, val where: DrawnItem)

    /**
     * Where each thing lying on a floor was drawn, in the order they were
     * drawn, so that a click can be answered by what the player is looking at
     * rather than only by the strip of floor it landed in.
     */
    val itemsOnTheFloor: List<DrawnItem> get() = drawnFloorItems

    /** One thing's picture, as it ended up on screen. */
    data class DrawnItem(
        val slot: ItemIndex,
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
    ) {
        /**
         * Whether a click at this point is aimed at the thing. The picture is
         * given a little room around it: these are 176-by-120 pixels, and a
         * finger is not a mouse.
         */
        fun covers(x: Int, y: Int) =
            x in left - GRABBABLE until left + width + GRABBABLE &&
                y in top - GRABBABLE until top + height + GRABBABLE

        /** How far off the middle of the picture a point is, to choose between two. */
        fun howFarFrom(x: Int, y: Int): Int {
            val across = x - (left + width / 2)
            val down = y - (top + height / 2)
            return across * across + down * down
        }

        private companion object {
            const val GRABBABLE = 2
        }
    }

    private var painting = DistanceFromParty.BEYOND_EVERYTHING
    private var hiddenByCloserThings = false
    private var within = ViewWindow.WHOLE_VIEW

    /**
     * Everything drawn inside [block] is [distance] away from the party, and
     * stays inside [within].
     *
     * Walls paint regardless of what is already there, so their existing order
     * keeps deciding how they meet each other, and they see the whole view
     * because they are what narrows it for everything else. Only what stands on
     * a square — items, monsters — sets [hiddenByCloserThings], and is then cut
     * off wherever something closer has already painted.
     */
    fun <T> at(
        distance: DistanceFromParty,
        hiddenByCloserThings: Boolean = false,
        within: ViewWindow = ViewWindow.WHOLE_VIEW,
        block: () -> T,
    ): T {
        val previousDistance = painting
        val previouslyHidden = this.hiddenByCloserThings
        val previousWindow = this.within
        painting = distance
        this.hiddenByCloserThings = hiddenByCloserThings
        this.within = within
        try {
            return block()
        } finally {
            painting = previousDistance
            this.hiddenByCloserThings = previouslyHidden
            this.within = previousWindow
        }
    }

    private fun draw(x: ScreenX, y: ScreenY, rgb: RGB) {
        if (x.value !in 0..<COLS) return
        if (y.value !in 0..<ROWS) return
        if (rgb.transparent) return
        if (x.value < within.leftPixel || x.value >= within.rightPixel) return

        val offset = y.value * COLS + x.value
        // something closer already claimed this pixel
        if (hiddenByCloserThings && painting > distances[offset]) return

        pixels[offset] = rgb
        distances[offset] = painting
    }

    private fun drawBlock(x: ScreenX, y: ScreenY, tilePixels: List<RGB>, flipX: Boolean = false) {
        for (py in 0 until TILE_SIZE) {
            for (px in 0 until TILE_SIZE) {
                val pixelX = if (flipX) {
                    x + (TILE_SIZE - 1 - px)
                } else {
                    x + px
                }
                val pixelY = y + py
                if (pixelX.value in 0 until COLS && pixelY.value in 0 until ROWS) {
                    val rgb = tilePixels[py * TILE_SIZE + px]
                    if (rgb.transparent.not()) {
                        draw(pixelX, pixelY, rgb)
                    }
                }
            }
        }
    }

    fun drawWall(wallSet: WallSet, wallPosition: Int) {
        drawWall(wallSet.vmpIndex, wallPosition)
    }

    /**
     * Fills a wall position with flat red, to make something the renderer could
     * not draw impossible to miss instead of quietly leaving a hole.
     *
     * Whether it is drawn at all is [SHOW_UNDRAWABLE_WALLS].
     */
    fun drawUndrawableWall(wallPosition: Int) {
        if (!SHOW_UNDRAWABLE_WALLS) return

        val renderData = viewSlots[wallPosition].wall ?: return

        for (y in 0 until renderData.heightInTiles) {
            for (x in 0 until renderData.widthInTiles) {
                val blockIndex = x + y * TILES_PER_ROW + renderData.offsetInViewPort
                val left = (blockIndex % TILES_PER_ROW) * TILE_SIZE
                val top = (blockIndex / TILES_PER_ROW) * TILE_SIZE

                for (py in 0 until TILE_SIZE) {
                    for (px in 0 until TILE_SIZE) {
                        draw(ScreenX(left + px), ScreenY(top + py), UNDRAWABLE)
                    }
                }
            }
        }
    }

    fun drawWall(
        wallSetIndex: Int,
        wallPosition: Int,
    ) {
//        Logger.d(TAG) { "drawWall wallPosition: $wallPosition wallSetIndex: $wallSetIndex" }

        val renderData = viewSlots[wallPosition].wall ?: return

        val flipX = renderData.flipFlag == 1
        var offset = renderData.baseOffset

        val wallTiles = vmp.getWallType(wallSetIndex)

        for (y in 0 until renderData.heightInTiles) {
            for (x in 0 until renderData.widthInTiles) {
                val blockIndex = if (!flipX) {
                    x + y * TILES_PER_ROW + renderData.offsetInViewPort
                } else {
                    renderData.offsetInViewPort +
                            renderData.widthInTiles - 1 - x +
                            y * TILES_PER_ROW
                }

                val xpos = blockIndex % TILES_PER_ROW
                val ypos = blockIndex / TILES_PER_ROW

                val tile = wallTiles[offset]

                val blockFlip = tile.mirrorX xor flipX

                val tilePixels = vcn.getTileAsWall(tile.tileIndex).map {
                    palette.colorOrTransparent(it)
                }

                drawBlock(ScreenX(xpos * TILE_SIZE), ScreenY(ypos * TILE_SIZE), tilePixels, flipX = blockFlip)

                offset++
            }
            offset += renderData.skipValue
        }
    }

    fun drawBackdrop() {
        for (y in 0 until TILES_PER_COL) {
            for (x in 0 until TILES_PER_ROW) {
                val tile = vmp.backdrop[y * TILES_PER_ROW + x]
                val tilePixels = vcn.getTileAsBackdrop(tile.tileIndex).map {
                    palette.colorOrTransparent(it)
                }

                val xpos = x * TILE_SIZE
                val ypos = y * TILE_SIZE

                drawBlock(ScreenX(xpos), ScreenY(ypos), tilePixels, flipX = tile.mirrorX)
            }
        }
    }

    /**
     * @param secondLayer the sublevel's next door definition, which is where a
     *   door of two layers keeps the other one
     * @param opened how far the door has slid out of its frame
     */
    fun drawDoor(
        wallPosition: Int,
        door: Door,
        geometry: DoorGeometry,
        secondLayer: Door? = null,
        showButton: Boolean,
        opened: Int = 0,
        stuckDoor: Boolean = false
    ) {
        drawWall(WallSet.DOOR_FRAME, wallPosition)

        val slot = viewSlots[wallPosition]

        // A door seen edge-on is a frame and nothing else: its panel lies along
        // the line of sight rather than across it, so there is no picture of it
        // to draw.
        if (!slot.isFrontWall) return

        val size = (slot.door ?: return).rectangleIndex
        val doorway = geometry.doorwayRows(size)
        val panel = door.rectangles[size]

        val left = doorPanelLeft(size, panel.w, slot.relativeX)
        var switchShift = 0

        when (geometry.style) {
            null -> drawDoorByKind(door, geometry, secondLayer, size, panel, left, doorway, opened, stuckDoor)

            Eob1DoorStyle.PLAIN, Eob1DoorStyle.LOW -> blitDoor(
                door, panel, left,
                geometry.doorPanelTop(size, panel.h, opened, stuckDoor), doorway,
            )

            Eob1DoorStyle.FRAMED -> blitDoor(
                door, panel, left,
                geometry.hungTop(size, opened, stuckDoor), doorway,
            )

            Eob1DoorStyle.HALVES -> {
                blitDoor(door, panel, left, geometry.upperHalfTop(size, opened, stuckDoor), doorway)
                secondLayer?.let {
                    blitDoor(it, it.rectangles[size], left, geometry.lowerHalfTop(size, opened, stuckDoor), doorway)
                }
            }

            Eob1DoorStyle.PARTING -> {
                val middle = doorPanelLeft(size, 0, slot.relativeX)
                val apart = geometry.travel(size, opened, stuckDoor)
                val top = geometry.doorPanelTop(size, panel.h, opened = 0, stuck = false)
                val opening = partingDoorColumns(slot.block)
                blitDoor(door, panel, middle - apart - panel.w, top, doorway, columns = opening)
                blitDoor(door, panel, middle + apart, top, doorway, mirrored = true, columns = opening)
                switchShift = apart
            }
        }

        if (showButton && slot.door.buttonIndex != null) {
            val button = door.buttons[slot.door.buttonIndex]

            for (srcX in button.x until button.x + button.w) {
                for (srcY in button.y until button.y + button.h) {
                    val pixel = door.cps.pixels[srcY * door.cps.width + srcX]
                    val color = palette.colors[pixel.value]

                    val targetX = ScreenX(
                        srcX - button.x + button.posX +
                                doorwayOffset(size, slot.relativeX) + switchShift
                    )
                    val targetY = ScreenY(srcY - button.y + button.posY)
                    draw(targetX, targetY, color)
                }
            }
        }
    }

    private fun drawDoorByKind(
        door: Door,
        geometry: DoorGeometry,
        secondLayer: Door?,
        size: Int,
        panel: Door.Rectangle,
        left: Int,
        doorway: IntRange,
        opened: Int,
        stuckDoor: Boolean,
    ) {
        when (DoorKind.of(door.type)) {
            DoorKind.PANEL -> blitDoor(
                door, panel, left,
                geometry.doorPanelTop(size, panel.h, opened, stuckDoor), doorway,
            )

            // the fixed layer keeps a shut door's place whatever the door does
            DoorKind.OVER_A_VIEW -> {
                blitDoor(
                    door, panel, left,
                    geometry.doorPanelTop(size, panel.h, 0, false), doorway,
                )
                secondLayer?.let {
                    blitDoor(
                        it, it.rectangles[size], left,
                        geometry.doorPanelTop(size, panel.h, opened, stuckDoor), doorway,
                    )
                }
            }

            DoorKind.SPLIT -> {
                blitDoor(
                    door, panel, left,
                    geometry.splitAboveTop(size, opened), doorway,
                )
                secondLayer?.let {
                    val below = it.rectangles[size]
                    blitDoor(
                        it, below, left,
                        geometry.splitBelowTop(size, below.h, opened), doorway,
                    )
                }
            }
        }
    }

    private fun blitDoor(
        door: Door,
        rectangle: Door.Rectangle,
        left: Int,
        top: Int,
        doorway: IntRange,
        mirrored: Boolean = false,
        columns: IntRange? = null,
    ) {
        for (srcX in rectangle.x until rectangle.x + rectangle.w) {
            val across = srcX - rectangle.x
            val targetX = ScreenX(left + if (mirrored) rectangle.w - 1 - across else across)
            if (columns != null && targetX.value !in columns) continue

            for (srcY in rectangle.y until rectangle.y + rectangle.h) {
                val targetY = ScreenY(srcY - rectangle.y + top)
                if (targetY.value !in doorway) continue

                val pixel = door.cps.pixels[srcY * door.cps.width + srcX]
                draw(targetX, targetY, palette.colors[pixel.value])
            }
        }
    }

    /**
     * Draws a complete decoration, following the linked list of decoration parts.
     *
     * @param decoration The sublevel decoration containing Dec and Cps data
     * @param wallPosition View position (0-24) where to render the decoration
     */
    fun drawDecoration(
        decoration: Decoration,
        wallPosition: Int,
    ) {
        val dec = decoration.dec
        val cps = decoration.cps
        val isAtWall = decoration.wallType != 0

//        Logger.d(TAG) { "drawDecoration wallPosition: $wallPosition isAtWall: $isAtWall decoration ${decoration.decorationID}"}

        // Start with the decoration at decorationID
        var currentIndex = decoration.decorationID

        // Follow the linked list of decoration parts
        while (currentIndex in dec.decorations.indices) {
            val decDecoration = dec.decorations[currentIndex]

            drawDecorationPart(
                decoration = decDecoration,
                rectangles = dec.rectangles,
                cps = cps,
                wallPosition = wallPosition,
                isAtWall = isAtWall,
            )

            // Move to next linked decoration
            currentIndex = decDecoration.linkToNextDecoration
            // linkToNextDecoration of 0 means end of chain
            if (currentIndex == 0) break
        }
    }

    /**
     * Draws a single decoration part.
     */
    private fun drawDecorationPart(
        decoration: Dec.Decoration,
        rectangles: ImmutableList<Dec.DecorationRectangle>,
        cps: Cps,
        wallPosition: Int,
        isAtWall: Boolean,
    ) {
        if (wallPosition !in viewSlots.indices) {
            return
        }

        val slot = viewSlots[wallPosition]
        val decPos = slot.decoration

        // Calculate horizontal shift
        val dx = if (isAtWall) {
            8 * decPos.xDelta
        } else {
            slot.floorDecorationX
        }

        // Get decoration wall position (0-9)
        val pos = decPos.wall
        if (pos < 0 || pos >= decoration.rectangleIndices.size) {
            return
        }

        // Get rectangle index for this view position
        val rectIndex = decoration.rectangleIndices[pos]
        if (rectIndex == 0xFF || rectIndex >= rectangles.size) {
            return
        }

        val rect = rectangles[rectIndex]

        // Check if mirroring applies (bit 0 of flags, only for front walls)
        val mirrored = slot.isFrontWall && (decoration.flags and 0x01) != 0

        // Get screen coordinates from decoration data
        val screenY = decoration.yCoords[pos]
        val screenX = decoration.xCoords[pos]

        // Source rectangle in CPS (multiply by 8 for actual coords)
        val srcX = rect.x * 8
        val srcY = rect.y
        val srcWidth = rect.w * 8
        val srcHeight = rect.h

        // Draw pixels
        var targetY = screenY
        for (j in srcY until srcY + srcHeight) {
            var targetX = if (mirrored) {
                22 * 8 - screenX - 1
            } else {
                screenX
            }

            for (i in srcX until srcX + srcWidth) {
                // Get pixel from CPS
                val cpsIndex = j * cps.width + i
                if (cpsIndex < 0 || cpsIndex >= cps.pixels.size) continue

                // draw() skips transparent (index 0) and out-of-bounds pixels
                val color = palette.colorOrTransparent(cps.pixels[cpsIndex])

                // Calculate final screen position
                val finalX = if (mirrored) {
                    ScreenX(targetX + dx)
                } else if (decPos.xFlip == 1) {
                    // Right side walls - mirror horizontally
                    ScreenX(22 * 8 - (targetX + dx))
                } else {
                    ScreenX(targetX + dx)
                }

                draw(finalX, ScreenY(targetY), color)

                if (mirrored) targetX-- else targetX++
            }
            targetY++
        }
    }

    fun getRows(): List<List<RGB>> {
        return pixels.chunked(COLS)
    }

    /**
     * Draws an item lying at one corner of a visible block.
     *
     * Placement is corner-accurate via [blockSpot] (baseline y 124), so an
     * item keeps its side of the square as the party approaches and steps onto
     * it. On the party's own square (block 16) only the two corners ahead are
     * visible — [scaleSteps] is -1 for the ones behind and the caller skips
     * them.
     *
     * @param largeIcons The floor-item icon sheet (ITEML1.CPS)
     * @param iconIdx Item icon index
     * @param place Where on the block, as the party see it
     * @param scaleSteps 2/3 shrink steps from [itemScaleStepsAt]
     */
    fun drawFloorItem(
        largeIcons: Cps,
        iconIdx: ItemIconId,
        slot: ItemIndex,
        square: ViewSquare,
        place: ViewPlace,
        scaleSteps: ScaleSteps,
        nudge: ItemNudge,
        shapes: ItemShapes,
    ) {
        Logger.d(TAG) { "drawFloorItem $iconIdx square=${square.index} at=$place scale=$scaleSteps" }

        val icon = itemPicture(largeIcons, iconIdx, shapes, scaleSteps) ?: return

        val spot = blockSpot(square,place)
        val startX = ScreenX(shapes.column(spot.x + 88 - icon.w / 2 + nudge.across))
        val startY = ScreenY(spot.y + 124 - icon.h + nudge.down)

        drawIcon(icon, startX, startY, fadeSteps = shapes.fadeFor(scaleSteps))

        drawnFloorItems += DrawnItem(
            slot = slot,
            left = startX.value,
            top = startY.value,
            width = icon.w,
            height = icon.h,
        )
    }

    /**
     * Where the thing in hand would come to rest on one of the pieces of floor
     * the party can reach, without drawing anything.
     *
     * Putting a thing down is aimed the same way picking one up is: at the
     * floor the player is looking at. A strip of screen and the picture of a
     * thing standing on it do not have the same edges, and it is the picture
     * the player means.
     */
    fun landingSpot(
        largeIcons: Cps,
        iconIdx: ItemIconId,
        slot: ItemIndex,
        reach: FloorReach,
        square: ViewSquare,
        place: ViewPlace,
        scaleSteps: ScaleSteps,
        nudge: ItemNudge,
        shapes: ItemShapes,
    ) {
        val icon = itemPicture(largeIcons, iconIdx, shapes, scaleSteps) ?: return

        val spot = blockSpot(square,place)

        landings += Landing(
            reach = reach,
            where = DrawnItem(
                slot = slot,
                left = shapes.column(spot.x + 88 - icon.w / 2 + nudge.across),
                top = spot.y + 124 - icon.h + nudge.down,
                width = icon.w,
                height = icon.h,
            ),
        )
    }

    /**
     * Draws an item shelved in a wall niche, centered in its alcove.
     *
     * @param smallIcons The niche-item icon sheet (ITEMS1.CPS)
     * @param iconIdx Item icon index
     * @param dim Depth row 0-3 (0 = three rows ahead); selects baseline and scale
     */
    fun drawNicheItem(
        smallIcons: Cps,
        iconIdx: ItemIconId,
        square: ViewSquare,
        dim: Int,
        nudge: ItemNudge,
        shapes: ItemShapes,
    ) {
        Logger.d(TAG) { "drawNicheItem $iconIdx square=${square.index} dim=$dim" }

        // a niche is drawn at the size the far-left corner of its square would be
        val scaleSteps = itemScaleStepsAt(dim, ViewPlace.FAR_LEFT)
        val icon = itemPicture(smallIcons, iconIdx, shapes, scaleSteps) ?: return

        // sideways only: a shelf is not deep enough to move a thing along
        val startX = ScreenX(shapes.column((nicheItemX[square.index] - icon.w / 2 + nudge.across).value))
        val startY = nicheItemY[dim] - icon.h

        drawIcon(icon, startX, startY, fadeSteps = shapes.fadeFor(scaleSteps))
    }

    /**
     * A thing's picture [steps] smaller than it is up close: cut ready-made
     * where the sheet keeps smaller copies, shrunk here where it does not.
     */
    private fun itemPicture(sheet: Cps, icon: ItemIconId, shapes: ItemShapes, steps: ScaleSteps): Cps.ItemIcon? {
        if (shapes.preScaled) return sheet.getItemIcon(icon, shapes, smaller = steps.value)
        var picture = sheet.getItemIcon(icon, shapes) ?: return null
        repeat(steps.value) { picture = scaleDown(picture) }
        return picture
    }

    /**
     * Draws the sparks hanging over a teleporter square.
     *
     * Unlike everything else in the cone these are not scaled or faded with
     * distance: each depth row has its own blobs cut at the size it needs.
     *
     * @param decorations DECORATE.CPS, which the blobs are cut from
     * @param dim Depth row 0-3; the party's own row shows nothing
     * @param pulse Which half of the flicker to draw
     */
    fun drawTeleporter(
        decorations: Cps,
        square: ViewSquare,
        dim: Int,
        pulse: TeleporterPulse,
    ) {
        val haze = teleporterHazeAt(dim) ?: return
        val left = nicheItemX[square.index] - haze.leftOfNiche

        haze.clouds.forEachIndexed { index, cloud ->
            val blob = haze.blobFor(index, pulse)
            val icon = decorations.cut(blob.x, blob.y, blob.w, blob.h)

            for (spark in cloud.sparks) {
                drawIcon(
                    icon,
                    left + cloud.shiftedBy.dx + spark.dx,
                    haze.top + cloud.shiftedBy.dy + spark.dy,
                )
            }
        }
    }

    /**
     * Draws the curtain a wall of force fills its doorway with.
     *
     * Woven rather than scaled: each depth has its own tile at the size it
     * needs, laid out in a grid across the doorway.
     *
     * @param decorations DECORATE.CPS, which the tiles are cut from
     * @param dim Depth row 0-3; the party's own row shows nothing
     * @param pulse Which half of the flicker to draw
     */
    fun drawWallOfForce(
        decorations: Cps,
        square: ViewSquare,
        dim: Int,
        pulse: TeleporterPulse,
    ) {
        val curtain = forceCurtains.getOrNull(dim) ?: return
        val left = forceCurtainX.getOrNull(square.index) ?: return

        var top = curtain.top
        repeat(curtain.down) { row ->
            val tile = curtain.tileFor(row, pulse)
            val woven = decorations.cut(tile.x, tile.y, tile.w, tile.h)

            repeat(curtain.across) { column ->
                drawIcon(woven, ScreenX(left + column * tile.w), top)
            }
            top += tile.h
        }
    }

    /**
     * One spark of a casting, put down flat where the table says.
     *
     * No distance and no scaling: these are not in the room, they are over it,
     * so nothing is nearer than they are and nothing hides them.
     */
    fun drawSpark(icon: Cps.ItemIcon, at: ScreenX, and: ScreenY) {
        drawIcon(icon, at, and)
    }

    /** Over everything, like the sparks: it is struck over the view, not stood in it. */
    fun drawLightningColumn(column: ALightningColumn, piece: Cps.ItemIcon) {
        var index = 0
        var top = 0
        while (top < ROWS) {
            val mirrored = column.mirrored(index)
            for (y in 0 until piece.h) {
                for (x in 0 until piece.w) {
                    val from = if (mirrored) piece.w - 1 - x else x
                    draw(
                        ScreenX(ALightningColumn.LEFT + x),
                        ScreenY(top + y),
                        palette.colorOrTransparent(piece.pixels[y * piece.w + from]),
                    )
                }
            }
            index++
            top += piece.h
        }
    }

    private fun drawIcon(
        icon: Cps.ItemIcon,
        startX: ScreenX,
        startY: ScreenY,
        fadeSteps: ScaleSteps = ScaleSteps(0),
    ) {
        for (y in 0 until icon.h) {
            for (x in 0 until icon.w) {
                val pixel = palette.fadedIndex(icon.pixels[y * icon.w + x], fadeSteps)
                draw(startX + x, startY + y, palette.colorOrTransparent(pixel))
            }
        }
    }

    /**
     * Draws a monster pose at one of the visible blocks.
     *
     * @param frame Near-size pose cut from the sprite sheet
     * @param decorations Overlays for this pose, drawn over the frame in order
     * @param place Where on the block, as the party see it
     * @param mirrored Draw horizontally flipped (for right-facing side poses)
     * @param scaleSteps Number of 2/3 shrink steps for distance
     * @param struck whether it was hit this instant, which is shown by
     *   drawing the whole shape in one colour for a moment.
     */
    fun drawMonster(
        frame: Cps.ItemIcon,
        decorations: List<MonsterDecoration>,
        square: ViewSquare,
        place: ViewPlace,
        mirrored: Boolean,
        scaleSteps: ScaleSteps,
        look: MonsterLook? = null,
        named: String = "",
        /** Whether it is one of the kind that stand two to a square — see [pairedSpot]. */
        halfASquare: Boolean = false,
        /** And whether it is seen from in front or behind rather than side-on. */
        faceOn: Boolean = true,
        /** How many rows below its place it stands. */
        lower: Int = 0,
        evenColumnsOnly: Boolean = false,
    ) {
        Logger.d(TAG) { "drawMonster $named, $place, mirrored=$mirrored, scale=$scaleSteps" }

        val icon = frame.shrunk(scaleSteps)

        val spot = if (halfASquare) pairedSpot(square, place, scaleSteps, faceOn) else blockSpot(square,place)
        val left = spot.x + 88 - icon.w / 2
        val startX = ScreenX(if (evenColumnsOnly) left and EVEN else left)
        val startY = ScreenY(spot.y + 127 + lower - icon.h)

        blit(icon, startX, startY, mirrored, scaleSteps, look)

        for (decoration in decorations) {
            val overlay = decoration.frame.shrunk(scaleSteps)
            val offsetX = decoration.offsetX.shrunk(scaleSteps)
            val offsetY = decoration.offsetY.shrunk(scaleSteps)
            // the offset is measured from whichever edge the sprite starts at
            val left = if (mirrored) icon.w - offsetX - overlay.w else offsetX
            blit(overlay, startX + left, startY + offsetY, mirrored, scaleSteps, look)
        }
    }

    /**
     * Where one of a kind that stand two to a square is drawn.
     *
     * A pair keep two corners across the square from each other, which seen
     * as they are would put one ahead of the other whichever way the party
     * look. They are drawn by how they are turned instead: seen from in front
     * or behind, each keeps its own side but both stand level, a little
     * behind the near edge; seen side-on, they are lined up down the middle,
     * each at its own depth. One alone at a corner is drawn the same way.
     */
    private fun pairedSpot(square: ViewSquare, place: ViewPlace, scaleSteps: ScaleSteps, faceOn: Boolean): BlockSpot {
        val own = blockSpot(square,place)
        if (place == ViewPlace.MIDDLE) return own
        return if (faceOn) {
            BlockSpot(own.x, blockSpot(square,ViewPlace.FAR_LEFT).y + PAIR_STANDS_BACK.getOrElse(scaleSteps.value) { 0 })
        } else {
            BlockSpot(blockSpot(square,ViewPlace.MIDDLE).x, own.y)
        }
    }

    private fun blit(
        icon: Cps.ItemIcon,
        startX: ScreenX,
        startY: ScreenY,
        mirrored: Boolean,
        scaleSteps: ScaleSteps,
        look: MonsterLook? = null,
    ) {
        for (y in 0 until icon.h) {
            for (x in 0 until icon.w) {
                val srcX = if (mirrored) icon.w - 1 - x else x
                val was = icon.pixels[y * icon.w + srcX]

                // Struck, a monster is its own shape in one colour, and only
                // the colour that is no colour at all is left alone; it does
                // not fade with distance, being no longer painted in the
                // colours that fade. Stone keeps every shade, in grey, and
                // fades as anything painted does.
                val pixel = when {
                    was.isTransparent -> was
                    look == MonsterLook.STRUCK -> STRUCK
                    look == MonsterLook.STONE ->
                        palette.fadedIndex(PaletteIndex(palette.stoneTable[was.value]), scaleSteps)
                    else -> palette.fadedIndex(was, scaleSteps)
                }

                draw(startX + x, startY + y, palette.colorOrTransparent(pixel))
            }
        }
    }

    private fun Cps.ItemIcon.shrunk(scaleSteps: ScaleSteps): Cps.ItemIcon {
        var icon = this
        repeat(scaleSteps.value) { icon = scaleDown(icon) }
        return icon
    }

    /** An offset shrinks by the same 2/3 a step as the sprite it belongs to. */
    private fun Int.shrunk(scaleSteps: ScaleSteps): Int {
        var value = this
        repeat(scaleSteps.value) { value = value * 2 / 3 }
        return value
    }

    private fun scaleDown(
        itemIcon: Cps.ItemIcon
    ): Cps.ItemIcon {
        val output = mutableListOf<PaletteIndex>()

        // --- Row pass: keep row 0, keep row 1, skip row 2, repeat ---
        var row = 0
        while (row < itemIcon.h) {
            // keep row
            val rowStart = row * itemIcon.w
            output.addAll(scaleRow(itemIcon.pixels.subList(rowStart, rowStart + itemIcon.w)))
            row++

            if (row >= itemIcon.h) break

            // keep row
            val rowStart2 = row * itemIcon.w
            output.addAll(scaleRow(itemIcon.pixels.subList(rowStart2, rowStart2 + itemIcon.w)))
            row++

            if (row >= itemIcon.h) break

            // skip row
            row++
        }

        val outWidth = scaleRow(itemIcon.pixels.subList(0, itemIcon.w)).size
        val outHeight = output.size / outWidth
        return Cps.ItemIcon(w = outWidth, h = outHeight, pixels = output)
    }

    // Column pass: for every 6 pixels keep [0,1,3,4], drop [2,5]
    private fun scaleRow(row: List<PaletteIndex>): List<PaletteIndex> {
        val out = mutableListOf<PaletteIndex>()
        var col = 0
        while (col + 5 < row.size) {
            out.add(row[col])      // keep p0
            out.add(row[col + 1])  // keep p1
            // drop row[col + 2]   // drop p2
            out.add(row[col + 3])  // keep p3
            out.add(row[col + 4])  // keep p4
            // drop row[col + 5]   // drop p5
            col += 6
        }
        // remainder: keep whatever is left (1 or 2 pixels)
        while (col < row.size) {
            out.add(row[col++])
        }
        return out
    }


    /**
     * A thing in the air, drawn at the height of it.
     *
     * [over] is the quarter of the square it is crossing as the party see it,
     * which is what decides how far down the corridor's width it goes: a thing
     * loosed from the left goes down the left. The height is the same for all
     * of them and for every distance — a thing in the air is not on the floor,
     * and the floor is the only thing perspective is kept for here.
     */
    fun drawInFlight(
        icon: Cps.ItemIcon,
        square: ViewSquare,
        scaleSteps: ScaleSteps,
        over: ViewPlace = ViewPlace.MIDDLE,
        mirrored: Boolean = false,
        fadeSteps: ScaleSteps = scaleSteps,
        evenColumnsOnly: Boolean = false,
    ) {
        Logger.d(TAG) {
            "drawInFlight ${icon.w}x${icon.h} square=${square.index} over=$over " +
                "scale=$scaleSteps mirrored=$mirrored"
        }

        val shape = icon.shrunk(scaleSteps)
        val spot = blockSpot(square,over)
        val left = spot.x + 88 - shape.w / 2

        blit(
            shape,
            ScreenX(if (evenColumnsOnly) left and EVEN else left),
            ScreenY(EYE_LEVEL - shape.h / 2),
            mirrored,
            fadeSteps,
        )
    }

    /**
     * A fireball going off, which is drawn a pixel at a time.
     *
     * The sparks are told apart from everything else drawn here by having no
     * picture at all: each is one lit pixel, put where the sums say it is.
     * They are as far off as the square they burst on, so the walls between
     * take them the same way they take anything else standing there.
     */
    fun drawBurst(
        burst: Burst,
        square: ViewSquare,
        howFarOff: DistanceFromParty,
        shrunkBy: Int,
    ) {
        val middle = blockSpot(square,ViewPlace.MIDDLE).x + 88

        at(howFarOff, hiddenByCloserThings = true) {
            burst.sparks.forEach { spark ->
                val colour = burst.colourOf(spark) ?: return@forEach

                draw(
                    ScreenX(middle + (spark.x shr 6 shr shrunkBy)),
                    ScreenY(Burst.FROM_THE_TOP + (spark.y shr 6 shr shrunkBy)),
                    palette.colorOrTransparent(colour),
                )
            }
        }
    }

    /**
     * The fan of flame a burning hands throws up, across the bottom of the
     * view.
     *
     * Over everything, like the swirl: it is coming off the caster's own
     * hands rather than standing anywhere in the room, so nothing in the
     * corridor is in front of it.
     *
     * @param thrown THROWN.CPS, which the three beams are cut from
     */
    fun drawFlames(thrown: Cps) {
        AFanOfFlame.FLAMES.forEach { flame ->
            blit(thrown.flame(flame.beam), flame.at, flame.and, flame.mirrored, ScaleSteps(0))
        }
    }

    /**
     * The swirl of a cone of cold, a lit pixel per spark.
     *
     * Drawn over everything rather than at a distance. The cold is not
     * somewhere in the room — it is coming off the caster's own hands, in
     * front of the whole view, so nothing in the room stands in front of it.
     */
    fun drawVortex(vortex: AVortex) {
        vortex.sparks.forEach { spark ->
            val colour = spark.showing ?: return@forEach
            val x = ((spark.x shr AVortex.FRACTION) + AVortex.MIDDLE_X)
                .coerceIn(0, COLS - 1)
            val y = ((spark.y shr AVortex.FRACTION) + AVortex.MIDDLE_Y)
                .coerceIn(0, ROWS - 1)

            draw(ScreenX(x), ScreenY(y), palette.colorOrTransparent(colour))
        }
    }

    companion object {
        private const val TAG = "ViewPort"

        /** How far behind the far corners a pair seen face-on stand, by how shrunk they are. Transcribed. */
        private val PAIR_STANDS_BACK = listOf(4, 2, 0)

        private const val EVEN = -2

        /**
         * How high up the view a thing in flight is drawn, which is the same
         * however far off it is: a bolt comes at head height down the corridor
         * rather than rising out of the floor as it nears.
         */
        private const val EYE_LEVEL = 44

        /**
         * Paint walls the renderer could not draw bright red rather than
         * leaving a hole.
         *
         * Every level maps only the wall indices it uses, so the unreachable
         * corners of a maze refer to indices that have no appearance. Those are
         * expected and invisible. If red ever shows up on screen it means one
         * of them is reachable after all, which is a real gap worth chasing.
         */
        private const val SHOW_UNDRAWABLE_WALLS = true

        private val UNDRAWABLE = RGB(255, 0, 0, false)

        /** The one colour a monster is drawn in for the moment after it is hit. */
        private val STRUCK = PaletteIndex(15)

        const val ROWS = 120
        const val COLS = 176
        const val TILE_SIZE = 8
        const val TILES_PER_ROW = 22
        const val TILES_PER_COL = 15
    }
}

/** A monster drawn other than in its own colours. */
enum class MonsterLook {
    /** The flash of a blow, for the instant it lands: one flat colour. */
    STRUCK,

    /** Stone, for good: every shade kept, in grey — see [Palette.stoneTable]. */
    STONE,
}
