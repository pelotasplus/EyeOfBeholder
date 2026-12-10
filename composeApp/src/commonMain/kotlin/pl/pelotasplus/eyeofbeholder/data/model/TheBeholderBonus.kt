package pl.pelotasplus.eyeofbeholder.data.model

import kotlin.jvm.JvmInline

/**
 * The page the first game adds to its ending for a party that found all
 * twelve of its Beholder Bonuses: the names of who won it, and a password
 * made from them.
 *
 * The words are the game's own and not in any of its data files, so they are
 * copied here as written, wording and all.
 */
object TheBeholderBonus {

    /** One global flag per bonus, set where each is found; the twelfth is set by the trap that kills Xanathar. */
    private val BONUSES = (1..12).map(::FlagBit)

    /**
     * The page names only the first four slots, while the password counts all
     * six: a fifth or sixth champion is in the password and not on the page.
     */
    private const val SLOTS_NAMED = 4

    private const val HEADING =
        "Congratulations on completing all 12 Beholder Bonuses.\n\n" +
            "The names of the character in your winning Beholder Bonus party are:\n\n"
    private const val PASSWORD = "\n\nPassword: "

    /**
     * Each byte of a name is signed before it is squared, so one past 127
     * counts as its negative. Only the low sixteen bits of the sum are
     * written, as four hex digits.
     */
    @JvmInline
    value class Password(private val sum: Int) {
        val written: String get() = (sum and 0xFFFF).toString(16).padStart(4, '0')
    }

    fun isEarned(world: GameState): Boolean = BONUSES.all(world::isGlobalFlagSet)

    fun password(champions: List<Champion>): Password = Password(
        champions.filter { it.inTheParty }
            .sumOf { champion -> champion.name.sumOf { letter -> letter.code.toByte().toInt().let { it * it } } },
    )

    fun pages(world: GameState, font: Font): List<String> =
        if (isEarned(world)) DialogueScene.pagesThatFit(text(world.champions), font, DialogueScene.ReadOff.APageOverTheView)
        else emptyList()

    /** Every slot named gets a line, so an empty one leaves a gap between the names either side of it. */
    fun text(champions: List<Champion>): String =
        HEADING +
            champions.take(SLOTS_NAMED).joinToString("") { "\n" + if (it.inTheParty) it.name else "" } +
            PASSWORD + password(champions).written
}
