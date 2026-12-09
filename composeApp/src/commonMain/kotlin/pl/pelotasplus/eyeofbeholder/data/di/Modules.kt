package pl.pelotasplus.eyeofbeholder.data.di

import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.dsl.module
import pl.pelotasplus.eyeofbeholder.data.model.Debugging
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.di.GameChoice
import pl.pelotasplus.eyeofbeholder.data.model.TheGameIsWatched
import pl.pelotasplus.eyeofbeholder.agent.AgentLink
import pl.pelotasplus.eyeofbeholder.agent.AgentTime
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.CreditsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.CreditsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepository
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepository
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepository
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepository
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepository
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepository
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepository
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepository
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepository
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepository
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepository
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepository
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepository
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepository
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepository
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl

/**
 * What lives as long as the app does, whichever game is being played. The
 * repositories are in [gameDataModule], built again for each game.
 */
val sharedDataModule = module {
    // The Debug menu sets these and the play field reads them, so there has to
    // be one of it.
    single { Debugging() }

    // The screen sets this and the clocks read it, so likewise one.
    single { TheGameIsWatched() }
    single { AgentTime() }
    single { AgentLink(get()) }
    single { GameChoice(getKoin(), get()) }
}

/** Everything that reads [game]'s files, loaded while that game is chosen. */
@OptIn(ExperimentalResourceApi::class)
fun gameDataModule(game: GameTitle) = module {
    single { game }

    // One per game: it reads the game's file list once and keeps it.
    single<ResourceRepository> {
        ResourceRepositoryImpl(game)
    }
    factory<PalRepository> {
        PalRepositoryImpl(get())
    }
    factory<DialogueTextRepository> {
        DialogueTextRepositoryImpl(get())
    }
    factory<FontRepository> {
        FontRepositoryImpl(get())
    }
    factory<CreditsRepository> {
        CreditsRepositoryImpl(get())
    }
    factory<OriginalSaveRepository> {
        OriginalSaveRepositoryImpl(get())
    }
    factory<SavedGameRepository> {
        SavedGameRepositoryImpl(get(), game)
    }

    factory<CpsRepository> {
        CpsRepositoryImpl(get())
    }
    factory<ItemsRepository> {
        ItemsRepositoryImpl(get(), game)
    }
    factory<ItemTypesRepository> {
        ItemTypesRepositoryImpl(get(), game)
    }
    factory<DecRepository> {
        DecRepositoryImpl(get())
    }
    factory<DcrRepository> {
        DcrRepositoryImpl(get())
    }
    factory<InfRepository> {
        InfRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), game)
    }
    factory<MazRepository> {
        MazRepositoryImpl(get())
    }
    factory<VcnRepository> {
        VcnRepositoryImpl(get())
    }
    factory<VmpRepository> {
        VmpRepositoryImpl(get())
    }
    factory<ViewConeRepository> {
        ViewConeRepositoryImpl(get(), get(), get(), game.itemShapes, game.monsterRules)
    }

    // One of these, not one per caller: what it holds is a cache of clips that
    // the same level asks for over and over.
    single<SoundRepository> {
        SoundRepositoryImpl(get())
    }
}
