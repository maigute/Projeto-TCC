// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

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
    val workshop by viewModel.workshop.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }

    // RN-008: o Atendente não acessa o financeiro (nem o saldo do caixa no painel)
    val canSeeFinance = currentUser.can(Permission.CASH_FLOW)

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
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary)
                ) {
                    Text("Sair", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
        )
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { 
                        Column {
                            Text("ProCar", color = ProCarColors.OnTopBar, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            currentUser?.let {
                                Text(
                                    "Olá, ${it.name} · ${it.role.label}",
                                    color = ProCarColors.OnTopBar.copy(alpha = 0.75f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showLogoutDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sair", tint = ProCarColors.OnTopBar)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ProCarColors.TopBar)
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToNewBudget,
                    containerColor = ProCarColors.Primary,
                    contentColor = ProCarColors.OnPrimary,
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
                // Oficina recém-instalada: pede para preencher a identidade que sai no PDF
                if (workshop.name.isBlank() && currentUser.can(Permission.EDIT_WORKSHOP)) {
                    Card(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ProCarColors.Primary.copy(alpha = 0.14f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Configure a sua oficina", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                            Text(
                                "Cadastre nome, telefone, endereço e logo: eles saem no PDF enviado ao cliente. Toque para abrir.",
                                fontSize = 14.sp,
                                color = ProCarColors.TextSecondary
                            )
                        }
                    }
                }

                if (canSeeFinance) {
                    Text("Resumo Financeiro", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)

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

                Text("Gestão de Orçamentos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
                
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
                    
                    // Configurações: todos veem (aparência e "meu acesso"); cada item lá dentro respeita o perfil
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

@Composable
fun DashboardButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, ProCarColors.OutlineSoft),
        contentPadding = PaddingValues(16.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(icon, contentDescription = null, tint = ProCarColors.Primary)
        Spacer(Modifier.width(12.dp))
        Text(text, color = ProCarColors.TextPrimary, fontWeight = FontWeight.Medium)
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
