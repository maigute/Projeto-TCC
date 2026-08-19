package com.example.provabaiocomomatheus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val database = OficinaDatabase.getDatabase(application)
    private val dao = database.dao()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Converte Flow de Entidades para Flow de Modelos (Budget)
    val budgets: StateFlow<List<Budget>> = dao.getFullBudgets()
        .map { list ->
            list.map { item ->
                Budget(
                    id = item.budget.id,
                    client = item.client?.let { Client(it.id, it.name, it.phone, it.vehicle, it.plate) },
                    serviceName = item.budget.serviceName,
                    observations = item.budget.observations,
                    date = item.budget.date,
                    status = BudgetStatus.valueOf(item.budget.status),
                    discount = item.budget.discount,
                    estimatedDays = item.budget.estimatedDays,
                    items = item.items.map { itm ->
                        BudgetItem(itm.id, itm.name, ItemType.valueOf(itm.type), itm.value, itm.quantity, itm.costPrice, itm.profit, itm.deadline)
                    }
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<CashTransaction>> = dao.getAllTransactions()
        .map { list ->
            list.map { itm ->
                CashTransaction(itm.id, itm.description, itm.value, TransactionType.valueOf(itm.type), itm.date)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = dao.getAllUsers()
        .map { list ->
            list.map { itm ->
                User(itm.id, itm.name, itm.username, itm.password, UserRole.valueOf(itm.role))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentBudget = MutableStateFlow(Budget())
    val currentBudget: StateFlow<Budget> = _currentBudget.asStateFlow()

    fun login(username: String, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            // Acesso mestre
            if (username.lowercase() == "admin" && password == "123") {
                _currentUser.value = User(id = "admin_id", name = "Admin", username = "admin", password = "admin123", role = UserRole.ADMIN)
                onResult(true)
                return@launch
            }

            val userEntity = dao.getUserByUsername(username)
            if (userEntity != null && userEntity.password == password) {
                _currentUser.value = User(
                    id = userEntity.id,
                    name = userEntity.name,
                    username = userEntity.username,
                    password = userEntity.password,
                    role = UserRole.valueOf(userEntity.role)
                )
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun logout() {
        _currentUser.value = null
    }

    fun registerUser(user: User) {
        viewModelScope.launch {
            dao.insertUser(UserEntity(user.id, user.name, user.username, user.password, user.role.name))
        }
    }

    fun removeUser(userId: String) {
        viewModelScope.launch { dao.deleteUser(userId) }
    }

    fun startNewBudget() { _currentBudget.value = Budget() }
    fun loadBudgetForEditing(b: Budget) { _currentBudget.value = b }
    fun updateClient(c: Client) { _currentBudget.update { it.copy(client = c) } }
    fun updateBudgetInfo(s: String, o: String, d: String, e: String) {
        _currentBudget.update { it.copy(serviceName = s, observations = o, date = d, estimatedDays = e) }
    }
    fun updateDiscount(d: Double) { _currentBudget.update { it.copy(discount = d) } }
    fun addItem(i: BudgetItem) { _currentBudget.update { it.copy(items = it.items + i) } }
    fun removeItem(i: BudgetItem) { _currentBudget.update { b -> b.copy(items = b.items.filter { it.id != i.id }) } }

    fun finalizeBudget() {
        val budget = _currentBudget.value
        viewModelScope.launch {
            // Salva Cliente
            budget.client?.let {
                dao.insertClient(ClientEntity(it.id, it.name, it.phone, it.vehicle, it.plate))
            }
            
            // Salva Orçamento
            dao.insertBudget(BudgetEntity(
                id = budget.id,
                clientId = budget.client?.id,
                serviceName = budget.serviceName,
                observations = budget.observations,
                date = budget.date,
                status = budget.status.name,
                discount = budget.discount,
                estimatedDays = budget.estimatedDays
            ))

            // Salva Itens
            budget.items.forEach { itm ->
                dao.insertBudgetItem(BudgetItemEntity(
                    itm.id, budget.id, itm.name, itm.type.name, itm.value, itm.quantity, itm.costPrice, itm.profit, itm.deadline
                ))
            }
            
            _currentBudget.value = Budget() 
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            dao.deleteItemsByBudget(id)
            dao.deleteBudget(id)
        }
    }

    fun updateBudgetStatus(id: String, status: BudgetStatus) {
        viewModelScope.launch {
            dao.updateBudgetStatus(id, status.name)
            if (status == BudgetStatus.APROVADO) {
                budgets.value.find { it.id == id }?.let { budget ->
                    addTransaction(CashTransaction(
                        description = "Venda: ${budget.client?.name ?: "Cliente"}", 
                        value = budget.totalProfit, 
                        type = TransactionType.ENTRADA, 
                        date = budget.date
                    ))
                }
            }
        }
    }

    fun addTransaction(t: CashTransaction) {
        viewModelScope.launch {
            dao.insertTransaction(CashTransactionEntity(t.id, t.description, t.value, t.type.name, t.date))
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch { dao.deleteTransaction(id) }
    }
}
