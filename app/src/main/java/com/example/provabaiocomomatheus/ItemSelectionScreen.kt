package com.example.provabaiocomomatheus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
    val currentUser by viewModel.currentUser.collectAsState()
    // RN-008: custo e lucro são informação financeira, o atendente não vê
    val canSeeProfit = currentUser?.role != UserRole.ATENDENTE
    var showDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<BudgetItem?>(null) }
    var itemToDelete by remember { mutableStateOf<BudgetItem?>(null) }

    // Excluir item muda o valor do orçamento: confirma para não perder um item com um toque sem querer
    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Remover item?", fontWeight = FontWeight.Bold) },
            text = { Text("“${target.name}” será removido do orçamento.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeItem(target)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = Color.Black)
                ) {
                    Text("Remover", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = Color.White,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Itens do Orçamento", color = Color.White, fontWeight = FontWeight.Bold) },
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
            ) {
                if (budget.items.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text("Nenhum item ainda", color = ProCarColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(
                                "Toque em “Adicionar serviço ou peça” para montar o orçamento.",
                                color = ProCarColors.TextSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(budget.items) { item ->
                            ItemCard(
                                item = item,
                                canSeeProfit = canSeeProfit,
                                onEdit = {
                                    itemToEdit = item
                                    showDialog = true
                                },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Total parcial: o funcionário vê o valor crescer a cada item
                if (budget.items.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total parcial", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                        Text(
                            budget.subTotal.toCurrency(),
                            color = ProCarColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Ação principal escrita (antes era só um "+" flutuante que cobria o botão de baixo)
                OutlinedButton(
                    onClick = {
                        itemToEdit = null
                        showDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    border = BorderStroke(1.5.dp, ProCarColors.Brand)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = ProCarColors.Brand)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Adicionar serviço ou peça", fontWeight = FontWeight.Bold, color = ProCarColors.Brand)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand),
                    enabled = budget.items.isNotEmpty()
                ) {
                    Text(
                        if (budget.items.isEmpty()) "Adicione ao menos um item" else "Revisar Orçamento",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showDialog) {
                AddItemDialog(
                    itemToEdit = itemToEdit,
                    canSeeProfit = canSeeProfit,
                    onDismiss = {
                        showDialog = false
                        itemToEdit = null
                    },
                    onSave = { item ->
                        if (itemToEdit != null) {
                            viewModel.updateItem(item)
                        } else {
                            viewModel.addItem(item)
                        }
                        showDialog = false
                        itemToEdit = null
                    }
                )
            }
        }
    }
}

@Composable
fun ItemCard(item: BudgetItem, canSeeProfit: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = appCardColors()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                if (item.type == ItemType.PECA) {
                    Text("PEÇA - Qtd: ${item.quantity} x ${item.value.toCurrency()}", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                    if (canSeeProfit) {
                        Text("Lucro: ${item.totalProfit.toCurrency()}", fontSize = 14.sp, color = ProCarColors.Success)
                    }
                } else {
                    Text("SERVIÇO - Mão de obra", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                }
                if (item.deadline.isNotEmpty()) {
                    Text("Prazo: ${item.deadline}", fontSize = 14.sp, color = ProCarColors.Info)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.totalValue.toCurrency(), fontWeight = FontWeight.ExtraBold, color = ProCarColors.TextPrimary)
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar item", tint = ProCarColors.TextSecondary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir item", tint = ProCarColors.Brand)
                }
            }
        }
    }
}

@Composable
fun AddItemDialog(
    itemToEdit: BudgetItem? = null,
    canSeeProfit: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (BudgetItem) -> Unit
) {
    var name by remember { mutableStateOf(itemToEdit?.name ?: "") }
    var type by remember { mutableStateOf(itemToEdit?.type ?: ItemType.SERVICO) }
    
    var servicePriceStr by remember { mutableStateOf(if (itemToEdit != null && itemToEdit.type == ItemType.SERVICO) itemToEdit.value.toInputString() else "") }
    var costPriceStr by remember { mutableStateOf(if (itemToEdit != null && itemToEdit.type == ItemType.PECA) itemToEdit.costPrice.toInputString() else "") }
    var profitStr by remember { mutableStateOf(if (itemToEdit != null && itemToEdit.type == ItemType.PECA) itemToEdit.profit.toInputString() else "") }
    var qtyStr by remember { mutableStateOf(if (itemToEdit != null) itemToEdit.quantity.toString() else "1") }
    var salePriceStr by remember { mutableStateOf(if (itemToEdit != null && itemToEdit.type == ItemType.PECA) itemToEdit.value.toInputString() else "") }
    var deadline by remember { mutableStateOf(itemToEdit?.deadline ?: "") }

    // Item de R$ 0,00 quase sempre é engano de digitação: só habilita "Adicionar" com preço maior que zero
    val priceOk = when {
        type == ItemType.SERVICO -> (servicePriceStr.parseMoney() ?: 0.0) > 0.0
        canSeeProfit -> ((costPriceStr.parseMoney() ?: 0.0) + (profitStr.parseMoney() ?: 0.0)) > 0.0
        else -> (salePriceStr.parseMoney() ?: 0.0) > 0.0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (itemToEdit != null) "Editar Item" else if (type == ItemType.SERVICO) "Novo Serviço" else "Nova Peça", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Alternador limpo de Tipo (Serviço vs Peça)
                Surface(
                    color = ProCarColors.SurfaceHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        Surface(
                            color = if (type == ItemType.SERVICO) ProCarColors.Brand else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).clickable { type = ItemType.SERVICO }
                        ) {
                            Text(
                                "Serviço",
                                modifier = Modifier.padding(vertical = 10.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                        Surface(
                            color = if (type == ItemType.PECA) ProCarColors.Brand else Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).clickable { type = ItemType.PECA }
                        ) {
                            Text(
                                "Peça",
                                modifier = Modifier.padding(vertical = 10.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do item") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (type == ItemType.SERVICO) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Troca de Óleo", "Alinhamento", "Revisão").forEach { suggestion ->
                            FilterChip(
                                selected = name == suggestion,
                                onClick = {
                                    name = suggestion
                                    if (suggestion == "Troca de Óleo") servicePriceStr = "120,00"
                                    if (suggestion == "Alinhamento") servicePriceStr = "80,00"
                                    if (suggestion == "Revisão") servicePriceStr = "350,00"
                                },
                                label = { Text(suggestion, fontSize = 13.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ProCarColors.Brand,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = servicePriceStr,
                        onValueChange = { servicePriceStr = it },
                        label = { Text("Mão de Obra (R$)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                } else {
                    if (!canSeeProfit) {
                        // Atendente informa só o preço de venda; custo e lucro ficam com gerente/proprietário
                        OutlinedTextField(
                            value = salePriceStr,
                            onValueChange = { salePriceStr = it },
                            label = { Text("Preço de venda (R$)") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    } else Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    val finalItem = if (type == ItemType.SERVICO) {
                        val price = servicePriceStr.parseMoney() ?: 0.0
                        if (itemToEdit != null) {
                            itemToEdit.copy(name = name, type = type, value = price, quantity = 1, deadline = deadline)
                        } else {
                            BudgetItem(name = name, type = type, value = price, quantity = 1, deadline = deadline)
                        }
                    } else {
                        val cost: Double
                        val prof: Double
                        val unitPrice: Double
                        if (canSeeProfit) {
                            cost = costPriceStr.parseMoney() ?: 0.0
                            prof = profitStr.parseMoney() ?: 0.0
                            unitPrice = cost + prof
                        } else {
                            unitPrice = salePriceStr.parseMoney() ?: 0.0
                            cost = itemToEdit?.costPrice ?: 0.0
                            prof = if (cost > 0) unitPrice - cost else 0.0
                        }
                        // RN-002: quantidade nunca é zero nem negativa
                        val qty = (qtyStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                        if (itemToEdit != null) {
                            itemToEdit.copy(
                                name = name,
                                type = type,
                                value = unitPrice,
                                costPrice = cost,
                                profit = prof,
                                quantity = qty,
                                deadline = deadline
                            )
                        } else {
                            BudgetItem(
                                name = name,
                                type = type,
                                value = unitPrice,
                                costPrice = cost,
                                profit = prof,
                                quantity = qty,
                                deadline = deadline
                            )
                        }
                    }
                    onSave(finalItem)
                }
            }, enabled = name.isNotBlank() && priceOk) {
                Text(if (itemToEdit != null) "Salvar" else "Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
