package pl.pelotasplus.eyeofbeholder.features.main_debug

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import pl.pelotasplus.eyeofbeholder.BuildInfo
import pl.pelotasplus.eyeofbeholder.agent.AgentLink
import pl.pelotasplus.eyeofbeholder.data.model.Debugging

/**
 * Always-on-top entry point to the resource debug screens.
 *
 * Deliberately not a DropdownMenu: in the Wasm build a Popup's items never
 * received clicks, so the panel is drawn inline in the same composition.
 */
@Composable
fun DebugMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onPickALevel: () -> Unit,
    onBrowseCps: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (!expanded) {
            Button(
                onClick = { onExpandedChange(true) },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
                Text("Debug")
            }
        }

        if (expanded) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            onExpandedChange(false)
                            true
                        } else {
                            false
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) },
                    ),
            ) {
                DebugMenuPanel(
                    onPickALevel = onPickALevel,
                    onBrowseCps = onBrowseCps,
                    onMainMenu = onMainMenu,
                    onDismiss = { onExpandedChange(false) },
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

@Composable
private fun DebugMenuPanel(
    onPickALevel: () -> Unit,
    onBrowseCps: () -> Unit,
    onMainMenu: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    debugging: Debugging = koinInject(),
    agentLink: AgentLink = koinInject(),
) {
    val agentAllowed by agentLink.allowed.collectAsState()
    val agentConnected by agentLink.connected.collectAsState()
    val agentQa by agentLink.qa.collectAsState()
    val wallsArePassable by debugging.wallsArePassable.collectAsState()
    val monstersMayWalk by debugging.monstersMayWalk.collectAsState()
    val everythingIdentified by debugging.everythingIdentified.collectAsState()
    val showingMap by debugging.showingMap.collectAsState()
    val whereTheyStand by debugging.whereTheyStand.collectAsState()

    Column(
        modifier = modifier
            .padding(8.dp)
            .width(180.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Close")
        }


        Button(
            onClick = { debugging.passWalls(!wallsArePassable) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (wallsArePassable) "Walls: pass" else "Walls: solid")
        }

        Button(
            onClick = { debugging.letMonstersWalk(!monstersMayWalk) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (monstersMayWalk) "Monsters: hunt" else "Monsters: rooted")
        }

        Button(
            onClick = { debugging.showMap(!showingMap) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (showingMap) "Map: on" else "Map: off")
        }

        Button(
            onClick = { debugging.identifyEverything(!everythingIdentified) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (everythingIdentified) "Names: all identified" else "Names: must identify",
                textAlign = TextAlign.Center,
            )
        }

        Button(
            onClick = { agentLink.allow(!agentAllowed) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = when {
                    !agentAllowed -> "Agent: off"
                    agentConnected -> "Agent: connected"
                    else -> "Agent: waiting"
                },
                textAlign = TextAlign.Center,
            )
        }

        if (agentAllowed) {
            Button(
                onClick = { agentLink.allowQa(!agentQa) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (agentQa) "Agent knows: everything (QA)" else "Agent knows: what the party know",
                    textAlign = TextAlign.Center,
                )
            }
        }


        Button(
            onClick = {
                onDismiss()
                onPickALevel()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Levels")
        }

        Button(
            onClick = {
                onDismiss()
                onBrowseCps()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("CPS Debug")
        }

        // kept apart from the switches, since a stray click here ends the game
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                onDismiss()
                onMainMenu()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Main menu")
        }

        whereTheyStand?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Which build this is. The point of it is the deployed page: a tab
        // that has been open for a while looks exactly like one loaded a
        // minute ago, and this is the only thing that tells them apart.
        Text(
            text = "${BuildInfo.COMMIT} · ${BuildInfo.COMMITTED_AT}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
