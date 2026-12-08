package pl.pelotasplus.eyeofbeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.koin.compose.koinInject
import pl.pelotasplus.eyeofbeholder.data.model.Debugging
import pl.pelotasplus.eyeofbeholder.di.GameChoice
import pl.pelotasplus.eyeofbeholder.features.start.StartScreen
import pl.pelotasplus.eyeofbeholder.data.model.WatchWhetherAnybodyIsLooking
import pl.pelotasplus.eyeofbeholder.features.cps_debug.CpsDebugScreen
import pl.pelotasplus.eyeofbeholder.features.levels_debug.LevelsDebugScreen
import pl.pelotasplus.eyeofbeholder.features.main_debug.DebugMenu
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugScreen
import pl.pelotasplus.eyeofbeholder.navigation.Route

@Composable
fun App() = CompositionLocalProvider(LocalPlayFieldFocus provides remember { PlayFieldFocus() }) {
    MaterialTheme {
        // Held outside the composition because the view reads it as well, to
        // decide whether to write where the party are standing over its corner.
        val debugging: Debugging = koinInject()
        val debugMenuExpanded by debugging.menuIsOpen.collectAsState()
        val pickingALevel by debugging.pickingALevel.collectAsState()
        val browsingCps by debugging.browsingCps.collectAsState()
        val playFieldFocus = LocalPlayFieldFocus.current

        // the menu's buttons take the focus and closing them does not give it
        // back, so the screen underneath would stay deaf to the keyboard
        LaunchedEffect(debugMenuExpanded, pickingALevel, browsingCps) {
            if (!debugMenuExpanded && !pickingALevel && !browsingCps) playFieldFocus.takeBack()
        }

        // Whether anybody is looking, told to the one place the clocks can
        // read it — see TheGameIsWatched. Each platform answers it its own
        // way, so the asking is theirs.
        WatchWhetherAnybodyIsLooking(koinInject())

        val gameChoice: GameChoice = koinInject()
        val game = gameChoice.chosen.collectAsState().value

        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
        ) {
            if (game == null) {
                StartScreen(onChoose = gameChoice::choose)
            } else {
                key(game) {
                    GameScope(game) {
                        TheGame(
                            debugging = debugging,
                            onMainMenu = {
                                debugging.leaveTheGame()
                                gameChoice.leave()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TheGame(debugging: Debugging, onMainMenu: () -> Unit) {
    val debugMenuExpanded by debugging.menuIsOpen.collectAsState()
    val pickingALevel by debugging.pickingALevel.collectAsState()
    val browsingCps by debugging.browsingCps.collectAsState()

    NavHost(
        navController = rememberNavController(),
        startDestination = Route.ViewConeDebug(),
    ) {
        composable<Route.ViewConeDebug> { entry ->
            val route = entry.toRoute<Route.ViewConeDebug>()
            ViewConeDebugScreen(
                level = route.level,
                startX = route.startX,
                startY = route.startY,
                startDirection = route.startFacing,
            )
        }
    }

    if (pickingALevel) {
        LevelsDebugScreen(
            onLevelSelected = { level, entryPoint ->
                debugging.pickALevel(false)
                debugging.jumpTo(level, entryPoint)
            },
            onDismiss = { debugging.pickALevel(false) },
        )
    }

    if (browsingCps) {
        CpsDebugScreen(
            onDismiss = { debugging.browseCps(false) },
        )
    }

    DebugMenu(
        expanded = debugMenuExpanded,
        onExpandedChange = { debugging.openMenu(it) },
        onPickALevel = { debugging.pickALevel(true) },
        onBrowseCps = { debugging.browseCps(true) },
        onMainMenu = onMainMenu,
    )
}
