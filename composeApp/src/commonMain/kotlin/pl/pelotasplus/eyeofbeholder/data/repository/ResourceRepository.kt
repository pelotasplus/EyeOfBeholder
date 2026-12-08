package pl.pelotasplus.eyeofbeholder.data.repository

import co.touchlab.kermit.Logger
import eyeofbeholder.composeapp.generated.resources.Res
import pl.pelotasplus.eyeofbeholder.data.ByteReader
import pl.pelotasplus.eyeofbeholder.data.LCWHelper
import pl.pelotasplus.eyeofbeholder.data.RleHelper
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Palette

/**
 * Foundation layer for reading raw game asset files.
 *
 * All game data files are bundled as Compose Multiplatform resources and
 * accessed via `Res.readBytes()`. This repository handles:
 * - Raw file I/O ([readResource])
 * - LCW decompression ([decompressResource]) for .CPS, .VCN, .INF files
 * - Asset discovery via [listResources] from the game's `manifest.txt`
 *
 * ## Compressed file header format
 * Files like .CPS and .VCN have a standard header before the LCW data:
 * - sizeFromHeader (u16) — reported file size
 * - compressionType (u16) — compression method identifier
 * - uncompressedSize (u32) — size of decompressed output buffer
 * - paletteSize (u16) — embedded palette size: 0, or 768 when the file carries
 *   its own 256-color VGA palette between the header and the payload
 * - Remaining bytes: LCW-compressed payload
 */
interface ResourceRepository {
    suspend fun readResource(path: String): UByteArray

    suspend fun decompressResource(path: String): DecompressedResource

    suspend fun listResources(extension: String): Result<List<String>>
}

/**
 * @property bytes the LCW-decompressed payload
 * @property palette the file's own palette, or null when it relies on an
 *   external .PAL
 */
data class DecompressedResource(
    val bytes: UByteArray,
    val palette: Palette?,
)

/**
 * Reads [game]'s files. A path names a file as `files/NAME`, whichever game
 * it belongs to; it is read from `files/<folder>/NAME`, where the staging
 * step put it.
 */
class ResourceRepositoryImpl(private val game: GameTitle = GameTitle.EOB2) : ResourceRepository {
    private val TAG = "ResourceRepository"

    private var manifest: List<String>? = null

    override suspend fun readResource(path: String): UByteArray {
        return Res.readBytes(inTheGamesFolder(path)).asUByteArray()
    }

    private fun inTheGamesFolder(path: String): String {
        require(path.startsWith(FILES)) { "$path is not under $FILES" }
        return "$FILES${game.folder}/${path.removePrefix(FILES)}"
    }

    private suspend fun manifest(): List<String> =
        manifest ?: Res.readBytes("$FILES${game.folder}/$MANIFEST").decodeToString()
            .lines()
            .filter { it.isNotBlank() }
            .also { manifest = it }

    override suspend fun decompressResource(path: String): DecompressedResource {
        val bytes = readResource(path)

        // COIN.CPS and KHELBAN2.CPS ship as 0-byte files in EoB2
        check(bytes.size >= HEADER_SIZE) {
            "$path is ${bytes.size} bytes, too short to hold a $HEADER_SIZE byte header"
        }

        val reader = ByteReader(bytes)

        Logger.d(TAG) { "Decompressing $path; On-disk file size ${bytes.size}" }

        val sizeFromHeader = reader.readU16LE()
//        Logger.d(TAG) { "Header file size $sizeFromHeader" }

        val compressionType = reader.readU16LE()
//        Logger.d(TAG) { "Compression Type $compressionType" }
        // 0 = uncompressed, 1 = LZW, 3 = run-length, 4 = LCW. LZW is the one
        // nothing in the game data uses.
        check(compressionType in DECOMPRESSED_BY) {
            "$path uses compression type $compressionType, which nothing here decompresses"
        }

        val uncompressedSize = reader.readU32LE()
//        Logger.d(TAG) { "Uncompressed size $uncompressedSize" }

        // A CPS may carry its own VGA palette between the header and the LCW
        // data, in which case it — not the sublevel .PAL — is the right palette
        // to draw the image with. HEROES.CPS is one such file.
        val paletteSize = reader.readU16LE()
        check(paletteSize == 0 || paletteSize == Palette.BYTE_SIZE) {
            "Unexpected palette size: $paletteSize, expected 0 or ${Palette.BYTE_SIZE}"
        }
//        Logger.d(TAG) { "Palette Size $paletteSize" }

        val palette = if (paletteSize == 0) {
            null
        } else {
            Palette.fromVgaBytes(name = path, bytes = reader.readBytes(paletteSize))
        }

        val compressed = reader.readRemaining()
        val decompressed = UByteArray(uncompressedSize)

        when (compressionType) {
            COMPRESSION_NONE -> compressed.copyInto(
                destination = decompressed,
                endIndex = minOf(compressed.size, decompressed.size),
            )

            COMPRESSION_RLE -> RleHelper.decompress(compressed, decompressed)
            else -> LCWHelper.decompress(compressed, decompressed)
        }

        return DecompressedResource(bytes = decompressed, palette = palette)
    }

    override suspend fun listResources(extension: String): Result<List<String>> {
        return runCatching {
            manifest().filter { it.endsWith(extension, ignoreCase = true) }
                .also { Logger.d(TAG) { "listResources: $extension got $it" } }
        }
    }

    companion object {
        private const val FILES = "files/"
        private const val MANIFEST = "manifest.txt"

        private const val HEADER_SIZE = 10

        private const val COMPRESSION_NONE = 0
        private const val COMPRESSION_RLE = 3
        private const val COMPRESSION_LCW = 4

        private val DECOMPRESSED_BY =
            setOf(COMPRESSION_NONE, COMPRESSION_RLE, COMPRESSION_LCW)
    }
}
