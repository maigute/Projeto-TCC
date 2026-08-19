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
    val plate: String = ""
)

enum class UserRole { ADMIN, FUNCIONARIO }

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val username: String = "",
    val password: String = "",
    val role: UserRole = UserRole.FUNCIONARIO
)

enum class BudgetStatus { PENDENTE, APROVADO, REPROVADO }
enum class ItemType { PECA, SERVICO }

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
    val estimatedDays: String = ""
) {
    val subTotal: Double get() = items.sumOf { it.totalValue }
    val totalValue: Double get() = subTotal - discount
    val totalProfit: Double get() = items.sumOf { it.totalProfit } - discount
}

enum class TransactionType { ENTRADA, SAIDA }

data class CashTransaction(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val value: Double = 0.0,
    val type: TransactionType = TransactionType.ENTRADA,
    val date: String = ""
)
