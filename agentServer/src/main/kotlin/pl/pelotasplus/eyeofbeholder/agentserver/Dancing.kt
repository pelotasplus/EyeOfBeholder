package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.math.sign

/** One move of the dance, as `act` names its parts. */
internal sealed interface DanceMove {
    data object Strike : DanceMove
    data class Step(val way: String) : DanceMove
    data class Turn(val side: String) : DanceMove
    data object Hold : DanceMove
}

/**
 * A monster as observe places it, in the party's own frame: [ahead] and
 * [across] where it stands, and the way it faces as one square of the same.
 */
internal data class Seen(val ahead: Int, val across: Int, val facesAhead: Int, val facesAcross: Int) {

    /**
     * Whether a party standing at [ahead], [across] is straight in front of it
     * and near enough for anything it casts, breathes or stares to reach.
     */
    fun hasInLine(ahead: Int = 0, across: Int = 0): Boolean {
        val toAhead = ahead - this.ahead
        val toAcross = across - this.across
        return if (facesAhead != 0) {
            toAcross == 0 && toAhead.sign == facesAhead && abs(toAhead) <= REACH
        } else {
            toAhead == 0 && toAcross.sign == facesAcross && abs(toAcross) <= REACH
        }
    }

    fun movedBy(ahead: Int, across: Int) = copy(ahead = this.ahead - ahead, across = this.across - across)

    val distance: Int get() = abs(ahead) + abs(across)

    private companion object {
        const val REACH = 3
    }
}

/**
 * The monsters in sight, nearest first.
 *
 * Only the first on a square is taken: two that share one move as one, and
 * what keeps the party out of one line keeps it out of the other.
 */
internal fun monstersSeen(seen: JsonObject): List<Seen> =
    (seen["inSight"] as? JsonArray).orEmpty().map { it.jsonObject }.mapNotNull { square ->
        val first = (square["monsters"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return@mapNotNull null
        val (facesAhead, facesAcross) = when (first["facing"]?.jsonPrimitive?.content) {
            "towards you" -> -1 to 0
            "away" -> 1 to 0
            "to your left" -> 0 to -1
            "to your right" -> 0 to 1
            else -> return@mapNotNull null
        }
        Seen(square["ahead"]!!.jsonPrimitive.int, square["across"]!!.jsonPrimitive.int, facesAhead, facesAcross)
    }.sortedBy { it.distance }

/**
 * The next move of a dance round a monster that acts only on a party
 * straight ahead of it.
 *
 * Strike when it stands in front and faces elsewhere; when it faces the
 * party in line, step to a square out of every line; when it waits on a
 * diagonal, step beside it on a side it is not facing. A step is chosen only
 * onto a square the party's own walls let them reach, nothing stands on, and
 * [stayWithin] allows, given as ahead and across of where the party stand.
 * Unless told otherwise the dance never steps through a doorway: leaving the
 * room is what puts the party in a corridor, in line.
 */
internal fun danceMove(
    seen: JsonObject,
    throughDoors: Boolean = false,
    stayWithin: (ahead: Int, across: Int) -> Boolean = { _, _ -> true },
): DanceMove {
    val monsters = monstersSeen(seen)
    val nearest = monsters.firstOrNull() ?: return DanceMove.Hold
    val squares = (seen["inSight"] as? JsonArray).orEmpty().map { it.jsonObject }

    fun face(ahead: Int, across: Int, side: String): String? = squares
        .firstOrNull { it["ahead"]?.jsonPrimitive?.int == ahead && it["across"]?.jsonPrimitive?.int == across }
        ?.get(side)?.jsonPrimitive?.content

    fun passable(wall: String?) = wall == null || (throughDoors && wall == "open door")

    // Where each step puts the party, in the frame they stand in now.
    val steps = listOf(
        "LEFT" to (0 to -1),
        "RIGHT" to (0 to 1),
        "FORWARD" to (1 to 0),
    )

    fun open(way: String): Boolean = when (way) {
        "LEFT" -> passable(face(0, 0, "left"))
        "RIGHT" -> passable(face(0, 0, "right"))
        "FORWARD" -> passable(face(1, 0, "near"))
        else -> false
    }

    fun safeAfter(ahead: Int, across: Int): Boolean =
        stayWithin(ahead, across) &&
            monsters.none { it.ahead == ahead && it.across == across } &&
            monsters.map { it.movedBy(ahead, across) }.none { it.hasInLine() }

    if (nearest.ahead == 1 && nearest.across == 0) {
        if (!nearest.hasInLine()) return if (frontRankReady(seen)) DanceMove.Strike else DanceMove.Hold
        return steps.filter { (way, _) -> way != "FORWARD" && open(way) }
            .firstOrNull { (_, to) -> safeAfter(to.first, to.second) }
            ?.let { DanceMove.Step(it.first) } ?: DanceMove.Hold
    }

    if (nearest.ahead == 0 && abs(nearest.across) == 1) {
        return DanceMove.Turn(if (nearest.across < 0) "LEFT" else "RIGHT")
    }

    if (monsters.any { it.hasInLine() }) {
        return steps.filter { (way, _) -> open(way) }
            .firstOrNull { (_, to) -> safeAfter(to.first, to.second) }
            ?.let { DanceMove.Step(it.first) } ?: DanceMove.Hold
    }

    if (nearest.ahead == 1 && abs(nearest.across) == 1) {
        val beside = if (nearest.across < 0) "LEFT" else "RIGHT"
        return listOf(beside, "FORWARD").filter(::open)
            .firstOrNull { way ->
                val (ahead, across) = steps.first { it.first == way }.second
                safeAfter(ahead, across)
            }
            ?.let { DanceMove.Step(it) } ?: DanceMove.Hold
    }

    return DanceMove.Hold
}

/** Whether a hand of the front rank could swing now. */
internal fun frontRankReady(seen: JsonObject): Boolean =
    (seen["party"] as? JsonArray).orEmpty().take(FRONT_RANK).map { it.jsonObject }.any { who ->
        val out = (who["conditions"] as? JsonArray).orEmpty().any { it.jsonPrimitive.content in UNABLE }
        val hand = (who["hands"] as? JsonArray)?.firstOrNull()?.jsonPrimitive?.content.orEmpty()
        !out && "recovering" !in hand
    }

/** A front-rank champion who cannot move, which ends a dance until they are freed. */
internal fun heldInFront(seen: JsonObject): String? =
    (seen["party"] as? JsonArray).orEmpty().take(FRONT_RANK).map { it.jsonObject }.firstOrNull { who ->
        (who["conditions"] as? JsonArray).orEmpty().any { it.jsonPrimitive.content == "paralysed" }
    }?.get("name")?.jsonPrimitive?.content

/** What the hands showed for the swing just made, leaving out older results. */
internal fun freshBlows(seen: JsonObject): List<String> =
    (seen["party"] as? JsonArray).orEmpty().map { it.jsonObject }.flatMap { who ->
        (who["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
            .filter { it.endsWith(")") }
            .map { it.substringAfterLast('(').dropLast(1).removeSuffix(STILL_RECOVERING) }
            .filter { "last" !in it && it != "recovering" }
            .map { "${who["name"]!!.jsonPrimitive.content} $it" }
    }

/**
 * What the hands showed for a strike made after [before]. A hand swung this
 * time if it shows a result of its own, or is recovering now and was not
 * then; one that was already recovering is still telling an older blow,
 * even when its words change as the recovery ends. A hand in [fired] shot
 * rather than swung, and its `last:` is older than the shot.
 */
internal fun blowsSince(before: JsonObject?, after: JsonObject, fired: List<MissileHand> = emptyList()): List<String> {
    fun handsOf(seen: JsonObject?) = (seen?.get("party") as? JsonArray).orEmpty().map { it.jsonObject }.associate { who ->
        who["name"]!!.jsonPrimitive.content to (who["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
    }
    fun shown(hand: String) = hand.takeIf { it.endsWith(")") }?.substringAfterLast('(')?.dropLast(1)
    val earlier = handsOf(before)

    return handsOf(after).flatMap { (name, hands) ->
        hands.mapIndexedNotNull { index, hand ->
            val now = shown(hand) ?: return@mapIndexedNotNull null
            val then = shown(earlier[name]?.getOrNull(index).orEmpty())
            val wasRecovering = then?.startsWith("recovering") == true || then?.endsWith(STILL_RECOVERING) == true
            val wasFired = fired.any { it.name == name && it.hand == index }
            when {
                now.startsWith("recovering, last: ") -> now.removePrefix("recovering, last: ").takeUnless { wasRecovering || wasFired }
                now == "recovering" || now.startsWith("last: ") -> null
                now == then && now.endsWith(STILL_RECOVERING) -> null
                else -> now.removeSuffix(STILL_RECOVERING)
            }
        }.map { "$name $it" }
    }
}

/**
 * Front-rank hands that held something, were ready, and still show nothing
 * after a strike: what a strike leaves alone, such as a weapon that is
 * thrown or shot, which goes only with `use_hand`. Shields, books and holy
 * symbols are never swung and are left out.
 */
internal fun handsThatStayedStill(before: JsonObject?, after: JsonObject): List<String> {
    fun frontRank(seen: JsonObject?) = (seen?.get("party") as? JsonArray).orEmpty().take(FRONT_RANK).map { it.jsonObject }
    fun handsOf(who: JsonObject) = (who["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
    val earlier = frontRank(before).associate { it["name"]!!.jsonPrimitive.content to handsOf(it) }

    return frontRank(after).flatMap { who ->
        val name = who["name"]!!.jsonPrimitive.content
        val out = (who["conditions"] as? JsonArray).orEmpty().any { it.jsonPrimitive.content in UNABLE }
        if (out) return@flatMap emptyList()
        handsOf(who).mapIndexedNotNull { index, hand ->
            val item = hand.substringBefore(" (")
            val wasReady = earlier[name]?.getOrNull(index)?.let(::idle) ?: true
            val swingable = item != "empty" && NEVER_SWUNG.none { item.contains(it, ignoreCase = true) }
            item.takeIf { wasReady && idle(hand) && swingable }
        }.map { "$name's $it" }
    }
}

/** A hand of the back rank, by the slot `use_hand` takes and the name `observe` tells. */
internal data class MissileHand(val slot: Int, val name: String, val hand: Int, val item: String)

/**
 * Back-rank hands holding a bow, a sling or a dart, ready to go. A strike
 * never reaches past the front rank, so these go only when used one by one,
 * as a player clicks them. A dagger is thrown too, but it is often the only
 * weapon its holder has, so throwing one is left to whoever plays.
 */
internal fun backRankMissileHands(seen: JsonObject): List<MissileHand> =
    (seen["party"] as? JsonArray).orEmpty().map { it.jsonObject }.flatMap { who ->
        val slot = who["slot"]?.jsonPrimitive?.intOrNull ?: return@flatMap emptyList()
        val name = who["name"]!!.jsonPrimitive.content
        val out = (who["conditions"] as? JsonArray).orEmpty().any { it.jsonPrimitive.content in UNABLE }
        if (slot < FRONT_RANK || out) return@flatMap emptyList()
        (who["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }.mapIndexedNotNull { hand, held ->
            val item = held.substringBefore(" (")
            MissileHand(slot, name, hand, item).takeIf { idle(held) && MISSILES.any { item.contains(it, ignoreCase = true) } }
        }
    }

/** Whether anything stands in the line a shot flies along, as far as the party can see down it. */
internal fun monsterInLineAhead(seen: JsonObject): Boolean =
    (seen["inSight"] as? JsonArray).orEmpty().map { it.jsonObject }.any {
        it["across"]?.jsonPrimitive?.intOrNull == 0 && (it["ahead"]?.jsonPrimitive?.intOrNull ?: 0) > 0 &&
            (it["monsters"] as? JsonArray)?.isNotEmpty() == true
    }

/**
 * The hands that fired and went: a shot leaves no result on its hand, only
 * its recovery, so it is told here rather than read off the hand.
 */
internal fun shotsShown(fired: List<MissileHand>, after: JsonObject): List<String> =
    fired.filter { handNow(after, it)?.substringAfter(" (", "")?.startsWith("recovering") == true }
        .map { "${it.name}'s ${it.item} loosed" }

/** The launchers that fired with nothing to shoot, which stay empty for the rest of a fight. */
internal fun emptiedLaunchers(fired: List<MissileHand>, after: JsonObject): List<MissileHand> =
    fired.filter { handNow(after, it)?.substringAfter(" (", "")?.startsWith(NO_AMMO) == true }

private fun handNow(seen: JsonObject, hand: MissileHand): String? =
    (seen["party"] as? JsonArray).orEmpty().map { it.jsonObject }
        .firstOrNull { it["slot"]?.jsonPrimitive?.intOrNull == hand.slot }
        ?.let { (it["hands"] as? JsonArray)?.getOrNull(hand.hand)?.jsonPrimitive?.content }

private val MISSILES = listOf("bow", "sling", "dart")
private const val NO_AMMO = "NO AMMO"

/** How observe ends a hand's result while the hand is still coming back to rest: "(11, recovering)". */
private const val STILL_RECOVERING = ", recovering"

/** A hand that shows nothing of its own, or only the `last:` that stays after a blow until the next. */
private fun idle(hand: String) = hand.substringAfter(" (", "").let { it.isEmpty() || it.startsWith("last: ") }

private val NEVER_SWUNG = listOf("shield", "spellbook", "spell book", "holy symbol")

private const val FRONT_RANK = 2
private val UNABLE = setOf("down", "dead", "paralysed", "stone", "held")
