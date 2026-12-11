package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File

/**
 * Several of a player's actions as one call, each still done through `act`
 * and `wait` exactly as an agent would do them one by one, so nothing here
 * can do what a player could not. They exist so that a corridor costs one
 * call rather than ten, and they stop the moment anything happens that a
 * player would stop for.
 */
class Playing(private val game: Games.Game, private val map: TheMap, private val home: AgentHome) {

    data class Outcome(val done: String, val observation: JsonObject?)

    /**
     * The moves in order, until one is refused or something turns up. What
     * came into sight on the floor along the way is listed, since a walk past
     * a thing is how it gets missed.
     */
    suspend fun walk(moves: List<String>, over: Set<String> = emptySet(), past: Set<String> = emptySet()): Outcome {
        var made = 0
        val noticed = linkedSetOf<String>()
        fun said(why: String) = if (noticed.isEmpty()) why else "$why Seen lying about: ${noticed.joinToString("; ")}."

        for (move in moves) {
            val action = MOVES[move.lowercase()] ?: return Outcome("No such move \"$move\"; moves are ${MOVES.keys}.", observe())

            untilFree()
            val before = observe()
            if (move.lowercase() == "forward") {
                var ready = before
                if (before != null && doorMovingAhead(before)) {
                    val (now, why) = untilTheDoorAheadStops(before, past)
                    why?.let { return Outcome(said("Stopped after $made of ${moves.size} while the door ahead moved: $it."), now) }
                    ready = now
                }
                ready?.let { floorToStopBefore(it, over) }?.let { floor ->
                    return Outcome(
                        said("Stopped after $made of ${moves.size}: the floor ahead shows $floor; step onto it with act, or step_when_clear if it comes and goes."),
                        ready,
                    )
                }
            }
            act(action)?.let { refused -> return Outcome(said("Stopped after $made of ${moves.size}: \"$move\" refused: $refused."), observe()) }
            untilFree()
            val after = observe() ?: return Outcome("The game gave no observation after \"$move\".", null)
            noticed += itemsIn(after)

            made++
            if (before != null && before["level"] != after["level"]) {
                return Outcome(said("Stopped after $made of ${moves.size}: the party fell or were carried to level ${after["level"]}."), after)
            }
            if (move.lowercase() in STEPS && before?.get("at") == after["at"]) {
                return Outcome(said("Stopped after $made of ${moves.size}: ${wentNowhere(move, after)}."), after)
            }
            stopFor(before, after, past)?.let { why -> return Outcome(said("Stopped after $made of ${moves.size}: $why."), after) }
        }
        return Outcome(said("Walked all ${moves.size}."), observe())
    }

    private fun itemsIn(seen: JsonObject): List<String> {
        val at = seen["at"]?.jsonObject ?: return emptyList()
        val party = TheMap.Square(at["x"]!!.jsonPrimitive.int, at["y"]!!.jsonPrimitive.int)
        val facing = TheMap.Facing.valueOf(seen["facing"]!!.jsonPrimitive.content)
        return squares(seen).flatMap { square ->
            val where = party.seenAt(facing, square["ahead"]!!.jsonPrimitive.int, square["across"]!!.jsonPrimitive.int)
            (square["items"] as? JsonArray).orEmpty().map { "${it.jsonObject["name"]!!.jsonPrimitive.content} at (${where.key})" }
        }
    }

    /**
     * The front rank striking at what stands in front of the party until
     * nothing does, someone is badly hurt, or [rounds] are up. What each
     * hand showed after its swing is collected, which is how a player knows
     * a fight is going their way.
     *
     * Each round is strike, step aside while the hands recover, step back in:
     * standing in front of a monster through its swing is how parties die in
     * this game. With no open side it stops rather than trade blows, unless
     * [stand] says to stay put and take them.
     */
    suspend fun fight(rounds: Int, stand: Boolean = false, backOff: Boolean = false): Outcome {
        if (backOff) return fightBackingOff(rounds)
        val shown = mutableListOf<String>()
        val named = mutableSetOf<String>()
        val emptied = mutableSetOf<MissileHand>()
        repeat(rounds) { round ->
            val now = observe() ?: return Outcome("The game gave no observation.", null)
            if (!somethingInFront(now)) return Outcome(summary("Nothing stands in front after $round rounds", shown), now)
            now["dialogue"]?.let { return Outcome(summary("A dialogue is up", shown), now) }
            heldInFront(now)?.let { who -> return Outcome(summary("$who is held", shown), now) }

            // Checked before the blow: a dance that cannot step aside is a
            // trade of blows, which is the one thing it exists to avoid.
            val aside = if (stand) null else sideStepFrom(now)
                ?: return Outcome(summary("No side square is open to step aside to; fight with stand to trade blows here", shown), now)

            actWhenFree(STRIKE)?.let { refused -> return Outcome(summary("The strike was refused: $refused", shown), now) }
            val fired = fireTheBackRank(emptied)
            game.ask("wait", buildJsonObject { put("ms", REPORT_SHOWS) }, within = REPORT_SHOWS + Games.ANSWER_WITHIN)
            observe()?.let { shown += roundShown(round, now, it, named, fired, emptied) }

            if (aside == null) {
                game.ask("wait", buildJsonObject { put("ms", HANDS_RECOVER) }, within = HANDS_RECOVER + Games.ANSWER_WITHIN)
            } else {
                stepWhenFree(aside)?.let { refused -> return Outcome(summary("The step aside was refused: $refused", shown), observe()) }
                game.ask("wait", buildJsonObject { put("ms", HANDS_RECOVER) }, within = HANDS_RECOVER + Games.ANSWER_WITHIN)
                stepWhenFree(OTHER_SIDE.getValue(aside))?.let { refused ->
                    return Outcome(summary("The step back in was refused: $refused", shown), observe())
                }
                untilFree()
            }

            val after = observe() ?: return Outcome(summary("The game gave no observation", shown), null)
            badlyHurt(after)?.let { who -> return Outcome(summary("$who is badly hurt", shown), after) }
        }
        return Outcome(summary("$rounds rounds fought", shown), observe())
    }

    /**
     * Strike, step back before the monster's swing comes, and strike again
     * once it has followed into the square in front: for a monster that must
     * never be stood in front of. Backs only into a square already seen and
     * never seen with anything on its floor, since the party cannot see
     * behind them.
     */
    private suspend fun fightBackingOff(rounds: Int): Outcome {
        val shown = mutableListOf<String>()
        val named = mutableSetOf<String>()
        val emptied = mutableSetOf<MissileHand>()
        repeat(rounds) { round ->
            val now = waitForSomethingInFront() ?: return Outcome(summary("Nothing followed after $round rounds", shown), observe())
            now["dialogue"]?.let { return Outcome(summary("A dialogue is up", shown), now) }
            heldInFront(now)?.let { who -> return Outcome(summary("$who is held", shown), now) }

            actWhenFree(STRIKE)?.let { refused -> return Outcome(summary("The strike was refused: $refused", shown), now) }
            val fired = fireTheBackRank(emptied)
            wait(REPORT_SHOWS)
            observe()?.let { shown += roundShown(round, now, it, named, fired, emptied) }

            if (!map.safeBehind()) {
                return Outcome(summary("The square behind is unseen or has had something on its floor, so the party did not back into it", shown), observe())
            }
            val before = observe()
            stepWhenFree("BACK")?.let { refused -> return Outcome(summary("Backing off was refused: $refused", shown), observe()) }
            untilFree()
            val after = observe() ?: return Outcome(summary("The game gave no observation", shown), null)
            if (before?.get("at") == after["at"]) return Outcome(summary("Backing off went nowhere", shown), after)
            badlyHurt(after)?.let { who -> return Outcome(summary("$who is badly hurt", shown), after) }
            wait(HANDS_RECOVER - REPORT_SHOWS)
        }
        return Outcome(summary("$rounds rounds fought", shown), observe())
    }

    /**
     * Round a monster that acts only on a party straight ahead of it: strike
     * when it stands in front facing elsewhere, step out of its line when it
     * turns to the party, step beside it on its blind side when it waits on a
     * diagonal. Ends when nothing has been in sight for a while (the party
     * look round first), someone is badly hurt, a front-rank champion is
     * held, a dialogue comes up, or [mostMs] of game time have gone. With
     * [within], every step lands on one of those squares; through a doorway
     * only if [throughDoors].
     */
    suspend fun dance(mostMs: Long, within: Set<TheMap.Square>? = null, throughDoors: Boolean = false): Outcome {
        val shown = mutableListOf<String>()
        val began = ranMs
        var lookedRound = 0
        var strikes = 0
        val emptied = mutableSetOf<MissileHand>()
        var ranBefore = -1L
        while (ranMs - began < mostMs) {
            // A move the game took no time over must not loop without the game moving on.
            if (ranMs == ranBefore) wait(POLL)
            ranBefore = ranMs
            untilFree()
            val now = observe() ?: return Outcome(summary("The game gave no observation", shown), null)
            now["dialogue"]?.let { return Outcome(summary("A dialogue is up", shown), now) }
            badlyHurt(now)?.let { who -> return Outcome(summary("$who is badly hurt", shown), now) }
            heldInFront(now)?.let { who -> return Outcome(summary("$who is held", shown), now) }

            if (monstersSeen(now).isEmpty()) {
                if (lookedRound >= LOOKS_ROUND) return Outcome(summary("Nothing in sight on any side", shown), now)
                act(turn("RIGHT"))
                lookedRound++
                continue
            }
            lookedRound = 0

            val stayWithin: (Int, Int) -> Boolean = within?.let { allowed ->
                val at = now["at"]?.jsonObject
                val facing = now["facing"]?.jsonPrimitive?.content?.let(TheMap.Facing::valueOf)
                if (at == null || facing == null) {
                    { _, _ -> false }
                } else {
                    val party = TheMap.Square(at["x"]!!.jsonPrimitive.int, at["y"]!!.jsonPrimitive.int);
                    { ahead, across -> party.seenAt(facing, ahead, across) in allowed }
                }
            } ?: { _, _ -> true }

            when (val move = danceMove(now, throughDoors, stayWithin)) {
                DanceMove.Strike -> {
                    val fired = if (act(STRIKE) == null) fireTheBackRank(emptied) else emptyList()
                    wait(REPORT_SHOWS)
                    strikes++
                    observe()?.let {
                        emptied += emptiedLaunchers(fired, it)
                        shown += "strike $strikes: " + (freshBlows(it) + shotsShown(fired, it)).ifEmpty { listOf("nothing shown") }.joinToString(", ")
                    }
                }
                is DanceMove.Step -> {
                    stepWhenFree(move.way)?.let { refused -> return Outcome(summary("The step was refused: $refused", shown), observe()) }
                }
                is DanceMove.Turn -> act(turn(move.side))
                DanceMove.Hold -> wait(POLL)
            }
        }
        return Outcome(summary("Danced for ${mostMs / 1000} s", shown), observe())
    }

    /**
     * The back rank's shots, while anything stands in line to be hit: a
     * strike that killed what was in front leaves nothing to shoot at. A
     * launcher found empty earlier in the same fight is not tried again.
     */
    private suspend fun fireTheBackRank(emptied: Set<MissileHand>): List<MissileHand> {
        val seen = observe()?.takeIf(::monsterInLineAhead) ?: return emptyList()
        return backRankMissileHands(seen).filter { it !in emptied && act(useHand(it.slot, it.hand)) == null }
    }

    /** What a round showed, naming a hand that did not go only the first time, since it stays still every round. */
    private fun roundShown(
        round: Int,
        before: JsonObject,
        after: JsonObject,
        named: MutableSet<String>,
        fired: List<MissileHand>,
        emptied: MutableSet<MissileHand>,
    ): String {
        emptied += emptiedLaunchers(fired, after)
        val blows = (blowsSince(before, after, fired) + shotsShown(fired, after)).ifEmpty { listOf("nothing shown") }.joinToString(", ")
        val still = handsThatStayedStill(before, after).filter(named::add)
        val left = if (still.isEmpty()) "" else " (did not go: ${still.joinToString()}; a weapon that is thrown or shot goes with use_hand)"
        return "round ${round + 1}: $blows$left"
    }

    private suspend fun waitForSomethingInFront(): JsonObject? {
        var waited = 0L
        while (true) {
            val now = observe() ?: return null
            if (somethingInFront(now)) return now
            if (waited >= FOLLOWS_WITHIN) return null
            wait(POLL)
            waited += POLL
        }
    }

    /**
     * [spell] cast by [champion] through the book or holy symbol in their
     * hand, the pages turned until it is found; [on] picks who a laid-on
     * spell goes to. A page is read from the open book after turning to it,
     * so this knows no more than the clicks would show.
     */
    suspend fun cast(champion: Int, spell: String, on: Int?): Outcome {
        untilFree()
        val now = observe() ?: return Outcome("The game gave no observation.", null)
        val caster = party(now).getOrNull(champion) ?: return Outcome("No champion $champion.", now)
        val name = caster["name"]!!.jsonPrimitive.content
        val ready = (caster["spells"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
        if (ready.none { it.equals(spell, ignoreCase = true) }) {
            return Outcome("$name has no \"$spell\" ready; ready: $ready.", now)
        }
        val hand = (caster["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content.lowercase() }
            .indexOfFirst { BOOKS.any(it::contains) }
            .takeIf { it >= 0 } ?: return Outcome("$name holds no spellbook or holy symbol.", now)

        val readyBefore = readyCopies(caster, spell)

        // Using the hand of a book already open closes it.
        if (openBookOf(now) != champion) {
            actWhenFree(useHand(champion, hand))?.let { return Outcome("Opening the book was refused: $it", observe()) }
            wait(PAGE_TURNS)
            if (openBookOf(observe()) != champion) return Outcome("$name's book did not open.", observe())
        }
        for (page in 0 until PAGES) {
            // A click made under a swing is held and done once the swing has
            // landed, so the page read straight after it is the page before,
            // and a line clicked on it is cast from whatever page that click
            // finally reaches.
            bookActOnce(bookTab(page))?.let { return Outcome("Turning to page ${page + 1} was refused: $it", observe()) }
            if (!untilTheBookShows(page)) continue
            val line = lineOf(spell) ?: scrolledTo(spell) ?: continue

            // A line clicked while the book rests after a casting is only picked.
            untilTheBookRests()?.let { return Outcome(it, observe()) }
            if (lineOf(spell) != line) continue
            bookActOnce(bookLine(line))?.let { return Outcome("Casting was refused: $it", observe()) }
            if (on != null) {
                wait(PAGE_TURNS)
                bookActOnce(castOn(on))?.let { return Outcome("Laying it on champion $on was refused: $it", observe()) }
            }
            wait(SPELL_LEAVES)
            // The book can be shut only once the spell's show is over.
            untilFree()
            val after = observe()
            if (after?.get("book") != null) act(BOOK_ABORT)
            val said = (after?.get("messages") as? JsonArray).orEmpty().map { it.jsonPrimitive.content }.takeLast(2)
            val readyAfter = after?.let { party(it).getOrNull(champion) }?.let { readyCopies(it, spell) }
            if (readyAfter != null && readyAfter >= readyBefore) {
                return Outcome("Not cast: \"$spell\" is still ready. Last said: ${said.joinToString(" / ")}", observe())
            }
            return Outcome("Cast. Last said: ${said.joinToString(" / ")}", observe())
        }
        act(BOOK_ABORT)
        return Outcome("\"$spell\" is ready but was not found on any page of $name's book.", observe())
    }

    /**
     * [item] from [from]'s pack, drunk by [champion], as a player does it: the
     * potion onto the pointer, into a hand, used, and whatever that hand held
     * put back. Each step is checked by what is seen after it, since a click
     * the game swallows is not always a click it refuses; where one did not
     * happen, things are put back as far as they will go and the answer says
     * where everything ended up.
     */
    suspend fun drink(champion: Int, item: String, from: Int = champion): Outcome {
        untilFree()
        val now = observe() ?: return Outcome("The game gave no observation.", null)
        listOf("menu", "dialogue", "book").firstOrNull { now[it] != null }?.let {
            return Outcome("A $it is open; close it first.", now)
        }
        pointer(now)?.let { return Outcome("Something is on the pointer ($it); put it down first.", now) }
        val drinker = party(now).getOrNull(champion) ?: return Outcome("No champion $champion.", now)
        val name = drinker["name"]!!.jsonPrimitive.content
        val hand = handToDrinkWith(drinker)

        act(takeFromPack(from, item))?.let { return Outcome("Taking \"$item\" from the pack was refused: $it", observe()) }
        if (untilSeen { pointer(it) == item } == null) {
            return Outcome("\"$item\" did not come out of the pack.", observe())
        }

        actWhenFree(takeHand(champion, hand))
        val inHand = untilSeen { seen -> party(seen).getOrNull(champion)?.let { holdsIn(it, hand, item) } == true }
        if (inHand == null) {
            return Outcome("\"$item\" did not go into $name's hand. ${backInThePack(from, item)}", observe())
        }
        val setAside = pointer(inHand)

        actWhenFree(useHand(champion, hand))
        val drunk = untilSeen { seen -> party(seen).getOrNull(champion)?.let { !holdsIn(it, hand, item) } == true }
        if (drunk == null) {
            actWhenFree(takeHand(champion, hand))
            untilSeen { pointer(it) == item }
            return Outcome("$name did not drink \"$item\". ${backInThePack(from, item)}", observe())
        }

        val said = (drunk["messages"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }.takeLast(2)
        if (setAside != null) {
            actWhenFree(takeHand(champion, hand))
            if (untilSeen { pointer(it) == null } == null) {
                return Outcome("$name drank \"$item\", but $setAside is still on the pointer.", observe())
            }
        }
        return Outcome("$name drank \"$item\". Last said: ${said.joinToString(" / ")}", observe())
    }

    /** [item] from the pointer into [from]'s pack, saying where it ended up. */
    private suspend fun backInThePack(from: Int, item: String): String {
        val held = observe()?.let(::pointer) ?: return "The pointer is empty."
        if (held != item) return "$held is on the pointer."
        act(putInPack(from))?.let { return "\"$item\" is on the pointer: $it" }
        return if (untilSeen { pointer(it) == null } != null) "\"$item\" is back in the pack." else "\"$item\" is on the pointer."
    }

    /** The first observation that [shows] what is wanted, letting the game run while a swing holds things up. */
    private suspend fun untilSeen(shows: (JsonObject) -> Boolean): JsonObject? {
        var waited = 0L
        while (true) {
            observe()?.takeIf(shows)?.let { return it }
            if (waited >= MOST_A_SWING_HOLDS) return null
            wait(POLL)
            waited += POLL
        }
    }

    private fun pointer(seen: JsonObject): String? = seen["holding"]?.jsonPrimitive?.contentOrNull

    private suspend fun bookLines(): Pair<List<String?>, Boolean> {
        val book = observe()?.get("book")?.jsonObject
        val lines = (book?.get("lines") as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.contentOrNull }
        val canScroll = book?.get("canScroll")?.jsonPrimitive?.content == "true"
        return lines to canScroll
    }

    /** [action] made once no swing is coming down, and not made again if it is turned away. */
    private suspend fun bookActOnce(action: JsonObject): String? {
        var waited = 0L
        while (waited < MOST_A_SWING_HOLDS && observe()?.get("busy")?.jsonPrimitive?.content == A_SWING_COMING) {
            wait(POLL)
            waited += POLL
        }
        // a refusal did nothing, so trying again cannot click twice
        while (true) {
            val refused = act(action) ?: return null
            if (STILL_CASTING !in refused || waited >= MOST_A_SWING_HOLDS) return refused
            wait(POLL)
            waited += POLL
        }
    }

    /** Whether the open book has come to [tab], given a little while to turn. */
    private suspend fun untilTheBookShows(tab: Int): Boolean {
        var waited = 0L
        while (true) {
            val shown = observe()?.get("book")?.jsonObject?.get("tab")?.jsonPrimitive?.intOrNull
            if (shown == tab) return true
            if (waited >= MOST_A_SWING_HOLDS) return false
            wait(POLL)
            waited += POLL
        }
    }

    private suspend fun lineOf(spell: String): Int? =
        bookLines().first.indexOfFirst { it.equals(spell, ignoreCase = true) }.takeIf { it >= 0 }

    /** The line of [spell] on the other half of the page, turned to, if the page has one. */
    private suspend fun scrolledTo(spell: String): Int? {
        if (!bookLines().second) return null
        bookActOnce(bookScroll(down = true)) ?: wait(PAGE_TURNS)
        lineOf(spell)?.let { return it }
        bookActOnce(bookScroll(down = false)) ?: wait(PAGE_TURNS)
        return lineOf(spell)
    }

    /** Nothing once the open book can be cast from again, or why it never could. */
    private suspend fun untilTheBookRests(): String? {
        var waited = 0L
        while (true) {
            val book = observe()?.get("book")?.jsonObject ?: return "The book closed before the spell could be cast."
            if (book["resting"]?.jsonPrimitive?.content != "true") return null
            if (waited >= LONGEST_BOOK_REST) return "The book was still resting after $waited ms."
            wait(POLL)
            waited += POLL
        }
    }

    /**
     * One step forward onto a square whose floor comes and goes, taken the
     * moment it is seen bare after being seen with something on it, so the
     * whole of its quiet spell is left for the step. A square that stays bare
     * for [QUIET_FOR] is taken as never changing and stepped onto.
     */
    suspend fun stepWhenClear(mostMs: Long): Outcome {
        untilFree()
        val began = observe() ?: return Outcome("The game gave no observation.", null)
        faceAhead(began)?.let { return Outcome("The way ahead is closed by $it; nothing to step onto.", began) }
        var sawItCovered = false
        var bareFor = 0L
        var waited = 0L
        while (true) {
            val now = observe() ?: return Outcome("The game gave no observation.", null)
            if (now["level"] != began["level"]) {
                return Outcome("The party fell to level ${now["level"]} after $waited ms, before stepping.", now)
            }
            if (now["at"] != began["at"]) {
                return Outcome("The party were carried to ${squareOf(now)} after $waited ms, before stepping.", now)
            }
            val floor = floorAhead(now)
            if (floor != null) {
                sawItCovered = true
                bareFor = 0
            } else if (sawItCovered || bareFor >= QUIET_FOR) {
                val level = now["level"]
                act(step("FORWARD"))?.let { return Outcome("The step was refused: $it", observe()) }
                untilFree()
                val after = observe()
                val fell = after != null && after["level"] != level
                val nowhere = after != null && !fell && after["at"] == now["at"]
                val carried = after != null && !fell && !nowhere && squareOf(after) != aheadOf(now)
                return Outcome(
                    when {
                        fell -> "Stepped after $waited ms, and fell to another level."
                        nowhere -> "The step after $waited ms went nowhere."
                        carried -> "Stepped after $waited ms, and was carried to ${squareOf(after!!)} rather than the square ahead."
                        else -> "Stepped after $waited ms."
                    },
                    after,
                )
            } else {
                bareFor += STEP_POLL
            }
            if (waited >= mostMs) {
                val seen = floor?.let { "still shows $it" } ?: "is bare but was never seen covered"
                return Outcome("Gave up after $waited ms; the floor ahead $seen.", now)
            }
            wait(STEP_POLL)
            waited += STEP_POLL
        }
    }

    private suspend fun wait(ms: Long) {
        game.ask("wait", buildJsonObject { put("ms", ms) }, within = ms + Games.ANSWER_WITHIN)
        ranMs += ms
    }

    /** Game time let run through [wait], which is the only time the game runs. */
    private var ranMs = 0L

    /** [action], done as soon as a swing, the last step, a spell's show or the hands' recovery lets it be. */
    private suspend fun actWhenFree(action: JsonObject): String? {
        var waited = 0L
        while (true) {
            val refused = act(action) ?: return null
            if (waited >= MOST_A_STEP_TAKES || (!passesOfItself(refused) && NO_HAND_READY !in refused)) return refused
            wait(POLL)
            waited += POLL
        }
    }

    /** A step to [side], taken as soon as a swing, the last step or a spell's show lets it be. */
    private suspend fun stepWhenFree(side: String): String? {
        var waited = 0L
        while (true) {
            val refused = act(step(side)) ?: return null
            if (waited >= MOST_A_STEP_TAKES || !passesOfItself(refused)) return refused
            wait(POLL)
            waited += POLL
        }
    }

    /**
     * Lets the game run until [condition] holds or [mostMs] go by: `free`
     * for the party able to step again, `dialogue` for a conversation to
     * come up, `no_dialogue` for it to go.
     */
    suspend fun waitUntil(condition: String, mostMs: Long): Outcome {
        val test: (JsonObject) -> Boolean = when (condition) {
            "free" -> { o -> o["busy"] == null && o["dialogue"] == null && o["menu"] == null }
            "dialogue" -> { o -> o["dialogue"] != null }
            "no_dialogue" -> { o -> o["dialogue"] == null }
            else -> return Outcome("No such condition \"$condition\"; they are free, dialogue, no_dialogue.", observe())
        }
        var waited = 0L
        while (true) {
            val now = observe() ?: return Outcome("The game gave no observation.", null)
            if (test(now)) return Outcome("Waited $waited ms.", now)
            if (condition == "free") {
                // waiting does not answer a question or shut a menu
                if (now["dialogue"] != null) return Outcome("A dialogue is up; it wants an answer, not a wait.", now)
                if (now["menu"] != null) return Outcome("A menu is open; it wants a choice, not a wait.", now)
            }
            if (waited >= mostMs) return Outcome("Gave up after $waited ms.", now)
            game.ask("wait", buildJsonObject { put("ms", POLL) }, within = POLL + Games.ANSWER_WITHIN)
            waited += POLL
        }
    }

    /**
     * Saves through the camp menu under [name], then keeps a copy of the
     * save outside the game's six slots, so any checkpoint can be gone back
     * to however many there are. A slot already named [name] is saved over,
     * then an empty one, then [over] if given, then the oldest save — whose
     * kept copy still lets it be gone back to.
     */
    suspend fun checkpoint(name: String, over: String?): Outcome {
        if (name.length > LONGEST_NAME) {
            return Outcome("A slot keeps at most $LONGEST_NAME characters and \"$name\" has ${name.length}; nothing was saved.", observe())
        }
        openTheSlots(saving = true)?.let { return Outcome(it, observe()) }

        val slots = menuChoices()
        fun slotNamed(wanted: String?) = wanted?.let { slots.firstOrNull { it.equals(wanted, ignoreCase = true) } }
        if (over != null && slotNamed(name) == null && slotNamed(EMPTY_SLOT) == null && slotNamed(over) == null) {
            act(choose("Cancel"))
            leaveTheCamp()
            return Outcome("No slot is called \"$over\", so nothing was saved; give over as one of $slots.", observe())
        }
        val slot = slotNamed(name)
            ?: slotNamed(EMPTY_SLOT)
            ?: slotNamed(over)
            ?: slotNamed(home.oldestSave())
        if (slot == null) {
            act(choose("Cancel"))
            leaveTheCamp()
            return Outcome("Every slot is taken and none could be picked to save over; give over as one of $slots.", observe())
        }

        act(choose(slot))?.let { return Outcome("Could not open \"$slot\": $it", observe()) }
        act(buildJsonObject { put("type", "press"); put("key", "RUBOUT"); put("times", LONGEST_NAME) })
        act(buildJsonObject { put("type", "type"); put("text", name) })?.let { return Outcome("Could not type the name: $it", observe()) }
        act(buildJsonObject { put("type", "press"); put("key", "ACCEPT") })?.let { return Outcome("Could not accept the name: $it", observe()) }
        untilFree()

        val written = home.saveNamed(name) ?: return Outcome("Saved as \"$name\", but no save file of that name was found to keep.", observe())
        val kept = home.keep(name, written)
        val replaced = if (slot.equals(name, ignoreCase = true) || slot.equals(EMPTY_SLOT, ignoreCase = true)) "" else " over \"$slot\""
        return Outcome("Saved as \"$name\"$replaced and kept at ${kept.path}.", observe())
    }

    /**
     * Goes back to a checkpoint kept by [checkpoint], putting its save back
     * into a slot first if the slot has since been saved over.
     */
    suspend fun restore(name: String, over: String?): Outcome {
        // A slot list already on screen was read before the save went back,
        // so it still shows that slot under what it held.
        var shownAs = name
        if (home.saveNamed(name) == null) {
            val keptCopy = home.kept(name)
                ?: return Outcome("No save or checkpoint is called \"$name\"; the kept ones are ${home.checkpoints()}.", observe())
            val intoAnEmptySlot = home.hasAnEmptySlot()
            home.putBack(keptCopy, over)?.let { return Outcome(it, observe()) }
            val choices = menuChoices()
            val stale = if (intoAnEmptySlot) EMPTY_SLOT else over
            if (stale != null && choices.none { it.equals(name, ignoreCase = true) } && choices.any { it.equals(stale, ignoreCase = true) }) {
                shownAs = stale
            }
        }

        // A defeated party are put straight into the load slots.
        if (menuChoices().none { it.equals(shownAs, ignoreCase = true) }) {
            openTheSlots(saving = false)?.let { return Outcome(it, observe()) }
        }
        act(choose(shownAs))?.let { return Outcome("Could not load \"$name\": $it", observe()) }
        untilFree()
        return Outcome("Back at \"$name\".", observe())
    }

    private suspend fun openTheSlots(saving: Boolean): String? {
        val now = observe() ?: return "The game gave no observation."
        if (now["dialogue"] != null) return "A dialogue is up; answer it first."
        if (now["menu"] == null) campWhenFree()?.let { return "The camp would not open: $it" }
        act(choose("Game Options"))?.let { return "Game Options would not open: $it" }
        act(choose(if (saving) "Save Game" else "Load Game"))?.let { return "The slots would not open: $it" }
        return null
    }

    private suspend fun campWhenFree(): String? {
        var waited = 0L
        while (true) {
            val refused = act(CAMP) ?: return null
            if (!passesOfItself(refused) || waited >= MOST_A_SWING_HOLDS) return refused
            wait(POLL)
            waited += POLL
        }
    }

    private suspend fun leaveTheCamp() {
        repeat(3) { if (observe()?.get("menu") != null) act(CAMP) }
    }

    private suspend fun menuChoices(): List<String> =
        (observe()?.get("menu")?.jsonObject?.get("choices") as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()

    /** Lets the game run in short steps until a step would be taken again, for as long as a step can take. */
    private suspend fun untilFree() {
        var waited = 0L
        while (waited < MOST_A_STEP_TAKES) {
            val busy = observe()?.get("busy")?.jsonPrimitive?.content ?: return
            if (!passesOfItself(busy)) return
            wait(POLL)
            waited += POLL
        }
    }

    /**
     * What is seen once the door ahead has stopped, or why the walk should
     * stop first: the wait is game time, so anything a step stops for can
     * happen during it.
     */
    private suspend fun untilTheDoorAheadStops(before: JsonObject, past: Set<String>): Pair<JsonObject?, String?> {
        var waited = 0L
        while (true) {
            wait(POLL)
            waited += POLL
            val now = observe() ?: return null to "the game gave no observation"
            if (now["level"] != before["level"] || now["at"] != before["at"]) return now to "the party were moved"
            stopFor(before, now, past)?.let { return now to it }
            if (!doorMovingAhead(now) || waited >= MOST_A_DOOR_TAKES) {
                untilFree()
                return observe() to null
            }
        }
    }

    private suspend fun observe(): JsonObject? =
        (game.ask("observe")["result"] as? JsonObject)?.also(map::saw)

    /** Nothing when done, or why not. */
    private suspend fun act(action: JsonObject): String? {
        val answer = game.ask("act", buildJsonObject { put("action", action) })
        answer["error"]?.let { return it.jsonPrimitive.content }
        return (answer["result"] as? JsonObject)?.get("refused")?.jsonPrimitive?.content
    }

    private fun stopFor(before: JsonObject?, seen: JsonObject, past: Set<String>): String? {
        if (seen["dialogue"] != null) return "a dialogue is up"
        if (seen["menu"] != null) return "a menu is open"
        if (monsterToStopFor(seen, NEAR_ENOUGH, past)) return "a monster is in sight"
        badlyHurt(seen)?.let { return "$it is badly hurt" }
        val struck = struckBetween(before, seen)
        if (struck.isNotEmpty()) return "${struck.joinToString()} struck"
        return null
    }

    private fun squares(seen: JsonObject) = (seen["inSight"] as? JsonArray)?.map { it.jsonObject }.orEmpty()

    private fun party(seen: JsonObject) = (seen["party"] as? JsonArray)?.map { it.jsonObject }.orEmpty()

    private fun somethingInFront(seen: JsonObject) = squares(seen).any {
        it["ahead"]!!.jsonPrimitive.int == 1 && it["across"]!!.jsonPrimitive.int == 0 &&
            (it["monsters"] as? JsonArray)?.isNotEmpty() == true
    }

    private fun summary(why: String, shown: List<String>) =
        if (shown.isEmpty()) "$why." else "$why. ${shown.joinToString("; ")}."

    private fun choose(label: String) = buildJsonObject { put("type", "choose"); put("label", label) }

    private companion object {
        val MOVES = mapOf(
            "forward" to step("FORWARD"),
            "back" to step("BACK"),
            "strafe_left" to step("LEFT"),
            "strafe_right" to step("RIGHT"),
            "left" to turn("LEFT"),
            "right" to turn("RIGHT"),
        )
        val STEPS = setOf("forward", "back", "strafe_left", "strafe_right")
        val OTHER_SIDE = mapOf("LEFT" to "RIGHT", "RIGHT" to "LEFT")

        val STRIKE = buildJsonObject { put("type", "front_rank_strikes") }
        val CAMP = buildJsonObject { put("type", "camp") }

        val BOOK_ABORT = buildJsonObject { put("type", "book_abort") }

        fun step(way: String) = buildJsonObject { put("type", "step"); put("way", way) }
        fun turn(side: String) = buildJsonObject { put("type", "turn"); put("toThe", side) }
        fun useHand(champion: Int, hand: Int) = buildJsonObject { put("type", "use_hand"); put("champion", champion); put("hand", hand) }
        fun takeHand(champion: Int, hand: Int) = buildJsonObject { put("type", "take_hand"); put("champion", champion); put("hand", hand) }
        fun takeFromPack(champion: Int, item: String) =
            buildJsonObject { put("type", "take_from_pack"); put("champion", champion); put("item", item) }
        fun putInPack(champion: Int) = buildJsonObject { put("type", "put_in_pack"); put("champion", champion) }
        fun bookTab(page: Int) = buildJsonObject { put("type", "book_tab"); put("page", page) }
        fun bookLine(line: Int) = buildJsonObject { put("type", "book_line"); put("line", line) }
        fun castOn(champion: Int) = buildJsonObject { put("type", "cast_on"); put("champion", champion) }
        fun bookScroll(down: Boolean) = buildJsonObject { put("type", "book_scroll"); put("down", down) }

        val BOOKS = listOf("spellbook", "holy symbol")
        const val PAGES = 6

        /** Long enough for a page turned or a line clicked to take; sent back to back, the second click is sometimes lost. */
        const val PAGE_TURNS = 200L
        const val SPELL_LEAVES = 400L

        const val STEP_POLL = 50L
        const val FOLLOWS_WITHIN = 4_000L
        const val QUIET_FOR = 3_000L

        /** Longer than the 72 ticks a book rests after a casting. */
        const val LONGEST_BOOK_REST = 6_000L

        const val EMPTY_SLOT = "Empty Slot"
        const val LONGEST_NAME = 19

        const val POLL = 100L
        const val MOST_A_STEP_TAKES = 2_000L

        /** Over twice the 1.1 s a door takes end to end; a door stuck half-open is stepped at after this. */
        const val MOST_A_DOOR_TAKES = 3_000L

        /** Longer than one swing lasts; under a crowd of them the book is worked anyway after this. */
        const val MOST_A_SWING_HOLDS = 3_000L
        const val REPORT_SHOWS = 400L
        const val HANDS_RECOVER = 2_600L
        const val NEAR_ENOUGH = 2
        const val LOOKS_ROUND = 4
    }
}

/** What lies on the floor of the square straight ahead, as observe tells it, or null for bare floor. */
internal fun floorAhead(seen: JsonObject): String? =
    seenStraightAhead(seen)?.get("floor")?.jsonPrimitive?.content

private fun seenStraightAhead(seen: JsonObject): JsonObject? =
    (seen["inSight"] as? JsonArray).orEmpty().map { it.jsonObject }
        .firstOrNull { it["ahead"]?.jsonPrimitive?.int == 1 && it["across"]?.jsonPrimitive?.int == 0 }

/**
 * The hand a potion is put into to be drunk: an empty one, so nothing has to
 * be set aside, or else the off hand, so the weapon stays in the main one.
 */
internal fun handToDrinkWith(champion: JsonObject): Int {
    val hands = (champion["hands"] as? JsonArray).orEmpty().map { it.jsonPrimitive.content }
    val empty = hands.withIndex().filter { (_, it) -> it.substringBefore(" (") == "empty" }
    return (empty.firstOrNull { (_, it) -> "recovering" !in it } ?: empty.firstOrNull())?.index ?: OFF_HAND
}

internal fun holdsIn(champion: JsonObject, hand: Int, item: String): Boolean =
    (champion["hands"] as? JsonArray)?.getOrNull(hand)?.jsonPrimitive?.content?.substringBefore(" (") == item

private const val OFF_HAND = 1

// Refusals as `busy` and `act` word them.
private const val STEP_STILL_GOING = "the last step is still being taken"
private const val A_SWING_COMING = "the party are being swung at"
private const val NO_HAND_READY = "No hand in the front rank went"
private const val STILL_CASTING = "a spell is still being cast"

/** Whether a refusal is one time alone clears, so a batch waits it out rather than stopping on it. */
internal fun passesOfItself(refused: String): Boolean =
    listOf(A_SWING_COMING, STEP_STILL_GOING, STILL_CASTING).any { it in refused }

// The first game names its monster pictures in capitals, the second in small letters.
internal fun monsterToStopFor(seen: JsonObject, ahead: Int, past: Set<String>): Boolean {
    val friendly = past.map { it.lowercase() }.toSet()
    return (seen["inSight"] as? JsonArray).orEmpty().map { it.jsonObject }
        .filter { (it["ahead"]?.jsonPrimitive?.intOrNull ?: Int.MAX_VALUE) <= ahead }
        .flatMap { (it["monsters"] as? JsonArray).orEmpty() }
        .any { it.jsonObject["looksLike"]?.jsonPrimitive?.content?.lowercase() !in friendly }
}

internal fun floorToStopBefore(seen: JsonObject, over: Set<String>): String? =
    floorAhead(seen)?.takeUnless { it in over }

/**
 * Why [move] left the party where they were, with what stands straight ahead
 * after a step forward — something across the square can be cut or opened,
 * which a bare "went nowhere" makes look like a dead end. A doorway with a
 * picture in it is named too, since what fills a doorway can be what stopped
 * the step; an open door or an empty doorway is not to blame.
 */
internal fun wentNowhere(move: String, after: JsonObject): String {
    val ahead = (seenStraightAhead(after)?.get("near")?.jsonPrimitive?.content)
        ?.takeIf { move.lowercase() == "forward" && it.isNotEmpty() && !it.startsWith("open") && it != "doorway" }
    return if (ahead == null) "\"$move\" went nowhere" else "\"$move\" went nowhere; ahead: $ahead"
}

/** What closes the way straight ahead, as observe tells it, or null for an open way. */
internal fun faceAhead(seen: JsonObject): String? =
    seenStraightAhead(seen)?.get("near")?.jsonPrimitive?.content
        ?.takeIf { it.isNotEmpty() && !it.startsWith("open") && !it.startsWith("doorway") }

internal fun doorMovingAhead(seen: JsonObject): Boolean = faceAhead(seen)?.startsWith("half-open door") == true

internal fun squareOf(seen: JsonObject): TheMap.Square? = seen["at"]?.jsonObject?.let { at ->
    TheMap.Square(at["x"]!!.jsonPrimitive.int, at["y"]!!.jsonPrimitive.int)
}

internal fun aheadOf(seen: JsonObject): TheMap.Square? {
    val facing = seen["facing"]?.jsonPrimitive?.content?.let(TheMap.Facing::valueOf) ?: return null
    return squareOf(seen)?.seenAt(facing, ahead = 1, across = 0)
}

/** Whose book is open, by champion slot, or null for none. */
internal fun openBookOf(seen: JsonObject?): Int? =
    seen?.get("book")?.jsonObject?.get("champion")?.jsonPrimitive?.int

/** How many castings of [spell] [champion] has ready, which falls by one when it is cast. */
internal fun readyCopies(champion: JsonObject, spell: String): Int =
    (champion["spells"] as? JsonArray).orEmpty().count { it.jsonPrimitive.content.equals(spell, ignoreCase = true) }

/**
 * Whoever is below a third of their hit points, which is when a player
 * stops to heal. The dead are past healing, and stopping for them would
 * stop every step until they are raised.
 */
internal fun badlyHurt(seen: JsonObject): String? =
    (seen["party"] as? JsonArray).orEmpty().map { it.jsonObject }.firstOrNull { who ->
        val out = (who["conditions"] as? JsonArray).orEmpty().any { it.jsonPrimitive.content in OUT_OF_IT }
        val (now, most) = who["hitPoints"]!!.jsonPrimitive.content.split('/').map { it.toInt() }
        !out && now * BADLY_HURT_DIVISOR < most
    }?.let { "${it["name"]!!.jsonPrimitive.content} (${it["hitPoints"]!!.jsonPrimitive.content})" }

/**
 * Whoever lost hit points between two observations.
 *
 * The number a blow leaves over a portrait stays a few seconds, longer than a
 * step takes, so it says someone was struck lately and not that they were
 * struck by this move.
 */
internal fun struckBetween(before: JsonObject?, after: JsonObject): List<String> {
    fun hitPoints(seen: JsonObject?) = (seen?.get("party") as? JsonArray).orEmpty().map { it.jsonObject }
        .associate { it["name"]!!.jsonPrimitive.content to it["hitPoints"]!!.jsonPrimitive.content.substringBefore('/').toInt() }

    val was = hitPoints(before)
    return hitPoints(after).filter { (name, now) -> was[name]?.let { now < it } == true }.keys.toList()
}

private val OUT_OF_IT = setOf("down", "dead")

private const val BADLY_HURT_DIVISOR = 3

/**
 * Where the agent keeps what outlives a session: its map, and every
 * checkpoint it has saved, beside where the game writes its own saves.
 */
class AgentHome(val directory: File, private val saves: File) {

    val mapFile: File get() = File(directory, "map.json")
    private val checkpointsDirectory: File get() = File(directory, "checkpoints")

    /** The game's own save file whose name is [name], if any slot has it. */
    fun saveNamed(name: String): File? = saves.listFiles { f -> f.extension == "json" }
        ?.firstOrNull { descriptionOf(it).equals(name, ignoreCase = true) }

    fun keep(name: String, save: File): File {
        checkpointsDirectory.mkdirs()
        return File(checkpointsDirectory, "$name.json").also { save.copyTo(it, overwrite = true) }
    }

    /** The name of the save least recently written, which is the one to give up when all six are taken. */
    fun oldestSave(): String? = saves.listFiles { f -> f.extension == "json" }
        ?.minByOrNull { it.lastModified() }
        ?.let(::descriptionOf)

    fun kept(name: String): File? = File(checkpointsDirectory, "$name.json").takeIf { it.exists() }

    fun checkpoints(): List<String> = checkpointsDirectory.listFiles()?.map { it.nameWithoutExtension }?.sorted().orEmpty()

    /** Into an empty slot, or over the slot named [over]. Says why not, or nothing. */
    fun hasAnEmptySlot(): Boolean = slotFiles().any { !it.exists() }

    private fun slotFiles() = (1..SLOTS).map { File(saves, "slot$it.json") }

    fun putBack(kept: File, over: String?): String? {
        val target = slotFiles().firstOrNull { !it.exists() }
            ?: over?.let(::saveNamed)
            ?: return "Every slot is taken; give over as the name of a save to put \"${kept.nameWithoutExtension}\" back over."
        saves.mkdirs()
        kept.copyTo(target, overwrite = true)
        return null
    }

    private fun descriptionOf(save: File): String? = runCatching {
        Games.json.parseToJsonElement(save.readText()).jsonObject["description"]?.jsonPrimitive?.content
    }.getOrNull()

    companion object {
        private const val SLOTS = 6

        /** EOB_AGENT_HOME, or a folder in the home directory; and the desktop game's own save folder. */
        fun here(): AgentHome {
            val home = System.getProperty("user.home")
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val saves = when {
                os.contains("mac") -> "$home/Library/Application Support/EyeOfBeholder/saves"
                os.contains("win") -> "${System.getenv("APPDATA") ?: "$home/AppData/Roaming"}/EyeOfBeholder/saves"
                else -> "${System.getenv("XDG_DATA_HOME") ?: "$home/.local/share"}/EyeOfBeholder/saves"
            }
            return AgentHome(File(System.getenv("EOB_AGENT_HOME") ?: "$home/.eob-agent"), File(saves))
        }
    }
}

/**
 * Which way the party can step aside out of a monster's reach, as `step`
 * names it, or null when both sides are shut. A side is open when the
 * party's own square has no face there, or an open door, and nothing is
 * seen standing on the square beyond it. Left is tried first.
 */
internal fun sideStepFrom(seen: JsonObject): String? {
    val squares = (seen["inSight"] as? JsonArray)?.map { it.jsonObject }.orEmpty()
    val own = squares.firstOrNull { it.at(ahead = 0, across = 0) } ?: return null

    fun open(face: String, across: Int): Boolean {
        val wall = own[face]?.jsonPrimitive?.content
        if (wall != null && wall != "open door") return false
        // Not into a square another monster stands beside: ahead of it, or
        // beyond it. Stepping aside is only worth it out of everybody's reach.
        return listOf(0 to across, 1 to across, 0 to across * 2).none { (ahead, x) ->
            squares.any { it.at(ahead = ahead, across = x) && (it["monsters"] as? JsonArray)?.isNotEmpty() == true }
        }
    }

    return when {
        open("left", -1) -> "LEFT"
        open("right", 1) -> "RIGHT"
        else -> null
    }
}

private fun JsonObject.at(ahead: Int, across: Int) =
    this["ahead"]?.jsonPrimitive?.int == ahead && this["across"]?.jsonPrimitive?.int == across
