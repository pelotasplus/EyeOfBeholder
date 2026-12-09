package pl.pelotasplus.eyeofbeholder.data.model.script

import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.asTheGameDrawsIt
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.ItemClasses
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MessageId
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.Trigger
import pl.pelotasplus.eyeofbeholder.data.model.TriggerFlags

/**
 * A level script of the first game: the same commands as the second's, but
 * laid out its own way.
 *
 * ```
 * u16 @0      where the trigger table is, which is where the script ends
 * …           the level header, up to and including its decorations
 * …           the script, from the end of the decorations up to the table
 * u16         how many triggers
 * 5 bytes ×   each trigger: u16 square, u8 flags, u16 script offset
 * ```
 *
 * Every offset — a trigger's, a jump's, a call's, a condition's way out — is
 * counted from the start of the file, not from the start of the script.
 *
 * There is no table of messages: each is written where it is said, as its
 * letters up to a zero, then its ink and its background.
 *
 * Commands run from 0xFF down to 0xE6. Any other byte where a command is
 * expected is no command at all: it is passed over on its own.
 */
object Eob1Script {

    data class Read(
        val script: List<Script>,
        val messages: List<String>,
        val triggers: List<Trigger>,
    )

    fun read(bytes: UByteArray, scriptStart: Int): Read {
        val reader = ByteReader(bytes)
        val end = reader.readU16LE()
        reader.skip(scriptStart - reader.offset)

        val messages = mutableListOf<String>()
        val script = mutableListOf<Script>()
        while (reader.offset < end) {
            val at = ScriptOffset(reader.offset)
            script += Script(offset = at, token = command(reader.readU8(), reader, messages))
        }
        check(reader.offset == end) { "the script ran past its trigger table, to ${reader.offset} of $end" }

        val triggers = List(reader.readU16LE()) {
            val location = Location.read(reader)
            val flags = TriggerFlags(reader.readU8())
            val offset = ScriptOffset(reader.readU16LE())
            Trigger(location = location, flags = flags, script = script.first { it.offset == offset })
        }

        return Read(script = script, messages = messages, triggers = triggers)
    }

    private fun command(op: Int, reader: ByteReader, messages: MutableList<String>): ScriptToken = when (op) {
        0xFF -> SetWall.read(reader)
        0xFE -> ToggleWall.read(reader)
        0xFD -> OpenDoor.read(reader)
        0xFC -> CloseDoor.read(reader)
        0xFB -> CreateMonster.read(reader).let { it.copy(gfxIndex = if (it.gfxIndex == 0) 0 else 1) }
        0xFA -> teleport(reader)
        0xF9 -> StealItem.read(reader)
        0xF8 -> message(reader, messages)
        0xF7 -> SetFlag.read(reader)
        0xF6 -> Sound.read(reader)
        0xF5 -> ClearFlag.read(reader)
        0xF4 -> error("healing from a script is not read yet")
        0xF3 -> damage(reader)
        0xF2 -> Goto.read(reader)
        0xF1 -> End
        0xF0 -> Return
        0xEF -> GoSub.read(reader)
        0xEE -> eval(reader)
        0xED -> ConsumeItem.read(reader)
        0xEC -> newLevel(reader)
        0xEB -> GiveExperience.read(reader)
        0xEA -> newItem(reader)
        0xE9 -> Launcher.read(reader)
        0xE8 -> Turn.read(reader)
        0xE7 -> IdentifyItems.read(reader)
        0xE6 -> Encounter.read(reader)
        else -> NoOp(op)
    }

    private fun message(reader: ByteReader, messages: MutableList<String>): Message {
        messages += reader.readString().asTheGameDrawsIt()
        val ink = reader.readU8()
        reader.readU8() // the background, black on every level
        return Message(messageId = MessageId(messages.lastIndex), color = ink)
    }

    /**
     * Four bytes where the second game has seven: the kind of harm and the
     * saving throw are always the same here. A roll of no pips means a fixed
     * amount, which is the number of rolls.
     */
    private fun damage(reader: ByteReader): Damage {
        val who = reader.readI8()
        var times = reader.readI8()
        val itemOrPips = reader.readI8()
        var base = reader.readI8()
        if (itemOrPips == 0) {
            base = times
            times = 0
        }
        return Damage(
            charIndex = who,
            times = times,
            itemOrPips = itemOrPips,
            useStrModifierOrBase = base,
            flags = if (who == EVERYONE) HURTS_EVERYONE else 0,
            savingThrowType = SAVING_THROW,
            savingThrowEffect = SAVING_THROW_EFFECT,
        )
    }

    /** Always a change of level, and always to its one sublevel; the first byte is not read. */
    private fun newLevel(reader: ByteReader): NewLevelOrMonster.ChangeLevel {
        reader.readI8()
        val level = reader.readI8()
        val location = Location.read(reader)
        val facing = reader.readU8()
        return NewLevelOrMonster.ChangeLevel(
            level = level,
            subLevel = 0,
            location = location,
            direction = if (facing == KEEP_FACING) null else Direction.entries[facing],
        )
    }

    /** A copy of another thing, put down as it is: no worth, flags or picture of its own. */
    private fun newItem(reader: ByteReader): NewItem {
        val copyOf = ItemIndex(reader.readU16LE())
        val block = reader.readU16LE()
        val place = SquarePlace.of(reader.readU8())
        return NewItem(copyOf = copyOf, goes = ItemDestination.of(block, place), overrides = ItemOverrides())
    }

    /** What moves, where from (unless it is the kind that has no from), and where to. */
    private fun teleport(reader: ByteReader): Teleport {
        val what = reader.readI8()
        val from = if (what == NO_FROM) null else Location.read(reader)
        val to = Location.read(reader)
        return when {
            from == null -> Teleport.Unknown(what and 0xFF)
            what == MOVE_PARTY -> Teleport.MoveParty(source = from, destination = to)
            what == MOVE_MONSTERS -> Teleport.MoveMonster(source = from, destination = to)
            what == MOVE_ITEMS -> Teleport.MoveItems(ofType = null, fromLevel = null, from = from, toLevel = null, to = to)
            else -> Teleport.Unknown(what and 0xFF)
        }
    }

    private fun eval(reader: ByteReader): Eval {
        val tokens = mutableListOf<Conditional>()
        while (true) {
            val op = reader.readU8()
            if (op == END_OF_CONDITION) break
            tokens += operand(op, reader)
        }
        return Eval(tokens = tokens, goto = ScriptOffset(reader.readU16LE()))
    }

    /**
     * A condition's operand. A byte below 0x80 is a number in its own right;
     * the rest are read as the second game reads them, but for the five that
     * differ here.
     */
    private fun operand(op: Int, reader: ByteReader): Conditional = when (op) {
        in 0x00..0x7F -> Conditional.ImmediateShort(op)
        0xF1 -> Conditional.IsPartyAtLocation.CheckCurrentBlock(Location.read(reader))
        0xF3 -> Conditional.IsMonsterAtLocation.BlockFlags(
            location = Location.read(reader),
            mask = Conditional.IsMonsterAtLocation.THE_LOWEST_BIT,
        )

        0xF5 -> {
            val type = reader.readI8()
            Conditional.ItemCountAtLocation(
                countingWhatIsInTheAir = true,
                type = if (type == ANY_TYPE) null else ItemTypeId(type),
                location = Location.read(reader),
            )
        }

        0xE7 -> when (reader.readU8()) {
            HAND_TYPE -> Conditional.GetPointerItem.ItemType
            HAND_ITEM -> Conditional.GetPointerItem.ItemInHand
            else -> Conditional.GetPointerItem.ItemValue
        }

        0xDC -> {
            val mask = reader.readU8()
            Conditional.HasClass(
                CharacterClass.entries.filter { it.bit != 0 && ItemClasses.EOB1.mayUse(it, mask) }.toSet(),
            )
        }

        in SHARED_OPERANDS -> Conditional.fromOpcode(op, reader)
        else -> Conditional.Unknown(op)
    }

    private val SHARED_OPERANDS = setOf(
        0xFF, 0xFE, 0xFD, 0xFC, 0xFB, 0xFA, 0xF9, 0xF8,
        0xF7, 0xF2, 0xF0, 0xEF, 0xED, 0xE9, 0xE0, 0xDD, 0xDB, 0xDA,
    )

    private const val END_OF_CONDITION = 0xEE
    private const val EVERYONE = -1
    private const val HURTS_EVERYONE = 4
    private const val SAVING_THROW = 5
    private const val SAVING_THROW_EFFECT = 1
    private const val KEEP_FACING = 0xFF
    private const val NO_FROM = -15
    private const val MOVE_PARTY = -24
    private const val MOVE_MONSTERS = -13
    private const val MOVE_ITEMS = -11
    private const val ANY_TYPE = -1
    private const val HAND_TYPE = 0xE1
    private const val HAND_ITEM = 0xF5
}
