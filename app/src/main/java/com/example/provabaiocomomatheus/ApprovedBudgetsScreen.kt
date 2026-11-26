package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** RF-011: a forma de pagamento é informada ao concluir e vai junto com a entrada no caixa. */
@Composable
private fun ConcludeDialog(budget: Budget, onDismiss: () -> Unit, onConfirm: (PaymentMethod) -> Unit) {
    var selected by remember { mutableStateOf<PaymentMethod?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Concluir serviço") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${budget.client?.name ?: "Cliente"} · ${budget.totalValue.toCurrency()}", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Forma de pagamento", fontSize = 14.sp)
                PaymentMethod.values().forEach { method ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { selected = method }
                    ) {
                        RadioButton(selected = selected == method, onClick = { selected = method })
                        Text(method.label, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { selected?.let(onConfirm) }, enabled = selected != null) {
                Text("Concluir e lançar no caixa")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovedBudgetsScreen(
    viewModel: BudgetViewModel, 
    onBack: () -> Unit, 
    onSelectBudget: (String) -> Unit,
    onEditBudget: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    // Orçamento concluído também precisa ser consultável: ele gerou entrada no caixa
    var statusFilter by remember { mutableStateOf(BudgetStatus.APROVADO) }
    var budgetToConclude by remember { mutableStateOf<Budget?>(null) }
    var selectedBudgetForDetails by remember { mutableStateOf<Budget?>(null) }

    // Mais novos primeiro; a busca ignora acento e aceita cliente, placa, telefone, veículo ou serviço
    val filteredBudgets = budgets
        .sortedByDescending { it.dateMillis() }
        .filter { it.status == statusFilter && it.matchesSearch(searchQuery) }

    budgetToConclude?.let { target ->
        ConcludeDialog(
            budget = target,
            onDismiss = { budgetToConclude = null },
            onConfirm = { method ->
                viewModel.updateBudgetStatus(target.id, BudgetStatus.CONCLUIDO, method)
                budgetToConclude = null
            }
        )
    }

    selectedBudgetForDetails?.let { target ->
        BudgetDetailDialog(
            budget = target,
            userRole = currentUser?.role ?: UserRole.PROPRIETARIO,
            onDismiss = { selectedBudgetForDetails = null },
            onApprove = {
                viewModel.updateBudgetStatus(target.id, BudgetStatus.APROVADO)
                selectedBudgetForDetails = null
            },
            onReject = {
                viewModel.updateBudgetStatus(target.id, BudgetStatus.REPROVADO)
                selectedBudgetForDetails = null
            },
            onConclude = {
                selectedBudgetForDetails = null
                budgetToConclude = target
            },
            onEdit = {
                viewModel.loadBudgetForEditing(target)
                selectedBudgetForDetails = null
                onEditBudget()
            },
            onSharePdf = {
                selectedBudgetForDetails = null
                onSelectBudget(target.id)
            }
        )
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Histórico de Orçamentos", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cliente, placa, telefone ou serviço...", color = ProCarColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ProCarColors.TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.Black.copy(alpha = 0.3f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.3f),
                        focusedBorderColor = ProCarColors.Brand
                    ),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == BudgetStatus.APROVADO,
                        onClick = { statusFilter = BudgetStatus.APROVADO },
                        label = { Text("Aprovados", fontSize = 14.sp) }
                    )
                    FilterChip(
                        selected = statusFilter == BudgetStatus.CONCLUIDO,
                        onClick = { statusFilter = BudgetStatus.CONCLUIDO },
                        label = { Text("Concluídos", fontSize = 14.sp) }
                    )
                    FilterChip(
                        selected = statusFilter == BudgetStatus.REPROVADO,
                        onClick = { statusFilter = BudgetStatus.REPROVADO },
                        label = { Text("Reprovados", fontSize = 14.sp) }
                    )
                }

                if (filteredBudgets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(64.dp), tint = ProCarColors.TextSecondary)
                            Text(
                                "Nenhum orçamento ${statusFilter.label.lowercase()}",
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp
                            )
                            Text(
                                when (statusFilter) {
                                    BudgetStatus.APROVADO -> "Aprove orçamentos pendentes para exibi-los aqui"
                                    BudgetStatus.CONCLUIDO -> "Conclua orçamentos aprovados para exibi-los aqui"
                                    else -> "Orçamentos reprovados aparecem aqui"
                                },
                                color = ProCarColors.TextSecondary, fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredBudgets, key = { it.id }) { budget ->
                            BudgetCard(
                                budget = budget,
                                onClick = { selectedBudgetForDetails = budget },
                                onDelete = { viewModel.deleteBudget(budget.id) },
                                onApprove = { },
                                onConclude = { budgetToConclude = budget },
                                onEdit = {
                                    viewModel.loadBudgetForEditing(budget)
                                    onEditBudget()
                                },
                                userRole = currentUser?.role ?: UserRole.PROPRIETARIO
                            )
                        }
                    }
                }
            }
        }
    }
}
