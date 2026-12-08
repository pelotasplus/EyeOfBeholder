package pl.pelotasplus.eyeofbeholder.di

import org.koin.core.module.Module
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle

/** What each platform has to supply that no shared code can: where saves live. */
expect fun platformModule(): Module

/** The game the launch named, which skips the start screen; null when it named none. */
expect fun gameAskedForAtLaunch(): GameTitle?
