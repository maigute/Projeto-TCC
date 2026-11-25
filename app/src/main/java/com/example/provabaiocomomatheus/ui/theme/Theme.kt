package com.example.provabaiocomomatheus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.provabaiocomomatheus.ProCarColors

/**
 * Tema único e escuro. O app tem identidade própria (fundo escuro e vermelho), então não segue o
 * modo claro/escuro do sistema: antes isso deixava botões desabilitados e diálogos ilegíveis.
 */
private val ProCarColorScheme = darkColorScheme(
    primary = ProCarColors.Brand,
    onPrimary = Color.White,
    secondary = ProCarColors.Warning,
    onSecondary = Color.Black,
    tertiary = ProCarColors.Info,
    onTertiary = Color.Black,
    background = ProCarColors.Background,
    onBackground = ProCarColors.TextPrimary,
    surface = ProCarColors.Surface,
    onSurface = ProCarColors.TextPrimary,
    surfaceVariant = ProCarColors.SurfaceHigh,
    onSurfaceVariant = ProCarColors.TextSecondary,
    surfaceContainerLowest = ProCarColors.Background,
    surfaceContainerLow = ProCarColors.Surface,
    surfaceContainer = ProCarColors.Surface,
    surfaceContainerHigh = ProCarColors.Surface,
    surfaceContainerHighest = ProCarColors.SurfaceHigh,
    outline = ProCarColors.Outline,
    outlineVariant = ProCarColors.OutlineSoft,
    error = ProCarColors.Danger,
    onError = Color.Black
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ProCarColorScheme,
        typography = Typography,
        content = content
    )
}
