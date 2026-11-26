package com.example.provabaiocomomatheus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Aviso de privacidade (LGPD, Lei nº 13.709/2018). Transparência (art. 6º, VI) e direitos do titular
 * (art. 18). A oficina é a controladora dos dados dos clientes; o contato dela vem das configurações.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit
) {
    val workshop by viewModel.workshop.collectAsState()

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Privacidade e LGPD", color = Color.White, fontWeight = FontWeight.Bold) },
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
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Como o ProCar trata os dados pessoais, de acordo com a Lei Geral de Proteção de Dados (Lei nº 13.709/2018).",
                    color = ProCarColors.TextSecondary,
                    fontSize = 14.sp
                )

                PrivacySection(
                    "1. Quem é o responsável",
                    "A oficina é a responsável (controladora) pelos dados dos clientes:\n" +
                        workshop.name +
                        (if (workshop.phone.isNotBlank()) "\nTel.: ${formatPhone(workshop.phone)}" else "") +
                        (if (workshop.address.isNotBlank()) "\n${workshop.address}" else "")
                )

                PrivacySection(
                    "2. Quais dados são coletados",
                    "Do cliente: nome, telefone/WhatsApp, e-mail (opcional) e do veículo: modelo, placa, ano e quilometragem.\n" +
                        "Do funcionário: nome, e-mail e perfil de acesso.\n" +
                        "Não coletamos CPF, localização, contatos do celular nem fotos."
                )

                PrivacySection(
                    "3. Para que usamos (finalidade)",
                    "Somente para montar e enviar orçamentos, controlar os serviços e o caixa da oficina e entrar em contato " +
                        "com o cliente sobre o serviço. Não usamos os dados para publicidade nem os vendemos."
                )

                PrivacySection(
                    "4. Base legal",
                    "Execução do serviço a pedido do cliente (art. 7º, V) e cumprimento de obrigação legal, " +
                        "como a guarda dos registros financeiros (art. 7º, II). O funcionário registra, no cadastro, que o " +
                        "cliente foi informado sobre este uso."
                )

                PrivacySection(
                    "5. Com quem compartilhamos",
                    "O orçamento só é enviado ao próprio cliente, pelo WhatsApp ou e-mail que ele escolher. " +
                        "Os dados ficam guardados na nuvem do Google (Firebase), que atua como operador e protege o acesso."
                )

                PrivacySection(
                    "6. Por quanto tempo guardamos",
                    "Enquanto houver relação com o cliente e pelo prazo de guarda dos registros financeiros. " +
                        "Depois, a oficina apaga ou anonimiza o cadastro. O PDF gerado no celular é apagado em até 24 horas."
                )

                PrivacySection(
                    "7. Direitos do titular (art. 18)",
                    "O cliente pode pedir à oficina: confirmação de que tratamos seus dados, acesso a eles, correção, " +
                        "anonimização ou eliminação, portabilidade e informação sobre o compartilhamento.\n" +
                        "Para exercer esses direitos, o cliente fala com a oficina pelo contato informado acima."
                )

                PrivacySection(
                    "8. Como protegemos",
                    "Login com e-mail e senha, perfis de acesso (o atendente não vê o financeiro), comunicação criptografada, " +
                        "regras de acesso no servidor, nenhuma senha guardada no banco e nenhum dado pessoal gravado em logs " +
                        "nem em cópias de segurança do celular."
                )

                Text(
                    "Versão 1.0 · 26/11/2026",
                    color = ProCarColors.TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivacySection(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary)
            Text(body, fontSize = 14.sp, color = ProCarColors.TextSecondary, lineHeight = 20.sp)
        }
    }
}
