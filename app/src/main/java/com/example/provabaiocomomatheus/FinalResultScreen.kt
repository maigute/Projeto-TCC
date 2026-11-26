package com.example.provabaiocomomatheus

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class SendChannel { WHATSAPP, EMAIL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinalResultScreen(
    budgetId: String,
    viewModel: BudgetViewModel,
    onBackToDashboard: () -> Unit
) {
    // Observa a lista de orçamentos de forma reativa para garantir que os dados apareçam após o salvamento
    val budgets by viewModel.budgets.collectAsState()
    val budget = remember(budgets) { budgets.find { it.id == budgetId } }
    // Dados da oficina (configuráveis) que saem no cabeçalho do PDF
    val workshop by viewModel.workshop.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    /** UC04: gera o PDF, abre o compartilhamento e marca o orçamento como Enviado. */
    fun send(channel: SendChannel) {
        val b = budget ?: return
        if (busy) return
        busy = true
        scope.launch {
            try {
                // O PDF é gerado fora da thread principal para a tela não travar
                val file = withContext(Dispatchers.IO) { generateBudgetPdf(context, b, workshop) }
                shareBudgetPdf(context, b, file, channel, workshop.name)
                viewModel.markAsSent(b.id)
            } catch (e: Exception) {
                Toast.makeText(context, "Não foi possível gerar o PDF: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Orçamento Finalizado", color = Color.White) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(88.dp),
                    tint = ProCarColors.Success
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Tudo Pronto!",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "O orçamento para ${budget?.client?.name ?: "o cliente"} foi gerado com sucesso.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                    color = Color.LightGray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = appCardColors()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Status:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            Text(
                                text = budget?.status?.name ?: "PENDENTE",
                                fontWeight = FontWeight.Bold,
                                color = ProCarColors.Warning
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Valor Total:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                            Text(
                                text = budget?.totalValue?.toCurrency() ?: "R$ 0,00",
                                fontWeight = FontWeight.Bold,
                                color = ProCarColors.TextPrimary
                            )
                        }
                        budget?.let {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Válido até:", color = ProCarColors.TextSecondary, fontSize = 14.sp)
                                Text(budgetValidUntil(it.date), color = ProCarColors.TextPrimary)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { send(SendChannel.WHATSAPP) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.WhatsApp),
                    enabled = budget != null && !busy
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Enviar PDF pelo WhatsApp", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { send(SendChannel.EMAIL) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    enabled = budget != null && !busy
                ) {
                    Text("Enviar por e-mail", fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = {
                        budget?.let { b ->
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { generateBudgetPdf(context, b, workshop) }
                                    openBudgetPdf(context, file)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Não foi possível abrir o PDF: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    enabled = budget != null && !busy
                ) {
                    Text("Ver PDF", color = Color.White, fontSize = 15.sp)
                }

                budget?.takeIf { it.statusHistory.isNotEmpty() }?.let { StatusHistoryCard(it) }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onBackToDashboard) {
                    Text("Voltar ao Início", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                }
            }
        }
    }
}

/** RF-008: quem mudou o status do orçamento e quando. */
@Composable
private fun StatusHistoryCard(budget: Budget) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = appCardColors()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Histórico", fontWeight = FontWeight.Bold, color = ProCarColors.TextPrimary)
            budget.statusHistory.forEach { change ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(change.status.label, fontWeight = FontWeight.Medium, color = ProCarColors.TextPrimary, fontSize = 14.sp)
                    Text(
                        listOf(change.date, change.userName).filter { it.isNotBlank() }.joinToString(" · "),
                        color = ProCarColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

private fun pdfUri(context: Context, file: File) =
    FileProvider.getUriForFile(context, "${context.packageName}.provider", file)

/**
 * RF-010: envia o PDF pelo compartilhamento nativo do Android.
 * No WhatsApp o app abre direto nele (o usuário só escolhe o contato); se não estiver instalado,
 * cai no seletor padrão para o usuário escolher outro aplicativo.
 */
fun shareBudgetPdf(context: Context, budget: Budget, file: File, channel: SendChannel, workshopName: String) {
    val uri = pdfUri(context, file)
    val client = budget.client
    val message = buildString {
        append("Olá, ${client?.name ?: "tudo bem"}! ")
        append("Segue o orçamento do seu ${client?.vehicle.orEmpty()} (${client?.plate?.formatPlate().orEmpty()}) ")
        append("no valor de ${budget.totalValue.toCurrency()}. ")
        append("Válido até ${budgetValidUntil(budget.date)}.")
    }

    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, message)
        putExtra(Intent.EXTRA_SUBJECT, "Orçamento $workshopName")
        clipData = ClipData.newRawUri("Orçamento", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (channel == SendChannel.EMAIL && !client?.email.isNullOrBlank()) {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(client!!.email))
        }
    }

    if (channel == SendChannel.WHATSAPP) {
        try {
            context.startActivity(Intent(send).setPackage("com.whatsapp"))
            return
        } catch (e: ActivityNotFoundException) {
            // WhatsApp não instalado: segue para o seletor
        }
    }
    context.startActivity(Intent.createChooser(send, "Enviar orçamento"))
}

fun openBudgetPdf(context: Context, file: File) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(pdfUri(context, file), "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Nenhum aplicativo para abrir PDF foi encontrado.", Toast.LENGTH_LONG).show()
    }
}
