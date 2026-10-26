package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The armor spell: armour class six, and what being nimble is worth on top,
 * for whoever it is laid on — until it has taken eight points of harm and one
 * more for each of the caster's levels, which wears it through.
 *
 * It replaces armour rather than adding to it, so it is worth nothing to a
 * champion already as well protected, who is told so and spends the spell for
 * nothing. Putting on better armour while it runs simply makes it not matter.
 */
object ArmourSpell {

    private const val ARMOUR_CLASS = 6
    private const val TAKES = 8

    fun armourClassFor(champion: Champion): ArmorClass =
        ArmorClass(ARMOUR_CLASS + dexterityIsWorth(champion.abilities.dexterity.current))

    fun wouldHelp(champion: Champion): Boolean = armourClassFor(champion).value < champion.armorClass.value

    /** How much harm it takes before it is worn through. */
    fun wardFor(casterLevel: Int): Int = TAKES + casterLevel
}
