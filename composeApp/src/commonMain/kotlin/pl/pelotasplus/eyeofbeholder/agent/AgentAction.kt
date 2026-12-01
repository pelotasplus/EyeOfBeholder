package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What an agent playing can do: the things a player does, by what they mean
 * rather than where they are on the screen. Each is done the way the
 * player's own click or key does it, so it is turned down for the same
 * reasons. [Click] and [Use] are for whatever has no name here yet.
 *
 * Champions are counted by their place in the party, 0 to 5; hands are 0 for
 * the upper slot of a box and 1 for the lower.
 */
@Serializable
sealed interface AgentAction {

    @Serializable
    @SerialName("step")
    data class Step(val way: Way) : AgentAction

    @Serializable
    @SerialName("turn")
    data class Turn(val toThe: Side) : AgentAction

    /** Every champion in the front rank swings what they hold. */
    @Serializable
    @SerialName("front_rank_strikes")
    data object FrontRankStrikes : AgentAction

    /** What a right click on a hand does: swing, read, drink, eat, open the book. */
    @Serializable
    @SerialName("use_hand")
    data class UseHand(val champion: Int, val hand: Int) : AgentAction

    /** What a left click on a hand does: what is held changes places with what is on the pointer. */
    @Serializable
    @SerialName("take_hand")
    data class TakeHand(val champion: Int, val hand: Int) : AgentAction

    /**
     * A piece of floor within reach: what lies there is picked up, or what is
     * on the pointer put down. [ahead] is 0 for the party's own square and 1
     * for the one in front. Only the half of floor between the two can be
     * reached: the far corners of the party's own square, the near ones of
     * the square ahead, as `observe` names them.
     */
    @Serializable
    @SerialName("reach")
    data class Reach(val ahead: Int, val side: Side) : AgentAction

    /** Two champions change places, by the two clicks on their names a person makes. */
    @Serializable
    @SerialName("swap")
    data class Swap(val champion: Int, val with: Int) : AgentAction

    /** What is on the pointer, thrown the way the party face from that side. */
    @Serializable
    @SerialName("throw")
    data class Throw(val side: Side) : AgentAction

    /**
     * Whatever on the wall ahead answers a hand — a button, a lever, a niche,
     * a keyhole, a mouth — worked with what is on the pointer, or an empty hand.
     */
    @Serializable
    @SerialName("touch_wall")
    data object TouchWall : AgentAction

    /** What is on the pointer goes into the first empty pocket of that champion's pack. */
    @Serializable
    @SerialName("put_in_pack")
    data class PutInPack(val champion: Int) : AgentAction

    /**
     * The first thing in that champion's pack told by the name [item], onto
     * the pointer — changing places with what was on it, as a click on the
     * pocket does.
     */
    @Serializable
    @SerialName("take_from_pack")
    data class TakeFromPack(val champion: Int, val item: String) : AgentAction

    /**
     * What is on the pointer put on that champion, in the place on the body
     * that takes it — armour, helmet, bracers, amulet, boots, a ring — as a
     * click on that box does. Whatever was worn there comes onto the pointer.
     */
    @Serializable
    @SerialName("wear")
    data class Wear(val champion: Int) : AgentAction

    /** What that champion wears told by the name [item], onto the pointer. */
    @Serializable
    @SerialName("take_off")
    data class TakeOff(val champion: Int, val item: String) : AgentAction

    /** Opens the camp, or shuts it if it is open. */
    @Serializable
    @SerialName("camp")
    data object Camp : AgentAction

    /** A line of the open menu, by the words on it. */
    @Serializable
    @SerialName("choose")
    data class Choose(val label: String) : AgentAction

    /** A button of the conversation on screen, counted from 0. */
    @Serializable
    @SerialName("answer")
    data class Answer(val button: Int) : AgentAction

    /** The champion a spell waiting to be told whom it is for is cast on. */
    @Serializable
    @SerialName("cast_on")
    data class CastOn(val champion: Int) : AgentAction

    @Serializable
    @SerialName("book_tab")
    data class BookTab(val page: Int) : AgentAction

    /** Picks a line of the open book and casts it. */
    @Serializable
    @SerialName("book_line")
    data class BookLine(val line: Int) : AgentAction

    @Serializable
    @SerialName("book_abort")
    data object BookAbort : AgentAction

    /** The arrow under the list, which shows the other half of a page. */
    @Serializable
    @SerialName("book_scroll")
    data class BookScroll(val down: Boolean = true) : AgentAction

    /** Those letters, one key press each, where the game is being typed into. */
    @Serializable
    @SerialName("type")
    data class Type(val text: String) : AgentAction

    /** The key that finishes what is being typed, or rubs a letter out. [times] is holding it down. */
    @Serializable
    @SerialName("press")
    data class Press(val key: Stroke, val times: Int = 1) : AgentAction

    /** A left click anywhere, in the screen's own 320×200. */
    @Serializable
    @SerialName("click")
    data class Click(val x: Int, val y: Int) : AgentAction

    /** A right click anywhere, in the screen's own 320×200. */
    @Serializable
    @SerialName("use")
    data class Use(val x: Int, val y: Int) : AgentAction

    @Serializable
    enum class Way { FORWARD, BACK, LEFT, RIGHT }

    @Serializable
    enum class Side { LEFT, RIGHT }

    @Serializable
    enum class Stroke { ACCEPT, RUBOUT, ABANDON }
}
