// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

@Composable
fun OfficeBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProCarColors.Background)
    ) {
        // Gradiente radial sutil sobre o fundo do tema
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
            focusedBorderColor = ProCarColors.Primary,
            unfocusedBorderColor = ProCarColors.Outline,
            focusedContainerColor = ProCarColors.Surface,
            unfocusedContainerColor = ProCarColors.Surface
        ),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = minLines == 1
    )
}

/**
 * Valor para digitar num campo, no padrão brasileiro e sem símbolo: 120.0 -> "120,00".
 * O [parseMoney] lê de volta sem perder nada.
 */
fun Double.toInputString(): String = String.format(Locale.forLanguageTag("pt-BR"), "%.2f", this)

/**
 * ÚNICO formatador de dinheiro do app (telas, PDF e caixa), no padrão brasileiro: R$ 1.250,50.
 * Não depende do idioma do celular.
 */
fun Double.toCurrency(): String {
    return java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(this)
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
    userRole: UserRole = UserRole.ATENDENTE,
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
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = ProCarColors.OnAccent)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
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
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = ProCarColors.OnAccent)
                ) {
                    Text("Reprovar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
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
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = ProCarColors.OnAccent)
                ) {
                    Text("Aprovar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApproveDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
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
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Warning, contentColor = ProCarColors.OnAccent)
                ) {
                    Text("Editar mesmo assim", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditWarning = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
        )
    }

    val statusColor = budget.status.color()

    // RN-008: decidir (aprovar/reprovar/concluir) e ver custo/lucro são da gerência
    val canDecide = userRole.can(Permission.DECIDE_BUDGETS)
    val canSeeProfit = userRole.can(Permission.VIEW_COST_PROFIT)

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
                        color = ProCarColors.TextPrimary,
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
                Text(text = "Placa: ${budget.client?.plate?.formatPlate() ?: "N/A"}", fontSize = 14.sp, color = ProCarColors.TextSecondary)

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
                        if (canSeeProfit) {
                            Text(
                                text = "Lucro: ${budget.totalProfit.toCurrency()}",
                                fontSize = 14.sp,
                                color = ProCarColors.Success
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButtonWithTooltip(
                            onClick = onClick,
                            tooltipText = "Ver Detalhes do Orçamento"
                        ) {
                            Icon(Icons.Default.Info, contentDescription = "Ver Detalhes", tint = ProCarColors.Info)
                        }

                        if (budget.status.isEditable) {
                            IconButtonWithTooltip(
                                onClick = { if (budget.status == BudgetStatus.ENVIADO) showEditWarning = true else onEdit() },
                                tooltipText = "Editar Orçamento"
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar", tint = ProCarColors.TextSecondary)
                            }
                        }

                        // Concluído nunca é excluído (já gerou caixa); aprovado/reprovado só a gerência exclui
                        val canDelete = budget.status != BudgetStatus.CONCLUIDO &&
                            (budget.status.isEditable || userRole.can(Permission.DELETE_DECIDED_BUDGETS))
                        if (canDelete) {
                            IconButtonWithTooltip(
                                onClick = { showDeleteDialog = true },
                                tooltipText = "Excluir Orçamento"
                            ) {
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
                            colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = ProCarColors.OnAccent)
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
                        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Concluded, contentColor = ProCarColors.OnAccent)
                    ) {
                        Text("Concluir serviço", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

/** Componente auxiliar de botão de ícone com Tooltip ao passar o mouse. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconButtonWithTooltip(
    onClick: () -> Unit,
    tooltipText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = ProCarColors.SurfaceHigh,
                contentColor = ProCarColors.TextPrimary
            ) {
                Text(tooltipText, fontSize = 12.sp)
            }
        },
        state = rememberTooltipState()
    ) {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled
        ) {
            content()
        }
    }
}

/**
 * Detalhes do orçamento. Permite ao gerente e ao proprietário conferir custos, lucro, itens,
 * observações e histórico antes de aprovar ou concluir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDetailDialog(
    budget: Budget,
    userRole: UserRole,
    onDismiss: () -> Unit,
    onApprove: () -> Unit = {},
    onReject: () -> Unit = {},
    onConclude: () -> Unit = {},
    onEdit: () -> Unit = {},
    onSharePdf: () -> Unit = {}
) {
    // RN-008: decidir (aprovar/reprovar/concluir) e ver custo/lucro são da gerência
    val canDecide = userRole.can(Permission.DECIDE_BUDGETS)
    val canSeeProfit = userRole.can(Permission.VIEW_COST_PROFIT)
    val statusColor = budget.status.color()

    val totalCost = budget.items.sumOf { it.costPrice * it.quantity }
    val totalProfit = budget.totalProfit
    val marginPercentage = if (budget.totalValue > 0) (totalProfit / budget.totalValue) * 100 else 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = ProCarColors.Surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Cabeçalho fixo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Detalhes do Orçamento",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProCarColors.TextPrimary
                        )
                        Text(
                            text = "ID: ${budget.id.take(8).uppercase()} · Data: ${budget.date}",
                            fontSize = 12.sp,
                            color = ProCarColors.TextSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = statusColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = budget.status.label,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButtonWithTooltip(
                            onClick = onDismiss,
                            tooltipText = "Fechar"
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = ProCarColors.TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = ProCarColors.OutlineSoft)
                Spacer(modifier = Modifier.height(12.dp))

                // Conteúdo rolável; o weight mantém o rodapé visível
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Cliente e veículo
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ProCarColors.SurfaceHigh),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CLIENTE & VEÍCULO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Primary)
                            Text("Cliente: ${budget.client?.name.orEmpty().ifBlank { "N/A" }}", color = ProCarColors.TextPrimary, fontWeight = FontWeight.Medium)
                            if (!budget.client?.phone.isNullOrBlank()) {
                                Text("Telefone: ${budget.client?.phone}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            }
                            if (!budget.client?.email.isNullOrBlank()) {
                                Text("E-mail: ${budget.client?.email}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            }
                            HorizontalDivider(color = ProCarColors.OutlineSoft, modifier = Modifier.padding(vertical = 4.dp))
                            Text("Veículo: ${budget.client?.vehicle.orEmpty().ifBlank { "N/A" }}", color = ProCarColors.TextPrimary, fontWeight = FontWeight.Medium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Placa: ${budget.client?.plate?.formatPlate() ?: "N/A"}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                if (!budget.client?.year.isNullOrBlank()) {
                                    Text("Ano: ${budget.client?.year}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                }
                                if (!budget.client?.mileage.isNullOrBlank()) {
                                    Text("KM: ${budget.client?.mileage}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                }
                            }
                            if (budget.serviceName.isNotBlank()) {
                                Text("Serviço Principal: ${budget.serviceName}", color = ProCarColors.Info, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Resumo financeiro
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ProCarColors.SurfaceHigh),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("RESUMO FINANCEIRO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Primary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                Text(budget.subTotal.toCurrency(), color = ProCarColors.TextPrimary, fontSize = 14.sp)
                            }
                            if (budget.appliedDiscount > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Desconto Aplicado:", color = ProCarColors.Warning, fontSize = 14.sp)
                                    Text("- ${budget.appliedDiscount.toCurrency()}", color = ProCarColors.Warning, fontSize = 14.sp)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Valor Total:", color = ProCarColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(budget.totalValue.toCurrency(), color = ProCarColors.Info, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            }

                            if (canSeeProfit) {
                                HorizontalDivider(color = ProCarColors.OutlineSoft, modifier = Modifier.padding(vertical = 4.dp))
                                Text("ANÁLISE DE RENTABILIDADE (GERÊNCIA)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Success)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Custo Total Estimado:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                    Text(totalCost.toCurrency(), color = ProCarColors.TextPrimary, fontSize = 14.sp)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Lucro Estimado:", color = ProCarColors.Success, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        "${totalProfit.toCurrency()} (${String.format(Locale.getDefault(), "%.1f", marginPercentage)}%)",
                                        color = ProCarColors.Success,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    // Peças e serviços
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PEÇAS E SERVIÇOS (${budget.items.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Primary)
                        if (budget.items.isEmpty()) {
                            Text("Nenhum item adicionado a este orçamento.", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                        } else {
                            budget.items.forEach { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = ProCarColors.SurfaceHigh),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = if (item.type == ItemType.PECA) ProCarColors.Primary.copy(alpha = 0.2f) else ProCarColors.Info.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (item.type == ItemType.PECA) "PEÇA" else "SERVIÇO",
                                                    color = if (item.type == ItemType.PECA) ProCarColors.Primary else ProCarColors.Info,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = item.totalValue.toCurrency(),
                                                fontWeight = FontWeight.Bold,
                                                color = ProCarColors.TextPrimary,
                                                fontSize = 15.sp
                                            )
                                        }

                                        Text(text = item.name, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary, fontSize = 15.sp)
                                        Text(
                                            text = "${item.quantity}x de ${item.value.toCurrency()}",
                                            color = ProCarColors.TextSecondary,
                                            fontSize = 13.sp
                                        )

                                        if (item.deadline.isNotBlank()) {
                                            Text("Prazo do item: ${item.deadline}", color = ProCarColors.Warning, fontSize = 12.sp)
                                        }

                                        if (canSeeProfit) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "Custo un.: ${item.costPrice.toCurrency()}",
                                                    color = ProCarColors.TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    "Lucro item: ${item.totalProfit.toCurrency()}",
                                                    color = ProCarColors.Success,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Fotos do veículo: ainda dá para anexar enquanto o orçamento está em aberto
                    VehiclePhotosSection(budgetId = budget.id, editable = budget.status.isEditable)

                    // Observações e prazo
                    if (budget.observations.isNotBlank() || budget.estimatedDays.isNotBlank()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ProCarColors.SurfaceHigh),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("OBSERVAÇÕES & PRAZO ESTACIONAL", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Primary)
                                if (budget.estimatedDays.isNotBlank()) {
                                    Text("Prazo Estimado: ${budget.estimatedDays} dias", color = ProCarColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                if (budget.observations.isNotBlank()) {
                                    Text("Observações Técnicas:", color = ProCarColors.TextSecondary, fontSize = 13.sp)
                                    Text(budget.observations, color = ProCarColors.TextPrimary, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    // Histórico de status
                    if (budget.statusHistory.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("HISTÓRICO DE AUDITORIA", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Primary)
                            budget.statusHistory.forEach { change ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${change.status.label} (${change.userName.ifBlank { "Sistema" }})", color = ProCarColors.TextSecondary, fontSize = 13.sp)
                                    Text(change.date, color = ProCarColors.TextSecondary, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = ProCarColors.OutlineSoft)
                Spacer(modifier = Modifier.height(12.dp))

                // Rodapé fixo com as ações
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canDecide && budget.status.isOpen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onReject,
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ProCarColors.Danger),
                                border = BorderStroke(1.dp, ProCarColors.Danger)
                            ) {
                                Text("Reprovar", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onApprove,
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Success, contentColor = ProCarColors.OnAccent)
                            ) {
                                Text("Aprovar", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (canDecide && budget.status == BudgetStatus.APROVADO) {
                        Button(
                            onClick = onConclude,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Concluded, contentColor = ProCarColors.OnAccent)
                        ) {
                            Text("Concluir Serviço", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSharePdf,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ProCarColors.Info),
                            border = BorderStroke(1.dp, ProCarColors.Info)
                        ) {
                            Text("Ver / Enviar PDF", fontWeight = FontWeight.SemiBold)
                        }

                        if (budget.status.isEditable) {
                            Button(
                                onClick = onEdit,
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary)
                            ) {
                                Text("Editar Orçamento", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}


/**
 * Protege uma tela inteira pela permissão (RN-008). Mesmo que alguém chegue à rota por um caminho
 * inesperado (voltar, link, sessão trocada), quem não tem acesso vê o aviso e não o conteúdo.
 */
@Composable
fun PermissionGate(
    viewModel: BudgetViewModel,
    permission: Permission,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    if (user.can(permission)) content() else AccessDeniedScreen(permission, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessDeniedScreen(permission: Permission, onBack: () -> Unit) {
    OfficeBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = ProCarColors.Warning,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text("Acesso restrito", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                permission.deniedMessage(),
                fontSize = 15.sp,
                color = ProCarColors.TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary, contentColor = ProCarColors.OnPrimary)
            ) {
                Text("Voltar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Barra superior padrão do ProCar: grafite nos dois temas, com "voltar" opcional. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProCarTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(title, color = ProCarColors.OnTopBar, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = ProCarColors.OnTopBar)
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = ProCarColors.TopBar)
    )
}

/** Cor de cada status do orçamento (tarja, selo e filtros). */
@Composable
fun BudgetStatus.color(): androidx.compose.ui.graphics.Color = when (this) {
    BudgetStatus.RASCUNHO -> ProCarColors.Draft
    BudgetStatus.ENVIADO -> ProCarColors.Info
    BudgetStatus.PENDENTE -> ProCarColors.Warning
    BudgetStatus.APROVADO -> ProCarColors.Success
    BudgetStatus.REPROVADO -> ProCarColors.Danger
    BudgetStatus.CONCLUIDO -> ProCarColors.Concluded
}
