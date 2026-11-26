package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val budgets by viewModel.budgets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }

    // RN-008: o Atendente não acessa o financeiro (nem o saldo do caixa no painel)
    val canSeeFinance = currentUser?.role == UserRole.PROPRIETARIO || currentUser?.role == UserRole.GERENTE

    val openBudgets = budgets.count { it.status.isOpen }
    val approvedBudgets = budgets.count { it.status == BudgetStatus.APROVADO }
    val concludedBudgets = budgets.count { it.status == BudgetStatus.CONCLUIDO }

    val totalIn = transactions.filter { it.type == TransactionType.ENTRADA }.sumOf { it.value }
    val totalOut = transactions.filter { it.type == TransactionType.SAIDA }.sumOf { it.value }
    val balance = totalIn - totalOut

    // Sair descarta o orçamento que estiver sendo montado: confirma antes
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sair do ProCar?", fontWeight = FontWeight.Bold) },
            text = { Text("Um orçamento que ainda não foi confirmado será descartado.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand)
                ) {
                    Text("Sair", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            },
            containerColor = ProCarColors.Surface,
            titleContentColor = ProCarColors.TextPrimary,
            textContentColor = ProCarColors.TextSecondary
        )
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { 
                        Column {
                            Text("ProCar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            currentUser?.let { 
                                Text("Olá, ${it.name}", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showLogoutDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sair", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToNewBudget,
                    containerColor = ProCarColors.Brand,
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
                if (canSeeFinance) {
                    Text("Resumo Financeiro", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = appCardColors()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Saldo Atual em Caixa", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                            Text(balance.toCurrency(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                        }
                    }
                }

                Text("Gestão de Orçamentos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(label = "Pendentes", value = openBudgets.toString(), color = ProCarColors.Warning, modifier = Modifier.weight(1f))
                    StatCard(label = "Aprovados", value = approvedBudgets.toString(), color = ProCarColors.Success, modifier = Modifier.weight(1f))
                    StatCard(label = "Concluídos", value = concludedBudgets.toString(), color = ProCarColors.Concluded, modifier = Modifier.weight(1f))
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardButton(
                        text = "Orçamentos Pendentes",
                        icon = Icons.AutoMirrored.Filled.List,
                        onClick = onNavigateToList
                    )
                    DashboardButton(
                        text = "Histórico de Orçamentos",
                        icon = Icons.Default.CheckCircle,
                        onClick = onNavigateToApproved
                    )

                    
                    // Gerente e Proprietário acessam o Caixa
                    if (canSeeFinance) {
                        DashboardButton(
                            text = "Fluxo de Caixa Detalhado",
                            icon = Icons.Default.ShoppingCart,
                            onClick = onNavigateToCashFlow
                        )
                    }
                    
                    // Dados da oficina e funcionários ficam numa área só. O atendente não tem nada ali, então não vê o botão
                    if (canSeeFinance) {
                        DashboardButton(
                            text = "Configurações",
                            icon = Icons.Default.Settings,
                            onClick = onNavigateToSettings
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
        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.SurfaceHigh),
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
        colors = appCardColors()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 14.sp, color = ProCarColors.TextSecondary)
        }
    }
}
