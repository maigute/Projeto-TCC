package com.example.provabaiocomomatheus

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Paleta única do ProCar. Mantém a identidade que o grupo criou (fundo escuro e vermelho do logo),
 * com tons de texto e de status ajustados para ter contraste suficiente (RNF-002).
 * Nenhuma tela deve usar cores soltas: use sempre estes tokens ou o MaterialTheme.
 */
object ProCarColors {
    // Superfícies
    val Background = Color(0xFF0D0D0D)
    val BackgroundGlow = Color(0xFF320E0E)
    val Surface = Color(0xFF1E1E1E)        // cartões
    val SurfaceHigh = Color(0xFF2A2A2A)    // campos e itens em destaque
    val Outline = Color(0xFF8A8A8A)
    val OutlineSoft = Color(0xFF3A3A3A)

    // Marca (vermelho do logo)
    val Brand = Color(0xFFE53935)

    // Texto (sobre Surface: 16:1 e 8:1)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB8B8B8)

    // Estado e feedback
    val Success = Color(0xFF66BB6A)
    val Danger = Color(0xFFEF5350)
    val Warning = Color(0xFFFFB300)
    val Info = Color(0xFF4FC3F7)
    val Concluded = Color(0xFFBA68C8)
    val Draft = Color(0xFF9E9E9E)

    val WhatsApp = Color(0xFF25D366)
}

/** Cartão padrão: superfície escura com texto claro. */
@Composable
fun appCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = ProCarColors.Surface,
    contentColor = ProCarColors.TextPrimary
)
