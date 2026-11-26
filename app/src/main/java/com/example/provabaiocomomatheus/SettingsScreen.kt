package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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

/**
 * Área única de configurações: reúne o que antes ficava espalhado como botões no painel.
 * Cada perfil vê só o que pode usar (RN-008).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onWorkshop: () -> Unit,
    onEmployees: () -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    val isOwner = user?.role == UserRole.PROPRIETARIO
    val isManager = isOwner || user?.role == UserRole.GERENTE

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Configurações", color = Color.White, fontWeight = FontWeight.Bold) },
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isManager) {
                    SettingsItem(
                        title = "Dados da oficina",
                        subtitle = "Nome, telefone e endereço que saem no PDF",
                        onClick = onWorkshop
                    )
                }
                if (isOwner) {
                    SettingsItem(
                        title = "Funcionários",
                        subtitle = "Cadastrar usuários e definir o acesso de cada um",
                        onClick = onEmployees
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsItem(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = appCardColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                Text(subtitle, fontSize = 14.sp, color = ProCarColors.TextSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ProCarColors.TextSecondary)
        }
    }
}
