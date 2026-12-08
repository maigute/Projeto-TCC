// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    viewModel: BudgetViewModel,
    onLoginSuccess: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    // null = ainda não sabemos; false = nenhum proprietário cadastrado (primeiro acesso)
    var ownerRegistered by remember { mutableStateOf<Boolean?>(null) }
    var firstAccessMode by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        // Sessão já aberta neste aparelho: entra direto, sem pedir a senha de novo
        viewModel.restoreSession { restored -> if (restored) onLoginSuccess() }
        ownerRegistered = viewModel.isOwnerRegistered()
    }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    fun finish(error: String?) {
        isLoading = false
        if (error == null) onLoginSuccess() else toast(error)
    }

    val emailOk = email.isValidEmail()
    // No login basta ter digitado algo (contas antigas); a regra forte vale ao criar a conta
    val passwordOk = if (firstAccessMode) password.isStrongPassword() else password.isNotEmpty()
    val canSubmit = !isLoading && emailOk && passwordOk && (!firstAccessMode || name.isNotBlank())

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = ProCarColors.TextPrimary,
        unfocusedTextColor = ProCarColors.TextPrimary,
        focusedBorderColor = ProCarColors.Primary,
        unfocusedBorderColor = ProCarColors.Outline
    )

    OfficeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PROCAR",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ProCarColors.TextPrimary
            )
            Text(
                text = if (firstAccessMode) "Primeiro acesso: cadastre o proprietário" else "Gestão para oficinas",
                fontSize = 16.sp,
                color = ProCarColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(40.dp))

            if (firstAccessMode) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Seu nome", color = ProCarColors.TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = ProCarColors.TextSecondary) },
                    colors = fieldColors,
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = { Text("E-mail", color = ProCarColors.TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = ProCarColors.TextSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = fieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Senha", color = ProCarColors.TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = ProCarColors.TextSecondary) },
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = {
                    if (firstAccessMode) Text(PASSWORD_HINT, color = ProCarColors.TextSecondary)
                },
                colors = fieldColors,
                singleLine = true
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    isLoading = true
                    if (firstAccessMode) {
                        viewModel.registerOwner(name, email, password) { finish(it) }
                    } else {
                        viewModel.login(email, password) { finish(it) }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Primary),
                enabled = canSubmit
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ProCarColors.OnPrimary)
                } else {
                    Text(if (firstAccessMode) "CRIAR PROPRIETÁRIO" else "ENTRAR", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!firstAccessMode) {
                TextButton(
                    onClick = {
                        if (!emailOk) {
                            toast("Digite o seu e-mail para receber o link de redefinição.")
                        } else {
                            viewModel.resetPassword(email) { error ->
                                toast(error ?: "Enviamos um e-mail para redefinir a senha.")
                            }
                        }
                    }
                ) {
                    Text("Esqueci minha senha", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                }
            }

            // Atalho só para desenvolvimento: aparece apenas em build de debug, nunca no APK final
            if (BuildConfig.DEBUG) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "MODO TESTE (só em debug)",
                    color = ProCarColors.Warning,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                UserRole.entries.forEach { role ->
                    OutlinedButton(
                        onClick = {
                            viewModel.loginAsTestUser(role)
                            onLoginSuccess()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Entrar como ${role.label}", color = ProCarColors.TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Só aparece enquanto ninguém cadastrou o proprietário
            if (ownerRegistered == false) {
                TextButton(onClick = { firstAccessMode = !firstAccessMode }) {
                    Text(
                        if (firstAccessMode) "Voltar para o login" else "Primeiro acesso? Cadastrar proprietário",
                        color = ProCarColors.Warning,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))


            Text(
                text = "Acesso restrito a funcionários",
                color = ProCarColors.TextSecondary,
                fontSize = 14.sp
            )
        }
    }
}
