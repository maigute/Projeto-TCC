// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.procar.app.ui.theme.ThemeMode
import br.com.procar.app.ui.theme.ThemePreferences

/**
 * Área única de configurações. Todos os perfis entram (aparência e "meu acesso" são de todos), mas
 * cada item restrito só aparece para quem tem a permissão (RN-008).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onWorkshop: () -> Unit,
    onEmployees: () -> Unit,
    onPrivacy: () -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    val context = LocalContext.current

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ProCarTopBar("Configurações", onBack = onBack)
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                user?.let { MyAccessCard(it) }

                SectionTitle("Aparência")
                Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
                    Column(modifier = Modifier.selectableGroup().padding(vertical = 4.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = ThemePreferences.mode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .selectable(
                                        selected = selected,
                                        onClick = { ThemePreferences.set(context, mode) },
                                        role = Role.RadioButton
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = ProCarColors.Primary)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(mode.label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                                    Text(mode.description, fontSize = 14.sp, color = ProCarColors.TextSecondary)
                                }
                            }
                        }
                    }
                }

                val canWorkshop = user.can(Permission.EDIT_WORKSHOP)
                val canUsers = user.can(Permission.MANAGE_USERS)
                if (canWorkshop || canUsers) SectionTitle("Administração")
                if (canWorkshop) {
                    SettingsItem(
                        title = "Dados da oficina",
                        subtitle = "Logo, nome, telefone e endereço que saem no PDF",
                        onClick = onWorkshop
                    )
                }
                if (canUsers) {
                    SettingsItem(
                        title = "Funcionários e permissões",
                        subtitle = "Cadastrar usuários, definir o perfil de acesso e inativar",
                        onClick = onEmployees
                    )
                }

                SectionTitle("Sobre")
                SettingsItem(
                    title = "Privacidade e LGPD",
                    subtitle = "Quais dados o ProCar usa e como são protegidos",
                    onClick = onPrivacy
                )
                AboutFooter()
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = ProCarColors.Primary,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
    )
}

/** Mostra o perfil do usuário e, item a item, o que ele pode ou não fazer no app. */
@Composable
private fun MyAccessCard(user: User) {
    Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = ProCarColors.TextPrimary)
                    Text(user.role.description, fontSize = 14.sp, color = ProCarColors.TextSecondary)
                }
                Spacer(Modifier.width(8.dp))
                RoleBadge(user.role)
            }
            HorizontalDivider(color = ProCarColors.OutlineSoft)
            Text("Meu acesso", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ProCarColors.TextPrimary)
            PermissionChecklist(user.role)
        }
    }
}

/** Lista de todas as permissões com ✓ (pode) ou ✕ (não pode) para o perfil. */
@Composable
fun PermissionChecklist(role: UserRole) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Permission.entries.forEach { permission ->
            val allowed = role.can(permission)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (allowed) Icons.Default.CheckCircle else Icons.Default.Close,
                    contentDescription = if (allowed) "Permitido" else "Não permitido",
                    tint = if (allowed) ProCarColors.Success else ProCarColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    permission.label,
                    fontSize = 14.sp,
                    color = if (allowed) ProCarColors.TextPrimary else ProCarColors.TextSecondary
                )
            }
        }
    }
}

/** Selo colorido com o nome do perfil. */
@Composable
fun RoleBadge(role: UserRole) {
    val color = when (role) {
        UserRole.PROPRIETARIO -> ProCarColors.Brand
        UserRole.GERENTE -> ProCarColors.Info
        UserRole.ATENDENTE -> ProCarColors.Warning
    }
    Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
        Text(
            role.label,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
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

/** Versão do app e aviso de direitos autorais. */
@Composable
private fun AboutFooter() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text("ProCar · versão ${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = ProCarColors.TextSecondary)
        Text(COPYRIGHT_NOTICE, fontSize = 12.sp, color = ProCarColors.TextSecondary)
    }
}
