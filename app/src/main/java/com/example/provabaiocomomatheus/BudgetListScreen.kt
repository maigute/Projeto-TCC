package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
    var searchQuery by remember { mutableStateOf("") }

    // Filtra apenas os PENDENTES e pela busca (nome ou placa)
    val filteredBudgets = budgets.filter { 
        it.status == BudgetStatus.PENDENTE && (
            it.client?.name?.contains(searchQuery, ignoreCase = true) == true ||
            it.client?.plate?.contains(searchQuery, ignoreCase = true) == true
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
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                // Barra de Busca Profissional
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por cliente ou placa...", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.Black.copy(alpha = 0.3f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.3f),
                        focusedBorderColor = Color(0xFFE53935)
                    ),
                    singleLine = true
                )

                if (filteredBudgets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Nenhum orçamento pendente encontrado", color = Color.White)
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
                                onClick = { onSelectBudget(budget.id) },
                                onDelete = { viewModel.deleteBudget(budget.id) },
                                onApprove = { viewModel.updateBudgetStatus(budget.id, BudgetStatus.APROVADO) },
                                onEdit = {
                                    viewModel.loadBudgetForEditing(budget)
                                    onEditBudget()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
