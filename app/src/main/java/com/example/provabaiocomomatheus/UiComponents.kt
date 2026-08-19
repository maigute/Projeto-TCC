package com.example.provabaiocomomatheus

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun OfficeBackground(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF1A1A1A), Color(0xFF000000), Color(0xFF2D0000)))
        ))
        Image(
            painter = painterResource(id = R.drawable.bg_oficina),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.2f
        )
        content()
    }
}

fun Double.toCurrency(): String {
    // Corrigido: Usando forLanguageTag para evitar o construtor depreciado
    return String.format(Locale.forLanguageTag("pt-BR"), "R$ %.2f", this)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCard(
    budget: Budget, 
    onClick: () -> Unit, 
    onDelete: () -> Unit, 
    onApprove: () -> Unit,
    onEdit: () -> Unit
) {
    val statusColor = when (budget.status) {
        BudgetStatus.PENDENTE -> Color(0xFFFFB300)
        BudgetStatus.APROVADO -> Color(0xFF43A047)
        BudgetStatus.REPROVADO -> Color(0xFFE53935)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = budget.client?.name ?: "N/A", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                Surface(color = statusColor.copy(alpha = 0.2f), shape = MaterialTheme.shapes.extraSmall) {
                    Text(text = budget.status.name, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(text = "Serviço: ${budget.serviceName}", fontSize = 14.sp, color = Color.DarkGray)
            Text(text = "Placa: ${budget.client?.plate}", fontSize = 14.sp, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = "Total: ${budget.totalValue.toCurrency()}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1976D2))
                    Text(text = "Lucro: ${budget.totalProfit.toCurrency()}", fontSize = 12.sp, color = Color(0xFF43A047))
                }
                Row {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Gray) }
                    if (budget.status == BudgetStatus.PENDENTE) {
                        IconButton(onClick = onApprove) { Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF43A047)) }
                    }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935)) }
                }
            }
        }
    }
}
