// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * Primeiro uso do app neste aparelho: explica para que serve cada permissão e pede todas de uma vez.
 * Nada é obrigatório: quem pular continua usando o app e o pedido volta na hora de usar o recurso
 * (ex.: ao tocar em "Tirar foto"). Esta tela aparece uma única vez.
 */
@Composable
fun PermissionsOnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    // Estado de cada permissão; é relido quando o usuário volta das configurações do Android
    var granted by remember { mutableStateOf(AppPermission.entries.associateWith { it.isGranted(context) }) }
    fun refresh() { granted = AppPermission.entries.associateWith { it.isGranted(context) } }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun finish() {
        PermissionOnboarding.markDone(context)
        onFinished()
    }

    val requestAll = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh()
        finish()
    }

    OfficeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text("Bem-vindo ao ProCar", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = ProCarColors.TextPrimary)
            Text(
                "Para agilizar o atendimento no balcão, o ProCar pode usar alguns recursos do celular. " +
                    "Você escolhe o que liberar, e pode mudar depois nas configurações do Android.",
                fontSize = 15.sp,
                color = ProCarColors.TextSecondary
            )

            AppPermission.entries.forEach { permission ->
                PermissionRow(permission, granted[permission] == true)
            }

            Surface(
                color = ProCarColors.SurfaceHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Privacidade (LGPD): as fotos ficam só neste aparelho e os contatos só são lidos quando " +
                        "você escolhe um cliente na agenda. Nada é enviado sem a sua ação.",
                    fontSize = 13.sp,
                    color = ProCarColors.TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(Modifier.weight(1f, fill = false))

            val missing = AppPermission.entries.filter { granted[it] != true }
            Button(
                onClick = {
                    if (missing.isEmpty()) finish() else requestAll.launch(missing.map { it.manifest }.toTypedArray())
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary)
            ) {
                Text(if (missing.isEmpty()) "Continuar" else "Permitir e continuar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            if (missing.isNotEmpty()) {
                TextButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Agora não", color = ProCarColors.TextSecondary, fontSize = 15.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(permission: AppPermission, isGranted: Boolean) {
    Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = ProCarColors.Primary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(permission.icon),
                        contentDescription = null,
                        tint = ProCarColors.Primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(permission.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                Text(permission.reason, fontSize = 14.sp, color = ProCarColors.TextSecondary)
            }
            if (isGranted) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.CheckCircle, contentDescription = "Permitido", tint = ProCarColors.Success)
            }
        }
    }
}
