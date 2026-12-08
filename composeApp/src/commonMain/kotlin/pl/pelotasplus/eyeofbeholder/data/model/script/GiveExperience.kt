package pl.pelotasplus.eyeofbeholder.data.model.script

import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints

/** Experience for the whole party, shared out the way a kill's is. */
data class GiveExperience(val points: XpPoints) : ScriptToken {

    companion object {
        /**
         * Only one kind of award is ever written. Any other kind byte is all
         * the instruction reads, and it does nothing.
         */
        fun read(reader: ByteReader): ScriptToken {
            val kind = reader.readU8()
            if (kind != AWARD) return NoOp(kind)
            return GiveExperience(XpPoints(reader.readI16LE().toLong()))
        }

        private const val AWARD = 0xE2
    }
}
