// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
    var isPercentage by remember { mutableStateOf(false) }
    var discountStr by remember { mutableStateOf(if (budget.appliedDiscount > 0) budget.appliedDiscount.toInputString() else "") }
    var isLoading by remember { mutableStateOf(false) }
    var observations by remember { mutableStateOf(budget.observations) }
    var estimatedDays by remember { mutableStateOf(budget.estimatedDays) }

    fun calculateAndApplyDiscount(input: String, percentageMode: Boolean) {
        val num = input.parseMoney() ?: 0.0
        val finalDiscount = if (percentageMode) {
            (budget.subTotal * num) / 100.0
        } else {
            num
        }
        // RN-002: o desconto não pode ser negativo nem maior que o subtotal
        viewModel.updateDiscount(finalDiscount.coerceIn(0.0, budget.subTotal))
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ProCarTopBar("Revisão do Orçamento", onBack = onBack)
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
                    colors = appCardColors()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Dados do Cliente", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ProCarColors.TextPrimary)
                        Text("Nome: ${budget.client?.name}", color = ProCarColors.TextSecondary)
                        Text("Veículo: ${budget.client?.vehicle} (${budget.client?.plate?.formatPlate().orEmpty()})", color = ProCarColors.TextSecondary)
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = appCardColors()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (budget.serviceName.isNotBlank()) {
                            Text("Serviço: ${budget.serviceName}", fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                        }
                        Text("Data: ${budget.date}", color = ProCarColors.TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Itens do Orçamento", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ProCarColors.TextPrimary)
                    TextButton(onClick = onBack) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = ProCarColors.Warning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Editar Itens", color = ProCarColors.Warning, fontWeight = FontWeight.Bold)
                    }
                }

                budget.items.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.quantity}x ${item.name}", color = ProCarColors.TextPrimary, modifier = Modifier.weight(1f))
                        Text(item.totalValue.toCurrency(), color = ProCarColors.TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = ProCarColors.TextPrimary.copy(alpha = 0.3f), modifier = Modifier.padding(vertical = 4.dp))
                }

                // Fotos do veículo (avarias, painel...): vão junto no PDF
                VehiclePhotosSection(budgetId = budget.id, editable = true)

                // Campos opcionais: o orçamento já pode ser confirmado sem preenchê-los
                BudgetTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    label = "Observações (opcional)",
                    minLines = 2
                )
                BudgetTextField(
                    value = estimatedDays,
                    onValueChange = { estimatedDays = it },
                    label = "Prazo estimado (opcional, ex: 3 dias)"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = appCardColors()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Desconto Especial", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)

                            Surface(
                                color = ProCarColors.SurfaceHigh,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                            ) {
                                Row(modifier = Modifier.padding(4.dp)) {
                                    Surface(
                                        color = if (!isPercentage) ProCarColors.Primary else Color.Transparent,
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                        modifier = Modifier.clickable {
                                            isPercentage = false
                                            calculateAndApplyDiscount(discountStr, false)
                                        }
                                    ) {
                                        Text(
                                            "R$",
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (!isPercentage) ProCarColors.OnPrimary else ProCarColors.TextPrimary
                                        )
                                    }
                                    Surface(
                                        color = if (isPercentage) ProCarColors.Primary else Color.Transparent,
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                        modifier = Modifier.clickable {
                                            isPercentage = true
                                            calculateAndApplyDiscount(discountStr, true)
                                        }
                                    ) {
                                        Text(
                                            "%",
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isPercentage) ProCarColors.OnPrimary else ProCarColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = discountStr,
                            onValueChange = {
                                discountStr = it
                                calculateAndApplyDiscount(it, isPercentage)
                            },
                            label = { Text(if (isPercentage) "Percentual do desconto (%)" else "Valor do desconto (R$)", color = ProCarColors.TextSecondary) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = ProCarColors.TextPrimary,
                                unfocusedTextColor = ProCarColors.TextPrimary,
                                focusedBorderColor = ProCarColors.Primary,
                                unfocusedBorderColor = ProCarColors.Outline,
                                focusedContainerColor = ProCarColors.SurfaceHigh,
                                unfocusedContainerColor = ProCarColors.SurfaceHigh
                            ),
                            singleLine = true
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = ProCarColors.Primary.copy(alpha = 0.9f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // RF-005: subtotal de peças e de mão de obra (só aparece o tipo que existe no orçamento)
                        if (budget.partsSubTotal > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Peças:", color = ProCarColors.OnPrimary)
                                Text(budget.partsSubTotal.toCurrency(), color = ProCarColors.OnPrimary)
                            }
                        }
                        if (budget.laborSubTotal > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Mão de obra:", color = ProCarColors.OnPrimary)
                                Text(budget.laborSubTotal.toCurrency(), color = ProCarColors.OnPrimary)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sub-total:", color = ProCarColors.OnPrimary)
                            Text(budget.subTotal.toCurrency(), color = ProCarColors.OnPrimary)
                        }
                        if (budget.appliedDiscount > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Desconto:", color = ProCarColors.OnPrimary)
                                Text("- ${budget.appliedDiscount.toCurrency()}", color = ProCarColors.OnPrimary)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ProCarColors.OnPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TOTAL FINAL", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = ProCarColors.OnPrimary)
                            Text(budget.totalValue.toCurrency(), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = ProCarColors.OnPrimary)
                        }
                    }
                }

                Button(
                    onClick = {
                        if (!isLoading) {
                            isLoading = true
                            // Sem tela de "dados do orçamento": o nome do serviço vem do primeiro item
                            val serviceName = budget.serviceName.ifBlank { budget.items.firstOrNull()?.name ?: "Serviço" }
                            viewModel.updateBudgetInfo(serviceName, observations.trim(), budget.date, estimatedDays.trim())
                            viewModel.finalizeBudget()
                            onConfirm()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = ProCarColors.OnAccent),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ProCarColors.OnPrimary)
                    } else {
                        Text("Confirmar e Gerar Orçamento", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
