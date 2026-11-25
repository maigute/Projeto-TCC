package com.example.provabaiocomomatheus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun CashTransactionCard(transaction: CashTransaction, canReverse: Boolean, onReverse: () -> Unit) {
    val color = if (transaction.type == TransactionType.ENTRADA) ProCarColors.Success else ProCarColors.Danger
    val prefix = if (transaction.type == TransactionType.ENTRADA) "+" else "-"
    var showConfirm by remember { mutableStateOf(false) }

    // Estorno não tem volta: pede confirmação para ninguém estornar com um toque sem querer
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Estornar lançamento?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(transaction.description, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                    Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.Bold)
                    Text(
                        "O estorno cria um lançamento contrário que anula este. O lançamento original " +
                            "continua no histórico, e esta ação NÃO pode ser desfeita."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirm = false
                        onReverse()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = Color.Black)
                ) {
                    Text("Estornar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = ProCarColors.TextPrimary,
            textContentColor = ProCarColors.TextSecondary
        )
    }
    val detail = listOfNotNull(
        transaction.date.takeIf { it.isNotBlank() },
        transaction.category?.label,
        transaction.paymentMethod?.label
    ).joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = appCardColors()
    ) {
        ListItem(
            headlineContent = { Text(transaction.description, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(detail) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.Bold)
                    if (canReverse) {
                        TextButton(onClick = { showConfirm = true }) {
                            Text("Estornar", color = ProCarColors.Brand)
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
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
