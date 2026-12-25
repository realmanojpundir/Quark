package com.manojpundir.quark.ui.startup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import com.manojpundir.quark.data.local.AppFontPreferences
import com.manojpundir.quark.data.local.LoadingAnimation
import com.manojpundir.quark.data.local.LocalDataManager
import com.manojpundir.quark.ui.components.shared.LocalClassicLoadingIndicator
import com.manojpundir.quark.ui.components.shared.LocalLoadingAnimation
import com.manojpundir.quark.ui.components.shared.LocalMarqueeEnabled
import com.manojpundir.quark.ui.components.shared.LocalSkeletonGradientEnabled
import com.manojpundir.quark.ui.theme.CustomTheme
import com.manojpundir.quark.ui.theme.QuarkFontFamily
import com.manojpundir.quark.ui.theme.QuarkTheme
import com.manojpundir.quark.ui.theme.ThemeMode
import com.manojpundir.quark.ui.theme.ThemeVariant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Every stored theme choice the root theme needs, read as one value so the first frame has all of them. */
@Immutable
data class ThemeSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeVariant: ThemeVariant = ThemeVariant.DARK,
    val customTheme: CustomTheme? = null,
    val systemLightThemeMode: ThemeMode = ThemeMode.DARK,
    val systemDarkThemeMode: ThemeMode = ThemeMode.DARK,
    val systemDarkThemeVariant: ThemeVariant = ThemeVariant.DARK,
    val fontFamily: FontFamily = QuarkFontFamily,
    val skeletonGradient: Boolean = false,
    val loadingAnimation: LoadingAnimation = LoadingAnimation.PULSE,
    val marqueeEnabled: Boolean = true,
    val classicLoadingIndicator: Boolean = true,
)

fun LocalDataManager.themeSettings(fonts: AppFontPreferences): Flow<ThemeSettings> =
    combine(themeMode, themeVariant, activeCustomTheme, systemLightThemeMode, systemDarkThemeMode) { mode, variant, custom, light, dark ->
        ThemeSettings(mode, variant, custom, light, dark)
    }.combine(systemDarkThemeVariant) { settings, darkVariant -> settings.copy(systemDarkThemeVariant = darkVariant) }
        .combine(fonts.fontFamily) { settings, family -> settings.copy(fontFamily = family) }
        .combine(skeletonGradient) { settings, gradient -> settings.copy(skeletonGradient = gradient) }
        .combine(loadingAnimation) { settings, animation -> settings.copy(loadingAnimation = animation) }
        .combine(marqueeEnabled) { settings, marquee -> settings.copy(marqueeEnabled = marquee) }
        .combine(classicLoadingIndicator) { settings, classic -> settings.copy(classicLoadingIndicator = classic) }

@Composable
fun QuarkTheme(
    settings: ThemeSettings,
    content: @Composable () -> Unit,
) = QuarkTheme(
    themeMode = settings.themeMode,
    themeVariant = settings.themeVariant,
    customTheme = settings.customTheme,
    systemLightThemeMode = settings.systemLightThemeMode,
    systemDarkThemeMode = settings.systemDarkThemeMode,
    systemDarkThemeVariant = settings.systemDarkThemeVariant,
    fontFamily = settings.fontFamily,
    content = {
        CompositionLocalProvider(
            LocalSkeletonGradientEnabled provides settings.skeletonGradient,
            LocalLoadingAnimation provides settings.loadingAnimation,
            LocalMarqueeEnabled provides settings.marqueeEnabled,
            LocalClassicLoadingIndicator provides settings.classicLoadingIndicator,
            content = content,
        )
    },
)
