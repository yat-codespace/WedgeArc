from pathlib import Path

ROOT = Path(".")

# 1. Vibrant Color.kt
(ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/theme/Color.kt").write_text("""package com.kookyphantom.wedgearc.ui.theme

import androidx.compose.ui.graphics.Color

// Vibrant Light Palette (Electric Indigo, Warm Coral & Fresh Mint)
val IndigoPrimaryLight = Color(0xFF4F46E5)
val OnIndigoLight = Color(0xFFFFFFFF)
val IndigoContainerLight = Color(0xFFE0E7FF)
val OnIndigoContainerLight = Color(0xFF1E1B4B)

val CoralSecondaryLight = Color(0xFFF97316)
val OnCoralLight = Color(0xFFFFFFFF)
val CoralContainerLight = Color(0xFFFFEDD5)
val OnCoralContainerLight = Color(0xFF7C2D12)

val MintTertiaryLight = Color(0xFF0D9488)
val OnMintLight = Color(0xFFFFFFFF)
val MintContainerLight = Color(0xFFCCFBF1)
val OnMintContainerLight = Color(0xFF134E4A)

val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF1F5F9)
val SurfaceContainerHighestLight = Color(0xFFE2E8F0)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)
val OutlineVariantLight = Color(0xFFE2E8F0)

// Vibrant Dark Palette (Luminous Periwinkle, Warm Peach & Aqua Mint on Deep Midnight)
val IndigoPrimaryDark = Color(0xFF818CF8)
val OnIndigoDark = Color(0xFF1E1B4B)
val IndigoContainerDark = Color(0xFF312E81)
val OnIndigoContainerDark = Color(0xFFE0E7FF)

val CoralSecondaryDark = Color(0xFFFB923C)
val OnCoralDark = Color(0xFF431407)
val CoralContainerDark = Color(0xFF7C2D12)
val OnCoralContainerDark = Color(0xFFFFEDD5)

val MintTertiaryDark = Color(0xFF2DD4BF)
val OnMintDark = Color(0xFF042F2E)
val MintContainerDark = Color(0xFF115E59)
val OnMintContainerDark = Color(0xFFCCFBF1)

val BackgroundDark = Color(0xFF0B1120)
val SurfaceDark = Color(0xFF111827)
val SurfaceContainerLowDark = Color(0xFF1E293B)
val SurfaceContainerHighestDark = Color(0xFF334155)
val OnSurfaceDark = Color(0xFFF8FAFC)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF475569)
val OutlineVariantDark = Color(0xFF334155)
""")

# 2. Updated Theme.kt (vivid brand colors by default + status bar contrast)
(ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/theme/Theme.kt").write_text("""package com.kookyphantom.wedgearc.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = OnIndigoDark,
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = OnIndigoContainerDark,
    secondary = CoralSecondaryDark,
    onSecondary = OnCoralDark,
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = OnCoralContainerDark,
    tertiary = MintTertiaryDark,
    onTertiary = OnMintDark,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerLowDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = OnIndigoLight,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = OnIndigoContainerLight,
    secondary = CoralSecondaryLight,
    onSecondary = OnCoralLight,
    secondaryContainer = CoralContainerLight,
    onSecondaryContainer = OnCoralContainerLight,
    tertiary = MintTertiaryLight,
    onTertiary = OnMintLight,
    tertiaryContainer = MintContainerLight,
    onTertiaryContainer = OnMintContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceContainerLowLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
)

@Composable
fun WedgeArcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
""")

# 3. Custom Adaptive App Icon (ic_launcher_background.xml + ic_launcher_foreground.xml)
(ROOT / "app/src/main/res/drawable/ic_launcher_background.xml").write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:endX="108"
                android:endY="108"
                android:startX="0"
                android:startY="0"
                android:type="linear">
                <item
                    android:color="#FF4F46E5"
                    android:offset="0.0" />
                <item
                    android:color="#FF1E1B4B"
                    android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
""")

(ROOT / "app/src/main/res/drawable/ic_launcher_foreground.xml").write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Outer dial ring -->
    <path
        android:fillColor="#00000000"
        android:pathData="M54,24A30,30 0 1,1 53.99,24Z"
        android:strokeAlpha="0.35"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="3.5" />
    <!-- Vibrant Coral 270-degree active time wedge -->
    <path
        android:fillColor="#FFFB923C"
        android:pathData="M54,54 L54,28 A26,26 0 1,1 28,54 Z" />
    <!-- Crisp White leading edge highlight -->
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M54,54 L54,28 A26,26 0 0,1 72.38,35.62 Z" />
    <!-- Center pivot dot -->
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M54,49A5,5 0 1,1 53.99,49Z" />
</vector>
""")

# 4. AppPreferencesManager.kt (ThemeMode + Onboarding state)
local_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/data/local"
(local_dir / "AppPreferencesManager.kt").write_text("""package com.kookyphantom.wedgearc.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

class AppPreferencesManager private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(
        prefs.getBoolean(KEY_ONBOARDING_DONE, false),
    )
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
        _hasCompletedOnboarding.value = true
    }

    fun resetOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, false).apply()
        _hasCompletedOnboarding.value = false
    }

    companion object {
        private const val PREFS_NAME = "wedgearc_ui_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"

        @Volatile
        private var instance: AppPreferencesManager? = null

        fun getInstance(context: Context): AppPreferencesManager {
            return instance ?: synchronized(this) {
                instance ?: AppPreferencesManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
""")

# 5. Reusable WedgeArcLogo + WelcomeLandingScreen
onboarding_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/onboarding"
onboarding_dir.mkdir(parents=True, exist_ok=True)

(onboarding_dir / "WelcomeLandingScreen.kt").write_text("""package com.kookyphantom.wedgearc.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun WedgeArcLogo(
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(primary, tertiary),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = radius,
                center = center,
                style = Stroke(width = 3.dp.toPx()),
            )

            val wedgeRadius = radius * 0.82f
            drawArc(
                color = secondary,
                startAngle = -90f,
                sweepAngle = 250f,
                useCenter = true,
                topLeft = Offset(center.x - wedgeRadius, center.y - wedgeRadius),
                size = Size(wedgeRadius * 2f, wedgeRadius * 2f),
            )

            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 55f,
                useCenter = true,
                topLeft = Offset(center.x - wedgeRadius, center.y - wedgeRadius),
                size = Size(wedgeRadius * 2f, wedgeRadius * 2f),
            )

            drawCircle(
                color = Color.White,
                radius = 4.5.dp.toPx(),
                center = center,
            )
        }
    }
}

@Composable
fun WelcomeLandingScreen(
    onGetStarted: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                WedgeArcLogo(modifier = Modifier.size(96.dp))

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "VISUAL FOCUS & MOMENTUM",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Welcome to WedgeArc",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "See time shrink at a glance, stack friction-free micro-steps, and focus without streak guilt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LandingFeatureCard(
                        icon = Icons.Rounded.Timelapse,
                        accentColor = MaterialTheme.colorScheme.primary,
                        title = "Tactile Radial Wedge",
                        description = "Watch remaining time disappear smoothly so time blindness fades away.",
                    )
                    LandingFeatureCard(
                        icon = Icons.Rounded.Repeat,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        title = "Micro-Step Routines",
                        description = "Chain tiny 2-minute warm-ups into effortless deep work sprints.",
                    )
                    LandingFeatureCard(
                        icon = Icons.Rounded.GraphicEq,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        title = "Offline Soundscapes",
                        description = "Blend Ocean Swells, Pentatonic Chimes, and Lo-Fi Pads anywhere.",
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Start Focusing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.size(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun LandingFeatureCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    description: String,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
""")

# 6. SettingsScreen.kt (Dark Mode switcher, Pro status, Privacy Policy, Replay Welcome, Version)
settings_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/ui/settings"
settings_dir.mkdir(parents=True, exist_ok=True)

(settings_dir / "SettingsScreen.kt").write_text("""package com.kookyphantom.wedgearc.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kookyphantom.wedgearc.billing.ProEntitlementManager
import com.kookyphantom.wedgearc.data.local.AppPreferencesManager
import com.kookyphantom.wedgearc.data.local.ThemeMode
import com.kookyphantom.wedgearc.ui.billing.WedgeArcPaywallSheet
import com.kookyphantom.wedgearc.ui.onboarding.WedgeArcLogo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefsManager = remember { AppPreferencesManager.getInstance(context) }
    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }

    val themeMode by prefsManager.themeMode.collectAsStateWithLifecycle()
    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()

    var showPaywall by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    val versionInfo = remember {
        runCatching {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
            "v${pInfo.versionName ?: "1.0"} (Build $code)"
        }.getOrDefault("v1.0 (Build 1)")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WedgeArcLogo(modifier = Modifier.size(52.dp))
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Personalize your focus environment",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Appearance / Dark Mode Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Switch between light, dark, or system theme",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { prefsManager.setThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Membership & About Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isPro) "WedgeArc Pro Active" else "Upgrade to WedgeArc Pro",
                    subtitle = if (isPro) "All soundscapes, routines & presets unlocked" else "Unlock multi-sound mixing & unlimited routines",
                    trailingBadge = if (isPro) "PRO" else null,
                    onClick = { showPaywall = true },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                SettingsRowItem(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "How WedgeArc protects your focus data",
                    onClick = { showPrivacyPolicy = true },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                SettingsRowItem(
                    icon = Icons.Rounded.RocketLaunch,
                    title = "View Welcome Screen",
                    subtitle = "Replay the WedgeArc introduction tour",
                    onClick = { prefsManager.resetOnboarding() },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Column {
                            Text(
                                text = "App Version",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "WedgeArc • Offline-First Focus",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = versionInfo,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }

    if (showPaywall) {
        WedgeArcPaywallSheet(
            onDismiss = { showPaywall = false },
        )
    }

    if (showPrivacyPolicy) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPrivacyPolicy = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Privacy Policy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Effective Date: December 2026",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                PolicySection(
                    heading = "1. Local-First Focus Data",
                    body = "Your focus session logs, custom micro-step routines, and theme preferences are stored locally on your device using Android Room and SharedPreferences. WedgeArc does not require an account and never uploads your task titles or session history to external servers.",
                )
                PolicySection(
                    heading = "2. Zero Third-Party Tracking",
                    body = "WedgeArc contains no third-party advertising SDKs, behavioral trackers, or cross-app profiling.",
                )
                PolicySection(
                    heading = "3. Google Play Billing",
                    body = "Optional WedgeArc Pro subscriptions and lifetime unlocks are processed securely by Google Play. WedgeArc receives only an anonymous purchase token and entitlement status to unlock Pro features.",
                )
                PolicySection(
                    heading = "4. Data Deletion",
                    body = "You can delete custom routines inside the app at any time or clear all local data via Android System Settings > Apps > WedgeArc > Storage.",
                )

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = { showPrivacyPolicy = false },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (trailingBadge != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PolicySection(
    heading: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
""")

# 7. Update MainActivity.kt with ThemeMode, WelcomeLandingScreen, and Settings tab
(ROOT / "app/src/main/java/com/kookyphantom/wedgearc/MainActivity.kt").write_text("""package com.kookyphantom.wedgearc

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
            val hasCompletedOnboarding by prefsManager.hasCompletedOnboarding.collectAsStateWithLifecycle()

            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            WedgeArcTheme(darkTheme = useDarkTheme) {
                if (!hasCompletedOnboarding) {
                    WelcomeLandingScreen(
                        onGetStarted = { prefsManager.completeOnboarding() },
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
""")

print("Phase 6 polish (vibrant palette, custom logo, landing screen, dark mode, settings, privacy policy & version) applied.")
