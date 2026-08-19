package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
fun ItemSelectionScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val budget by viewModel.currentBudget.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Itens do Orçamento", color = Color.White, fontWeight = FontWeight.Bold) },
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
                    Text("+", fontSize = 24.sp)
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (budget.items.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Nenhum item adicionado", color = Color.White)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(budget.items) { item ->
                            ItemCard(item = item, onDelete = { viewModel.removeItem(item) })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    enabled = budget.items.isNotEmpty()
                ) {
                    Text("Revisar Orçamento", fontWeight = FontWeight.Bold)
                }
            }

            if (showDialog) {
                AddItemDialog(
                    onDismiss = { showDialog = false },
                    onAdd = { item ->
                        viewModel.addItem(item)
                        showDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun ItemCard(item: BudgetItem, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black)
                if (item.type == ItemType.PECA) {
                    Text("PEÇA - Qtd: ${item.quantity} x R$ %.2f".format(item.value), fontSize = 12.sp, color = Color.DarkGray)
                    Text("Lucro: R$ %.2f".format(item.totalProfit), fontSize = 12.sp, color = Color(0xFF43A047))
                } else {
                    Text("SERVIÇO - Mão de obra", fontSize = 12.sp, color = Color.DarkGray)
                }
                if (item.deadline.isNotEmpty()) {
                    Text("Prazo: ${item.deadline}", fontSize = 12.sp, color = Color(0xFF1976D2))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("R$ %.2f".format(item.totalValue), fontWeight = FontWeight.ExtraBold, color = Color.Black)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935))
                }
            }
        }
    }
}

@Composable
fun AddItemDialog(onDismiss: () -> Unit, onAdd: (BudgetItem) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ItemType.SERVICO) }
    
    var servicePriceStr by remember { mutableStateOf("") }
    var costPriceStr by remember { mutableStateOf("") }
    var profitStr by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("1") }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == ItemType.SERVICO) "Novo Serviço" else "Nova Peça") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = type == ItemType.SERVICO, onClick = { type = ItemType.SERVICO })
                    Text("Serviço")
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(selected = type == ItemType.PECA, onClick = { type = ItemType.PECA })
                    Text("Peça")
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == ItemType.SERVICO) {
                    OutlinedTextField(
                        value = servicePriceStr,
                        onValueChange = { servicePriceStr = it },
                        label = { Text("Mão de Obra (R$)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = costPriceStr,
                            onValueChange = { costPriceStr = it },
                            label = { Text("Custo") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = profitStr,
                            onValueChange = { profitStr = it },
                            label = { Text("Lucro") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Quantidade") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                OutlinedTextField(
                    value = deadline,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 8) deadline = digits
                    },
                    label = { Text("Prazo Estimado") },
                    placeholder = { Text("DD/MM/AAAA") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = DateVisualTransformation()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    val finalItem = if (type == ItemType.SERVICO) {
                        val price = servicePriceStr.toDoubleOrNull() ?: 0.0
                        BudgetItem(name = name, type = type, value = price, quantity = 1, deadline = deadline)
                    } else {
                        val cost = costPriceStr.toDoubleOrNull() ?: 0.0
                        val prof = profitStr.toDoubleOrNull() ?: 0.0
                        val qty = qtyStr.toIntOrNull() ?: 1
                        BudgetItem(
                            name = name, 
                            type = type, 
                            value = cost + prof, 
                            costPrice = cost, 
                            profit = prof, 
                            quantity = qty,
                            deadline = deadline
                        )
                    }
                    onAdd(finalItem)
                }
            }) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
