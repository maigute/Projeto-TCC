package com.example.provabaiocomomatheus

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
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
import java.io.File
import java.io.FileOutputStream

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
    val context = LocalContext.current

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
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(100.dp),
                    tint = Color(0xFF43A047)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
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
                    color = Color.LightGray
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Status:", color = Color.Gray)
                            Text(
                                text = budget?.status?.name ?: "PENDENTE",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB300)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Valor Total:", color = Color.Gray)
                            Text(
                                text = budget?.totalValue?.toCurrency() ?: "R$ 0,00",
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Button(
                    onClick = { budget?.let { shareBudget(context, it) } },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    enabled = budget != null
                ) {
                    Text("Compartilhar (WhatsApp)", fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedButton(
                    onClick = { budget?.let { generateBudgetPdf(context, it) } },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    enabled = budget != null
                ) {
                    Text("Gerar PDF Profissional")
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(onClick = onBackToDashboard) {
                    Text("Voltar ao Início", color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

fun shareBudget(context: Context, budget: Budget) {
    val text = """
        *Orçamento Oficina Auto Center ProCar*
        Cliente: ${budget.client?.name}
        Veículo: ${budget.client?.vehicle} (${budget.client?.plate})
        Serviço: ${budget.serviceName}
        --------------------------
        Total: ${budget.totalValue.toCurrency()}
        Status: ${budget.status}
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartilhar via"))
}

fun generateBudgetPdf(context: Context, budget: Budget) {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas: Canvas = page.canvas
    
    val paint = Paint()
    val titlePaint = Paint().apply {
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headerPaint = Paint().apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint().apply {
        textSize = 10f
    }
    val tableHeaderPaint = Paint().apply {
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.WHITE
    }

    // --- Header / Logo ---
    // Corrigido: usando "procar" conforme o arquivo na pasta drawable
    val logoResId = context.resources.getIdentifier("procar", "drawable", context.packageName)
    if (logoResId != 0) {
        val bitmap = BitmapFactory.decodeResource(context.resources, logoResId)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 120, 120, true)
        canvas.drawBitmap(scaledBitmap, 40f, 40f, paint)
    } else {
        paint.color = android.graphics.Color.parseColor("#E53935")
        canvas.drawRect(40f, 40f, 60f, 90f, paint)
        paint.color = android.graphics.Color.BLACK
        titlePaint.textSize = 20f
        canvas.drawText("Auto Center", 70f, 65f, titlePaint)
        canvas.drawText("ProCar", 70f, 85f, titlePaint)
    }

    titlePaint.textSize = 24f
    canvas.drawText("Orçamento", 400f, 70f, titlePaint)
    
    var y = 140f
    canvas.drawText("Empresa", 40f, y, headerPaint)
    canvas.drawText("Cliente", 300f, y, headerPaint)
    
    y += 20f
    canvas.drawText("Auto Center ProCar", 40f, y, bodyPaint)
    canvas.drawText(budget.client?.name ?: "N/A", 300f, y, bodyPaint)
    
    y += 15f
    canvas.drawText("Serviço Automotivo Profissional", 40f, y, bodyPaint)
    canvas.drawText("Veículo: ${budget.client?.vehicle ?: ""}", 300f, y, bodyPaint)
    
    y += 15f
    canvas.drawText("Fone: (XX) XXXX-XXXX", 40f, y, bodyPaint)
    canvas.drawText("Placa: ${budget.client?.plate ?: ""}", 300f, y, bodyPaint)

    // --- Table Header ---
    y += 40f
    paint.color = android.graphics.Color.parseColor("#212121")
    canvas.drawRect(40f, y - 15f, 555f, y + 10f, paint)
    canvas.drawText("Produto/Serviço", 50f, y, tableHeaderPaint)
    canvas.drawText("Qtd.", 350f, y, tableHeaderPaint)
    canvas.drawText("Val. Unit.", 420f, y, tableHeaderPaint)
    canvas.drawText("Total", 500f, y, tableHeaderPaint)

    // --- Items ---
    y += 30f
    paint.color = android.graphics.Color.BLACK
    budget.items.forEach { item ->
        canvas.drawText(item.name, 50f, y, bodyPaint)
        canvas.drawText(item.quantity.toString(), 350f, y, bodyPaint)
        canvas.drawText(item.value.toCurrency(), 420f, y, bodyPaint)
        canvas.drawText(item.totalValue.toCurrency(), 500f, y, bodyPaint)
        y += 20f
        paint.color = android.graphics.Color.LTGRAY
        canvas.drawLine(40f, y - 10f, 555f, y - 10f, paint)
        paint.color = android.graphics.Color.BLACK
        y += 10f
    }

    // --- Footer Totals ---
    y += 20f
    val footerX = 400f
    canvas.drawText("Sub-total:", footerX, y, bodyPaint)
    canvas.drawText(budget.subTotal.toCurrency(), 500f, y, bodyPaint)
    
    y += 20f
    canvas.drawText("Desconto:", footerX, y, bodyPaint)
    canvas.drawText(budget.discount.toCurrency(), 500f, y, bodyPaint)
    
    y += 35f
    paint.color = android.graphics.Color.parseColor("#EEEEEE")
    canvas.drawRect(footerX - 10f, y - 25f, 555f, y + 10f, paint)
    paint.color = android.graphics.Color.BLACK
    headerPaint.textSize = 14f
    canvas.drawText("TOTAL GERAL:", footerX, y, headerPaint)
    canvas.drawText(budget.totalValue.toCurrency(), 500f, y, headerPaint)

    pdfDocument.finishPage(page)

    val file = File(context.getExternalFilesDir(null), "orcamento_${budget.id.take(5)}.pdf")
    try {
        pdfDocument.writeTo(FileOutputStream(file))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Erro ao abrir PDF: ${e.message}", Toast.LENGTH_LONG).show()
    } finally {
        pdfDocument.close()
    }
}
