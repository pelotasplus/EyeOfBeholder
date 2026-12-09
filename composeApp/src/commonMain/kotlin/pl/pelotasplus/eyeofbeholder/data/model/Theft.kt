package pl.pelotasplus.eyeofbeholder.data.model

import pl.pelotasplus.eyeofbeholder.data.model.script.StealItem

/**
 * The world with a small thing taken off a champion and left at the square
 * and place [theft] names.
 *
 * With nobody named the dice pick a champion, and an empty place in the party
 * passes to the next, the count wrapping from the fifth back to the first.
 * The dice then name a place, from the off hand to one past the last. From
 * there the thief works forward past large things to the first small one, and
 * gives up at an empty place, at the quiver or past the last. With no page
 * open nothing beyond the hands is within reach, so only the off hand is ever
 * robbed and most thefts take nothing; the champion whose page is open is
 * never robbed at all.
 */
fun GameState.robbed(
    theft: StealItem,
    level: Int,
    pageOnShow: PartySlot?,
    shapes: ItemShapes,
    types: ItemTypes?,
    dice: Dice,
): GameState {
    val first = theft.from?.index ?: dice.roll(1, PARTY_SIZE, -1)
    val who = generateSequence(first) { if (it + 1 >= COUNT_WRAPS_AT) 0 else it + 1 }
        .take(PARTY_SIZE)
        .map(::PartySlot)
        .firstOrNull { championIn(it) != null }
        ?: return this
    if (who == pageOnShow) return this
    val champion = championIn(who) ?: return this

    var slot = dice.roll(1, CarrySlot.ALL_OF_THEM, 0)
    repeat(CarrySlot.ALL_OF_THEM) {
        if (slot >= CarrySlot.ALL_OF_THEM) return this
        val place = CarrySlot(slot)
        if ((pageOnShow == null && !place.isAHand) || place == CarrySlot.QUIVER) return this

        val taken = champion.holding(place)
        val icon = item(taken)?.icon ?: return this
        if (shapes.locate(icon) is Cps.ShapeLocation.SmallItem) {
            return carrying(who, place, ItemIndex(ItemIndex.NOTHING), types)
                .itemLandedAt(taken, level, theft.to, theft.place)
        }
        slot = (slot + 1) % CarrySlot.ALL_OF_THEM
    }
    return this
}

private const val PARTY_SIZE = 6
private const val COUNT_WRAPS_AT = 5
