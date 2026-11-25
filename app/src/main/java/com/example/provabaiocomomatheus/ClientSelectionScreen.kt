package com.example.provabaiocomomatheus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Passo 1 do orçamento: escolher um cliente/veículo já cadastrado (RF-001/RF-002) ou cadastrar um
 * novo com poucos campos. Cliente e veículo são obrigatórios no orçamento (RN-001).
 *
 * A tela inteira é uma única lista: a busca fica fixa no topo e o resto rola junto, sem pedaços de
 * cartão cortados embaixo de botões.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ClientSelectionScreen(
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val budget by viewModel.currentBudget.collectAsState()
    val clients by viewModel.clientDirectory.collectAsState()
    val budgets by viewModel.budgets.collectAsState()

    var query by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    // Ao tocar em "+ veículo" de um cliente existente, o formulário já vem com nome e telefone
    var prefill by remember { mutableStateOf<SavedClient?>(null) }

    val results = remember(clients, query) { clients.filter { it.matches(query) } }

    // O botão voltar do sistema fecha o formulário em vez de sair da tela inteira
    BackHandler(enabled = showForm) { showForm = false }

    OfficeBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (showForm) "Novo cliente / veículo" else "Cliente e veículo",
                            color = Color.White, fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (showForm) showForm = false else onBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.6f))
                )
            }
        ) { padding ->
            if (showForm) {
                NewClientForm(
                    prefill = prefill,
                    modifier = Modifier.padding(padding),
                    onSave = { name, phone, email, vehicle ->
                        val client = viewModel.saveClientAndVehicle(name, phone, email, vehicle)
                        viewModel.updateClient(client)
                        onNext()
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Busca fixa no topo: continua visível enquanto a lista rola
                    stickyHeader {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ProCarColors.Background)
                                .padding(top = 12.dp, bottom = 6.dp)
                        ) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = {
                                    Text(
                                        "Nome, telefone ou placa",
                                        color = ProCarColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ProCarColors.TextSecondary) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Limpar busca", tint = ProCarColors.TextSecondary)
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ProCarColors.Surface,
                                    unfocusedContainerColor = ProCarColors.Surface,
                                    focusedBorderColor = ProCarColors.Brand,
                                    unfocusedBorderColor = ProCarColors.Outline
                                ),
                                singleLine = true
                            )
                        }
                    }

                    // Veio de um orçamento em andamento (voltou da tela de itens ou está editando)
                    budget.client?.let { current ->
                        item(key = "em-andamento") {
                            Card(modifier = Modifier.fillMaxWidth(), colors = appCardColors()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Orçamento em andamento", fontSize = 14.sp, color = ProCarColors.Warning, fontWeight = FontWeight.Bold)
                                    Text(current.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ProCarColors.TextPrimary)
                                    Text(
                                        listOf(current.vehicle, current.plate.formatPlate()).filter { it.isNotBlank() }.joinToString(" · "),
                                        fontSize = 14.sp, color = ProCarColors.TextSecondary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = onNext,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand)
                                    ) { Text("Continuar com este cliente", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }

                    item(key = "novo-cliente") {
                        OutlinedButton(
                            onClick = { prefill = null; showForm = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, ProCarColors.Brand)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = ProCarColors.Brand)
                            Spacer(Modifier.width(8.dp))
                            Text("Novo cliente", fontWeight = FontWeight.Bold, color = ProCarColors.Brand)
                        }
                    }

                    if (results.isEmpty()) {
                        item(key = "vazio") {
                            Text(
                                if (clients.isEmpty()) "Nenhum cliente cadastrado ainda.\nToque em “Novo cliente” para começar."
                                else "Nenhum cliente encontrado para “$query”.",
                                color = ProCarColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 40.dp)
                            )
                        }
                    } else {
                        items(results, key = { it.id }) { client ->
                            SavedClientCard(
                                client = client,
                                budgets = budgets,
                                onPickVehicle = { vehicle ->
                                    viewModel.updateClient(viewModel.selectClientVehicle(client, vehicle))
                                    onNext()
                                },
                                onAddVehicle = { prefill = client; showForm = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedClientCard(
    client: SavedClient,
    budgets: List<Budget>,
    onPickVehicle: (Vehicle) -> Unit,
    onAddVehicle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = appCardColors()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(client.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ProCarColors.TextPrimary)
            if (client.phone.isNotBlank()) {
                Text(formatPhone(client.phone), fontSize = 14.sp, color = ProCarColors.TextSecondary)
            }

            // Um bloco por veículo, com o histórico e uma ação clara: novo serviço para ESTE veículo
            client.vehicles.forEach { vehicle ->
                val history = budgets.forPlate(vehicle.plate)
                val last = history.firstOrNull()
                Surface(color = ProCarColors.SurfaceHigh, shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            vehicle.model.ifBlank { "Veículo" },
                            fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ProCarColors.TextPrimary
                        )
                        if (vehicle.plate.isNotBlank()) {
                            Text("Placa ${vehicle.plate.formatPlate()}", fontSize = 14.sp, color = ProCarColors.TextSecondary)
                        }
                        Text(
                            if (last == null) "Nenhum serviço ainda"
                            else "Último serviço: ${last.serviceName.ifBlank { "Serviço" }} · ${last.date}" +
                                if (history.size > 1) " (${history.size} no histórico)" else "",
                            fontSize = 14.sp, color = ProCarColors.TextSecondary
                        )
                        Button(
                            onClick = { onPickVehicle(vehicle) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Selecionar Veículo", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAddVehicle,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ProCarColors.OutlineSoft)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = ProCarColors.TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cadastrar Outro Veículo", color = ProCarColors.TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun NewClientForm(
    prefill: SavedClient?,
    modifier: Modifier = Modifier,
    onSave: (name: String, phone: String, email: String, vehicle: Vehicle) -> Unit
) {
    var name by remember { mutableStateOf(prefill?.name ?: "") }
    var phone by remember { mutableStateOf(prefill?.phone?.filter { it.isDigit() } ?: "") }
    var model by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") } // sempre sem hífen: a máscara coloca na tela
    var showMore by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(prefill?.email ?: "") }
    var year by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("") }

    // RN-001: cliente e veículo são obrigatórios. Telefone com DDD + número (WhatsApp) e placa válida.
    val valid = name.isNotBlank() && phone.length >= 10 && plate.isValidPlate() && model.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ClientTextField(
            value = name,
            onValueChange = { name = it },
            label = "Nome do cliente *",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )

        ClientTextField(
            value = phone,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }
                if (digits.length <= 11) phone = digits
            },
            label = "Telefone / WhatsApp *",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = PhoneVisualTransformation()
        )

        ClientTextField(
            value = plate,
            onValueChange = { plate = filterPlateInput(it) },
            label = "Placa * (ex.: ABC-1D23)",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            visualTransformation = PlateVisualTransformation(),
            supportingText = if (plate.isNotEmpty() && !plate.isValidPlate()) {
                "3 letras, 1 número, 1 letra ou número e 2 números"
            } else null
        )

        ClientTextField(
            value = model,
            onValueChange = { model = it },
            label = "Veículo (modelo / marca) *",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )

        TextButton(onClick = { showMore = !showMore }) {
            Text(if (showMore) "Ocultar detalhes" else "Mais detalhes (ano, km, e-mail)", color = ProCarColors.Warning)
        }

        if (showMore) {
            ClientTextField(
                value = year,
                onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) year = it },
                label = "Ano",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            ClientTextField(
                value = mileage,
                onValueChange = { mileage = it.filter { c -> c.isDigit() } },
                label = "Quilometragem (km)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            ClientTextField(
                value = email,
                onValueChange = { email = it },
                label = "E-mail",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
        }

        Button(
            onClick = {
                onSave(
                    name.trim(), phone, email.trim(),
                    // A placa é gravada sempre padronizada, com hífen: ABC-1D23
                    Vehicle(model = model.trim(), plate = plate.formatPlate(), year = year, mileage = mileage)
                )
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ProCarColors.Brand),
            enabled = valid
        ) {
            Text("Salvar e continuar", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ClientTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = ProCarColors.TextSecondary) },
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = ProCarColors.Brand,
            unfocusedBorderColor = ProCarColors.Outline,
            focusedContainerColor = Color.Black.copy(alpha = 0.3f),
            unfocusedContainerColor = Color.Black.copy(alpha = 0.3f)
        ),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        supportingText = supportingText?.let { hint -> { Text(hint, color = ProCarColors.Warning, fontSize = 14.sp) } },
        singleLine = true
    )
}
