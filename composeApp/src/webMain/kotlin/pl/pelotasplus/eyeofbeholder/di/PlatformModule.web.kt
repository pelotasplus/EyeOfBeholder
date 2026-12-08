package pl.pelotasplus.eyeofbeholder.di

import kotlinx.browser.window
import org.koin.core.module.Module
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import org.koin.dsl.module
import pl.pelotasplus.eyeofbeholder.data.repository.AudioSink
import pl.pelotasplus.eyeofbeholder.data.repository.LocalStorageSaveStore
import pl.pelotasplus.eyeofbeholder.data.repository.SaveStore
import pl.pelotasplus.eyeofbeholder.data.repository.WebAudioSink

actual fun platformModule(): Module = module {
    single<SaveStore> { LocalStorageSaveStore() }
    single<AudioSink> { WebAudioSink() }
}

// ?game=eob1 or ?game=eob2
actual fun gameAskedForAtLaunch(): GameTitle? =
    window.location.search.removePrefix("?").split("&")
        .map { it.split("=", limit = 2) }
        .firstOrNull { it.size == 2 && it[0] == "game" }
        ?.let { GameTitle.fromName(it[1]) }
