package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: BudgetViewModel,
    onNavigateToNewBudget: () -> Unit,
    onNavigateToList: () -> Unit,
    onNavigateToApproved: () -> Unit,
    onNavigateToCashFlow: () -> Unit,
    onNavigateToEmployees: () -> Unit,
    onLogout: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    
    val openBudgets = budgets.count { it.status == BudgetStatus.PENDENTE }
    val approvedBudgets = budgets.count { it.status == BudgetStatus.APROVADO }
    
    val totalIn = transactions.filter { it.type == TransactionType.ENTRADA }.sumOf { it.value }
    val totalOut = transactions.filter { it.type == TransactionType.SAIDA }.sumOf { it.value }
    val balance = totalIn - totalOut

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { 
                        Column {
                            Text("Auto Center ProCar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            currentUser?.let { 
                                Text("Olá, ${it.name}", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onLogout) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sair", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToNewBudget,
                    containerColor = Color(0xFFE53935),
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Novo Orçamento") }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Resumo Financeiro", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Saldo Atual em Caixa", fontSize = 14.sp, color = Color.Gray)
                        Text(balance.toCurrency(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }

                Text("Gestão de Orçamentos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(label = "Pendentes", value = openBudgets.toString(), color = Color(0xFFFFB300), modifier = Modifier.weight(1f))
                    StatCard(label = "Aprovados", value = approvedBudgets.toString(), color = Color(0xFF43A047), modifier = Modifier.weight(1f))
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardButton(
                        text = "Orçamentos Pendentes",
                        icon = Icons.AutoMirrored.Filled.List,
                        onClick = onNavigateToList
                    )
                    DashboardButton(
                        text = "Histórico de Aprovados",
                        icon = Icons.Default.CheckCircle,
                        onClick = onNavigateToApproved
                    )
                    DashboardButton(
                        text = "Fluxo de Caixa Detalhado",
                        icon = Icons.Default.ShoppingCart,
                        onClick = onNavigateToCashFlow
                    )
                    
                    // Apenas Administradores podem ver este botão
                    if (currentUser?.role == UserRole.ADMIN) {
                        DashboardButton(
                            text = "Gerenciar Funcionários",
                            icon = Icons.Default.Person,
                            onClick = onNavigateToEmployees
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.7f)),
        contentPadding = PaddingValues(16.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(12.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}
