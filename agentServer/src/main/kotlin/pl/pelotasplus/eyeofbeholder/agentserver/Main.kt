package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The agent server: an MCP server on standard in and out, which an agent
 * reaches the game through, and a WebSocket on this machine, which games
 * call in on.
 *
 * MCP here is the little of it the tools need — a JSON-RPC message a line,
 * `initialize`, `tools/list`, `tools/call` and `ping` — written out rather
 * than taken from a library.
 */
fun main(args: Array<String>) = runBlocking {
    val port = args.firstOrNull()?.toIntOrNull() ?: DEFAULT_PORT
    val games = Games(port).apply { listen() }
    val tools = Tools(games)

    while (true) {
        val line = readlnOrNull() ?: break
        if (line.isBlank()) continue
        val message = runCatching { Games.json.parseToJsonElement(line).jsonObject }.getOrNull()
        if (message == null) {
            reply(JsonNull, error = rpcError(PARSE_ERROR, "not JSON"))
            continue
        }

        val id = message["id"] ?: continue // a notification wants no answer
        when (message["method"]?.jsonPrimitive?.content) {
            "initialize" -> reply(id, result = buildJsonObject {
                put("protocolVersion", message["params"]?.jsonObject?.get("protocolVersion") ?: JsonPrimitive(PROTOCOL))
                putJsonObject("capabilities") { putJsonObject("tools") { put("listChanged", false) } }
                putJsonObject("serverInfo") {
                    put("name", "eob-agent")
                    put("version", "0.1")
                }
                put("instructions", Tools.INSTRUCTIONS)
            })

            "ping" -> reply(id, result = JsonObject(emptyMap()))
            "tools/list" -> reply(id, result = buildJsonObject { put("tools", Tools.LIST) })
            "tools/call" -> {
                val params = message["params"]?.jsonObject
                val name = params?.get("name")?.jsonPrimitive?.content.orEmpty()
                val arguments = params?.get("arguments") as? JsonObject ?: JsonObject(emptyMap())
                reply(id, result = tools.call(name, arguments))
            }

            else -> reply(id, error = rpcError(METHOD_NOT_FOUND, "no such method"))
        }
    }
}

private fun reply(id: JsonElement, result: JsonElement? = null, error: JsonObject? = null) {
    val message = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        if (error != null) put("error", error) else put("result", result ?: JsonNull)
    }
    synchronized(System.out) {
        println(message.toString())
        System.out.flush()
    }
}

private fun rpcError(code: Int, text: String) = buildJsonObject {
    put("code", code)
    put("message", text)
}

/** What the agent can call, and how each is passed on to the game it picks. */
class Tools(private val games: Games, private val home: AgentHome = AgentHome.here()) {

    private val map = TheMap(home.mapFile)

    suspend fun call(name: String, arguments: JsonObject): JsonObject {
        if (name == "list_games") {
            val listed = games.all.joinToString("\n") { "${it.number}: ${it.name}" }
            return text(listed.ifEmpty { noGames() })
        }

        val game = pick(arguments) ?: return failed(
            if (games.all.isEmpty()) noGames() else "Several games are connected; say which with \"game\": ${games.all.map { it.number }}",
        )

        return try {
            when (name) {
                "observe" -> answerOf(game.ask("observe")) {
                    (it as? JsonObject)?.let(map::saw)
                    val brief = arguments["brief"]?.jsonPrimitive?.booleanOrNull ?: false
                    text(pretty(if (brief && it is JsonObject) briefly(it) else it))
                }
                "cast" -> said(
                    Playing(game, map, home).cast(
                        arguments["champion"]?.jsonPrimitive?.intOrNull ?: return failed("cast wants a champion"),
                        arguments["spell"]?.jsonPrimitive?.content ?: return failed("cast wants a spell"),
                        on = arguments["on"]?.jsonPrimitive?.intOrNull,
                    ),
                )
                "drink" -> said(
                    arguments["champion"]?.jsonPrimitive?.intOrNull?.let { champion ->
                        Playing(game, map, home).drink(
                            champion,
                            arguments["item"]?.jsonPrimitive?.content ?: return failed("drink wants an item"),
                            from = arguments["from"]?.jsonPrimitive?.intOrNull ?: champion,
                        )
                    } ?: return failed("drink wants a champion"),
                )
                "walk" -> said(
                    Playing(game, map, home).walk(
                        (arguments["moves"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty(),
                        over = (arguments["over"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty().toSet(),
                        past = (arguments["past"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty().toSet(),
                    ),
                )
                "fight" -> said(
                    Playing(game, map, home).fight(
                        arguments["rounds"]?.jsonPrimitive?.intOrNull ?: FIGHT_ROUNDS,
                        stand = arguments["stand"]?.jsonPrimitive?.booleanOrNull ?: false,
                        backOff = arguments["back_off"]?.jsonPrimitive?.booleanOrNull ?: false,
                    ),
                )
                "dance" -> said(
                    Playing(game, map, home).dance(
                        (arguments["ms"]?.jsonPrimitive?.long ?: MOST_A_WAIT).coerceIn(0L, MOST_A_WAIT),
                        within = (arguments["within"] as? JsonArray)?.map { TheMap.Square.of(it.jsonPrimitive.content) }?.toSet(),
                        throughDoors = arguments["through_doors"]?.jsonPrimitive?.booleanOrNull ?: false,
                    ),
                )
                "wait_until" -> said(
                    Playing(game, map, home).waitUntil(
                        arguments["condition"]?.jsonPrimitive?.content ?: "free",
                        (arguments["ms"]?.jsonPrimitive?.long ?: MOST_A_WAIT).coerceIn(0L, MOST_A_WAIT),
                    ),
                )
                "step_when_clear" -> said(
                    Playing(game, map, home).stepWhenClear(
                        (arguments["ms"]?.jsonPrimitive?.long ?: MOST_A_WAIT).coerceIn(0L, MOST_A_WAIT),
                    ),
                )
                "checkpoint" -> said(
                    Playing(game, map, home).checkpoint(
                        arguments["name"]?.jsonPrimitive?.content ?: return failed("checkpoint wants a name"),
                        arguments["over"]?.jsonPrimitive?.content,
                    ),
                )
                "restore" -> said(
                    Playing(game, map, home).restore(
                        arguments["name"]?.jsonPrimitive?.content ?: return failed("restore wants a name"),
                        arguments["over"]?.jsonPrimitive?.content,
                    ),
                )
                "map" -> {
                    val level = arguments["level"]?.jsonPrimitive?.intOrNull ?: map.currentLevel
                        ?: return failed("No level seen yet; observe first, or say which level.")
                    text(map.drawn(level))
                }
                "frame" -> answerOf(game.ask("frame")) { image(it.jsonPrimitive.content) }
                "act" -> answerOf(game.ask("act", buildJsonObject { put("action", arguments["action"] ?: JsonNull) })) { text(pretty(it)) }
                "wait" -> {
                    val ms = (arguments["ms"]?.jsonPrimitive?.long ?: 0L).coerceIn(0L, MOST_A_WAIT)
                    answerOf(game.ask("wait", buildJsonObject { put("ms", ms) }, within = ms + Games.ANSWER_WITHIN)) { text("waited $ms ms") }
                }
                "release" -> answerOf(game.ask("release")) { text("the game runs on its own again") }
                "diagnostics" -> answerOf(
                    game.ask("diagnostics", buildJsonObject { put("after", arguments["after"]?.jsonPrimitive?.long ?: 0L) }),
                ) { text(pretty(it)) }
                "inspect" -> answerOf(game.ask("inspect")) { text(pretty(it)) }
                "setup" -> answerOf(game.ask("setup", buildJsonObject { put("setup", arguments["setup"] ?: JsonNull) })) { text(pretty(it)) }
                else -> failed("no such tool: $name")
            }
        } catch (e: Exception) {
            failed("the game did not answer: ${e.message}")
        }
    }

    private fun noGames(): String =
        if (games.portIsTaken) PORT_TAKEN else NO_GAMES

    private fun pick(arguments: JsonObject): Games.Game? {
        val asked = arguments["game"]?.jsonPrimitive?.intOrNull
        return if (asked != null) games.all.firstOrNull { it.number == asked } else games.all.singleOrNull()
    }

    private inline fun answerOf(answer: JsonObject, ok: (JsonElement) -> JsonObject): JsonObject {
        answer["error"]?.let { return failed(it.jsonPrimitive.content) }
        return ok(answer["result"] ?: JsonNull)
    }

    private fun pretty(element: JsonElement) = prettyJson.encodeToString(JsonElement.serializer(), element)

    /**
     * What a batch came to, then the observation it ended on, so no second
     * call is needed to see where things stand. Packs are left out of it;
     * observe shows them.
     */
    private fun said(outcome: Playing.Outcome) =
        text(outcome.done + (outcome.observation?.let { "\n\n" + pretty(briefly(it)) } ?: ""))

    private fun text(said: String) = buildJsonObject {
        putJsonArray("content") {
            addJsonObject {
                put("type", "text")
                put("text", said)
            }
        }
    }

    private fun image(base64: String) = buildJsonObject {
        putJsonArray("content") {
            addJsonObject {
                put("type", "image")
                put("data", base64)
                put("mimeType", "image/png")
            }
        }
    }

    private fun failed(why: String) = buildJsonObject {
        putJsonArray("content") {
            addJsonObject {
                put("type", "text")
                put("text", why)
            }
        }
        put("isError", true)
    }

    companion object {
        private const val NO_GAMES =
            "No game is connected. In the game, open the Debug menu and switch \"Agent\" on; it connects within a few seconds."

        private const val PORT_TAKEN =
            "Another agent server holds the port, so games reach it and not this one. Close the session it belongs to; " +
                "this server takes the port as soon as it is free, and the game reconnects on its own."

        /** The longest one wait may be, so that an agent cannot hand a game a day of real time by mistake. */
        private const val MOST_A_WAIT = 60_000L

        private const val FIGHT_ROUNDS = 10

        private val prettyJson = kotlinx.serialization.json.Json { prettyPrint = true }

        const val INSTRUCTIONS =
            "Plays Eye of the Beholder or Eye of the Beholder II, the recreation, through a game that has connected to this server; " +
                "list_games says which of the two each one is, or that it is still at the start screen: there observe names " +
                "the two games and act choose picks one by its name, and the game then connects again under that name. " +
                "The game stands still between your actions while you act; it runs only when you call wait. " +
                "Look with observe (what the party can see and know, in words) and frame (the screen as a 320x200 picture). " +
                "Act with act. Many actions take a moment in the game: after a step, wait about 250 ms before the next one; " +
                "an act that cannot be done yet says why. Call release to let the game run on its own again. " +
                "diagnostics, inspect and setup are QA mode: they answer only once the person at the game has " +
                "switched QA on, and otherwise you play knowing only what the party know."

        private fun gameArgument() = buildJsonObject {
            put("type", "integer")
            put("description", "Which game, by the number list_games gives it. Not needed when only one is connected.")
        }

        private fun tool(name: String, description: String, properties: JsonObject = JsonObject(emptyMap()), required: List<String> = emptyList()) =
            buildJsonObject {
                put("name", name)
                put("description", description)
                putJsonObject("inputSchema") {
                    put("type", "object")
                    putJsonObject("properties") {
                        properties.forEach { (key, value) -> put(key, value) }
                        put("game", gameArgument())
                    }
                    if (required.isNotEmpty()) putJsonArray("required") { required.forEach { add(it) } }
                }
            }

        val LIST: JsonArray = buildJsonArray {
            add(
                buildJsonObject {
                    put("name", "list_games")
                    put("description", "The games connected to this server, by number and name.")
                    putJsonObject("inputSchema") {
                        put("type", "object")
                        putJsonObject("properties") {}
                    }
                },
            )
            add(
                tool(
                    "observe",
                    "What the party can see and know right now, as JSON: the squares in sight as they look (faces near/left/right/far, " +
                        "what is on the floor, monsters by the picture they are drawn with and which way they face, items as the party know them), " +
                        "the party (hit points, food, conditions, what each hand holds, ready spells), what is on the pointer, the messages, " +
                        "any open menu and the open spellbook. Squares are counted 'ahead' from the party (0 is their own) and 'across' (negative left); " +
                        "a monster at the party's shoulder (ahead 0, across ±1) is told though the frame does not draw it. " +
                        "With brief, each champion's pack and what they wear are left out.",
                    properties = buildJsonObject {
                        putJsonObject("brief") {
                            put("type", "boolean")
                            put("description", "Leave out packs and what is worn. False if not said.")
                        }
                    },
                ),
            )
            add(
                tool(
                    "cast",
                    "A spell cast from a champion's book or holy symbol by its name, as a player would: the hand holding it is used, " +
                        "the pages are turned until the spell is found, and its line is clicked; with on, the champion the spell is " +
                        "laid on is picked too. Waits out a swing or a step before starting. Says what the messages said, then the " +
                        "observation it ended on (packs left out).",
                    properties = buildJsonObject {
                        putJsonObject("champion") {
                            put("type", "integer")
                            put("description", "Who casts, 0-5.")
                        }
                        putJsonObject("spell") {
                            put("type", "string")
                            put(
                                "description",
                                "The spell's name as the book lists it, e.g. \"Fireball\", \"Cure Serious\", " +
                                    "\"M's Acid Arrow\".",
                            )
                        }
                        putJsonObject("on") {
                            put("type", "integer")
                            put("description", "For a spell laid on a champion (a cure, Aid): who, 0-5.")
                        }
                    },
                    required = listOf("champion", "spell"),
                ),
            )
            add(
                tool(
                    "drink",
                    "A potion drunk from a pack as a player does it: taken onto the pointer, put into the drinker's empty hand " +
                        "(else the off hand, whose item waits on the pointer), used, and what that hand held put back. Each step " +
                        "is checked by what is seen after it; one that did not happen puts the potion back into the pack and " +
                        "says where everything ended up. The pointer must be empty and no menu, dialogue or book open. Says what " +
                        "the messages said, then the observation it ended on (packs left out).",
                    properties = buildJsonObject {
                        putJsonObject("champion") {
                            put("type", "integer")
                            put("description", "Who drinks, 0-5.")
                        }
                        putJsonObject("item") {
                            put("type", "string")
                            put("description", "The potion as observe names it in the pack, e.g. \"Potion of Healing\".")
                        }
                        putJsonObject("from") {
                            put("type", "integer")
                            put("description", "Whose pack it is in, 0-5; the drinker's own when left out.")
                        }
                    },
                    required = listOf("champion", "item"),
                ),
            )
            add(tool("frame", "The screen as it was last drawn, as a 320x200 PNG."))
            add(
                tool(
                    "act",
                    "Do what a player does. action is an object with a \"type\" and its fields: " +
                        "{type: step, way: FORWARD|BACK|LEFT|RIGHT}, {type: turn, toThe: LEFT|RIGHT}, {type: front_rank_strikes}, " +
                        "{type: use_hand, champion: 0-5, hand: 0|1} (swing, read, drink, eat, open the book), " +
                        "{type: take_hand, champion, hand} (swap what the hand holds with what is on the pointer), " +
                        "{type: put_in_pack, champion} (what is on the pointer into the first empty pocket), " +
                        "{type: take_from_pack, champion, item} (the first thing in the pack by the name observe gives it, onto the pointer, swapped with what was there), " +
                        "{type: wear, champion} (what is on the pointer put on, where the body takes it — armour, helmet, bracers, amulet, boots, a ring; what was worn there comes onto the pointer), " +
                        "{type: take_off, champion, item} (what is worn, by the name observe gives it under worn, onto the pointer), " +
                        "{type: swap, champion: N, with: M} (the two change places in the party, as two clicks on their names do), " +
                        "{type: reach, ahead: 0|1, side: LEFT|RIGHT} (pick up from, or put down on, the floor between the party's square and the one ahead; " +
                        "an item 'lying' far_left/far_right at ahead 0 or near_left/near_right at ahead 1 is reachable), " +
                        "{type: throw, side: LEFT|RIGHT} (what is on the pointer), " +
                        "{type: touch_wall} (work what is on the wall ahead — button, lever, niche, keyhole, mouth — with the pointer or an empty hand), " +
                        "{type: camp}, " +
                        "{type: choose, label} (a line of the open menu by its words — a spell in a memorize list by its name, a champion asked for by theirs, a game on the start screen by its title), " +
                        "{type: answer, button: 0..} (a dialogue button), " +
                        "{type: cast_on, champion}, {type: book_tab, page: 0-5}, {type: book_line, line: 0-5} (casts it), " +
                        "{type: book_scroll, down: true|false} (the other half of the page, when the book says canScroll), {type: book_abort}, " +
                        "{type: type, text} (types it where a save is being named), " +
                        "{type: press, key: ACCEPT|RUBOUT|ABANDON, times} (return, backspace, escape; times is holding it down), " +
                        "{type: click, x, y} and {type: use, x, y} (left and right click anywhere on the 320x200 screen). " +
                        "Answers done, or refused with the reason.",
                    properties = buildJsonObject {
                        putJsonObject("action") {
                            put("type", "object")
                            put("description", "The action, as described above.")
                        }
                    },
                    required = listOf("action"),
                ),
            )
            add(
                tool(
                    "wait",
                    "Let the game run for ms milliseconds of its own time, up to a minute. Nothing happens between your calls otherwise.",
                    properties = buildJsonObject {
                        putJsonObject("ms") {
                            put("type", "integer")
                            put("description", "How long, in milliseconds.")
                        }
                    },
                    required = listOf("ms"),
                ),
            )
            add(tool("release", "Stop driving the game: it runs in real time on its own again until you act or wait."))
            add(
                tool(
                    "walk",
                    "Several moves as one call, each done and waited for as act and wait would; a step forward waits first for a " +
                        "half-open door ahead to finish moving. Stops early when a move is refused or goes " +
                        "nowhere (a step forward then says what stands ahead), before a step forward onto a square with a " +
                        "picture on its floor (a plate, a pit, a drain; things lying there do not stop it, nor a picture named " +
                        "in over), when the party change level, " +
                        "a monster comes within two squares (not one whose look is named in past), a dialogue or menu comes up, " +
                        "or someone is struck or badly hurt; says " +
                        "what was seen lying about on the way, then the observation it ended on. " +
                        "moves: forward, back, strafe_left, strafe_right, left, right (the last two turn).",
                    properties = buildJsonObject {
                        putJsonObject("moves") {
                            put("type", "array")
                            putJsonObject("items") { put("type", "string") }
                        }
                        putJsonObject("over") {
                            put("type", "array")
                            putJsonObject("items") { put("type", "string") }
                            put(
                                "description",
                                "Floor pictures as observe names them (\"picture 8\") that you have seen to be harmless " +
                                    "on this level, such as a cut web; the walk steps onto these without stopping. " +
                                    "A number means another picture on another level.",
                            )
                        }
                        putJsonObject("past") {
                            put("type", "array")
                            putJsonObject("items") { put("type", "string") }
                            put(
                                "description",
                                "Monster looks as observe names them (\"dwarf\", any case) that you have met and found friendly; " +
                                    "the walk does not stop for these coming near. Anything else within two squares still stops it, " +
                                    "and so does a blow.",
                            )
                        }
                    },
                    required = listOf("moves"),
                ),
            )
            add(
                tool(
                    "fight",
                    "The front rank strikes at what stands in front, and while anything is in line ahead the back rank fires " +
                        "every ready bow, sling or dart in hand (never a dagger), round after round, until nothing does, someone is badly hurt, " +
                        "a front-rank champion is held, a dialogue comes up or the rounds are up; says what each hand showed after each swing (a number is a hit) " +
                        "and names once a hand that held something and did not go, such as a weapon that is thrown or shot, " +
                        "then the observation it ended on. Each round strikes, steps aside while the hands recover, and steps back in; " +
                        "it stops if neither side is open, unless stand is set.",
                    properties = buildJsonObject {
                        putJsonObject("rounds") {
                            put("type", "integer")
                            put("description", "At most this many, 10 if not said.")
                        }
                        putJsonObject("stand") {
                            put("type", "boolean")
                            put("description", "Stay in front and trade blows instead of stepping aside. False if not said.")
                        }
                        putJsonObject("back_off") {
                            put("type", "boolean")
                            put(
                                "description",
                                "Strike, then step back before the monster swings, and strike again when it follows; for a monster " +
                                    "that must not be stood in front of. Stops when the square behind is closed or has something on " +
                                    "its floor. False if not said.",
                            )
                        }
                    },
                ),
            )
            add(
                tool(
                    "dance",
                    "Fight a caster, breather or gazer in the open, never in its line: strike (the back rank firing its bows, " +
                        "slings and darts with each strike) when it stands in front facing " +
                        "elsewhere, step out of its line when it turns to the party, step beside it on its blind side when it " +
                        "waits on a diagonal. Ends when nothing is in sight on any side, someone is badly hurt, a front-rank " +
                        "champion is held, a dialogue comes up, or ms of game time are up (a minute at most). Says what each " +
                        "strike showed, then the observation it ended on. Needs room: in a corridor there is no square out of line. " +
                        "Never steps through a doorway unless through_doors is set.",
                    properties = buildJsonObject {
                        putJsonObject("ms") { put("type", "integer") }
                        putJsonObject("within") {
                            put("type", "array")
                            putJsonObject("items") { put("type", "string") }
                            put("description", "The only squares a step may land on, as \"x,y\" (the room); any square if not said.")
                        }
                        putJsonObject("through_doors") {
                            put("type", "boolean")
                            put("description", "Allow a step through an open doorway. False if not said.")
                        }
                    },
                ),
            )
            add(
                tool(
                    "wait_until",
                    "Let the game run until condition holds: free (the party can step again), dialogue (one comes up), no_dialogue " +
                        "(it goes). Gives up after ms, a minute at most. Then the observation it ended on.",
                    properties = buildJsonObject {
                        putJsonObject("condition") { put("type", "string") }
                        putJsonObject("ms") { put("type", "integer") }
                    },
                ),
            )
            add(
                tool(
                    "step_when_clear",
                    "One step forward onto a square whose floor comes and goes, such as a pit that opens and shuts: waits until " +
                        "the square ahead is seen bare right after being seen with something on its floor, then steps at once. " +
                        "A square bare for three seconds is stepped onto. Gives up after ms, a minute at most. Says whether the " +
                        "party fell to another level, then the observation it ended on.",
                    properties = buildJsonObject {
                        putJsonObject("ms") { put("type", "integer") }
                    },
                ),
            )
            add(
                tool(
                    "map",
                    "The map drawn so far from what observe has told, north up, as text: squares seen, walls, doors, walls with " +
                        "something on them, and what was lying where when last seen. Kept on disk across sessions.",
                    properties = buildJsonObject {
                        putJsonObject("level") {
                            put("type", "integer")
                            put("description", "Which level; the one the party are on if not said.")
                        }
                    },
                ),
            )
            add(
                tool(
                    "checkpoint",
                    "Save through the camp menu under name, and keep a copy outside the game's six slots so it can be gone back to " +
                        "however many checkpoints there are. A slot already of that name is saved over, then an empty one, then the one named over, " +
                        "then the oldest save (its kept copy can still be restored).",
                    properties = buildJsonObject {
                        putJsonObject("name") { put("type", "string") }
                        putJsonObject("over") { put("type", "string") }
                    },
                    required = listOf("name"),
                ),
            )
            add(
                tool(
                    "restore",
                    "Go back to a checkpoint by name, putting its kept copy back into a slot first if the slot was saved over " +
                        "(into an empty one, or over the save named over).",
                    properties = buildJsonObject {
                        putJsonObject("name") { put("type", "string") }
                        putJsonObject("over") { put("type", "string") }
                    },
                    required = listOf("name"),
                ),
            )
            add(
                tool(
                    "diagnostics",
                    "QA mode only. What the game noticed about itself: its warnings and errors, and every place it reached " +
                        "something not written yet (a spell with no effect, an item used from a hand that does nothing). " +
                        "Numbered; pass after to get only what came since the last you saw.",
                    properties = buildJsonObject {
                        putJsonObject("after") {
                            put("type", "integer")
                            put("description", "Only the notes numbered higher than this.")
                        }
                    },
                ),
            )
            add(
                tool(
                    "inspect",
                    "QA mode only. The whole world behind the view: every monster on the floor (where, hit points, mode, " +
                        "provoked, held), the party with true names of everything carried, the spells running.",
                ),
            )
            add(
                tool(
                    "setup",
                    "QA mode only. A shortcut to where a check starts. setup is an object with a \"type\": " +
                        "{type: teleport, level, x, y, facing: NORTH|EAST|SOUTH|WEST}, " +
                        "{type: give_spell, champion: 0-5, spell: name, ready: true|false} (onto the page of its level), " +
                        "{type: give_item, name} (a copy of the first item whose true name holds it, onto the pointer), " +
                        "{type: give_scroll, spell: name} (a scroll of any spell, onto the pointer), " +
                        "{type: poison, champion: 0-5}, {type: paralyse, champion: 0-5}, " +
                        "{type: spawn_monster, looksLike, ahead: 1..} (copied from one of that look the level places), " +
                        "{type: bring_low} (the monster in front left on one hit point), " +
                        "{type: global_flag, bit: 0-31} (set as a script would), {type: heal}.",
                    properties = buildJsonObject {
                        putJsonObject("setup") {
                            put("type", "object")
                            put("description", "The shortcut, as described above.")
                        }
                    },
                    required = listOf("setup"),
                ),
            )
        }
    }
}

private const val DEFAULT_PORT = 47110
private const val PROTOCOL = "2025-06-18"
private const val PARSE_ERROR = -32700
private const val METHOD_NOT_FOUND = -32601
