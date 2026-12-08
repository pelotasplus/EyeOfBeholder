package pl.pelotasplus.eyeofbeholder.data.model.script

import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace

/**
 * Something taken off a champion and left at [place] on [to]. A null [from]
 * means whichever champion the dice pick.
 */
data class StealItem(
    val from: PartySlot?,
    val to: Location,
    val place: SquarePlace,
) : ScriptToken {

    companion object {
        fun read(reader: ByteReader): StealItem {
            val who = reader.readI8()
            return StealItem(
                from = if (who == ANYONE) null else PartySlot(who),
                to = Location.read(reader),
                place = SquarePlace.of(reader.readU8()),
            )
        }

        private const val ANYONE = -1
    }
}
