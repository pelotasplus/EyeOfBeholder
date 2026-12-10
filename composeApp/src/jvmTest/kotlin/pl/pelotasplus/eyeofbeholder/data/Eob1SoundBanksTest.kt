package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.SoundBank
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * That the first game's clips answer what it asks for. It has one bank for
 * the whole dungeon, so every level must name that one.
 */
@Category(NeedsGameData::class)
class Eob1SoundBanksTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val sounds = SoundRepositoryImpl(resources)

    private val infRepository = InfRepositoryImpl(
        resourceRepository = resources,
        mazRepository = MazRepositoryImpl(resources),
        vmpRepository = VmpRepositoryImpl(resources),
        vcnRepository = VcnRepositoryImpl(resources),
        palRepository = PalRepositoryImpl(resources),
        cpsRepository = CpsRepositoryImpl(resources),
        decRepository = DecRepositoryImpl(resources),
        game = GameTitle.EOB1,
    )

    /**
     * The effects code plays on any level of the first game: a door sliding
     * and landing, its button, eating and drinking, a missile loosed and
     * landing, a bowstring, being hurt, something put down, a level gained, a
     * wall bumped, a swing, a bursting, a warning, undead turned, being pushed
     * back, a mind blast and everyone wounded.
     */
    private val playedAnywhere = listOf(
        3, 4, 5, 6, 9, 10, 11, 18, 21, 22, 23, 26, 29, 32, 35,
        79, 95, 98, 103, 108,
    ).map(::TrackIndex)

    /**
     * One kind's footsteps are track 59, which the bank leaves silent: that
     * kind walks without a sound rather than missing one.
     */
    private val silentInTheBank = setOf(TrackIndex(59))

    @Test
    fun `every level plays the one bank`() = runBlocking {
        assertEquals(setOf(SoundBank("ADLIB")), levelBanks())
    }

    @Test
    fun `the bank answers the effects any level can call for`() = runBlocking {
        val missing = playedAnywhere.filter { sounds.clip(SoundBank("ADLIB"), it).getOrThrow() == null }

        assertEquals(emptyList(), missing)
    }

    @Test
    fun `every monster is heard attacking and walking`() = runBlocking {
        val played = Eob1MonsterKinds.all
            .flatMap { listOf(it.sound1, it.sound2) }
            .filter { it > 0 }
            .map(::TrackIndex)
            .toSet() - silentInTheBank

        val missing = played.filter { sounds.clip(SoundBank("ADLIB"), it).getOrThrow() == null }

        assertEquals(emptyList(), missing)
        silentInTheBank.forEach { assertNull(sounds.clip(SoundBank("ADLIB"), it).getOrThrow(), "track $it") }
    }

    @Test
    fun `every spell of the first game is heard`() = runBlocking {
        val spells = (1..52).mapNotNull { SpellList.EOB1.of(it) }
        val missing = spells.filter { spell ->
            SpellList.EOB1.heardAs(spell)?.let { sounds.clip(SoundBank("ADLIB"), it).getOrThrow() == null } ?: false
        }

        assertEquals(emptyList(), missing)
    }

    private suspend fun levelBanks(): Set<SoundBank> =
        (1..12).flatMap { level ->
            infRepository.loadInf("LEVEL$level.INF").getOrThrow().subLevels.map { SoundBank(it.sound) }
        }.toSet()
}
