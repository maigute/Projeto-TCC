package com.example.provabaiocomomatheus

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCreationScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val budget by viewModel.currentBudget.collectAsState()
    
    var serviceName by remember { mutableStateOf(budget.serviceName) }
    var observations by remember { mutableStateOf(budget.observations) }
    var date by remember { mutableStateOf(budget.date.filter { it.isDigit() }) }
    var estimatedDays by remember { mutableStateOf(budget.estimatedDays) } // Adicionado estado

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Dados do Orçamento", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BudgetTextField(value = serviceName, onValueChange = { serviceName = it }, label = "Nome do Serviço (ex: Funilaria)")
                
                BudgetTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    label = "Observações",
                    minLines = 3
                )

                BudgetTextField(
                    value = date,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 8) date = digits
                    },
                    label = "Data",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = DateVisualTransformation()
                )

                // Novo campo para Prazo Estimado
                BudgetTextField(
                    value = estimatedDays,
                    onValueChange = { estimatedDays = it },
                    label = "Prazo Estimado (ex: 3 dias)"
                )

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        if (serviceName.isNotBlank()) {
                            // Corrigido: Passando os 4 parâmetros necessários
                            viewModel.updateBudgetInfo(serviceName, observations, date, estimatedDays)
                            onNext()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    enabled = serviceName.isNotBlank()
                ) {
                    Text("Próximo: Adicionar Itens", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BudgetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.LightGray) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFFE53935),
            unfocusedBorderColor = Color.Gray,
            focusedContainerColor = Color.Black.copy(alpha = 0.3f),
            unfocusedContainerColor = Color.Black.copy(alpha = 0.3f)
        ),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = minLines == 1
    )
}
