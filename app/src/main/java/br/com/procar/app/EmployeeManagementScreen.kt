// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** RF-015: só o Proprietário cadastra, edita o perfil e inativa usuários. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeManagementScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit
) {
    val users by viewModel.allUsers.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ProCarTopBar("Gerenciar Funcionários", onBack = onBack)
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = ProCarColors.Primary,
                    contentColor = ProCarColors.OnPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar Funcionário")
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "permission_matrix") { PermissionMatrixCard() }
                items(users, key = { it.id }) { user ->
                    EmployeeCard(
                        user = user,
                        isMe = user.id == currentUser?.id,
                        onToggleActive = { viewModel.setUserActive(user.id, !user.active) },
                        onChangeRole = { role -> viewModel.changeUserRole(user.id, role) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddEmployeeDialog(
            onDismiss = { showAddDialog = false },
            onCreate = { name, email, password, role, done -> viewModel.createEmployee(name, email, password, role, done) }
        )
    }
}

@Composable
fun EmployeeCard(
    user: User,
    isMe: Boolean,
    onToggleActive: () -> Unit,
    onChangeRole: (UserRole) -> Unit
) {
    var roleMenu by remember { mutableStateOf(false) }
    var showDeactivate by remember { mutableStateOf(false) }

    // Inativar tira o acesso da pessoa na hora: confirma antes
    if (showDeactivate) {

        AlertDialog(
            onDismissRequest = { showDeactivate = false },
            title = { Text("Inativar ${user.name}?", fontWeight = FontWeight.Bold) },
            text = { Text("Esta pessoa não conseguirá mais entrar no ProCar. O histórico dela é mantido e você pode reativar depois.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeactivate = false
                        onToggleActive()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Danger, contentColor = ProCarColors.OnAccent)
                ) {
                    Text("Inativar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivate = false }) {
                    Text("Cancelar", color = ProCarColors.TextSecondary)
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (user.active) ProCarColors.Surface else ProCarColors.SurfaceHigh
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = ProCarColors.TextSecondary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isMe) "${user.name} (você)" else user.name,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary
                    )
                    Text(user.email, fontSize = 14.sp, color = ProCarColors.TextSecondary)
                    if (!user.active) {
                        Text("INATIVO", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ProCarColors.Danger)
                    }
                }
                RoleBadge(user.role)
            }
            if (!isMe) {
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    Box {
                        TextButton(onClick = { roleMenu = true }) { Text("Mudar perfil", color = ProCarColors.Info) }
                        DropdownMenu(expanded = roleMenu, onDismissRequest = { roleMenu = false }) {
                            UserRole.entries.forEach { role ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(role.label, fontWeight = FontWeight.Bold)
                                            Text(role.description, fontSize = 12.sp, color = ProCarColors.TextSecondary)
                                        }
                                    },
                                    leadingIcon = if (role == user.role) {
                                        { Icon(Icons.Default.Check, contentDescription = "Perfil atual", tint = ProCarColors.Success) }
                                    } else null,
                                    onClick = {
                                        roleMenu = false
                                        if (role != user.role) onChangeRole(role)
                                    }
                                )
                            }
                        }
                    }
                    TextButton(onClick = { if (user.active) showDeactivate = true else onToggleActive() }) {
                        Text(
                            if (user.active) "Inativar" else "Reativar",
                            color = if (user.active) ProCarColors.Danger else ProCarColors.Success
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddEmployeeDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, email: String, password: String, role: UserRole, done: (String?) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.ATENDENTE) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }

    val valid = name.isNotBlank() && email.isValidEmail() && password.isStrongPassword()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Novo Funcionário") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, label = { Text("Nome") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email, onValueChange = { email = it.trim() }, label = { Text("E-mail (será o login)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, label = { Text("Senha provisória") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                painter = painterResource(if (showPassword) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha",
                                tint = ProCarColors.TextSecondary
                            )
                        }
                    },
                    supportingText = { Text(PASSWORD_HINT) }
                )

                Text("Perfil de acesso:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                UserRole.entries.forEach { role ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { selectedRole = role }
                    ) {
                        RadioButton(selected = selectedRole == role, onClick = { selectedRole = role })
                        Column {
                            Text(role.label, fontSize = 16.sp)
                            Text(role.description, fontSize = 12.sp, color = ProCarColors.TextSecondary)
                        }
                    }
                }

                error?.let { Text(it, color = ProCarColors.Danger, fontSize = 14.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid && !loading,
                onClick = {
                    loading = true
                    error = null
                    onCreate(name, email, password, selectedRole) { result ->
                        loading = false
                        if (result == null) onDismiss() else error = result
                    }
                }
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text("Cadastrar", color = ProCarColors.Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) { Text("Cancelar") }
        }
    )
}

/**
 * Quadro com a matriz de acesso (RN-008), para o proprietário saber o que cada perfil libera antes
 * de cadastrar alguém ou mudar o perfil. Começa recolhido para não ocupar a lista.
 */
@Composable
fun PermissionMatrixCard() {
    var expanded by remember { mutableStateOf(false) }
    Card(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        colors = appCardColors()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Permissões por perfil", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
                    Text("O que cada perfil pode fazer no ProCar", fontSize = 13.sp, color = ProCarColors.TextSecondary)
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Recolher" else "Expandir",
                    tint = ProCarColors.TextSecondary
                )
            }
            if (expanded) {
                HorizontalDivider(color = ProCarColors.OutlineSoft)
                // Cabeçalho: um selo por perfil
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    UserRole.entries.forEach { role ->
                        Text(
                            role.label.take(4) + ".",
                            modifier = Modifier.width(52.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProCarColors.TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                Permission.entries.forEach { permission ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            permission.label,
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp,
                            color = ProCarColors.TextPrimary
                        )
                        UserRole.entries.forEach { role ->
                            val allowed = role.can(permission)
                            Box(modifier = Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    if (allowed) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = "${role.label}: ${if (allowed) "sim" else "não"}",
                                    tint = if (allowed) ProCarColors.Success else ProCarColors.Danger.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    "As mesmas regras são conferidas no servidor (Firebase), mesmo com um app modificado.",
                    fontSize = 12.sp,
                    color = ProCarColors.TextSecondary
                )
            }
        }
    }
}
