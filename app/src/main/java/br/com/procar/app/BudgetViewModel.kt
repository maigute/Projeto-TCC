// Copyright (c) 2026 ProCar. Todos os direitos reservados. Uso sujeito à licença em LICENSE.

package br.com.procar.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Converte um documento do Firestore em [Budget]. Fonte única de leitura de orçamentos. */
private fun DocumentSnapshot.toBudget(): Budget {
    val clientMap = get("client") as? Map<*, *>
    val client = clientMap?.let {
        Client(
            id = it["id"] as? String ?: "",
            name = it["name"] as? String ?: "",
            phone = it["phone"] as? String ?: "",
            vehicle = it["vehicle"] as? String ?: "",
            plate = it["plate"] as? String ?: "",
            email = it["email"] as? String ?: "",
            year = it["year"] as? String ?: "",
            mileage = it["mileage"] as? String ?: ""
        )
    }
    val itemsList = (get("items") as? List<*>)?.mapNotNull { itemMap ->
        val map = itemMap as? Map<*, *> ?: return@mapNotNull null
        BudgetItem(
            id = map["id"] as? String ?: "",
            name = map["name"] as? String ?: "",
            type = try { ItemType.valueOf(map["type"] as? String ?: "SERVICO") } catch (e: Exception) { ItemType.SERVICO },
            value = (map["value"] as? Number)?.toDouble() ?: 0.0,
            quantity = (map["quantity"] as? Number)?.toInt() ?: 1,
            costPrice = (map["costPrice"] as? Number)?.toDouble() ?: 0.0,
            profit = (map["profit"] as? Number)?.toDouble() ?: 0.0,
            deadline = map["deadline"] as? String ?: ""
        )
    } ?: emptyList()

    val history = (get("statusHistory") as? List<*>)?.mapNotNull { item ->
        val map = item as? Map<*, *> ?: return@mapNotNull null
        val status = try { BudgetStatus.valueOf(map["status"] as? String ?: "") } catch (e: Exception) { return@mapNotNull null }
        StatusChange(status, map["date"] as? String ?: "", map["user"] as? String ?: "")
    } ?: emptyList()

    return Budget(
        id = id,
        client = client,
        serviceName = getString("serviceName") ?: "",
        observations = getString("observations") ?: "",
        date = getString("date") ?: "",
        status = try { BudgetStatus.valueOf(getString("status") ?: "PENDENTE") } catch (e: Exception) { BudgetStatus.PENDENTE },
        discount = getDouble("discount") ?: 0.0,
        estimatedDays = getString("estimatedDays") ?: "",
        items = itemsList,
        statusHistory = history
    )
}

private fun DocumentSnapshot.toUser() = User(
    id = id,
    name = getString("name") ?: "",
    email = getString("email") ?: "",
    role = try { UserRole.valueOf(getString("role") ?: "ATENDENTE") } catch (e: Exception) { UserRole.ATENDENTE },
    active = getBoolean("active") ?: true
)

private fun DocumentSnapshot.toSavedClient(): SavedClient {
    val vehicles = (get("vehicles") as? List<*>)?.mapNotNull { item ->
        val map = item as? Map<*, *> ?: return@mapNotNull null
        Vehicle(
            id = map["id"] as? String ?: "",
            model = map["model"] as? String ?: "",
            plate = map["plate"] as? String ?: "",
            year = map["year"] as? String ?: "",
            mileage = map["mileage"] as? String ?: ""
        )
    } ?: emptyList()
    return SavedClient(
        id = id,
        name = getString("name") ?: "",
        phone = getString("phone") ?: "",
        email = getString("email") ?: "",
        vehicles = vehicles
    )
}

class BudgetViewModel(application: Application) : AndroidViewModel(application) {
    private val db = FirebaseFirestore.getInstance()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val budgets: StateFlow<List<Budget>> = callbackFlow {
        val listener = db.collection("budgets").addSnapshotListener { snapshot, error ->
            if (error != null) {
                reportListenerError("os orçamentos", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.map { it.toBudget() })
            }
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Clientes cadastrados (coleção `clients`), com seus veículos. */
    val savedClients: StateFlow<List<SavedClient>> = callbackFlow {
        val listener = db.collection("clients").addSnapshotListener { snapshot, error ->
            if (error != null) {
                reportListenerError("os clientes", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.map { it.toSavedClient() }.sortedBy { it.name.lowercase() })
            }
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Clientes para escolher no orçamento: os cadastrados mais os que já aparecem em orçamentos
     * antigos (criados antes do cadastro existir). Ao escolher um deles, ele é cadastrado de verdade.
     */
    val clientDirectory: StateFlow<List<SavedClient>> = combine(savedClients, budgets) { saved, list ->
        mergeClients(saved, list.mapNotNull { it.client })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Dados da oficina (documento settings/workshop). Sem documento, ficam vazios até alguém preencher. */
    val workshop: StateFlow<WorkshopSettings> = callbackFlow {
        val listener = db.collection("settings").document("workshop").addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val defaults = WorkshopSettings()
            trySend(
                if (snapshot != null && snapshot.exists()) {
                    WorkshopSettings(
                        name = snapshot.getString("name") ?: defaults.name,
                        phone = snapshot.getString("phone") ?: defaults.phone,
                        address = snapshot.getString("address") ?: defaults.address
                    )
                } else {
                    defaults
                }
            )
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorkshopSettings())

    /**
     * Logo da oficina (documento settings/logo, campo "image" em bytes). Cada atualização também
     * vai para o cache local, que é o que o PDF usa (funciona sem internet). null = logo padrão.
     */
    val workshopLogo: StateFlow<ByteArray?> = callbackFlow {
        val listener = db.collection("settings").document("logo").addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val bytes = snapshot?.getBlob("image")?.toBytes()
            WorkshopLogo.updateCache(getApplication(), bytes)
            trySend(bytes)
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Troca a logo do PDF pela imagem escolhida (só o proprietário). */
    fun saveWorkshopLogo(uri: android.net.Uri, onResult: (String?) -> Unit) {
        if (!can(Permission.EDIT_BRANDING)) {
            onResult(Permission.EDIT_BRANDING.deniedMessage())
            return
        }
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { WorkshopLogo.prepare(getApplication(), uri) }.getOrNull() }
            if (bytes == null) {
                onResult("Não foi possível usar esta imagem. Escolha um arquivo PNG ou JPG.")
                return@launch
            }
            WorkshopLogo.updateCache(getApplication(), bytes) // o PDF já sai com a logo nova, mesmo offline
            db.collection("settings").document("logo")
                .set(mapOf("image" to Blob.fromBytes(bytes)))
                .addOnFailureListener { _errors.tryEmit("Falha ao salvar a logo: ${authErrorMessage(it)}") }
            onResult(null)
        }
    }

    /** Volta para a logo padrão do ProCar (só o proprietário). */
    fun removeWorkshopLogo() {
        if (!ensure(Permission.EDIT_BRANDING)) return
        WorkshopLogo.updateCache(getApplication(), null)
        db.collection("settings").document("logo").delete()
            .addOnFailureListener { _errors.tryEmit("Falha ao remover a logo: ${authErrorMessage(it)}") }
    }

    val transactions: StateFlow<List<CashTransaction>> = callbackFlow {
        val listener = db.collection("cash_transactions").addSnapshotListener { snapshot, error ->
            if (error != null) {
                // O atendente não acessa o caixa (RN-008): para ele a recusa é esperada, não é erro
                if (can(Permission.CASH_FLOW)) reportListenerError("o caixa", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { doc ->
                    CashTransaction(
                        id = doc.id,
                        description = doc.getString("description") ?: "",
                        value = doc.getDouble("value") ?: 0.0,
                        type = try { TransactionType.valueOf(doc.getString("type") ?: "ENTRADA") } catch(e: Exception) { TransactionType.ENTRADA },
                        date = doc.getString("date") ?: "",
                        category = doc.getString("category")?.let { runCatching { TransactionCategory.valueOf(it) }.getOrNull() },
                        paymentMethod = doc.getString("paymentMethod")?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
                    )
                }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = callbackFlow {
        val listener = db.collection("users").addSnapshotListener { snapshot, error ->
            if (error != null) {
                reportListenerError("os usuários", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.map { it.toUser() }.sortedBy { it.name.lowercase() })
            }
        }
        awaitClose { listener.remove() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentBudget = MutableStateFlow(Budget())
    val currentBudget: StateFlow<Budget> = _currentBudget.asStateFlow()

    /** Mensagens de erro para a UI (ex.: transição de status inválida, falha de escrita). */
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    private var lastListenerError: String? = null

    /** O usuário logado pode fazer isto? (RN-008, ver Permissions.kt) */
    fun can(permission: Permission): Boolean = _currentUser.value.can(permission)

    /**
     * Confere a permissão antes de qualquer gravação. A tela já esconde o que o perfil não pode
     * fazer; esta é a segunda barreira (a terceira são as Security Rules no servidor).
     */
    private fun ensure(permission: Permission): Boolean {
        if (can(permission)) return true
        _errors.tryEmit(permission.deniedMessage())
        return false
    }

    /**
     * Informa ao usuário falhas de leitura do banco (regras recusando, sessão expirada, sem permissão),
     * uma vez por motivo, em vez de exibir listas vazias sem explicação.
     */
    private fun reportListenerError(source: String, e: Exception) {
        val message = "Não foi possível carregar $source: ${authErrorMessage(e)}"
        if (message != lastListenerError) {
            lastListenerError = message
            _errors.tryEmit(message)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Acesso (RF-014/RF-015, RNF-005): Firebase Authentication com e-mail e senha.
    // Nenhuma senha é guardada no app nem no Firestore. O perfil (papel) fica em users/{uid} e é
    // conferido de novo no servidor pelas Security Rules (firestore.rules).
    // ---------------------------------------------------------------------------------------

    private val auth = FirebaseAuth.getInstance()

    /** Já existe um proprietário cadastrado? Devolve null se não deu para saber (sem internet). */
    suspend fun isOwnerRegistered(): Boolean? = try {
        db.collection("meta").document("owner").get().await().exists()
    } catch (e: Exception) {
        null
    }

    /** Entra com e-mail e senha. [onResult] recebe null se deu certo, ou a mensagem de erro. */
    fun login(email: String, password: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            onResult(
                try {
                    auth.signInWithEmailAndPassword(email.trim(), password).await()
                    finishLogin()
                } catch (e: Exception) {
                    authErrorMessage(e)
                }
            )
        }
    }

    /**
     * Atalho de DESENVOLVIMENTO: entra direto com um perfil de teste, sem e-mail e senha.
     * Disponível apenas em build de debug. Não autentica no Firebase Authentication, portanto só
     * acessa os dados quando as Security Rules não estão publicadas (ambiente de desenvolvimento).
     */
    fun loginAsTestUser(role: UserRole) {
        if (!BuildConfig.DEBUG) return
        _currentUser.value = User(
            id = "teste-${role.name.lowercase()}",
            name = "Teste · ${role.label}",
            email = "",
            role = role,
            active = true
        )
    }

    /** Reabre a sessão que o Firebase já guarda no aparelho: o funcionário não digita a senha todo dia. */
    fun restoreSession(onResult: (Boolean) -> Unit) {
        val user = auth.currentUser
        if (user == null || user.isAnonymous) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            onResult(try { finishLogin() == null } catch (e: Exception) { false })
        }
    }

    /** Carrega o perfil de quem acabou de autenticar. Devolve null se está tudo certo, ou o motivo. */
    private suspend fun finishLogin(): String? {
        val uid = auth.currentUser?.uid ?: return "Não foi possível entrar."
        val doc = db.collection("users").document(uid).get().await()
        if (!doc.exists()) {
            auth.signOut()
            return "Usuário sem perfil. Peça ao proprietário para cadastrá-lo."
        }
        val profile = doc.toUser()
        if (!profile.active) {
            auth.signOut()
            return "Usuário inativo. Fale com o proprietário."
        }
        _currentUser.value = profile
        return null
    }

    /**
     * Primeiro acesso: cria a conta do proprietário. As Security Rules só permitem isso uma vez
     * (enquanto o documento meta/owner não existir).
     */
    fun registerOwner(name: String, email: String, password: String, onResult: (String?) -> Unit) {
        if (!password.isStrongPassword()) {
            onResult(PASSWORD_HINT)
            return
        }
        viewModelScope.launch {
            var created = false
            onResult(
                try {
                    val uid = auth.createUserWithEmailAndPassword(email.trim(), password).await().user!!.uid
                    created = true
                    val batch = db.batch()
                    batch.set(db.collection("users").document(uid), userMap(name.trim(), email.trim(), UserRole.PROPRIETARIO, true))
                    batch.set(db.collection("meta").document("owner"), mapOf("uid" to uid))
                    batch.commit().await()
                    finishLogin()
                } catch (e: Exception) {
                    // Não deixa uma conta sem perfil para trás
                    if (created) runCatching { auth.currentUser?.delete()?.await() }
                    auth.signOut()
                    authErrorMessage(e)
                }
            )
        }
    }

    /** "Esqueci minha senha": o Firebase manda o e-mail de redefinição. */
    fun resetPassword(email: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            onResult(
                try {
                    auth.sendPasswordResetEmail(email.trim()).await()
                    null
                } catch (e: Exception) {
                    authErrorMessage(e)
                }
            )
        }
    }

    fun logout() {
        auth.signOut()
        _currentUser.value = null
    }

    /**
     * RF-015: o proprietário cadastra um funcionário. O Firebase só cria contas se o próprio app
     * autenticar, o que derrubaria a sessão do proprietário; por isso a conta é criada em uma
     * instância secundária do Firebase e o perfil é gravado com a sessão do proprietário.
     */
    fun createEmployee(name: String, email: String, password: String, role: UserRole, onResult: (String?) -> Unit) {
        if (!can(Permission.MANAGE_USERS)) {
            onResult(Permission.MANAGE_USERS.deniedMessage())
            return
        }
        if (!password.isStrongPassword()) {
            onResult(PASSWORD_HINT)
            return
        }
        viewModelScope.launch {
            onResult(
                try {
                    val secondary = secondaryAuth()
                    val uid = secondary.createUserWithEmailAndPassword(email.trim(), password).await().user!!.uid
                    secondary.signOut()
                    db.collection("users").document(uid).set(userMap(name.trim(), email.trim(), role, true)).await()
                    null
                } catch (e: Exception) {
                    authErrorMessage(e)
                }
            )
        }
    }

    /** RF-015: inativar (ou reativar) um usuário. O histórico dele é mantido. */
    fun setUserActive(userId: String, active: Boolean) {
        if (!ensure(Permission.MANAGE_USERS)) return
        if (userId == _currentUser.value?.id) {
            _errors.tryEmit("Você não pode inativar o seu próprio usuário.")
            return
        }
        db.collection("users").document(userId).update("active", active)
            .addOnFailureListener { _errors.tryEmit(authErrorMessage(it)) }
    }

    /** RF-015: trocar o perfil de um usuário. */
    fun changeUserRole(userId: String, role: UserRole) {
        if (!ensure(Permission.MANAGE_USERS)) return
        if (userId == _currentUser.value?.id) {
            _errors.tryEmit("Você não pode mudar o seu próprio perfil.")
            return
        }
        db.collection("users").document(userId).update("role", role.name)
            .addOnFailureListener { _errors.tryEmit(authErrorMessage(it)) }
    }

    private fun secondaryAuth(): FirebaseAuth {
        val app = try {
            FirebaseApp.getInstance(SECONDARY_APP)
        } catch (e: IllegalStateException) {
            FirebaseApp.initializeApp(getApplication(), FirebaseApp.getInstance().options, SECONDARY_APP)
        }
        return FirebaseAuth.getInstance(app)
    }

    private fun userMap(name: String, email: String, role: UserRole, active: Boolean) =
        mapOf("name" to name, "email" to email, "role" to role.name, "active" to active)

    private fun authErrorMessage(e: Throwable): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "Senha fraca. $PASSWORD_HINT."
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "E-mail ou senha incorretos."
        is FirebaseAuthUserCollisionException -> "Este e-mail já está cadastrado."
        is FirebaseNetworkException -> "Sem conexão com a internet."
        is FirebaseFirestoreException ->
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) "Sem permissão para esta ação."
            else "Erro ao acessar os dados: ${e.message}"
        else -> "Não foi possível concluir: ${e.message}"
    }

    /**
     * Cadastra (ou atualiza) cliente e veículo e devolve o cliente já pronto para o orçamento.
     * Evita duplicidade: se o telefone já existe, o veículo é acrescentado ao mesmo cliente, e se a
     * placa já existe nele, ela é atualizada em vez de repetida.
     * A gravação não espera o servidor (funciona offline; o Firestore sincroniza depois).
     */
    fun saveClientAndVehicle(
        name: String,
        phone: String,
        email: String,
        vehicle: Vehicle
    ): Client {
        val phoneDigits = phone.filter { it.isDigit() }
        // Sem telefone (dados antigos) não dá para saber se é a mesma pessoa: não funde com ninguém
        val existing = if (phoneDigits.isBlank()) null
        else savedClients.value.firstOrNull { it.phone.filter { c -> c.isDigit() } == phoneDigits }
        // Mesmo veículo = mesma placa SEM hífen e sem maiúscula ("ABC1D23" e "abc-1d23" são o mesmo carro)
        val knownVehicle = existing?.vehicles?.firstOrNull {
            vehicle.plate.isNotBlank() && it.plate.plateKey() == vehicle.plate.plateKey()
        }
        val finalVehicle = vehicle.copy(id = knownVehicle?.id ?: vehicle.id, plate = vehicle.plate.formatPlate())
        val vehicles = existing?.vehicles.orEmpty().filter { it.id != finalVehicle.id } + finalVehicle
        val saved = SavedClient(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = name,
            phone = phone,
            email = email.ifBlank { existing?.email ?: "" },
            vehicles = vehicles
        )
        db.collection("clients").document(saved.id).set(
            mapOf(
                "name" to saved.name,
                "phone" to saved.phone,
                "email" to saved.email,
                "vehicles" to saved.vehicles.map {
                    mapOf("id" to it.id, "model" to it.model, "plate" to it.plate.formatPlate(), "year" to it.year, "mileage" to it.mileage)
                }
            )
        ).addOnFailureListener { _errors.tryEmit("Falha ao salvar o cliente: ${it.message}") }
        return saved.toBudgetClient(finalVehicle)
    }

    /**
     * Escolhe um cliente e veículo da lista. Se ele já está cadastrado, só usa; se veio de um
     * orçamento antigo, cadastra agora, e a partir daí ele passa a existir na coleção `clients`.
     */
    fun selectClientVehicle(client: SavedClient, vehicle: Vehicle): Client {
        val saved = savedClients.value.firstOrNull { it.id == client.id }
        val vehicleKnown = saved?.vehicles?.any { it.plate.plateKey() == vehicle.plate.plateKey() } == true
        return if (saved != null && vehicleKnown) {
            saved.toBudgetClient(vehicle)
        } else {
            saveClientAndVehicle(client.name, client.phone, client.email, vehicle)
        }
    }

    /** Salva os dados da oficina. Só proprietário e gerente (o atendente não altera configuração). */
    fun saveWorkshop(settings: WorkshopSettings, onResult: (String?) -> Unit) {
        if (!can(Permission.EDIT_WORKSHOP)) {
            onResult(Permission.EDIT_WORKSHOP.deniedMessage())
            return
        }
        if (!settings.isValid()) {
            onResult("Confira os dados: o nome é obrigatório e o telefone precisa ter DDD.")
            return
        }
        db.collection("settings").document("workshop").set(
            mapOf(
                "name" to settings.name.trim(),
                "phone" to settings.phone.filter { it.isDigit() },
                "address" to settings.address.trim()
            )
        ).addOnFailureListener { _errors.tryEmit("Falha ao salvar os dados da oficina: ${it.message}") }
        onResult(null) // a gravação não espera o servidor: funciona offline e sincroniza depois
    }

    fun startNewBudget() { _currentBudget.value = Budget() }
    fun loadBudgetForEditing(b: Budget) { _currentBudget.value = b }
    fun updateClient(c: Client) { _currentBudget.update { it.copy(client = c) } }
    fun updateBudgetInfo(s: String, o: String, d: String, e: String) {
        _currentBudget.update { it.copy(serviceName = s, observations = o, date = d, estimatedDays = e) }
    }
    fun updateDiscount(d: Double) { _currentBudget.update { it.copy(discount = d) } }
    fun addItem(i: BudgetItem) { _currentBudget.update { it.copy(items = it.items + i) } }
    fun updateItem(i: BudgetItem) { _currentBudget.update { b -> b.copy(items = b.items.map { if (it.id == i.id) i else it }) } }
    fun removeItem(i: BudgetItem) { _currentBudget.update { b -> b.copy(items = b.items.filter { it.id != i.id }) } }

    fun finalizeBudget() {
        if (!ensure(Permission.MANAGE_BUDGETS)) return
        val base = _currentBudget.value
        // RF-008: o orçamento novo já nasce com a primeira entrada do histórico
        val budget = (if (base.statusHistory.isEmpty()) base.copy(statusHistory = listOf(newStatusChange(base.status))) else base)
            // A placa do orçamento é sempre gravada no formato padrão (ABC-1D23)
            .let { b -> b.copy(client = b.client?.let { c -> c.copy(plate = c.plate.formatPlate()) }) }
        viewModelScope.launch {
            val budgetMap = mapOf(
                "client" to budget.client?.let {
                    mapOf(
                        "id" to it.id,
                        "name" to it.name,
                        "phone" to it.phone,
                        "vehicle" to it.vehicle,
                        "plate" to it.plate,
                        "email" to it.email,
                        "year" to it.year,
                        "mileage" to it.mileage
                    )
                },
                "serviceName" to budget.serviceName,
                "observations" to budget.observations,
                "date" to budget.date,
                "status" to budget.status.name,
                "discount" to budget.appliedDiscount,
                "estimatedDays" to budget.estimatedDays,
                "statusHistory" to budget.statusHistory.map { it.toMap() },
                "items" to budget.items.map { itm ->
                    mapOf(
                        "id" to itm.id,
                        "name" to itm.name,
                        "type" to itm.type.name,
                        "value" to itm.value,
                        "quantity" to itm.quantity,
                        "costPrice" to itm.costPrice,
                        "profit" to itm.profit,
                        "deadline" to itm.deadline
                    )
                }
            )
            try {
                db.collection("budgets").document(budget.id).set(budgetMap).await()
                _currentBudget.value = Budget()
            } catch (e: Exception) {
                // Trata a recusa do servidor sem encerrar o app
                _errors.tryEmit("Falha ao salvar o orçamento: ${authErrorMessage(e)}")
            }
        }
    }

    fun deleteBudget(id: String) {
        val budget = budgets.value.firstOrNull { it.id == id } ?: return
        // Concluído já gerou entrada no caixa (RN-007): não pode sumir do histórico
        if (budget.status == BudgetStatus.CONCLUIDO) {
            _errors.tryEmit("Orçamento concluído não pode ser excluído.")
            return
        }
        // RN-008: orçamento já decidido (aprovado/reprovado) só o gerente ou o proprietário exclui
        if (!_currentUser.value.canDelete(budget)) {
            _errors.tryEmit(Permission.DELETE_DECIDED_BUDGETS.deniedMessage())
            return
        }
        viewModelScope.launch {
            try {
                db.collection("budgets").document(id).delete().await()
                // As fotos do veículo deste orçamento também saem do aparelho
                VehiclePhotos.dir(getApplication(), id).deleteRecursively()
            } catch (e: Exception) {
                _errors.tryEmit("Falha ao excluir o orçamento: ${authErrorMessage(e)}")
            }
        }
    }

    /**
     * Muda o status respeitando o ciclo de vida do orçamento (RN-003/RN-004).
     *
     * Ao CONCLUIR, a entrada no caixa é gravada no mesmo batch da mudança de status e usa um ID
     * determinístico derivado do orçamento (RN-005). Repetir a ação (toque duplo, reenvio após
     * queda de internet) sobrescreve o mesmo documento e nunca duplica o lançamento.
     * O batch funciona offline: o Firestore sincroniza quando a conexão voltar.
     */
    fun updateBudgetStatus(id: String, status: BudgetStatus, paymentMethod: PaymentMethod? = null) {
        val budget = budgets.value.firstOrNull { it.id == id } ?: return
        if (budget.status == status) return // já está no estado pedido: nada a fazer
        // RN-008: marcar como Enviado é do fluxo de atendimento; aprovar, reprovar e concluir é da gerência
        val needed = if (status == BudgetStatus.ENVIADO) Permission.MANAGE_BUDGETS else Permission.DECIDE_BUDGETS
        if (!ensure(needed)) return
        if (!budget.status.canTransitionTo(status)) {
            _errors.tryEmit("Não é possível mudar de ${budget.status.name} para ${status.name}.")
            return
        }

        viewModelScope.launch {
            try {
                val batch = db.batch()
                batch.update(
                    db.collection("budgets").document(id),
                    mapOf(
                        "status" to status.name,
                        // RF-008: guarda quando e quem mudou o status
                        "statusHistory" to FieldValue.arrayUnion(newStatusChange(status).toMap())
                    )
                )
                if (status == BudgetStatus.CONCLUIDO) {
                    val entry = CashTransaction(
                        id = budgetEntryId(id),
                        description = "Venda concluída: ${budget.client?.name ?: "Cliente"}",
                        paymentMethod = paymentMethod,
                        value = budget.totalValue,
                        type = TransactionType.ENTRADA,
                        date = today()
                    )
                    batch.set(db.collection("cash_transactions").document(entry.id), entry.toMap())
                }
                batch.commit().await()
            } catch (e: Exception) {
                _errors.tryEmit("Falha ao atualizar o orçamento: ${e.message}")
            }
        }
    }

    /** UC04, passo 5: depois de enviar o PDF o orçamento passa a Enviado (só se ainda estiver em aberto). */
    fun markAsSent(id: String) {
        val status = budgets.value.firstOrNull { it.id == id }?.status ?: return
        if (status == BudgetStatus.PENDENTE || status == BudgetStatus.RASCUNHO) {
            updateBudgetStatus(id, BudgetStatus.ENVIADO)
        }
    }

    /** RF-012: registra uma despesa com categoria. */
    fun addExpense(description: String, value: Double, category: TransactionCategory, date: String) {
        addTransaction(
            CashTransaction(
                description = description,
                value = value,
                type = TransactionType.SAIDA,
                date = date,
                category = category
            )
        )
    }

    private fun newStatusChange(status: BudgetStatus) = StatusChange(
        status = status,
        date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
        userName = _currentUser.value?.name.orEmpty()
    )

    fun addTransaction(t: CashTransaction) {
        if (!ensure(Permission.CASH_FLOW)) return
        viewModelScope.launch {
            try {
                db.collection("cash_transactions").document(t.id).set(t.toMap()).await()
            } catch (e: Exception) {
                _errors.tryEmit("Falha ao registrar lançamento: ${e.message}")
            }
        }
    }

    /**
     * RN-007: lançamentos não são apagados. O estorno cria um lançamento de sinal oposto com ID
     * determinístico, então estornar duas vezes não duplica o estorno.
     */
    fun reverseTransaction(t: CashTransaction) {
        if (t.id.startsWith(REVERSAL_PREFIX)) return // estorno não se estorna
        val reversal = CashTransaction(
            id = REVERSAL_PREFIX + t.id,
            description = "Estorno: ${t.description}",
            value = t.value,
            type = if (t.type == TransactionType.ENTRADA) TransactionType.SAIDA else TransactionType.ENTRADA,
            date = today()
        )
        addTransaction(reversal)
    }

    companion object {
        const val REVERSAL_PREFIX = "estorno_"
        private const val SECONDARY_APP = "employee-creator"
        fun budgetEntryId(budgetId: String) = "orcamento_$budgetId"
        private fun today(): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
    }
}

private fun CashTransaction.toMap() = mapOf(
    "description" to description,
    "value" to value,
    "type" to type.name,
    "date" to date,
    "category" to category?.name,
    "paymentMethod" to paymentMethod?.name
)

private fun StatusChange.toMap() = mapOf("status" to status.name, "date" to date, "user" to userName)
