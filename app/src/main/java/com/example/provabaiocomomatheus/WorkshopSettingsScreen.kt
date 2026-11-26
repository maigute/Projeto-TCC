package com.example.provabaiocomomatheus

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Configurações da oficina: nome, telefone e endereço que saem no cabeçalho do PDF (RF-009).
 * Só proprietário e gerente chegam aqui (o botão não aparece para o atendente).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopSettingsScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit
) {
    val saved by viewModel.workshop.collectAsState()
    val context = LocalContext.current

    var name by remember(saved) { mutableStateOf(saved.name) }
    var phone by remember(saved) { mutableStateOf(saved.phone.filter { it.isDigit() }) }
    var address by remember(saved) { mutableStateOf(saved.address) }

    val draft = WorkshopSettings(name = name, phone = phone, address = address)
    val changed = draft != saved

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Configurações da Oficina", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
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

                // Prévia: como o cabeçalho do PDF vai aparecer
                Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Prévia do cabeçalho do PDF", fontSize = 14.sp, color = ProCarColors.Warning, fontWeight = FontWeight.Bold)
                        Text(
                            name.ifBlank { "Nome da oficina" },
                            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ProCarColors.TextPrimary
                        )
                        if (phone.isNotBlank()) {
                            Text("Tel.: ${formatPhone(phone)}", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                        }
                        if (address.isNotBlank()) {
                            Text(address, fontSize = 14.sp, color = ProCarColors.TextSecondary)
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.saveWorkshop(draft) { error ->
                            Toast.makeText(context, error ?: "Dados da oficina salvos.", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand),
                    enabled = draft.isValid() && changed
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }

                // Atalho para a demonstração: volta ao conjunto de teste pré-definido
                OutlinedButton(
                    onClick = {
                        val test = WorkshopSettings()
                        name = test.name
                        phone = test.phone
                        address = test.address
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Usar dados de teste", color = ProCarColors.TextPrimary)
                }
            }
        }
    }
}
