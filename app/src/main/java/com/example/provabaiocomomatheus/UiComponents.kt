package com.example.provabaiocomomatheus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun OfficeBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProCarColors.Background)
    ) {
        // Gradiente radial sutil e moderno (estilo SaaS automotivo)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ProCarColors.BackgroundGlow, ProCarColors.Background),
                        radius = 1400f
                    )
                )
        )
        content()
    }
}

/** Campo de texto padrão dos formulários (usado, por exemplo, nas observações da revisão). */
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
        label = { Text(label, color = ProCarColors.TextSecondary) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ProCarColors.Brand,
            unfocusedBorderColor = ProCarColors.Outline,
            focusedContainerColor = ProCarColors.Surface,
            unfocusedContainerColor = ProCarColors.Surface
        ),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = minLines == 1
    )
}

fun Double.toCurrency(): String {
    return String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", this)
}

/**
 * Cartão de orçamento. As decisões (aprovar, reprovar, concluir) são botões escritos, não só ícones,
 * para ninguém confundir o que cada um faz. Atendente não decide (RN-008): só edita e exclui.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCard(
    budget: Budget,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onApprove: () -> Unit,
    onConclude: () -> Unit,
    onEdit: () -> Unit,
    userRole: UserRole = UserRole.PROPRIETARIO,
    onReject: () -> Unit = {}
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var showApproveDialog by remember { mutableStateOf(false) }
    var showEditWarning by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Excluir Orçamento", fontWeight = FontWeight.Bold) },
            text = { Text("Tem certeza que deseja excluir este orçamento? Esta ação não pode ser desfeita.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reprovar orçamento?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "O orçamento de ${budget.client?.name ?: "cliente"} será marcado como reprovado " +
                        "e não poderá mais ser alterado."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRejectDialog = false
                        onReject()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = Color.Black)
                ) {
                    Text("Reprovar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    // Aprovar não tem volta (o orçamento deixa de ser editável): confirma antes
    if (showApproveDialog) {
        AlertDialog(
            onDismissRequest = { showApproveDialog = false },
            title = { Text("Aprovar orçamento?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Aprovar o orçamento de ${budget.client?.name ?: "cliente"} no valor de " +
                        "${budget.totalValue.toCurrency()}? Depois de aprovado ele não pode mais ser editado."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApproveDialog = false
                        onApprove()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = Color.Black)
                ) {
                    Text("Aprovar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApproveDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    // O cliente já recebeu o PDF: avisa que mudar valores exige reenviar
    if (showEditWarning) {
        AlertDialog(
            onDismissRequest = { showEditWarning = false },
            title = { Text("Orçamento já enviado", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Este orçamento já foi enviado ao cliente. Se você alterar itens ou valores, " +
                        "lembre de enviar o PDF novamente."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditWarning = false
                        onEdit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Warning, contentColor = Color.Black)
                ) {
                    Text("Editar mesmo assim", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditWarning = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    val statusColor = when (budget.status) {
        BudgetStatus.RASCUNHO -> ProCarColors.Draft
        BudgetStatus.ENVIADO -> ProCarColors.Info
        BudgetStatus.PENDENTE -> ProCarColors.Warning
        BudgetStatus.APROVADO -> ProCarColors.Success
        BudgetStatus.REPROVADO -> ProCarColors.Danger
        BudgetStatus.CONCLUIDO -> ProCarColors.Concluded
    }

    val canDecide = userRole != UserRole.ATENDENTE

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ProCarColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        ) {
            // Tarja lateral colorida de status
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(statusColor)
            )

            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = budget.client?.name ?: "N/A",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = statusColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = budget.status.label,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Serviço: ${budget.serviceName}", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                Text(text = "Placa: ${budget.client?.plate ?: "N/A"}", fontSize = 14.sp, color = ProCarColors.TextSecondary)

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total: ${budget.totalValue.toCurrency()}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ProCarColors.Info
                        )
                        if (canDecide) {
                            Text(
                                text = "Lucro: ${budget.totalProfit.toCurrency()}",
                                fontSize = 14.sp,
                                color = ProCarColors.Success
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (budget.status.isEditable) {
                            IconButton(onClick = { if (budget.status == BudgetStatus.ENVIADO) showEditWarning = true else onEdit() }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar", tint = ProCarColors.TextSecondary)
                            }
                        }

                        // Orçamento concluído já gerou entrada no caixa: não pode ser excluído
                        if (budget.status != BudgetStatus.CONCLUIDO) {
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = ProCarColors.Danger)
                            }
                        }
                    }
                }

                // Decisões: botões com texto, só para gerente e proprietário
                if (canDecide && budget.status.isOpen) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = ProCarColors.OutlineSoft)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showRejectDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ProCarColors.Danger),
                            border = BorderStroke(1.dp, ProCarColors.Danger)
                        ) {
                            Text("Reprovar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Button(
                            onClick = { showApproveDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = Color.Black)
                        ) {
                            Text("Aprovar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                } else if (canDecide && budget.status == BudgetStatus.APROVADO) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = ProCarColors.OutlineSoft)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onConclude,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Concluded, contentColor = Color.Black)
                    ) {
                        Text("Concluir serviço", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
