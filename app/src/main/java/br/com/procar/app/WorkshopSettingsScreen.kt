// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Identidade da oficina no PDF (RF-009): logo, nome, telefone e endereço.
 * Proprietário e gerente editam os dados; só o proprietário troca a logo (RN-008).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopSettingsScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit
) {
    val saved by viewModel.workshop.collectAsState()
    val logoBytes by viewModel.workshopLogo.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val context = LocalContext.current

    var name by remember(saved) { mutableStateOf(saved.name) }
    var phone by remember(saved) { mutableStateOf(saved.phone.filter { it.isDigit() }) }
    var address by remember(saved) { mutableStateOf(saved.address) }
    var savingLogo by remember { mutableStateOf(false) }
    var confirmRemoveLogo by remember { mutableStateOf(false) }

    val draft = WorkshopSettings(name = name, phone = phone, address = address)
    val changed = draft != saved
    val canEditLogo = user.can(Permission.EDIT_BRANDING)

    // Seletor de fotos do Android: não precisa de permissão de galeria
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        savingLogo = true
        viewModel.saveWorkshopLogo(uri) { error ->
            savingLogo = false
            Toast.makeText(context, error ?: "Logo atualizada. Os próximos PDFs já saem com ela.", Toast.LENGTH_LONG).show()
        }
    }

    if (confirmRemoveLogo) {
        AlertDialog(
            onDismissRequest = { confirmRemoveLogo = false },
            title = { Text("Remover a logo?", fontWeight = FontWeight.Bold) },
            text = { Text("Os PDFs voltam a sair com a logo padrão do ProCar.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemoveLogo = false
                        viewModel.removeWorkshopLogo()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = ProCarColors.OnAccent)
                ) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveLogo = false }) { Text("Cancelar", color = ProCarColors.TextSecondary) }
            }
        )
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ProCarTopBar("Dados da oficina", onBack = onBack)
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Estes dados aparecem no cabeçalho do PDF que o cliente recebe.",
                    color = ProCarColors.TextSecondary,
                    fontSize = 14.sp
                )

                // ---- Logo ----
                Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        LogoPreview(logoBytes, Modifier.size(88.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Logo da oficina", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                            Text(
                                if (logoBytes == null) "Usando a logo padrão do ProCar." else "Logo personalizada ativa.",
                                fontSize = 13.sp,
                                color = ProCarColors.TextSecondary
                            )
                            if (canEditLogo) {
                                Button(
                                    onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    enabled = !savingLogo,
                                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary),
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    if (savingLogo) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ProCarColors.OnPrimary)
                                    else Text(if (logoBytes == null) "Escolher logo" else "Trocar logo", fontWeight = FontWeight.Bold)
                                }
                                if (logoBytes != null) {
                                    TextButton(onClick = { confirmRemoveLogo = true }, enabled = !savingLogo) {
                                        Text("Usar logo padrão", color = ProCarColors.TextSecondary)
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = ProCarColors.TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Só o proprietário pode trocar a logo.", fontSize = 13.sp, color = ProCarColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
                if (canEditLogo) {
                    Text(
                        "Dica: use uma imagem quadrada, de preferência PNG com fundo transparente. " +
                            "Ela é reduzida automaticamente para não pesar no PDF.",
                        fontSize = 12.sp,
                        color = ProCarColors.TextSecondary
                    )
                }

                // ---- Dados ----
                ClientTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nome da oficina *",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    supportingText = if (name.isBlank()) "O nome é obrigatório" else null
                )

                ClientTextField(
                    value = phone,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 11) phone = digits
                    },
                    label = "Telefone / WhatsApp",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = PhoneVisualTransformation(),
                    supportingText = if (phone.isNotEmpty() && phone.length < 10) "Informe o DDD + número" else null
                )

                ClientTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Endereço",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )

                // Prévia: como o cabeçalho do PDF vai aparecer (papel branco, como no PDF real)
                Text("Prévia do cabeçalho do PDF", fontSize = 14.sp, color = ProCarColors.TextSecondary, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LogoPreview(logoBytes, Modifier.size(56.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(name.ifBlank { "Nome da oficina" }, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color(0xFF111111))
                        if (phone.isNotBlank()) Text("Tel.: ${formatPhone(phone)}", fontSize = 13.sp, color = Color(0xFF333333))
                        if (address.isNotBlank()) Text(address, fontSize = 13.sp, color = Color(0xFF333333))
                    }
                }

                Button(
                    onClick = {
                        viewModel.saveWorkshop(draft) { error ->
                            Toast.makeText(context, error ?: "Dados da oficina salvos.", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary),
                    enabled = draft.isValid() && changed
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Mostra a logo da oficina ou, sem logo própria, o ícone do ProCar. */
@Composable
private fun LogoPreview(bytes: ByteArray?, modifier: Modifier) {
    val image: ImageBitmap? = remember(bytes) {
        bytes?.let { runCatching { WorkshopLogo.decodeSafely(it, WorkshopLogo.MAX_SIDE)?.asImageBitmap() }.getOrNull() }
    }
    Box(modifier = modifier.clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image, contentDescription = "Logo da oficina", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = Modifier.fillMaxSize())
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = "Logo padrão do ProCar", modifier = Modifier.fillMaxSize())
        }
    }
}
