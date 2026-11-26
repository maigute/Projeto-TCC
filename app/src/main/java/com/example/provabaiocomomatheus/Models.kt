package com.example.provabaiocomomatheus

import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Client(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phone: String = "",
    val vehicle: String = "",
    val plate: String = "",
    val email: String = "",
    val year: String = "",
    val mileage: String = ""
)

enum class UserRole(val label: String) {
    PROPRIETARIO("Proprietário"), GERENTE("Gerente"), ATENDENTE("Atendente")
}

/** Validação simples de e-mail (a validação de verdade é do Firebase). */
fun String.isValidEmail(): Boolean = trim().matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))

/** Regra de senha do ProCar (o Firebase exige só 6 caracteres; aqui é mais forte, por segurança). */
const val MIN_PASSWORD_LENGTH = 8
const val PASSWORD_HINT = "Mínimo de $MIN_PASSWORD_LENGTH caracteres, com letra e número"

fun String.isStrongPassword(): Boolean =
    length >= MIN_PASSWORD_LENGTH && any { it.isLetter() } && any { it.isDigit() }

/**
 * Lê um valor em dinheiro digitado pelo usuário. Aceita vírgula ou ponto como separador decimal
 * ("120,50", "120.50") e ponto como milhar quando há vírgula ("1.250,50").
 * Retorna null se o texto estiver vazio, inválido ou negativo (RN-002).
 */
fun String.parseMoney(): Double? {
    var s = trim().replace("R$", "").replace(" ", "")
    if (s.isEmpty()) return null
    s = when {
        s.contains(',') -> s.replace(".", "").replace(',', '.')
        s.count { it == '.' } > 1 -> s.replace(".", "")
        else -> s
    }
    val value = s.toDoubleOrNull() ?: return null
    return if (value.isFinite() && value >= 0.0) value else null
}

/**
 * Usuário do sistema (RF-014/RF-015). O login e a senha ficam no Firebase Authentication;
 * aqui fica só o perfil. [id] é o uid do Firebase. Usuário inativo não acessa nada.
 */
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: UserRole = UserRole.ATENDENTE,
    val active: Boolean = true
)

enum class BudgetStatus {
    RASCUNHO, ENVIADO, PENDENTE, APROVADO, REPROVADO, CONCLUIDO;

    /**
     * Ciclo de vida do orçamento (ERS, Figura 2 e RN-003/RN-004).
     * Só um orçamento APROVADO pode ser CONCLUIDO; REPROVADO e CONCLUIDO são estados finais.
     */
    val label: String get() = when (this) {
        RASCUNHO -> "Rascunho"
        ENVIADO -> "Enviado"
        PENDENTE -> "Pendente"
        APROVADO -> "Aprovado"
        REPROVADO -> "Reprovado"
        CONCLUIDO -> "Concluído"
    }

    /** Orçamento ainda sem resposta do cliente: aparece na lista de pendentes. */
    val isOpen: Boolean get() = this == PENDENTE || this == ENVIADO

    /** RN-003: Aprovado, Reprovado e Concluído não podem ser editados. */
    val isEditable: Boolean get() = this == RASCUNHO || this == ENVIADO || this == PENDENTE

    fun canTransitionTo(next: BudgetStatus): Boolean = when (this) {
        RASCUNHO -> next == ENVIADO || next == PENDENTE
        PENDENTE -> next == ENVIADO || next == APROVADO || next == REPROVADO
        ENVIADO -> next == APROVADO || next == REPROVADO
        APROVADO -> next == CONCLUIDO
        REPROVADO, CONCLUIDO -> false
    }
}
/** RF-008: cada mudança de status guarda quando aconteceu e quem fez. */
data class StatusChange(
    val status: BudgetStatus,
    val date: String,
    val userName: String
)

/**
 * Dados da oficina que saem no cabeçalho do PDF (RF-009). Proprietario e gerente editam em
 * "Configurações da Oficina". Os valores abaixo são o conjunto de TESTE usado enquanto ninguém salvou nada.
 */
data class WorkshopSettings(
    val name: String = "Auto Center ProCar",
    val phone: String = "62999990000",
    val address: String = "Rua das Oficinas, 123 - Aparecida de Goiânia/GO"
)

/** Nome é obrigatório; telefone é opcional, mas se vier precisa ter DDD + número (10 ou 11 dígitos). */
fun WorkshopSettings.isValid(): Boolean {
    val digits = phone.filter { it.isDigit() }
    return name.isNotBlank() && (digits.isEmpty() || digits.length in 10..11)
}

enum class ItemType { PECA, SERVICO }

/** Veículo cadastrado de um cliente (RF-002). */
data class Vehicle(
    val id: String = UUID.randomUUID().toString(),
    val model: String = "",
    val plate: String = "",
    val year: String = "",
    val mileage: String = ""
)

/** Cliente cadastrado, com seus veículos (RF-001 e RF-002). Um cliente pode ter vários veículos. */
data class SavedClient(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val vehicles: List<Vehicle> = emptyList()
)

/** Monta o [Client] que fica gravado no orçamento (RN-001: cliente + veículo). */
fun SavedClient.toBudgetClient(vehicle: Vehicle) = Client(
    id = id,
    name = name,
    phone = phone,
    vehicle = vehicle.model,
    plate = vehicle.plate.formatPlate(),
    email = email,
    year = vehicle.year,
    mileage = vehicle.mileage
)

private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")

/** Minúsculas e sem acento: "João" e "joao" passam a ser iguais na busca. */
fun String.normalizeForSearch(): String =
    java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase()
        .trim()

private fun String.digitsOnly() = filter { it.isDigit() }

/** Chave de placa: sem hífen, espaço ou maiúsculas ("ABC-1D23" e "abc1d23" são a mesma). */
fun String.plateKey() = filter { it.isLetterOrDigit() }.lowercase()

/**
 * Busca por vários termos: todos precisam aparecer em algum campo. Cada termo é comparado com o
 * texto (sem acento), com o telefone (só dígitos) e com a placa (sem hífen). Busca vazia casa com tudo.
 */
private fun matchesAllTokens(query: String, text: String, phone: String, plates: List<String>): Boolean {
    val tokens = query.normalizeForSearch().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val normText = text.normalizeForSearch()
    val phoneDigits = phone.digitsOnly()
    val plateKeys = plates.map { it.plateKey() }
    return tokens.all { token ->
        val digits = token.digitsOnly()
        val key = token.plateKey()
        normText.contains(token) ||
            (digits.isNotEmpty() && token.all { it.isDigit() || it in "()-.+" } && phoneDigits.contains(digits)) ||
            (key.isNotEmpty() && plateKeys.any { it.contains(key) })
    }
}

/** Busca de cliente por nome, telefone, placa ou modelo (RF-001). */
fun SavedClient.matches(query: String): Boolean = matchesAllTokens(
    query = query,
    text = "$name ${vehicles.joinToString(" ") { it.model }}",
    phone = phone,
    plates = vehicles.map { it.plate }
)

/** Busca de orçamento por cliente, placa, telefone, veículo ou serviço (RF-007). */
fun Budget.matchesSearch(query: String): Boolean = matchesAllTokens(
    query = query,
    text = "${client?.name.orEmpty()} ${client?.vehicle.orEmpty()} $serviceName",
    phone = client?.phone.orEmpty(),
    plates = listOf(client?.plate.orEmpty())
)

/** Histórico de um veículo: os orçamentos já feitos para a placa, do mais novo para o mais antigo. */
fun List<Budget>.forPlate(plate: String): List<Budget> {
    val key = plate.plateKey()
    if (key.isEmpty()) return emptyList()
    return filter { it.client?.plate?.plateKey() == key }.sortedByDescending { it.dateMillis() }
}

/** Data do orçamento em milissegundos, para ordenar do mais novo para o mais antigo. */
fun Budget.dateMillis(): Long = try {
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply { isLenient = false }.parse(date)?.time ?: 0L
} catch (e: Exception) {
    0L
}

private fun clientKey(phone: String, name: String): String =
    phone.digitsOnly().ifBlank { "nome:" + name.normalizeForSearch() }

/**
 * Monta o cadastro de clientes juntando os cadastrados (coleção `clients`) com os clientes que já
 * aparecem em orçamentos antigos. Assim ninguém "some" por ter sido criado antes do cadastro existir.
 * O mesmo cliente é reconhecido pelo telefone (ou pelo nome, se não houver telefone) e a mesma placa
 * nunca se repete dentro dele.
 */
fun mergeClients(saved: List<SavedClient>, budgetClients: List<Client>): List<SavedClient> {
    val map = LinkedHashMap<String, SavedClient>()
    saved.forEach { map[clientKey(it.phone, it.name)] = it }

    budgetClients.forEach { c ->
        if (c.name.isBlank()) return@forEach
        val key = clientKey(c.phone, c.name)
        val vehicle = if (c.vehicle.isBlank() && c.plate.isBlank()) null else Vehicle(
            // id fixo (derivado da placa) para não mudar a cada atualização da lista
            id = "v-" + c.plate.plateKey().ifBlank { c.vehicle.normalizeForSearch() },
            model = c.vehicle,
            plate = c.plate.formatPlate(),
            year = c.year,
            mileage = c.mileage
        )
        val existing = map[key]
        map[key] = when {
            existing == null -> SavedClient(
                id = c.id, name = c.name, phone = c.phone, email = c.email,
                vehicles = listOfNotNull(vehicle)
            )
            vehicle == null || existing.vehicles.any { v ->
                v.plate.plateKey() == vehicle.plate.plateKey() &&
                    (vehicle.plate.isNotBlank() || v.model.equals(vehicle.model, ignoreCase = true))
            } -> existing
            else -> existing.copy(vehicles = existing.vehicles + vehicle)
        }
    }
    return map.values.sortedBy { it.name.normalizeForSearch() }
}

data class BudgetItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val type: ItemType = ItemType.SERVICO,
    val value: Double = 0.0,
    val quantity: Int = 1,
    val costPrice: Double = 0.0,
    val profit: Double = 0.0,
    val deadline: String = ""
) {
    val totalValue: Double get() = value * quantity
    val totalProfit: Double get() = if (type == ItemType.PECA) profit * quantity else value * quantity
}

data class Budget(
    val id: String = UUID.randomUUID().toString(),
    val client: Client? = null,
    val serviceName: String = "",
    val observations: String = "",
    val date: String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
    val items: List<BudgetItem> = emptyList(),
    val status: BudgetStatus = BudgetStatus.PENDENTE,
    val discount: Double = 0.0,
    val estimatedDays: String = "",
    val statusHistory: List<StatusChange> = emptyList()
) {
    val subTotal: Double get() = items.sumOf { it.totalValue }

    /** RF-005: subtotal só das peças e subtotal só da mão de obra (serviços). */
    val partsSubTotal: Double get() = items.filter { it.type == ItemType.PECA }.sumOf { it.totalValue }
    val laborSubTotal: Double get() = items.filter { it.type == ItemType.SERVICO }.sumOf { it.totalValue }

    /**
     * Desconto realmente aplicado: nunca negativo e nunca maior que o subtotal (RN-002). Se os itens
     * mudarem depois de o desconto ser digitado, o total não fica negativo.
     */
    val appliedDiscount: Double get() = discount.coerceIn(0.0, subTotal)
    val totalValue: Double get() = subTotal - appliedDiscount
    val totalProfit: Double get() = items.sumOf { it.totalProfit } - appliedDiscount
}

enum class TransactionType { ENTRADA, SAIDA }

/** RF-012: categoria das despesas. */
enum class TransactionCategory(val label: String) {
    PECAS("Peças"), ALUGUEL("Aluguel"), ENERGIA("Energia"), SALARIOS("Salários"), OUTROS("Outros")
}

/** RF-011: forma de pagamento informada ao concluir o serviço. */
enum class PaymentMethod(val label: String) {
    DINHEIRO("Dinheiro"), PIX("Pix"), CARTAO("Cartão"), OUTRO("Outro")
}

data class CashTransaction(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val value: Double = 0.0,
    val type: TransactionType = TransactionType.ENTRADA,
    val date: String = "",
    val category: TransactionCategory? = null,
    val paymentMethod: PaymentMethod? = null
)

/** Entradas menos saídas (RF-013). */
fun List<CashTransaction>.balance(): Double =
    sumOf { if (it.type == TransactionType.ENTRADA) it.value else -it.value }
