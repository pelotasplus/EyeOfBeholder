package pl.pelotasplus.eyeofbeholder.data.model.script

import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.model.Location

/**
 * What lies on [at] becomes known for what it is, and with the party standing
 * there, everything they carry too.
 *
 * The square is read without being taken: its two bytes are read again as
 * what follows, and are no command.
 */
data class IdentifyItems(val at: Location) : ScriptToken {

    companion object {
        fun read(reader: ByteReader): IdentifyItems = IdentifyItems(reader.peek(Location::read))
    }
}
