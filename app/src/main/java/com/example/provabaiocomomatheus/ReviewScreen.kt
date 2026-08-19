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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onConfirm: () -> Unit
) {
    val budget by viewModel.currentBudget.collectAsState()
    var discountStr by remember { mutableStateOf(if(budget.discount > 0) budget.discount.toString() else "") }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Revisão do Orçamento", color = Color.White) },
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Dados do Cliente", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                        Text("Nome: ${budget.client?.name}", color = Color.DarkGray)
                        Text("Veículo: ${budget.client?.vehicle} (${budget.client?.plate})", color = Color.DarkGray)
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Serviço: ${budget.serviceName}", fontWeight = FontWeight.Bold, color = Color.Black)
                        Text("Data: ${budget.date}", color = Color.DarkGray)
                        if (budget.observations.isNotEmpty()) {
                            Text("Obs: ${budget.observations}", color = Color.DarkGray)
                        }
                    }
                }

                Text("Itens do Orçamento", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                budget.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.quantity}x ${item.name}", color = Color.White, modifier = Modifier.weight(1f))
                        Text(item.totalValue.toCurrency(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 4.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = discountStr,
                    onValueChange = { 
                        discountStr = it
                        val discount = it.toDoubleOrNull() ?: 0.0
                        viewModel.updateDiscount(discount)
                    },
                    label = { Text("Desconto Especial (R$)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFE53935)
                    )
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE53935).copy(alpha = 0.9f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sub-total:", color = Color.White)
                            Text(budget.subTotal.toCurrency(), color = Color.White)
                        }
                        if (budget.discount > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Desconto:", color = Color.White)
                                Text("- ${budget.discount.toCurrency()}", color = Color.White)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TOTAL FINAL", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
                            Text(budget.totalValue.toCurrency(), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color.White)
                        }
                    }
                }

                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047))
                ) {
                    Text("Confirmar e Gerar Orçamento", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
