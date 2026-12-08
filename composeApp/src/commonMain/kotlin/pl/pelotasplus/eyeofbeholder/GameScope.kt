package pl.pelotasplus.eyeofbeholder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle

/**
 * Gives [content] view models that last only while [game] is played. A view
 * model holds repositories built for one game's files, so one kept across a
 * switch would go on reading the other game.
 */
@Composable
fun GameScope(game: GameTitle, content: @Composable () -> Unit) {
    val owner = remember(game) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        content()
    }
}
