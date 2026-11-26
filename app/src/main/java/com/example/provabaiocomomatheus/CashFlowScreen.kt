package com.example.provabaiocomomatheus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashFlowScreen(viewModel: BudgetViewModel, onBack: () -> Unit) {
    val transactions by viewModel.transactions.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    // RF-013: saldo do dia e do mês, além do total
    val today = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) }
    val monthKey = today.substring(3)
    val todayTx = transactions.filter { it.date == today }
    val monthTx = transactions.filter { it.date.length == 10 && it.date.substring(3) == monthKey }
    val totalIn = transactions.filter { it.type == TransactionType.ENTRADA }.sumOf { it.value }
    val totalOut = transactions.filter { it.type == TransactionType.SAIDA }.sumOf { it.value }
    val balance = transactions.balance()

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Fluxo de Caixa", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = ProCarColors.Brand,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Registrar saída") }
                )
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = appCardColors()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Saldo total", fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                            Text(
                                balance.toCurrency(),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (balance >= 0) ProCarColors.Success else ProCarColors.Brand,
                                fontSize = 20.sp
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        PeriodRow("Hoje", todayTx.balance())
                        PeriodRow("Este mês", monthTx.balance())
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Entradas: ${totalIn.toCurrency()}", color = ProCarColors.Success, fontSize = 14.sp)
                            Text("Saídas: ${totalOut.toCurrency()}", color = ProCarColors.Danger, fontSize = 14.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Lançamentos", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))

                if (transactions.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Nenhuma transação registrada", color = Color.LightGray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(transactions, key = { it.id }) { transaction ->
                            val canReverse = !transaction.id.startsWith(BudgetViewModel.REVERSAL_PREFIX) &&
                                transactions.none { it.id == BudgetViewModel.REVERSAL_PREFIX + transaction.id }
                            CashTransactionCard(
                                transaction = transaction,
                                canReverse = canReverse,
                                onReverse = { viewModel.reverseTransaction(transaction) }
                            )
                        }
                    }
                }
            }

            if (showDialog) {
                AddExpenseDialog(
                    defaultDate = today,
                    onDismiss = { showDialog = false },
                    onAdd = { desc, value, category, date ->
                        viewModel.addExpense(desc, value, category, date)
                        showDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PeriodRow(label: String, value: Double) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ProCarColors.TextSecondary, fontSize = 14.sp)
        Text(
            value.toCurrency(),
            color = if (value >= 0) ProCarColors.Success else ProCarColors.Danger,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun CashTransactionCard(
    transaction: CashTransaction,
    canReverse: Boolean,
    onReverse: () -> Unit
) {
    val color = if (transaction.type == TransactionType.ENTRADA) ProCarColors.Success else ProCarColors.Danger
    val prefix = if (transaction.type == TransactionType.ENTRADA) "+" else "-"
    var showDetails by remember { mutableStateOf(false) }

    if (showDetails) {
        CashTransactionDetailDialog(
            transaction = transaction,
            canReverse = canReverse,
            onDismiss = { showDetails = false },
            onReverse = onReverse
        )
    }

    val detail = listOfNotNull(
        transaction.date.takeIf { it.isNotBlank() },
        transaction.category?.label,
        transaction.paymentMethod?.label
    ).joinToString(" · ")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDetails = true },
        colors = appCardColors()
    ) {
        ListItem(
            headlineContent = { Text(transaction.description, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(detail) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.Bold)
                    IconButtonWithTooltip(
                        onClick = { showDetails = true },
                        tooltipText = "Ver Detalhes do Lançamento"
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Ver Detalhes", tint = ProCarColors.Info)
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

/**
 * Modal de Detalhes de Lançamento de Caixa.
 */
@Composable
fun CashTransactionDetailDialog(
    transaction: CashTransaction,
    canReverse: Boolean,
    onDismiss: () -> Unit,
    onReverse: () -> Unit
) {
    var showConfirmReverse by remember { mutableStateOf(false) }
    val color = if (transaction.type == TransactionType.ENTRADA) ProCarColors.Success else ProCarColors.Danger
    val prefix = if (transaction.type == TransactionType.ENTRADA) "+" else "-"

    if (showConfirmReverse) {
        AlertDialog(
            onDismissRequest = { showConfirmReverse = false },
            title = { Text("Estornar lançamento?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(transaction.description, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                    Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.Bold)
                    Text(
                        "O estorno cria um lançamento contrário que anula este. O lançamento original " +
                            "continua no histórico por auditoria, e esta ação NÃO pode ser desfeita."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmReverse = false
                        onReverse()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = Color.Black)
                ) {
                    Text("Estornar Lançamento", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReverse = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = ProCarColors.TextPrimary,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = ProCarColors.Surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Detalhes do Lançamento", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("ID: ${transaction.id}", fontSize = 12.sp, color = ProCarColors.TextSecondary)
                    }
                    IconButtonWithTooltip(onClick = onDismiss, tooltipText = "Fechar") {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = ProCarColors.TextSecondary)
                    }
                }

                HorizontalDivider(color = ProCarColors.OutlineSoft)

                Card(
                    colors = CardDefaults.cardColors(containerColor = ProCarColors.SurfaceHigh),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("INFORMAÇÕES DA TRANSAÇÃO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Brand)

                        Text(transaction.description, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tipo:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            Text(
                                if (transaction.type == TransactionType.ENTRADA) "Entrada (Receita)" else "Saída (Despesa)",
                                color = color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Valor:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Data:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            Text(transaction.date.ifBlank { "N/A" }, color = Color.White, fontSize = 14.sp)
                        }

                        if (transaction.paymentMethod != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Forma de Pagamento:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                Text(transaction.paymentMethod.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        if (transaction.category != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Categoria de Despesa:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                Text(transaction.category.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        if (transaction.id.startsWith("orcamento_")) {
                            HorizontalDivider(color = ProCarColors.OutlineSoft, modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Origem: Venda de Orçamento Concluído",
                                color = ProCarColors.Info,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (transaction.id.startsWith(BudgetViewModel.REVERSAL_PREFIX)) {
                            HorizontalDivider(color = ProCarColors.OutlineSoft, modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                "Origem: Estorno de Auditoria",
                                color = ProCarColors.Warning,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                HorizontalDivider(color = ProCarColors.OutlineSoft)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canReverse) {
                        OutlinedButton(
                            onClick = { showConfirmReverse = true },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ProCarColors.Danger),
                            border = BorderStroke(1.dp, ProCarColors.Danger)
                        ) {
                            Text("Estornar Lançamento", fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.SurfaceHigh, contentColor = Color.White)
                    ) {
                        Text("Fechar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * RF-012: despesa com valor, data, descrição e categoria. A data já vem preenchida com hoje.
 * Entradas não são digitadas à mão: só nascem ao concluir um orçamento (RF-011).
 */
@Composable
fun AddExpenseDialog(
    defaultDate: String,
    onDismiss: () -> Unit,
    onAdd: (description: String, value: Double, category: TransactionCategory, date: String) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var valueStr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<TransactionCategory?>(null) }
    var dateDigits by remember { mutableStateOf(defaultDate.filter { it.isDigit() }) }

    val value = valueStr.parseMoney() ?: 0.0
    val dateOk = dateDigits.length == 8
    val valid = description.isNotBlank() && value > 0.0 && category != null && dateOk

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar saída") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valueStr,
                    onValueChange = { valueStr = it },
                    label = { Text("Valor (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateDigits,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 8) dateDigits = digits
                    },
                    label = { Text("Data") },
                    placeholder = { Text("DD/MM/AAAA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = DateVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoria", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TransactionCategory.values().forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { category = option }
                    ) {
                        RadioButton(selected = category == option, onClick = { category = option })
                        Text(option.label, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val date = "${dateDigits.substring(0, 2)}/${dateDigits.substring(2, 4)}/${dateDigits.substring(4, 8)}"
                    onAdd(description.trim(), value, category!!, date)
                },
                enabled = valid
            ) { Text("Registrar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
