// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import br.com.procar.app.DarkProCarPalette
import br.com.procar.app.LightProCarPalette
import br.com.procar.app.LocalProCarPalette
import br.com.procar.app.ProCarPalette

/** Monta o ColorScheme do Material 3 a partir da paleta do ProCar (claro ou escuro). */
private fun ProCarPalette.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary,
        onPrimaryContainer = onPrimary,
        secondary = warning,
        onSecondary = onAccent,
        tertiary = info,
        onTertiary = onAccent,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = textSecondary,
        surfaceContainerLowest = if (isDark) background else surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surfaceHigh,
        inverseSurface = textPrimary,
        inverseOnSurface = surface,
        outline = outline,
        outlineVariant = outlineSoft,
        error = danger,
        onError = onAccent
    )
}

/** Resolve se o app deve estar escuro agora, conforme a escolha do usuário. */
@Composable
fun isAppInDarkTheme(): Boolean = when (ThemePreferences.mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun AppTheme(
    darkTheme: Boolean = isAppInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkProCarPalette else LightProCarPalette
    CompositionLocalProvider(LocalProCarPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            content = content
        )
    }
}
