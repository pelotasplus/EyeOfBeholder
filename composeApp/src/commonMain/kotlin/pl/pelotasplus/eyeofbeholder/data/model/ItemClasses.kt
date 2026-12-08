package pl.pelotasplus.eyeofbeholder.data.model

import kotlin.jvm.JvmInline

/**
 * Which of the bits an item type's allowed classes are written in each class
 * answers to, one per class in [CharacterClass] order.
 *
 * The games differ: the second gives a ranger and a paladin bits of their
 * own, and the first lets a ranger use what a fighter may and a paladin what a
 * fighter or a cleric may. The tables are data; nothing else checks a digit.
 */
@JvmInline
value class ItemClasses(private val bits: List<Int>) {

    fun mayUse(who: CharacterClass, allowed: Int): Boolean = bits[who.ordinal] and allowed != 0

    companion object {
        val EOB1 = ItemClasses(
            listOf(0x01, 0x01, 0x05, 0x02, 0x04, 0x08, 0x05, 0x09, 0x03, 0x0B, 0x0A, 0x0C, 0x07, 0x05, 0x06),
        )
        val EOB2 = ItemClasses(
            listOf(0x01, 0x20, 0x10, 0x02, 0x04, 0x08, 0x05, 0x09, 0x03, 0x0B, 0x0A, 0x0C, 0x07, 0x05, 0x06),
        )
    }
}
