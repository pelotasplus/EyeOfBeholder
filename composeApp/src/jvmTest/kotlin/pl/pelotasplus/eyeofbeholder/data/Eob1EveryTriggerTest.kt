package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptQuestion
import pl.pelotasplus.eyeofbeholder.data.model.ScriptStage
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every trigger on every floor of the first game, set off by every event it
 * answers, with the party standing on it facing each way in turn, since some
 * scripts act only on a party facing one way: none may throw, and none may
 * reach anything not written yet.
 *
 * The one set piece left, the finale on the twelfth floor, plays when a
 * monster stands on the spiked square (28,17) as the party step onto (28,16);
 * the floors here hold no monsters, so it is not reached.
 *
 * What it cannot see: branches behind a carried item (every portal wants a
 * stone gem in the hand), behind flags no trigger sets on its own, and behind
 * any answer but the first, which every question here is given.
 */
@Category(NeedsGameData::class)
class Eob1EveryTriggerTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val party = runBlocking {
        eob1StartingParty(ItemsRepositoryImpl(resources).loadItems().getOrThrow().items, types)
    }
    private val infs = InfRepositoryImpl(
        resources,
        MazRepositoryImpl(resources),
        VmpRepositoryImpl(resources),
        VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources),
        CpsRepositoryImpl(resources),
        DecRepositoryImpl(resources),
        game = game,
    )

    @Test
    fun `every trigger runs, facing every way, and reaches nothing unwritten`() = runBlocking {
        val gaps = mutableSetOf<String>()
        var where = ""
        val stage = object : ScriptStage by ScriptStage.silent() {
            override fun notImplemented(what: String) {
                gaps += "$where: $what"
            }

            override suspend fun ask(question: ScriptQuestion) = DialogAnswer.forButton(0)
        }

        var ran = 0
        for (level in 1..LEVELS) {
            val inf = infs.loadInf("LEVEL$level.INF").getOrThrow()
            val runner = LevelScriptRunner(script = inf.script, level = level, itemTypes = types, game = game)
            for (trigger in inf.triggers) {
                for (event in ScriptEvent.entries.filter { trigger.flags.reactsTo(it) }) {
                    for (facing in Direction.entries) {
                        val world = GameState(
                            party = PartyState(trigger.location, facing),
                            champions = party.champions,
                            items = party.items,
                        ).arrivingAt(level, places = emptyList(), maz = inf.subLevels.first().maz)
                        where = "level $level ${trigger.location} facing $facing on $event"
                        runCatching {
                            runner.onEvent(listOf(trigger), event, world, stage, at = trigger.location)
                        }.onFailure { throw AssertionError(where, it) }
                        ran++
                    }
                }
            }
        }

        assertTrue(ran > 0)
        assertEquals(emptyList(), gaps.sorted())
    }

    private companion object {
        const val LEVELS = 12
    }
}
