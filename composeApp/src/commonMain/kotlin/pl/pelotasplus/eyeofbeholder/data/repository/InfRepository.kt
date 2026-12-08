package pl.pelotasplus.eyeofbeholder.data.repository

import co.touchlab.kermit.Logger
import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.asTheGameDrawsIt
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.DamageDice
import pl.pelotasplus.eyeofbeholder.data.model.Dec
import pl.pelotasplus.eyeofbeholder.data.model.Decoration
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Door
import pl.pelotasplus.eyeofbeholder.data.model.DoorShapeSet
import pl.pelotasplus.eyeofbeholder.data.model.Eob1DoorHeader
import pl.pelotasplus.eyeofbeholder.data.model.eob1DoorGeometry
import pl.pelotasplus.eyeofbeholder.data.model.eob1Doors
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GroupTurns
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Trigger
import pl.pelotasplus.eyeofbeholder.data.model.TriggerFlags
import pl.pelotasplus.eyeofbeholder.data.model.MonsterDecorationSetId
import pl.pelotasplus.eyeofbeholder.data.model.MonsterGfx
import pl.pelotasplus.eyeofbeholder.data.model.MonsterImmunities
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.MonsterProperty
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSize
import pl.pelotasplus.eyeofbeholder.data.model.ScriptTimer
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.SubLevel
import pl.pelotasplus.eyeofbeholder.data.model.WallFlags
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptOffset
import pl.pelotasplus.eyeofbeholder.data.model.script.ClearFlag
import pl.pelotasplus.eyeofbeholder.data.model.script.CloseDoor
import pl.pelotasplus.eyeofbeholder.data.model.script.ConsumeItem
import pl.pelotasplus.eyeofbeholder.data.model.script.CreateMonster
import pl.pelotasplus.eyeofbeholder.data.model.script.Damage
import pl.pelotasplus.eyeofbeholder.data.model.script.Dialog
import pl.pelotasplus.eyeofbeholder.data.model.script.Encounter
import pl.pelotasplus.eyeofbeholder.data.model.script.End
import pl.pelotasplus.eyeofbeholder.data.model.script.Eob1Script
import pl.pelotasplus.eyeofbeholder.data.model.script.Eval
import pl.pelotasplus.eyeofbeholder.data.model.script.GoSub
import pl.pelotasplus.eyeofbeholder.data.model.script.Goto
import pl.pelotasplus.eyeofbeholder.data.model.script.Launcher
import pl.pelotasplus.eyeofbeholder.data.model.script.Message
import pl.pelotasplus.eyeofbeholder.data.model.script.NewItem
import pl.pelotasplus.eyeofbeholder.data.model.script.NewLevelOrMonster
import pl.pelotasplus.eyeofbeholder.data.model.script.OpenDoor
import pl.pelotasplus.eyeofbeholder.data.model.script.Return
import pl.pelotasplus.eyeofbeholder.data.model.script.Script
import pl.pelotasplus.eyeofbeholder.data.model.script.SetFlag
import pl.pelotasplus.eyeofbeholder.data.model.script.SetWall
import pl.pelotasplus.eyeofbeholder.data.model.script.Sound
import pl.pelotasplus.eyeofbeholder.data.model.script.SpecialEvent
import pl.pelotasplus.eyeofbeholder.data.model.script.Teleport
import pl.pelotasplus.eyeofbeholder.data.model.script.ToggleWall
import pl.pelotasplus.eyeofbeholder.data.model.script.Turn
import pl.pelotasplus.eyeofbeholder.data.model.script.UpdateScreen
import pl.pelotasplus.eyeofbeholder.data.model.script.Wait

/**
 * Parses .INF files — the most complex game data format, containing complete level data.
 *
 * An INF file is LCW-compressed and structured as three sequential blocks:
 *
 * ## Block A — SubLevels (from start to offsetBlockB)
 * A linked list of sublevel definitions. Each sublevel contains:
 * - Maze reference (.MAZ filename → loaded via [MazRepository])
 * - Viewport mapping reference (.VMP → [VmpRepository])
 * - Tile set reference (.VCN, derived from VMP name → [VcnRepository])
 * - Palette (.PAL → [PalRepository], either custom or derived from VMP name)
 * - Sound filename
 * - 2 door definitions with CPS graphics, rectangles, and buttons
 * - Monster graphics (up to 2 CPS sprite sheets)
 * - Monster properties (AD&D stats, terminated by 0xFF)
 * - Decoration blocks (DEC+CPS pairs, then wall-to-decoration mappings)
 * - Script timers (function/ticks pairs, terminated by 0xFFFF)
 * - 0xFFFF padding between sublevels
 *
 * ## Block B — Scripts & Messages (from offsetBlockB to offsetBlockC)
 * - Monster instance data (30 entries)
 * - Script bytecode (29 opcodes, see ScriptToken hierarchy)
 * - Null-terminated message strings
 *
 * ## Block C — Trigger Map (from offsetBlockC to end)
 * - Count of trigger entries
 * - Each entry: packed location, flags, script offset
 *
 * ## Opcode table (Block B script)
 * ```
 * 0xFF=SetWall  0xFE=ToggleWall  0xFD=OpenDoor   0xFC=CloseDoor
 * 0xFB=CreateMonster  0xFA=Teleport  0xF8=Message  0xF7=SetFlag
 * 0xF6=Sound  0xF5=ClearFlag  0xF3=Damage  0xF2=Goto  0xF1=End
 * 0xF0=Return  0xEF=GoSub  0xEE=Eval  0xED=ConsumeItem
 * 0xEC=NewLevelOrMonster  0xEA=NewItem  0xE9=Launcher  0xE8=Turn
 * 0xE6=Encounter  0xE5=Wait  0xE4=UpdateScreen  0xE3=Dialog
 * 0xE2=SpecialEvent
 * ```
 */
interface InfRepository {
    suspend fun loadInf(name: String): Result<Inf>

    /**
     * Only the level's script. Block B does not refer back to Block A, so this
     * seeks straight past it and loads none of the mazes, tile sets, palettes
     * or graphics a full [loadInf] pulls in.
     */
    suspend fun loadScript(name: String): Result<List<Script>>
}

class InfRepositoryImpl(
    private val resourceRepository: ResourceRepository,
    private val mazRepository: MazRepository,
    private val vmpRepository: VmpRepository,
    private val vcnRepository: VcnRepository,
    private val palRepository: PalRepository,
    private val cpsRepository: CpsRepository,
    private val decRepository: DecRepository,
    private val game: GameTitle = GameTitle.EOB2,
) : InfRepository {

    private val TAG = "InfRepository"

    override suspend fun loadInf(name: String): Result<Inf> {
        return runCatching {
            val decompressed = resourceRepository.decompressResource("files/$name").bytes
            when (game) {
                GameTitle.EOB1 -> decodeEob1Inf(name, decompressed)
                GameTitle.EOB2 -> decodeInf(name, decompressed)
            }
        }
    }

    override suspend fun loadScript(name: String): Result<List<Script>> {
        if (game == GameTitle.EOB1) {
            return loadInf(name).map { it.script }
        }
        return runCatching {
            val decompressed = resourceRepository.decompressResource("files/$name").bytes
            val reader = ByteReader(decompressed)

            val offsetBlockB = reader.readU16LE()
            reader.skip(offsetBlockB - reader.offset)

            readBlockBHeader(reader)
            readScript(reader)
        }
    }

    private suspend fun decodeInf(name: String, bytes: UByteArray): Inf {
        val levelNumber = name.replace("LEVEL", "").replace(".INF", "").toInt()

        val reader = ByteReader(bytes)

        val offsetBlockB = reader.readU16LE()
        Logger.d(TAG) { "Block B starts at $offsetBlockB" }

        val subLevels = mutableListOf<SubLevel>()

        var subLevelIndex = 0
        while (reader.offset < offsetBlockB) {
            val nextSubLevelOffset = reader.readU16LE()
            Logger.d(TAG) { "Starting sublevel at ${reader.offset} nextSubLevelOffset $nextSubLevelOffset offsetBlockB offset is $offsetBlockB" }

            var cmd = reader.readU8()
            check(cmd == 0xEC) { "expected 0xEC, got ${cmd.toHexString()}" }

            val mazName = reader.readString(13).uppercase()
            Logger.d(TAG) { "Maz name '$mazName'" }

            val maz = mazRepository.loadMaz(mazName).getOrThrow()

            val vmpName = reader.readString(13)
                .uppercase() + ".VMP"
            Logger.d(TAG) { "VMP name '$vmpName'" }
            val vmp = vmpRepository.loadVmp(vmpName).getOrThrow()

            val vcnName = vmpName.replace(".VMP", ".VCN")
            Logger.d(TAG) { "VCN name '$vcnName'" }
            val vcn = vcnRepository.loadVcn(vcnName).getOrThrow()

            cmd = reader.readU8()
            check(cmd == 0xFF || cmd == 0x01) { "expected 0xFF or 0x01, got 0x${cmd.toHexString()}" }

            val palette = if (cmd != 0xFF) {
                reader.readString(13).uppercase() + ".PAL"
            } else {
                vmpName.replace(".VMP", ".PAL")
            }
            Logger.d(TAG) { "Palette name '$palette'" }
            val pal = palRepository.loadPal(palette).getOrThrow()

            val sound = reader.readString(13)
            Logger.d(TAG) { "Sound file '$sound'" }

            val doors = readDoors(reader)
            doors.forEach { door ->
                Logger.d(TAG) { "Got door: $door" }
            }

            val stepsUntilScriptCall = reader.readU16LE()
            Logger.d(TAG) { "stepsUntilScriptCall/maxMonstersCount is $stepsUntilScriptCall" }

            val monsterGfx = readMonsterGfx(reader)
            monsterGfx.forEach { monsterGfx ->
                Logger.d(TAG) { "Got monster gfx: $monsterGfx" }
            }

            val monsters = readMonsterProperties(reader)
            monsters.forEach {
                Logger.d(TAG) { "Got monster: $it" }
            }

            cmd = reader.readU8()
            check(cmd == 0xEC) { "expected 0xFF, got 0x${cmd.toHexString()}" }

            val decorations = readDecorations(reader, NAME_LENGTH)

            val scriptTimers = readScriptTimers(reader)
            scriptTimers.forEach {
                Logger.d(TAG) { "Got script timer: $it" }
            }

            Logger.d(TAG) { "After script timers Offset is ${reader.offset} remaining ${reader.remaining}" }

            check(reader.offset == nextSubLevelOffset) {
                "Expected to be at sublevel offset $nextSubLevelOffset but is at offset ${reader.offset}"
            }

            // extra padding
            val padding = reader.readU16LE()
            check(padding == 0xFFFF) {
                "Expected padding to be 0xFFFF but is ${padding.toHexString()}"
            }

            subLevels.add(
                SubLevel(
                    level = levelNumber,
                    index = subLevelIndex,
                    maz = maz,
                    vmp = vmp,
                    vcn = vcn,
                    scriptTimers = scriptTimers,
                    stepsUntilScriptCall = stepsUntilScriptCall,
                    monsters = monsters,
                    monsterGfx = monsterGfx,
                    sound = sound,
                    doors = doors,
                    palette = pal,
                    decorations = decorations
                )
            )

            subLevelIndex += 1

            Logger.d(TAG) { "Done reading sublevel offset is ${reader.offset} offsetBlockB $offsetBlockB" }
        }

        // done reading Block A so main level and all sublevels
        check(offsetBlockB == (reader.offset)) {
            "After reading main level and all sublevels expected to be at offset $offsetBlockB but is at offset ${reader.offset}"
        }

        return finishBlocksBAndC(name, reader, subLevels)
    }

    /**
     * A level of the first game. Its Block A is a single level laid out
     * differently from the second game's:
     *
     * ```
     * u16        where the trigger table is, which is where the script ends
     * 12 bytes   maze file name
     * 12 bytes   wall set name: its .VMP, .VCN and .PAL
     * 12 bytes   unused here
     * 4 bytes    the two doors: picture and shape slot of each, 0xFF none
     * u8, u16    script timer mode and ticks
     * u16        steps until the square at 0x0 is called
     * 2 × 13     monster sheets: a slot byte (0xFF none), then a 12-byte name
     * pairs      monster timers: slot and interval, until 0xFF
     * 30 × 14    the monsters the level starts with
     * u16 + …    decorations, as in the second game but with 12-byte names
     * …          the script and its triggers, read by [Eob1Script]
     * ```
     *
     * The timer mode's lowest bit calls the square at 0x0 every so many ticks,
     * and the next one every so many steps. The monsters are not read yet, and
     * say so.
     */
    private suspend fun decodeEob1Inf(name: String, bytes: UByteArray): Inf {
        val levelNumber = name.replace("LEVEL", "").replace(".INF", "").toInt()
        val reader = ByteReader(bytes)

        reader.readU16LE()
        val mazName = reader.readString(EOB1_NAME_LENGTH).uppercase()
        val wallSet = reader.readString(EOB1_NAME_LENGTH).uppercase()
        reader.skip(EOB1_NAME_LENGTH)
        val doorHeader = Eob1DoorHeader(first = readEob1Door(reader, 0), second = readEob1Door(reader, 1))
        val timerMode = reader.readU8()
        val timerTicks = reader.readU16LE()
        val steps = reader.readU16LE()
        val sheets = readEob1MonsterSheets(reader)
        val groupTurns = readGroupTurns(reader)
        val monsterInstances = readMonsterData(reader).map { it.copy(gfxIndex = if (it.gfxIndex == 0) 0 else 1) }

        val decorations = readDecorations(reader, EOB1_NAME_LENGTH)
        val scripted = Eob1Script.read(bytes, scriptStart = reader.offset)

        val spawned = scripted.script.map { it.token }.filterIsInstance<CreateMonster>().map { it.type }
        val types = (monsterInstances.map { it.type } + spawned).distinct()
        types.map { Eob1MonsterKinds.all[it.value] }.filter { it.numRemoteAttacks > 0 }.forEach { kind ->
            Logger.w(TAG) { "$name: monster type ${kind.id} shoots, which is not written yet" }
        }
        if (timerMode and EOB1_EVERY_SO_MANY_TICKS != 0 && timerTicks != 0) {
            Logger.w(TAG) { "$name calls its square at 0x0 every $timerTicks ticks, and a level's own timer is not written yet" }
        }
        val stepsUntilScriptCall = if (timerMode and EOB1_EVERY_SO_MANY_STEPS != 0) steps else 0

        val subLevel = SubLevel(
            level = levelNumber,
            index = 0,
            maz = mazRepository.loadMaz(mazName).getOrThrow(),
            vmp = vmpRepository.loadVmp("$wallSet.VMP").getOrThrow(),
            vcn = vcnRepository.loadVcn("$wallSet.VCN").getOrThrow(),
            palette = palRepository.loadPal("$wallSet.PAL").getOrThrow(),
            scriptTimers = emptyList(),
            stepsUntilScriptCall = stepsUntilScriptCall,
            monsters = Eob1MonsterKinds.all,
            monsterGfx = sheets,
            sound = "",
            doors = eob1Doors(doorHeader, cpsRepository.loadCps(EOB1_DOOR_SHEET).getOrThrow()),
            decorations = decorations,
            doorGeometry = eob1DoorGeometry(levelNumber),
        )

        return Inf(
            name = name,
            subLevels = listOf(subLevel),
            script = scripted.script,
            messages = scripted.messages,
            triggers = scripted.triggers,
            monsterInstances = monsterInstances,
            groupTurns = groupTurns,
        )
    }

    /**
     * The first game's two sheets: each the way its shapes are cut, then its
     * name. A sheet is its place in the pair, and 0xFF instead of a cut is no
     * sheet there.
     */
    private fun readEob1MonsterSheets(reader: ByteReader): List<MonsterGfx> =
        List(EOB1_MONSTER_SHEETS) { slot ->
            val cut = reader.readU8()
            val name = reader.readString(EOB1_NAME_LENGTH).uppercase()
            if (cut == EOB1_NO_SHEET) null else MonsterGfx(name = name, sizeClass = cut, slot = slot)
        }.filterNotNull()

    /** How long each pair of monster groups waits between turns, pair by pair until 0xFF. */
    private fun readGroupTurns(reader: ByteReader): GroupTurns {
        var groupTurns = GroupTurns()
        while (true) {
            val pair = reader.readU8()
            if (pair == 0xFF) break
            val wait = Ticks(reader.readU8())
            if (pair < GroupTurns.GROUPS / 2) {
                groupTurns = groupTurns.withPair(pair, wait)
            } else {
                Logger.w(TAG) { "Group pair $pair is named, and there are only ${GroupTurns.GROUPS / 2}" }
            }
        }
        return groupTurns
    }

    /**
     * One door of a first-game header: its picture, then where its three sizes
     * sit among the six shapes a level holds — always the first three for the
     * first door and the last three for the second, which is why walls 3–12
     * and 13–22 can name them by slot alone.
     */
    private fun readEob1Door(reader: ByteReader, slot: Int): DoorShapeSet? {
        val picture = reader.readU8()
        val shapes = reader.readU8()
        if (picture == EOB1_NO_DOOR) return null
        check(shapes == slot * EOB1_DOOR_SIZES) { "door $slot keeps its shapes from $shapes" }
        return DoorShapeSet(picture)
    }

    /**
     * The decoration block: a count, then entries that each either name the
     * picture sheet and the decoration file that following assignments use
     * (`0xEC`), or give one wall byte its tiles and decoration (`0xFB`).
     */
    private suspend fun readDecorations(reader: ByteReader, nameLength: Int): List<Decoration> {
        val decorations = mutableListOf<Decoration>()

        var dec: Dec? = null
        var cps: Cps? = null

        val decorationBlocks = reader.readU16LE()
        Logger.d(TAG) { "Decorations block count $decorationBlocks" }
        repeat(decorationBlocks) {
            val cmd = reader.readU8()
            if (cmd == 0xEC) {
                val cpsName = reader.readString(nameLength).uppercase() + ".CPS"
                val decName = reader.readString(nameLength).uppercase()
                val loaded = decRepository.loadDec(decName).getOrThrow()
                dec = loaded
                cps = cpsRepository.loadCps(cpsName).getOrThrow()
                Logger.d(TAG) { "Decoration: CPS: $cps" }
                Logger.d(TAG) { "Decoration: DEC: $loaded" }
                loaded.decorations.forEach { decoration ->
                    Logger.d(TAG) { "Decoration $decoration" }
                }
            } else if (cmd == 0xFB) {
                /**
                 * struct WallMapping
                 * {
                 *    unsigned char wallMappingIndex; /* This is the index used by the .maz file. */
                 *    unsigned char wallType; /* Index to what backdrop wall type that is being used. */
                 *    unsigned char decorationID; /* Index to and optional overlay decoration image in
                 *                                   the DecorationData.decorations array in the
                 *                                   [[eob.dat|.dat]] files. */
                 *    unsigned char unknownFlags1;
                 *    unsigned char unknownFlags2;
                 * };
                 */
                val decorationWallIndex = reader.readU8() // wallIndex
                val wallType = reader.readU8() // vmpIndex
                val decorationID = reader.readI8() // decIndex
                val specialType = reader.readU8() // specialType
                val flags = WallFlags(reader.readU8())

                Logger.d(TAG) { "Assigning decorations: decorationWallIndex: $decorationWallIndex wallType: $wallType decorationID: $decorationID specialType: $specialType flags: $flags" }

                if (decorationID != -1) {
                    val matchingDecoration =
                        dec!!.decorations.firstOrNull { it.index == decorationID }
                    check(matchingDecoration != null) {
                        "Decoration ID $decorationID not found in DEC"
                    }
                }

                decorations.add(
                    Decoration(
                        decorationWallIndex = decorationWallIndex,
                        wallType = wallType,
                        decorationID = decorationID,
                        specialType = specialType,
                        flags = flags,
                        cps = cps!!,
                        dec = dec!!
                    )
                )
            } else {
                check(false) { "Unexpected cmd $cmd" }
            }
        }

        return decorations
    }

    /** Block B (the script and messages) and Block C (the triggers). */
    private fun finishBlocksBAndC(name: String, reader: ByteReader, subLevels: List<SubLevel>): Inf {
        val (offsetBlockC, groupTurns, monsterInstances) = readBlockBHeader(reader)

        val script = readScript(reader)
        script.forEach {
            Logger.d(TAG) { "Got script token: $it" }
        }

        val messages = mutableListOf<String>()
        while (reader.offset < offsetBlockC) {
            val message = reader.readString().asTheGameDrawsIt()
            messages.add(message)
        }
        messages.forEachIndexed { index, message ->
            Logger.d(TAG) { "Got message: $index -> $message" }
        }

        Logger.d(TAG) { "After block B offset is ${reader.offset} remaining ${reader.remaining}" }

        check(reader.offset == offsetBlockC) { "After reading script and messages expected be at offset $offsetBlockC but is at offset ${reader.offset}" }

        val numberOfSpecialBlocks = reader.readU16LE()

        val triggers = List(numberOfSpecialBlocks) {
            val location = Location.read(reader)
            val flag = reader.readU16LE()
            val scriptOffset = ScriptOffset(reader.readU16LE())

            val matchingScript = script.first { it.offset == scriptOffset }

            Logger.d(TAG) { "Got special block for location: $location flag: $flag matchingScript: $matchingScript" }
            Trigger(location = location, flags = TriggerFlags(flag), script = matchingScript)
        }

        Logger.d(TAG) { "After block C offset is ${reader.offset} remaining ${reader.remaining}" }

        check(reader.remaining == 0) {
            "Expected empty reader after all INF parsing"
        }

        script.forEach { step ->
            val token = step.token
            if (token is Message) {
                check(token.messageId.index in messages.indices) {
                    "$name at ${step.offset} prints message ${token.messageId}, " +
                        "but the level has only ${messages.size}"
                }
            }
        }

        return Inf(
            name = name,
            subLevels = subLevels.inheriting(),
            script = script,
            messages = messages,
            monsterInstances = monsterInstances,
            groupTurns = groupTurns,
            triggers = triggers
        )
    }

    /**
     * Each sublevel given what the ones before it set up, which is how the game
     * has it: entering a sublevel runs the setup of every sublevel up to and
     * including it, over tables cleared once at the start. So a later sublevel
     * keeps every wall mapping and door of an earlier one and replaces only
     * what it names again — level 3's second half defines no doors at all and
     * uses its first half's.
     *
     * The last word wins because that is the order the game applies them in.
     * The monsters go the same way, which is why a creature keeps its shape
     * across a boundary instead of turning into whatever else is at its index.
     */
    private fun List<SubLevel>.inheriting(): List<SubLevel> {
        val decorations = mutableMapOf<Int, Decoration>()
        val doors = mutableMapOf<Int, Door>()
        val gfx = mutableMapOf<Int, MonsterGfx>()
        val kinds = mutableMapOf<Int, MonsterProperty>()

        return map { sub ->
            sub.decorations.forEach { decorations[it.decorationWallIndex] = it }
            sub.doors.forEachIndexed { index, door -> doors[index] = door }
            sub.monsterGfx.forEach { gfx[it.slot] = it }
            sub.monsters.forEach { kinds[it.id] = it }

            sub.copy(
                decorations = decorations.values.toList(),
                doors = doors.entries.sortedBy { it.key }.map { it.value },
                monsterGfx = gfx.entries.sortedBy { it.key }.map { it.value },
                monsters = kinds.entries.sortedBy { it.key }.map { it.value },
            )
        }
    }

    /** Everything in Block B that comes before the script bytecode. */
    private data class BlockBHeader(
        val offsetBlockC: Int,
        val groupTurns: GroupTurns?,
        val monsterInstances: List<MonsterInstance>,
    )

    // D6 08 EC 00 23 01 19 FF
    // offset of Block C, then EC, then (pair, ticks) for each pair of monster
    // groups the level times itself, closed by FF, then the monsters
    private fun readBlockBHeader(reader: ByteReader): BlockBHeader {
        val offsetBlockC = reader.readU16LE()
        Logger.d(TAG) { "Starting Block B at ${reader.offset}. Block C starts at $offsetBlockC" }

        val ec = reader.readU8()
        check(ec == 0xEC || ec == 0xFF) { "Expected 0xEC or 0xFF but got 0x${ec.toHexString()}" }

        if (ec != 0xEC) return BlockBHeader(offsetBlockC, null, emptyList())

        val groupTurns = readGroupTurns(reader)
        return BlockBHeader(offsetBlockC, groupTurns, readMonsterData(reader))
    }

    private fun readScript(reader: ByteReader): List<Script> {
        val tokens = mutableListOf<Script>()
        val scriptStartOffset = reader.offset
        val scriptLength = reader.readU16LE()

        Logger.d(TAG) { "Script size $scriptLength starting at $scriptStartOffset" }

        while (reader.offset < scriptStartOffset + scriptLength) {
            val tokenOffset = reader.offset - scriptStartOffset
            val opcode = reader.readU8()

//            Logger.d(TAG) { "Script opCode ${opcode.toHexString()} at script offset $tokenOffset" }

            val scriptToken = when (opcode) {
                0xFF -> SetWall.read(reader)
                0xFE -> ToggleWall.read(reader)
                0xFD -> OpenDoor.read(reader)
                0xFC -> CloseDoor.read(reader)
                0xFB -> CreateMonster.read(reader)
                0xFA -> Teleport.read(reader)
//                0xF9 -> ScriptToken.StealItem
                0xF8 -> Message.read(reader)
                0xF7 -> SetFlag.read(reader)
                0xF6 -> Sound.read(reader)
                0xF5 -> ClearFlag.read(reader)
//                0xF4 -> ScriptToken.Heal
                0xF3 -> Damage.read(reader)
                0xF2 -> Goto.read(reader)
                0xF1 -> End
                0xF0 -> Return

                0xEF -> GoSub.read(reader)
                0xEE -> Eval.read(reader)
                0xED -> ConsumeItem.read(reader)
                0xEC -> NewLevelOrMonster.read(reader)
//                0xEB -> ScriptToken.GiveXP
                0xEA -> NewItem.read(reader)
                0xE9 -> Launcher.read(reader)
                0xE8 -> Turn.read(reader)
//                0xE7 -> ScriptToken.IdentifyAllItems
                0xE6 -> Encounter.read(reader)
                0xE5 -> Wait.read(reader)
                0xE4 -> UpdateScreen
                0xE3 -> Dialog.read(reader)
                0xE2 -> SpecialEvent.read(reader)

//                0xD3 -> ScriptToken.CutScene

                else -> error("Unsupported script opcode: 0x${opcode.toHexString()}")
            }

            tokens.add(
                Script(
                    offset = ScriptOffset(tokenOffset),
                    token = scriptToken
                )
            )
        }

        return tokens
    }

    /**
     *     unsigned char  index;
     *     unsigned char  levelType;
     *     unsigned short pos;
     *     unsigned char  subpos;
     *     unsigned char  direction;
     *     unsigned char  type;
     *     unsigned char  picture;
     *     unsigned char  phase;
     *     unsigned char  pause;
     *     unsigned short weapon;
     *     unsigned short pocket_item;
     *
     * `pos` is the square, `y * 32 + x`; a record on square 0 is an empty
     * slot, which is how the first game pads its thirty.
     */

    fun readMonsterData(reader: ByteReader): List<MonsterInstance> {
        val monsters = mutableListOf<MonsterInstance>()
        repeat(30) { idx ->
            val monsterIndex = reader.readU8()
            if (monsterIndex != 0xFF) {
                val unit = reader.readU8()
                val block = reader.readU16LE()
                if (block == NOBODY_HERE) {
                    reader.skip(10)
                    return@repeat
                }
                val at = Location.ofBlock(block)

                val place = SquarePlace.of(reader.readU8())
                val dir = reader.readU8()

                val type = reader.readU8()
                val shpIndex = reader.readU8()

                val mode = reader.readU8()
                val pause = reader.readU8()

                val weapon = reader.readU16LE()
                val pocketItem = reader.readU16LE()
                Logger.d(TAG) { "Monster index $idx -> monsterIndex $monsterIndex unit $unit at ${at.x}x${at.y} $place facing $dir type $type" }

                monsters.add(
                    MonsterInstance(
                        index = MonsterSlot(monsterIndex),
                        unit = unit,
                        location = at,
                        place = place,
                        direction = Direction.entries[dir and 3],
                        type = MonsterTypeId(type),
                        gfxIndex = shpIndex,
                        mode = mode,
                        pause = pause,
                        weapon = weapon,
                        pocketItem = pocketItem,
                    )
                )
            } else {
                reader.skip(13)
            }
        }

        // The table is a fixed thirty slots and a level fills a handful of
        // them, so the empty ones are counted rather than listed.
        Logger.d(TAG) { "${monsters.size} of 30 monster slots filled" }
        return monsters
    }

    fun readScriptTimers(reader: ByteReader): List<ScriptTimer> {
        val scriptTimers = mutableListOf<ScriptTimer>()

        while (true) {
            val func = reader.readU16LE()
            if (func == 0xFFFF) {
                break
            }
            val ticks = reader.readU16LE() * 18

            scriptTimers.add(ScriptTimer.of(block = func, ticks = ticks))
        }

        return scriptTimers
    }

    private fun readMonsterGfx(reader: ByteReader): List<MonsterGfx> {
        val monsterGfxList = mutableListOf<MonsterGfx>()

        repeat(2) {
            val cmd = reader.readU8()
            if (cmd == 0xEC || cmd == 0xEA) {
                val sizeClass = reader.readU8()
                val slot = reader.readU8()
                val name = reader.readString(13)
                val dcrFlag = reader.readU8()
                monsterGfxList.add(
                    MonsterGfx(
                        name = name,
                        sizeClass = sizeClass,
                        slot = slot,
                        hasDecorations = dcrFlag != 0,
                    )
                )
            }
        }

        return monsterGfxList
    }

    private suspend fun readDoors(reader: ByteReader): List<Door> {
        val doors = mutableListOf<Door>()

        repeat(2) {
            val cmd = reader.readU8()
            if (cmd == 0xEC || cmd == 0xEA) {
                val doorName = reader.readString(13)

                val idx = reader.readU8()
                val type = reader.readU8() // type
                val knob = reader.readU8() // knob

                // door rectangles
                val rectangles = List(3) {
                    Door.Rectangle(
                        x = reader.readU16LE() shl 3,
                        y = reader.readU16LE(),
                        w = reader.readU16LE() shl 3,
                        h = reader.readU16LE()
                    )
                }

                val buttons = List(2) {
                    Door.Button(
                        x = reader.readU16LE() shl 3,
                        y = reader.readU16LE(),
                        w = reader.readU16LE() shl 3,
                        h = reader.readU16LE(),
                        posX = reader.readU16LE(),
                        posY = reader.readU16LE()
                    )
                }

                doors.add(
                    Door(
                        index = idx,
                        type = type,
                        knob = knob,
                        rectangles = rectangles,
                        buttons = buttons,
                        cps = cpsRepository.loadCps(doorName.uppercase() + ".CPS").getOrThrow()
                    )
                )
            }
        }

        return doors
    }

    private fun readMonsterProperties(reader: ByteReader): List<MonsterProperty> {
        val monsters = mutableListOf<MonsterProperty>()

        var cmd = reader.readU8()
        while (cmd != 0xFF) {
            val armorClass = reader.readI8()
            val hitChance = reader.readI8()
            val level = reader.readI8()
            val hpDcTimes = reader.readU8()
            val hpDcPips = reader.readU8()
            val hpDcBase = reader.readU8()
            val attacksPerRound = reader.readU8()

            val dmgDc = List(3) {
                DamageDice(
                    times = reader.readU8(),
                    pips = reader.readU8(),
                    base = reader.readI8()
                )
            }

            val immunities = MonsterImmunities(reader.readU16LE())
            val capsFlags = reader.readU16LE()
            val typeFlags = reader.readU16LE()
            val experience = reader.readU16LE()

            val size = MonsterSize.of(reader.readU8())
            val sound1 = reader.readI8()
            val sound2 = reader.readI8()

            val numRemoteAttacks = reader.readU8()

            var remoteWeaponChangeMode: Int? = null
            var numRemoteWeapons: Int? = null
            val remoteWeapons = mutableListOf<Int>()

            if (reader.readU8() != 0xFF) {
                remoteWeaponChangeMode = reader.readU8()
                numRemoteWeapons = reader.readU8()

                repeat(numRemoteWeapons) {
                    remoteWeapons.add(reader.readI8())
                    reader.skip(1) // skip second byte
                }
            }

            val tuResist = reader.readI8()
            val dmgModifierEvade = reader.readU8()

            val decorations = List(3) { reader.readU8() }
                .filter { it != 0 }
                .map { MonsterDecorationSetId(it) }

            monsters.add(
                MonsterProperty(
                    id = cmd,
                    armorClass = armorClass,
                    hitChance = hitChance,
                    level = level,
                    hpDcTimes = hpDcTimes,
                    hpDcPips = hpDcPips,
                    hpDcBase = hpDcBase,
                    attacksPerRound = attacksPerRound,
                    dmgDc = dmgDc,
                    immunities = immunities,
                    capsFlags = capsFlags,
                    typeFlags = typeFlags,
                    experience = experience,
                    size = size,
                    sound1 = sound1,
                    sound2 = sound2,
                    numRemoteAttacks = numRemoteAttacks,
                    remoteWeaponChangeMode = remoteWeaponChangeMode,
                    numRemoteWeapons = numRemoteWeapons,
                    remoteWeapons = remoteWeapons,
                    tuResist = tuResist,
                    dmgModifierEvade = dmgModifierEvade,
                    decorations = decorations
                )
            )

            cmd = reader.readU8()
        }

        return monsters
    }

    private companion object {
        const val NOBODY_HERE = 0

        /** A file name in the second game's level files, NUL-padded. */
        const val NAME_LENGTH = 13

        const val EOB1_NAME_LENGTH = 12
        const val EOB1_NO_DOOR = 0xFF
        const val EOB1_DOOR_SIZES = 3
        const val EOB1_DOOR_SHEET = "DOOR.CPS"
        const val EOB1_EVERY_SO_MANY_TICKS = 0b01
        const val EOB1_EVERY_SO_MANY_STEPS = 0b10
        const val EOB1_MONSTER_SHEETS = 2
        const val EOB1_NO_SHEET = 0xFF
    }
}
