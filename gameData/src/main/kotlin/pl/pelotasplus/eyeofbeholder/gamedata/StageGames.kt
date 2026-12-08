package pl.pelotasplus.eyeofbeholder.gamedata

import java.io.File
import kotlin.system.exitProcess

/**
 * Puts each game's data where the app reads it: `<files>/eob1/` and
 * `<files>/eob2/`, each with a `manifest.txt` naming what is there.
 *
 * The data is never in the repository; this is how a checkout gets it from a
 * copy of the games its owner already has.
 */
fun main(args: Array<String>) {
    val staging = stagingFrom(args.toList())
    if (staging == null || (staging.firstGame == null && staging.secondGame == null)) {
        System.err.println(USAGE)
        exitProcess(2)
    }

    staging.firstGame?.let {
        val staged = stageFirstGame(it, staging.files)
        println("Eye of the Beholder: $staged files from $it into ${File(staging.files, FIRST_GAME)}")
    } ?: println("Eye of the Beholder: skipped")
    staging.secondGame?.let {
        val staged = stageSecondGame(it, staging.files)
        println("Eye of the Beholder II: $staged files from $it into ${File(staging.files, SECOND_GAME)}")
    } ?: println("Eye of the Beholder II: skipped")
}

/** Where each game is read from, null for one not staged, and where they go. */
internal data class Staging(val firstGame: File?, val secondGame: File?, val files: File)

/**
 * What the arguments ask for, or null when they cannot be read. Each one left
 * out is its default; a game's default folder that is not there is skipped,
 * while one named outright has to be.
 */
internal fun stagingFrom(args: List<String>, isThere: (File) -> Boolean = File::isDirectory): Staging? {
    if (args.size > DEFAULTS.size) return null

    fun game(index: Int): File? {
        val given = args.getOrNull(index)
        if (given == SKIP) return null
        val folder = File(given ?: DEFAULTS[index])
        return when {
            isThere(folder) -> folder
            given == null -> null
            else -> throw IllegalArgumentException("$folder is not a directory")
        }
    }

    return Staging(game(0), game(1), File(args.getOrNull(2) ?: DEFAULTS[2]))
}

/** Copies the second game's files, which it ships loose, and returns how many. */
fun stageSecondGame(game: File, files: File): Int {
    require(game.isDirectory) { "$game is not a directory" }
    val into = File(files, SECOND_GAME).apply { mkdirs() }

    val names = game.listFiles()!!
        .filter { it.isFile && isDosName(it.name) && !isPlayersOwnSave(it.name) }
        .map { source ->
            source.copyTo(File(into, source.name), overwrite = true)
            source.name
        }

    writeManifest(into, names)
    return names.size
}

/**
 * Unpacks the first game's archives, and copies the few files it ships loose,
 * and returns how many.
 */
fun stageFirstGame(game: File, files: File): Int {
    require(game.isDirectory) { "$game is not a directory" }
    val into = File(files, FIRST_GAME).apply { mkdirs() }

    val unpacked = mutableMapOf<String, ByteArray>()
    game.listFiles()!!.filter { it.isFile && it.name.endsWith(".PAK") }.sortedBy { it.name }.forEach { pak ->
        unpack(pak.readBytes()).forEach { (name, bytes) ->
            val earlier = unpacked[name]
            check(earlier == null || earlier.contentEquals(bytes)) {
                "$name is packed twice with different contents, the second time in ${pak.name}"
            }
            unpacked[name] = bytes
        }
    }

    val loose = game.listFiles()!!
        .filter { it.isFile && isDosName(it.name) && it.extension !in NOT_DATA && it.name != PLAYERS_FIRST_GAME_SAVE }
        .associate { it.name to it.readBytes() }

    val all = unpacked + loose
    all.forEach { (name, bytes) -> File(into, name).writeBytes(bytes) }
    writeManifest(into, all.keys.toList())
    return all.size
}

/**
 * The members of one archive, by name.
 *
 * An archive opens with a table of `u32 LE offset, NUL-terminated name`
 * pairs, and the first offset is where the table ends. The table closes on an
 * entry with no name whose offset is the end of the last member. One archive
 * closes it badly — an offset past its own end and a name that is no name —
 * so the table also stops at a name that is not a file name or does not fit in
 * the table, and a last member whose end cannot be believed runs to the end of
 * the file.
 */
internal fun unpack(pak: ByteArray): List<Pair<String, ByteArray>> {
    val tableEnd = le32(pak, 0)
    val offsets = mutableListOf<Int>()
    val names = mutableListOf<String>()

    var at = 0
    var endOfLast = pak.size
    while (at + 4 < tableEnd) {
        val offset = le32(pak, at)
        val nameEnd = (at + 4 until tableEnd).firstOrNull { pak[it] == 0.toByte() }
        val name = nameEnd?.let { String(pak, at + 4, it - at - 4, Charsets.ISO_8859_1) }
        if (name == null || !isDosName(name)) {
            if (offset in (offsets.lastOrNull() ?: 0)..pak.size) endOfLast = offset
            break
        }
        offsets += offset
        names += name
        at = nameEnd + 1
    }

    return names.indices.map { i ->
        val end = offsets.getOrNull(i + 1) ?: endOfLast
        names[i] to pak.copyOfRange(offsets[i], end)
    }
}

private fun le32(bytes: ByteArray, at: Int): Int =
    (bytes[at].toInt() and 0xFF) or
        ((bytes[at + 1].toInt() and 0xFF) shl 8) or
        ((bytes[at + 2].toInt() and 0xFF) shl 16) or
        ((bytes[at + 3].toInt() and 0xFF) shl 24)

private fun writeManifest(into: File, names: List<String>) {
    File(into, MANIFEST).writeText(names.sorted().joinToString(separator = "\n", postfix = "\n"))
}

private fun isDosName(name: String) = DOS_NAME.matches(name)

// EOBDATA0.SAV is the party the game ships with; the rest are someone's game
private fun isPlayersOwnSave(name: String) = PLAYERS_SAVE.matches(name)

private val DOS_NAME = Regex("[A-Z0-9_-]{1,8}\\.[A-Z0-9]{1,3}")
private val PLAYERS_SAVE = Regex("EOBDATA[1-9]\\.SAV")

// the first game's archives and programs are not data the app reads
private val NOT_DATA = setOf("PAK", "EXE", "OVL")
private const val PLAYERS_FIRST_GAME_SAVE = "EOBDATA.SAV"

private const val FIRST_GAME = "eob1"
private const val SECOND_GAME = "eob2"
private const val MANIFEST = "manifest.txt"
private const val SKIP = "-"

// relative to the checkout
private val DEFAULTS = listOf("../EOB1", "../EOB2", "composeApp/src/commonMain/composeResources/files")

private val USAGE = """
    usage: ./gradlew :gameData:stage [--args="<EOB1 dir> <EOB2 dir> <files dir>"]

      <EOB1 dir>   the DOS Eye of the Beholder, with EOBDATA1.PAK..EOBDATA6.PAK  (default ${DEFAULTS[0]})
      <EOB2 dir>   the DOS Eye of the Beholder II, its files loose               (default ${DEFAULTS[1]})
      <files dir>  where the app reads them from                                 (default ${DEFAULTS[2]})

    A game whose default folder is not there is skipped; pass - to skip one
    explicitly.
""".trimIndent()
