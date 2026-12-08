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
import kotlin.test.assertTrue

/**
 * Every trigger on every floor of the first game, set off by every event it
 * answers, with the party standing on it: none may throw, and whatever is not
 * written yet must say so by name.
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
    fun `every trigger runs, and what is missing says so`() = runBlocking {
        val gaps = mutableSetOf<String>()
        val stage = object : ScriptStage by ScriptStage.silent() {
            override fun notImplemented(what: String) {
                gaps += what
            }

            override suspend fun ask(question: ScriptQuestion) = DialogAnswer.forButton(0)
        }

        var ran = 0
        for (level in 1..LEVELS) {
            val inf = infs.loadInf("LEVEL$level.INF").getOrThrow()
            val runner = LevelScriptRunner(script = inf.script, level = level, itemTypes = types, game = game)
            for (trigger in inf.triggers) {
                for (event in ScriptEvent.entries.filter { trigger.flags.reactsTo(it) }) {
                    val world = GameState(
                        party = PartyState(trigger.location, Direction.NORTH),
                        champions = party.champions,
                        items = party.items,
                    ).arrivingAt(level, places = emptyList(), maz = inf.subLevels.first().maz)
                    runCatching {
                        runner.onEvent(listOf(trigger), event, world, stage, at = trigger.location)
                    }.onFailure { throw AssertionError("level $level ${trigger.location} on $event", it) }
                    ran++
                }
            }
        }

        assertTrue(ran > 0)
        gaps.forEach { assertTrue(it.indexOf(" is not written yet, ") > 0, it) }
        println("What the first game's scripts ask for that is not written yet:")
        gaps.sorted().forEach { println("  - $it") }
    }

    private companion object {
        const val LEVELS = 12
    }
}
