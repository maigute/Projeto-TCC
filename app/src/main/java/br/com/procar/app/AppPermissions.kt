// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Permissões do aparelho usadas pelo ProCar. Apenas as necessárias para recursos do app são
 * solicitadas, conforme as políticas da Google Play.
 */
enum class AppPermission(
    val manifest: String,
    val title: String,
    val reason: String,
    @androidx.annotation.DrawableRes val icon: Int
) {
    CAMERA(
        Manifest.permission.CAMERA,
        "Câmera",
        "Tirar fotos do veículo (avarias, painel, peças) e anexar ao orçamento e ao PDF.",
        R.drawable.ic_photo_camera
    ),
    CONTACTS(
        Manifest.permission.READ_CONTACTS,
        "Contatos (agenda)",
        "Importar nome, telefone e e-mail do cliente direto da agenda, sem digitar.",
        R.drawable.ic_contacts
    );

    fun isGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, manifest) == PackageManager.PERMISSION_GRANTED
}

/** Guarda se a tela de boas-vindas das permissões já foi mostrada neste aparelho. */
object PermissionOnboarding {
    private const val PREFS = "procar_prefs"
    private const val KEY_DONE = "permissions_onboarding_done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_DONE, true) }
    }
}

fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/** Abre a tela do Android com as permissões do ProCar (para quem negou com "não perguntar de novo"). */
fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/**
 * Pede a permissão na hora em que o recurso é usado (ex.: ao tocar em "Tirar foto").
 * Devolve uma função: chame-a no clique. Se já tem a permissão, [onGranted] roda na hora.
 * Se o usuário negou de vez, mostra um aviso com o atalho para as configurações do Android.
 */
@Composable
fun rememberPermissionAction(permission: AppPermission, onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var showSettingsDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onGranted()
        } else {
            val activity = context.findActivity()
            // Negado com "não perguntar novamente": o Android não mostra mais o pedido, só as configurações
            val canAskAgain = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, permission.manifest)
            if (!canAskAgain) showSettingsDialog = true
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Permitir ${permission.title.lowercase()}", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${permission.reason}\n\nO acesso foi negado. Para usar este recurso, abra as " +
                        "configurações do ProCar e ative \"${permission.title}\" em Permissões."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSettingsDialog = false
                        context.openAppSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary)
                ) { Text("Abrir configurações") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Agora não", color = ProCarColors.TextSecondary)
                }
            }
        )
    }

    return {
        if (permission.isGranted(context)) onGranted() else launcher.launch(permission.manifest)
    }
}
