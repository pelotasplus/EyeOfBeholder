package pl.pelotasplus.eyeofbeholder.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import pl.pelotasplus.eyeofbeholder.data.di.sharedDataModule
import pl.pelotasplus.eyeofbeholder.features.cps_debug.di.sharedFeaturesCpsDebugModule
import pl.pelotasplus.eyeofbeholder.features.levels_debug.di.sharedFeaturesLevelsDebugModule
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.di.sharedFeaturesViewConeDebugModule

fun initKoin(config: KoinAppDeclaration? = null) {
    val app = startKoin {
        config?.invoke(this)
        modules(
            platformModule(),
            sharedDataModule,
            sharedFeaturesCpsDebugModule,
            sharedFeaturesLevelsDebugModule,
            sharedFeaturesViewConeDebugModule,
        )
    }
    // Made now rather than when the start screen is drawn, so an agent
    // calling at launch is offered the games.
    val choice = app.koin.get<GameChoice>()
    gameAskedForAtLaunch()?.let(choice::choose)
}
