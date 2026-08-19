package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
fun CashFlowScreen(viewModel: BudgetViewModel, onBack: () -> Unit) {
    val transactions by viewModel.transactions.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    val totalIn = transactions.filter { it.type == TransactionType.ENTRADA }.sumOf { it.value }
    val totalOut = transactions.filter { it.type == TransactionType.SAIDA }.sumOf { it.value }
    val balance = totalIn - totalOut

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Fluxo de Caixa", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Saldo Atual", fontWeight = FontWeight.Bold, color = Color.Black)
                            Text(
                                balance.toCurrency(),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (balance >= 0) Color(0xFF43A047) else Color(0xFFE53935),
                                fontSize = 20.sp
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Entradas: ${totalIn.toCurrency()}", color = Color(0xFF43A047), fontSize = 14.sp)
                            Text("Saídas: ${totalOut.toCurrency()}", color = Color(0xFFE53935), fontSize = 14.sp)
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
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(transactions) { transaction ->
                            CashTransactionCard(transaction, onDelete = { viewModel.deleteTransaction(transaction.id) })
                        }
                    }
                }
            }

            if (showDialog) {
                AddTransactionDialog(
                    onDismiss = { showDialog = false },
                    onAdd = { desc, valStr, type, date ->
                        viewModel.addTransaction(CashTransaction(description = desc, value = valStr.toDoubleOrNull() ?: 0.0, type = type, date = date))
                        showDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun CashTransactionCard(transaction: CashTransaction, onDelete: () -> Unit) {
    val color = if (transaction.type == TransactionType.ENTRADA) Color(0xFF43A047) else Color(0xFFE53935)
    val prefix = if (transaction.type == TransactionType.ENTRADA) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
    ) {
        ListItem(
            headlineContent = { Text(transaction.description, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(transaction.date) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$prefix ${transaction.value.toCurrency()}", color = color, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935))
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
fun AddTransactionDialog(onDismiss: () -> Unit, onAdd: (String, String, TransactionType, String) -> Unit) {
    var description by remember { mutableStateOf("") }
    var valueStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.SAIDA) }
    var date by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Lançamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") })
                OutlinedTextField(value = valueStr, onValueChange = { valueStr = it }, label = { Text("Valor") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(
                    value = date,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 8) date = digits
                    },
                    label = { Text("Data") },
                    placeholder = { Text("DD/MM/AAAA") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = DateVisualTransformation()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = type == TransactionType.ENTRADA, onClick = { type = TransactionType.ENTRADA })
                    Text("Entrada")
                    Spacer(modifier = Modifier.width(8.dp))
                    RadioButton(selected = type == TransactionType.SAIDA, onClick = { type = TransactionType.SAIDA })
                    Text("Saída")
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (description.isNotBlank()) onAdd(description, valueStr, type, date) }) { Text("Adicionar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
