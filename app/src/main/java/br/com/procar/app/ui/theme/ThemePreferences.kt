// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app.ui.theme

import android.content.Context
import androidx.core.content.edit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Aparência escolhida pelo usuário. Fica salva no aparelho (vale para quem usar este celular). */
enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("Automático", "Segue o modo claro/escuro do celular"),
    LIGHT("Claro", "Melhor no balcão iluminado ou sob o sol"),
    DARK("Escuro", "Melhor com pouca luz e economiza bateria")
}

/**
 * Guarda a aparência em SharedPreferences e expõe o valor como estado do Compose, para o app
 * inteiro mudar na hora em que o usuário troca.
 */
object ThemePreferences {
    private const val PREFS = "procar_prefs"
    private const val KEY_MODE = "theme_mode"

    var mode by mutableStateOf(ThemeMode.DARK)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        mode = saved?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK
        loaded = true
    }

    fun set(context: Context, newMode: ThemeMode) {
        mode = newMode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_MODE, newMode.name) }
    }
}
