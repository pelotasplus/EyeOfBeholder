package pl.pelotasplus.eyeofbeholder.features.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle

@Composable
fun StartScreen(onChoose: (GameTitle) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GameTitle.entries.forEach { game ->
            Button(onClick = { onChoose(game) }, modifier = Modifier.width(280.dp)) {
                Text(game.title)
            }
        }
    }
}
