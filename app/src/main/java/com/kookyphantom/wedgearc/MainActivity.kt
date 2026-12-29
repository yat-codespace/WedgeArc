package com.kookyphantom.wedgearc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.data.local.AppPreferencesManager
import com.kookyphantom.wedgearc.data.local.ThemeMode
import com.kookyphantom.wedgearc.ui.i18n.wrapWithLocale
import com.kookyphantom.wedgearc.ui.onboarding.LanguagePickerScreen
import com.kookyphantom.wedgearc.ui.onboarding.LocalTutorialTargets
import com.kookyphantom.wedgearc.ui.onboarding.TutorialOverlay
import com.kookyphantom.wedgearc.ui.onboarding.TutorialTarget
import com.kookyphantom.wedgearc.ui.onboarding.TutorialTargetRegistry
import com.kookyphantom.wedgearc.ui.onboarding.registerTutorialTarget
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
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TIMER(R.string.nav_timer, Icons.Rounded.Timer, Icons.Outlined.Timer),
    ROUTINES(R.string.nav_routines, Icons.Rounded.Repeat, Icons.Outlined.Repeat),
    STATS(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val baseContext = LocalContext.current
            val prefsManager = remember { AppPreferencesManager.getInstance(baseContext) }
            val themeMode by prefsManager.themeMode.collectAsStateWithLifecycle()
            val languageCode by prefsManager.languageCode.collectAsStateWithLifecycle()
            val hasSelectedLanguage by prefsManager.hasSelectedLanguage.collectAsStateWithLifecycle()

            var showWelcome by remember { mutableStateOf(!AppSession.hasShownWelcome) }
            var showLanguagePicker by remember { mutableStateOf(false) }

            val localizedContext = remember(baseContext, languageCode) {
                baseContext.wrapWithLocale(languageCode)
            }

            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
            ) {
                WedgeArcTheme(darkTheme = useDarkTheme) {
                    when {
                        showWelcome -> {
                            WelcomeLandingScreen(
                                onGetStarted = {
                                    AppSession.hasShownWelcome = true
                                    showWelcome = false
                                    showLanguagePicker = !hasSelectedLanguage
                                },
                            )
                        }
                        showLanguagePicker -> {
                            LanguagePickerScreen(
                                selectedCode = languageCode,
                                onSelectLanguage = { prefsManager.setLanguage(it) },
                                onContinue = {
                                    prefsManager.markLanguageSelected()
                                    showLanguagePicker = false
                                },
                            )
                        }
                        else -> {
                            WedgeArcApp(
                                onViewWelcome = {
                                    AppSession.hasShownWelcome = false
                                    showWelcome = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WedgeArcApp(
    timerViewModel: TimerViewModel = viewModel(),
    onViewWelcome: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefsManager = remember { AppPreferencesManager.getInstance(context) }
    val dontShowTutorialAgain by prefsManager.dontShowTutorialAgain.collectAsStateWithLifecycle()
    val replayRequested by prefsManager.tutorialReplayRequested.collectAsStateWithLifecycle()

    var selectedDestination by rememberSaveable { mutableStateOf(WedgeArcDestination.TIMER) }
    var showTutorial by rememberSaveable { mutableStateOf(!dontShowTutorialAgain) }
    val tutorialTargets = remember { TutorialTargetRegistry() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(replayRequested) {
        if (replayRequested) {
            selectedDestination = WedgeArcDestination.TIMER
            showTutorial = true
            prefsManager.consumeTutorialReplay()
        }
    }

    CompositionLocalProvider(LocalTutorialTargets provides tutorialTargets) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar(
                    modifier = Modifier.registerTutorialTarget(TutorialTarget.BOTTOM_NAV),
                ) {
                    WedgeArcDestination.entries.forEach { destination ->
                        val isSelected = selectedDestination == destination
                        val label = stringResource(destination.labelRes)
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
                                    contentDescription = label,
                                )
                            },
                            label = { Text(text = label) },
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
                    onReplayTutorial = {
                        selectedDestination = WedgeArcDestination.TIMER
                    },
                    onViewWelcome = onViewWelcome,
                )
            }
        }

        if (showTutorial && selectedDestination == WedgeArcDestination.TIMER) {
            TutorialOverlay(
                targetBounds = tutorialTargets.targets,
                initialDontShowAgain = dontShowTutorialAgain,
                onStepTargetChanged = { target ->
                    if (target != TutorialTarget.BOTTOM_NAV) {
                        coroutineScope.launch {
                            tutorialTargets.scrollTo(target)
                        }
                    }
                },
                onFinish = { dontShow ->
                    prefsManager.setDontShowTutorialAgain(dontShow)
                    showTutorial = false
                },
            )
        }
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
