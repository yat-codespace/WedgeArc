package com.kookyphantom.wedgearc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.data.local.AppPreferencesManager
import com.kookyphantom.wedgearc.data.local.ThemeMode
import com.kookyphantom.wedgearc.ui.onboarding.WelcomeLandingScreen
import com.kookyphantom.wedgearc.ui.routines.RoutinesScreen
import com.kookyphantom.wedgearc.ui.settings.SettingsScreen
import com.kookyphantom.wedgearc.ui.stats.StatsScreen
import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme
import com.kookyphantom.wedgearc.ui.timer.TimerScreen
import com.kookyphantom.wedgearc.ui.timer.TimerViewModel

private object AppSession {
    var hasShownWelcome: Boolean = false
}

private enum class WedgeArcDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TIMER("Timer", Icons.Rounded.Timer, Icons.Outlined.Timer),
    ROUTINES("Routines", Icons.Rounded.Repeat, Icons.Outlined.Repeat),
    STATS("Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsManager = remember { AppPreferencesManager.getInstance(context) }
            val themeMode by prefsManager.themeMode.collectAsStateWithLifecycle()
            var showWelcome by remember { mutableStateOf(!AppSession.hasShownWelcome) }

            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            WedgeArcTheme(darkTheme = useDarkTheme) {
                if (showWelcome) {
                    WelcomeLandingScreen(
                        onGetStarted = {
                            AppSession.hasShownWelcome = true
                            showWelcome = false
                        },
                    )
                } else {
                    WedgeArcApp()
                }
            }
        }
    }
}

@Composable
fun WedgeArcApp(
    timerViewModel: TimerViewModel = viewModel(),
) {
    var selectedDestination by rememberSaveable { mutableStateOf(WedgeArcDestination.TIMER) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                WedgeArcDestination.entries.forEach { destination ->
                    val isSelected = selectedDestination == destination
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedDestination = destination },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) {
                                    destination.selectedIcon
                                } else {
                                    destination.unselectedIcon
                                },
                                contentDescription = destination.label,
                            )
                        },
                        label = { Text(text = destination.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (selectedDestination) {
            WedgeArcDestination.TIMER -> TimerScreen(
                modifier = contentModifier,
                viewModel = timerViewModel,
            )
            WedgeArcDestination.ROUTINES -> RoutinesScreen(
                onStartRoutine = { routine ->
                    timerViewModel.startRoutine(routine)
                    selectedDestination = WedgeArcDestination.TIMER
                },
                modifier = contentModifier,
            )
            WedgeArcDestination.STATS -> StatsScreen(
                modifier = contentModifier,
            )
            WedgeArcDestination.SETTINGS -> SettingsScreen(
                modifier = contentModifier,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WedgeArcNavigationPreview() {
    WedgeArcTheme {
        WedgeArcApp()
    }
}
