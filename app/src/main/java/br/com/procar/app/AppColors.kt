// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Paleta do ProCar, pensada para o ambiente de oficina:
 *  - grafite e aço (bancada, ferramentas) nas superfícies;
 *  - laranja "de segurança" (o das ferramentas e da sinalização) para TUDO que é interação:
 *    botões principais, campo em foco, item selecionado;
 *  - vermelho do logo apenas para a marca e para ações destrutivas, para não ser confundido
 *    com estado de erro em botões e campos em foco;
 *  - amarelo para avisos e pendências;
 *  - azul-aço para informação e valores.
 *
 * Existem duas versões: escura (padrão, boa para oficina com pouca luz e economiza bateria em
 * telas OLED) e clara (boa para balcão iluminado ou sol). Os tons de texto e de status foram
 * escolhidos para manter contraste mínimo de 4,5:1 nas duas (RNF-002).
 *
 * Nenhuma tela deve usar cores soltas: use sempre estes tokens (ProCarColors.X) ou o MaterialTheme.
 */
@Immutable
data class ProCarPalette(
    val isDark: Boolean,
    // Superfícies
    val background: Color,
    val backgroundGlow: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val outlineSoft: Color,
    val topBar: Color,
    val inputContainer: Color,
    // Interação (botões, foco, seleção)
    val primary: Color,
    val onPrimary: Color,
    // Marca (logo) - não usar em botões nem em foco
    val brand: Color,
    // Texto
    val textPrimary: Color,
    val textSecondary: Color,
    // Estado e feedback
    val success: Color,
    val danger: Color,
    val warning: Color,
    val info: Color,
    val concluded: Color,
    val draft: Color,
    /** Texto/ícone sobre botões coloridos de estado (aprovar, reprovar, concluir...). */
    val onAccent: Color,
    val whatsApp: Color
)

/** Tema escuro: grafite fosco com tom de aço, superfícies em camadas e laranja de segurança. */
val DarkProCarPalette = ProCarPalette(
    isDark = true,
    background = Color(0xFF0E1114),
    backgroundGlow = Color(0xFF18212B), // brilho azul-aço
    surface = Color(0xFF171B20),
    surfaceHigh = Color(0xFF21262D),
    outline = Color(0xFF6F7883),
    outlineSoft = Color(0xFF2B323A),
    topBar = Color(0xF20A0C0F),
    inputContainer = Color(0xFF12161A),
    primary = Color(0xFFFF9A2E),
    onPrimary = Color(0xFF1C1206),
    brand = Color(0xFFE53935),
    textPrimary = Color(0xFFEEF1F5),
    textSecondary = Color(0xFFA7B0BB),
    success = Color(0xFF5FCB8A),
    danger = Color(0xFFF47272),
    warning = Color(0xFFF5C84B),
    info = Color(0xFF6CB2F5),
    concluded = Color(0xFFC08CF5),
    draft = Color(0xFF9AA3AE),
    onAccent = Color(0xFF0E1114),
    whatsApp = Color(0xFF25D366)
)

/** Tema claro: cinza-concreto e branco, com os mesmos papéis de cor em tons mais fechados. */
val LightProCarPalette = ProCarPalette(
    isDark = false,
    background = Color(0xFFF1F3F5),
    backgroundGlow = Color(0xFFE6ECF2),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE9ECF0),
    outline = Color(0xFF6B7280),
    outlineSoft = Color(0xFFD3D8DE),
    topBar = Color(0xFF1F2428),
    inputContainer = Color(0xFFFFFFFF),
    primary = Color(0xFFC2410C),
    onPrimary = Color.White,
    brand = Color(0xFFC62828),
    textPrimary = Color(0xFF1A1D21),
    textSecondary = Color(0xFF4B5563),
    success = Color(0xFF2E7D32),
    danger = Color(0xFFC62828),
    warning = Color(0xFF8A6100),
    info = Color(0xFF1565C0),
    concluded = Color(0xFF7B1FA2),
    draft = Color(0xFF616161),
    onAccent = Color.White,
    whatsApp = Color(0xFF1DA851)
)

val LocalProCarPalette = staticCompositionLocalOf { DarkProCarPalette }

/**
 * Acesso curto às cores do tema atual. Lê a paleta do [LocalProCarPalette], então muda sozinho
 * quando o usuário troca entre claro e escuro.
 */
object ProCarColors {
    private val p: ProCarPalette
        @Composable @ReadOnlyComposable get() = LocalProCarPalette.current

    val isDark: Boolean @Composable @ReadOnlyComposable get() = p.isDark

    // Superfícies
    val Background: Color @Composable @ReadOnlyComposable get() = p.background
    val BackgroundGlow: Color @Composable @ReadOnlyComposable get() = p.backgroundGlow
    val Surface: Color @Composable @ReadOnlyComposable get() = p.surface
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = p.surfaceHigh
    val Outline: Color @Composable @ReadOnlyComposable get() = p.outline
    val OutlineSoft: Color @Composable @ReadOnlyComposable get() = p.outlineSoft
    /** Barra superior: sempre escura (grafite), nos dois temas, para dar identidade de oficina. */
    val TopBar: Color @Composable @ReadOnlyComposable get() = p.topBar
    /** Texto e ícones da barra superior. */
    val OnTopBar: Color @Composable @ReadOnlyComposable get() = Color.White
    val InputContainer: Color @Composable @ReadOnlyComposable get() = p.inputContainer

    // Interação: botões principais, campo em foco, item selecionado
    val Primary: Color @Composable @ReadOnlyComposable get() = p.primary
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = p.onPrimary

    // Marca (vermelho do logo): só identidade visual, nunca foco ou seleção
    val Brand: Color @Composable @ReadOnlyComposable get() = p.brand

    // Texto
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = p.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = p.textSecondary

    // Estado e feedback
    val Success: Color @Composable @ReadOnlyComposable get() = p.success
    val Danger: Color @Composable @ReadOnlyComposable get() = p.danger
    val Warning: Color @Composable @ReadOnlyComposable get() = p.warning
    val Info: Color @Composable @ReadOnlyComposable get() = p.info
    val Concluded: Color @Composable @ReadOnlyComposable get() = p.concluded
    val Draft: Color @Composable @ReadOnlyComposable get() = p.draft
    val OnAccent: Color @Composable @ReadOnlyComposable get() = p.onAccent

    val WhatsApp: Color @Composable @ReadOnlyComposable get() = p.whatsApp
}

/** Cartão padrão: superfície do tema com o texto principal. */
@Composable
fun appCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = ProCarColors.Surface,
    contentColor = ProCarColors.TextPrimary
)
