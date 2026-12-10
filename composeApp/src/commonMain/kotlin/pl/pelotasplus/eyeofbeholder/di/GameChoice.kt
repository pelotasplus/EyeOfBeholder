package pl.pelotasplus.eyeofbeholder.di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.Koin
import org.koin.core.module.Module
import pl.pelotasplus.eyeofbeholder.agent.AgentLink
import pl.pelotasplus.eyeofbeholder.data.di.gameDataModule
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle

/**
 * Which game is being played, and the repositories built for it.
 *
 * Choosing a game throws away everything built for the one before — a
 * repository holds onto the files of the game it was made for — and loads
 * what reads the new one's. Nothing chosen yet is the start screen.
 */
class GameChoice(private val koin: Koin, private val agentLink: AgentLink) {

    private val _chosen = MutableStateFlow<GameTitle?>(null)
    val chosen: StateFlow<GameTitle?> = _chosen.asStateFlow()

    private var loaded: Module? = null

    init {
        agentLink.offerGames(::choose)
    }

    fun choose(game: GameTitle) {
        loaded?.let { koin.unloadModules(listOf(it)) }
        loaded = gameDataModule(game).also { koin.loadModules(listOf(it)) }
        agentLink.playing(game)
        _chosen.value = game
    }

    /** Back to the start screen, with nothing built for either game. */
    fun leave() {
        loaded?.let { koin.unloadModules(listOf(it)) }
        loaded = null
        agentLink.playing(null)
        _chosen.value = null
    }
}
