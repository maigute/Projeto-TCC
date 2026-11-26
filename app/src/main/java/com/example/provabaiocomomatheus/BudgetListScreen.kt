package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetListScreen(
    viewModel: BudgetViewModel, 
    onBack: () -> Unit, 
    onSelectBudget: (String) -> Unit,
    onEditBudget: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedBudgetForDetails by remember { mutableStateOf<Budget?>(null) }

    // Mais novos primeiro; a busca ignora acento e aceita cliente, placa, telefone, veículo ou serviço
    val filteredBudgets = budgets
        .sortedByDescending { it.dateMillis() }
        .filter { it.status.isOpen && it.matchesSearch(searchQuery) }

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
                viewModel.updateBudgetStatus(target.id, BudgetStatus.CONCLUIDO)
                selectedBudgetForDetails = null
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
                    title = { Text("Orçamentos Pendentes", color = Color.White, fontWeight = FontWeight.Bold) },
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
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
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

                if (filteredBudgets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(64.dp), tint = ProCarColors.TextSecondary)
                            Text("Nenhum orçamento pendente", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Crie um novo orçamento no menu principal", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredBudgets) { budget ->
                            BudgetCard(
                                budget = budget,
                                onClick = { selectedBudgetForDetails = budget },
                                onDelete = { viewModel.deleteBudget(budget.id) },
                                onApprove = { viewModel.updateBudgetStatus(budget.id, BudgetStatus.APROVADO) },
                                onReject = { viewModel.updateBudgetStatus(budget.id, BudgetStatus.REPROVADO) },
                                onConclude = { viewModel.updateBudgetStatus(budget.id, BudgetStatus.CONCLUIDO) },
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
