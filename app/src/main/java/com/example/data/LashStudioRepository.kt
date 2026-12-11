package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class LashStudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sessão expirada. Entre com sua conta Google.")
        check(uid == expectedUserId) { "Usuário alterado; operação cancelada." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.withFirestoreLogging(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-Time Streams ---

    fun observeStudioProfile(userId: String): Flow<StudioProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StudioProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .withFirestoreLogging(uid, path, OperationType.GET)
        )
    }

    fun observeServices(userId: String): Flow<List<LashService>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/services"
        emitAll(
            userDoc(uid).collection("services").snapshots()
                .map { snap ->
                    snap.toObjects(LashService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    fun observeClients(userId: String): Flow<List<LashClient>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/clients"
        emitAll(
            userDoc(uid).collection("clients").snapshots()
                .map { snap ->
                    snap.toObjects(LashClient::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName.lowercase() }
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    fun observeAppointments(userId: String): Flow<List<LashAppointment>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/appointments"
        emitAll(
            userDoc(uid).collection("appointments").snapshots()
                .map { snap ->
                    snap.toObjects(LashAppointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.dateKey }, { it.startTime }))
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    fun observeSupplies(userId: String): Flow<List<SupplyItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/supplies"
        emitAll(
            userDoc(uid).collection("supplies").snapshots()
                .map { snap ->
                    snap.toObjects(SupplyItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<SupplyItem> { it.lowStock }.thenBy { it.name.lowercase() })
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    fun observeMappings(userId: String): Flow<List<LashMappingRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/mappings"
        emitAll(
            userDoc(uid).collection("mappings").snapshots()
                .map { snap ->
                    snap.toObjects(LashMappingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<LashMappingRecord> { it.dateKey }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .withFirestoreLogging(uid, path, OperationType.LIST)
        )
    }

    // --- Studio Profile ---

    suspend fun ensureStudioProfileInitialized(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName?.trim()?.takeIf { it.length >= 2 } ?: "Lash Designer"
                val studioName = "Studio ${safeName.split(" ").firstOrNull() ?: "Lash"}"
                val initial = StudioProfile(
                    userId = uid,
                    studioName = studioName.take(80),
                    designerName = safeName.take(80),
                    bookingSlug = sanitizeSlug(studioName)
                )
                docRef.set(initial.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudioProfile(userId: String, profile: StudioProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanStudio = profile.studioName.trim().take(80)
            val cleanDesigner = profile.designerName.trim().take(80)
            require(cleanStudio.length >= 2) { "Nome do estúdio deve ter ao menos 2 caracteres." }
            require(cleanDesigner.length >= 2) { "Nome da profissional deve ter ao menos 2 caracteres." }

            val docRef = userDoc(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "studioName" to cleanStudio,
                        "designerName" to cleanDesigner,
                        "bookingSlug" to sanitizeSlug(profile.bookingSlug),
                        "bio" to profile.bio.trim().take(300),
                        "city" to profile.city.trim().take(80),
                        "whatsappNumber" to profile.whatsappNumber.trim().take(25),
                        "instagramHandle" to profile.instagramHandle.trim().take(50),
                        "logoBase64" to profile.logoBase64.take(150000),
                        "monthlyGoalCents" to profile.monthlyGoalCents.coerceIn(0L, 100000000L),
                        "depositPercent" to profile.depositPercent.coerceIn(0L, 100L),
                        "cancellationHours" to profile.cancellationHours.coerceIn(0L, 168L),
                        "autoConfirmOnline" to profile.autoConfirmOnline,
                        "googleCalendarSyncEnabled" to profile.googleCalendarSyncEnabled,
                        "workHoursSummary" to profile.workHoursSummary.trim().take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(profile.copy(studioName = cleanStudio, designerName = cleanDesigner).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Services ---

    suspend fun saveService(userId: String, service: LashService): Result<Unit> {
        val colPath = "users/$userId/services"
        return try {
            val uid = requireUserId(userId)
            val cleanName = service.name.trim().take(80)
            require(cleanName.length >= 2) { "Nome do procedimento precisa de ao menos 2 caracteres." }
            val col = userDoc(uid).collection("services")
            if (service.id.isBlank()) {
                val docRef = col.document()
                docRef.set(service.copy(name = cleanName).toCreateMap(uid)).await()
            } else {
                col.document(service.id).update(
                    mapOf(
                        "name" to cleanName,
                        "category" to ServiceCategory.fromRaw(service.category).name,
                        "description" to service.description.trim().take(300),
                        "durationMinutes" to service.durationMinutes.coerceIn(15L, 480L),
                        "priceCents" to service.priceCents.coerceIn(0L, 10000000L),
                        "maintenanceDays" to service.maintenanceDays.coerceIn(0L, 60L),
                        "depositRequired" to service.depositRequired,
                        "active" to service.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun loadStandardLashCatalog(userId: String): Result<Unit> {
        val colPath = "users/$userId/services"
        return try {
            val uid = requireUserId(userId)
            val col = userDoc(uid).collection("services")
            val templates = listOf(
                LashService(
                    name = "Volume Brasileiro",
                    category = ServiceCategory.APLICACAO.name,
                    description = "Fios em formato Y que oferecem preenchimento marcante e alta retenção.",
                    durationMinutes = 120L,
                    priceCents = 18000L,
                    maintenanceDays = 21L,
                    depositRequired = true,
                    active = true
                ),
                LashService(
                    name = "Fio a Fio Clássico",
                    category = ServiceCategory.APLICACAO.name,
                    description = "Efeito rímel natural e elegante respeitando cada fio natural.",
                    durationMinutes = 110L,
                    priceCents = 15000L,
                    maintenanceDays = 20L,
                    depositRequired = true,
                    active = true
                ),
                LashService(
                    name = "Volume Russo",
                    category = ServiceCategory.APLICACAO.name,
                    description = "Fans artesanais ultrafinos para olhar denso, leve e sofisticado.",
                    durationMinutes = 150L,
                    priceCents = 22000L,
                    maintenanceDays = 21L,
                    depositRequired = true,
                    active = true
                ),
                LashService(
                    name = "Manutenção 15–21 Dias",
                    category = ServiceCategory.MANUTENCAO.name,
                    description = "Higienização, remoção de fios crescidos e reposição do mapping.",
                    durationMinutes = 90L,
                    priceCents = 11500L,
                    maintenanceDays = 21L,
                    depositRequired = true,
                    active = true
                ),
                LashService(
                    name = "Lash Lifting + Tintura",
                    category = ServiceCategory.LIFTING.name,
                    description = "Curvatura e nutrição dos cílios naturais com efeito duradouro.",
                    durationMinutes = 75L,
                    priceCents = 14000L,
                    maintenanceDays = 45L,
                    depositRequired = false,
                    active = true
                )
            )
            val batch = db.batch()
            for (svc in templates) {
                val ref = col.document()
                batch.set(ref, svc.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteService(userId: String, serviceId: String): Result<Unit> {
        val path = "users/$userId/services/$serviceId"
        return try {
            val uid = requireUserId(userId)
            require(serviceId.isNotBlank())
            userDoc(uid).collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Clients & Anamnesis ---

    suspend fun saveClient(userId: String, client: LashClient): Result<String> {
        val colPath = "users/$userId/clients"
        return try {
            val uid = requireUserId(userId)
            val cleanName = client.fullName.trim().take(100)
            require(cleanName.length >= 2) { "Nome da cliente precisa de ao menos 2 caracteres." }
            val col = userDoc(uid).collection("clients")
            if (client.id.isBlank()) {
                val docRef = col.document()
                docRef.set(client.copy(fullName = cleanName).toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                col.document(client.id).update(
                    mapOf(
                        "fullName" to cleanName,
                        "phone" to client.phone.trim().take(25),
                        "birthDate" to client.birthDate.trim().take(16),
                        "eyeShape" to client.eyeShape.trim().take(50),
                        "mappingStyle" to client.mappingStyle.trim().take(50),
                        "curvature" to client.curvature.trim().take(20),
                        "thickness" to client.thickness.trim().take(20),
                        "sizesPattern" to client.sizesPattern.trim().take(50),
                        "adhesiveUsed" to client.adhesiveUsed.trim().take(60),
                        "allergyNotes" to client.allergyNotes.trim().take(300),
                        "anamnesisSigned" to client.anamnesisSigned,
                        "loyaltyStamps" to client.loyaltyStamps.coerceIn(0L, 20L),
                        "lastVisitEpochMs" to client.lastVisitEpochMs.coerceAtLeast(0L),
                        "nextMaintenanceEpochMs" to client.nextMaintenanceEpochMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(client.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClient(userId: String, clientId: String): Result<Unit> {
        val path = "users/$userId/clients/$clientId"
        return try {
            val uid = requireUserId(userId)
            require(clientId.isNotBlank())
            userDoc(uid).collection("clients").document(clientId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Appointments ---

    data class CreateAppointmentOutcome(
        val appointmentId: String,
        val resolvedAppointment: LashAppointment,
        val clientCreated: Boolean,
        val mappingSaved: Boolean
    )

    suspend fun createAppointment(
        userId: String,
        appointment: LashAppointment,
        autoRegisterClient: Boolean = true,
        saveCustomMapping: Boolean = false
    ): Result<CreateAppointmentOutcome> {
        val colPath = "users/$userId/appointments"
        return try {
            val uid = requireUserId(userId)
            val cleanClient = appointment.clientName.trim().take(100)
            val cleanService = appointment.serviceName.trim().take(80)
            require(cleanClient.length >= 2) { "Informe o nome da cliente." }
            require(cleanService.length >= 2) { "Informe o procedimento." }
            require(appointment.dateKey.length == 10) { "Data inválida." }
            require(appointment.startTime.length == 5) { "Horário inválido." }

            var resolvedClientId = appointment.clientId.trim()
            var resolvedPhone = appointment.clientPhone.trim()
            var clientCreated = false
            var mappingSaved = false
            val customDetails = if (saveCustomMapping && appointment.mappingSnapshot.isNotBlank()) {
                parseCustomMappingDetails(appointment.mappingSnapshot)
            } else null

            val batch = db.batch()

            if (resolvedClientId.isBlank()) {
                val existingClients = userDoc(uid).collection("clients").get().await()
                    .toObjects(LashClient::class.java)
                val matchedExisting = existingClients.firstOrNull {
                    it.fullName.trim().equals(cleanClient, ignoreCase = true)
                }
                if (matchedExisting != null) {
                    resolvedClientId = matchedExisting.id
                    if (resolvedPhone.isBlank()) {
                        resolvedPhone = matchedExisting.phone
                    }
                } else if (autoRegisterClient) {
                    val newClientRef = userDoc(uid).collection("clients").document()
                    val (parsedStyle, parsedCurvature) = parseMappingSelection(appointment.mappingSnapshot)
                    val styleForClient = customDetails?.style ?: parsedStyle
                    val curvForClient = customDetails?.curvature ?: parsedCurvature
                    val sizesForClient = customDetails?.sectorSizes
                        ?: MappingPreset.fromLabel(parsedStyle)?.let { formatSectorSizes(it.sizes) }.orEmpty()
                    val newClient = LashClient(
                        fullName = cleanClient,
                        phone = resolvedPhone,
                        mappingStyle = styleForClient,
                        curvature = curvForClient,
                        thickness = customDetails?.thickness.orEmpty(),
                        sizesPattern = sizesForClient
                    )
                    batch.set(newClientRef, newClient.toCreateMap(uid))
                    resolvedClientId = newClientRef.id
                    clientCreated = true
                }
            }

            if (customDetails != null && resolvedClientId.isNotBlank()) {
                val mappingRef = userDoc(uid).collection("mappings").document()
                val newMapping = LashMappingRecord(
                    clientId = resolvedClientId,
                    clientName = cleanClient,
                    dateKey = appointment.dateKey,
                    technique = cleanService,
                    mappingStyle = customDetails.style,
                    curvature = customDetails.curvature,
                    thickness = customDetails.thickness,
                    sectorSizes = customDetails.sectorSizes
                )
                batch.set(mappingRef, newMapping.toCreateMap(uid))
                if (!clientCreated) {
                    val clientRef = userDoc(uid).collection("clients").document(resolvedClientId)
                    batch.update(
                        clientRef,
                        mapOf(
                            "mappingStyle" to customDetails.style,
                            "curvature" to customDetails.curvature,
                            "thickness" to customDetails.thickness,
                            "sizesPattern" to customDetails.sectorSizes,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                mappingSaved = true
            }

            val aptRef = userDoc(uid).collection("appointments").document()
            val resolvedAppointment = appointment.copy(
                id = aptRef.id,
                clientId = resolvedClientId,
                clientName = cleanClient,
                clientPhone = resolvedPhone,
                serviceName = cleanService
            )
            batch.set(
                aptRef,
                resolvedAppointment.toCreateMap(uid)
            )
            batch.commit().await()
            Result.success(
                CreateAppointmentOutcome(
                    appointmentId = aptRef.id,
                    resolvedAppointment = resolvedAppointment,
                    clientCreated = clientCreated,
                    mappingSaved = mappingSaved
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentCalendarEventId(
        userId: String,
        appointmentId: String,
        googleCalendarEventId: String
    ): Result<Unit> {
        val path = "users/$userId/appointments/$appointmentId"
        return try {
            val uid = requireUserId(userId)
            require(appointmentId.isNotBlank())
            userDoc(uid).collection("appointments").document(appointmentId).update(
                mapOf(
                    "googleCalendarEventId" to googleCalendarEventId.trim().take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(
        userId: String,
        appointment: LashAppointment,
        newStatus: AppointmentStatus
    ): Result<Unit> {
        val path = "users/$userId/appointments/${appointment.id}"
        return try {
            val uid = requireUserId(userId)
            require(appointment.id.isNotBlank())
            userDoc(uid).collection("appointments").document(appointment.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markReminderSent(userId: String, appointmentId: String): Result<Unit> {
        val path = "users/$userId/appointments/$appointmentId"
        return try {
            val uid = requireUserId(userId)
            require(appointmentId.isNotBlank())
            userDoc(uid).collection("appointments").document(appointmentId).update(
                mapOf(
                    "reminderSent" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDepositPaid(userId: String, appointment: LashAppointment): Result<Unit> {
        val path = "users/$userId/appointments/${appointment.id}"
        return try {
            val uid = requireUserId(userId)
            require(appointment.id.isNotBlank())
            userDoc(uid).collection("appointments").document(appointment.id).update(
                mapOf(
                    "depositPaid" to !appointment.depositPaid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeAppointmentWithCheckout(
        userId: String,
        appointment: LashAppointment,
        paymentMethod: String,
        maintenanceDays: Long,
        client: LashClient?
    ): Result<Unit> {
        val path = "users/$userId/appointments/${appointment.id}"
        return try {
            val uid = requireUserId(userId)
            require(appointment.id.isNotBlank())

            val batch = db.batch()
            val aptRef = userDoc(uid).collection("appointments").document(appointment.id)
            batch.update(
                aptRef,
                mapOf(
                    "status" to AppointmentStatus.CONCLUIDO.name,
                    "depositPaid" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (appointment.priceCents > 0L) {
                val txRef = userDoc(uid).collection("transactions").document()
                val tx = FinanceTransaction(
                    title = "${appointment.serviceName} • ${appointment.clientName}",
                    type = TransactionType.RECEITA.name,
                    category = "Atendimento",
                    paymentMethod = paymentMethod.ifBlank { "PIX" },
                    amountCents = appointment.priceCents,
                    dateKey = appointment.dateKey,
                    appointmentId = appointment.id
                )
                batch.set(txRef, tx.toCreateMap(uid))
            }

            if (client != null && client.id.isNotBlank()) {
                val nowMs = System.currentTimeMillis()
                val returnDays = maintenanceDays.coerceIn(7L, 60L)
                val nextMs = nowMs + TimeUnit.DAYS.toMillis(returnDays)
                val nextStamps = if (client.loyaltyStamps >= 5L) 1L else client.loyaltyStamps + 1L
                val clientRef = userDoc(uid).collection("clients").document(client.id)
                batch.update(
                    clientRef,
                    mapOf(
                        "loyaltyStamps" to nextStamps,
                        "lastVisitEpochMs" to nowMs,
                        "nextMaintenanceEpochMs" to nextMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAppointment(userId: String, appointmentId: String): Result<Unit> {
        val path = "users/$userId/appointments/$appointmentId"
        return try {
            val uid = requireUserId(userId)
            require(appointmentId.isNotBlank())
            userDoc(uid).collection("appointments").document(appointmentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Finance Transactions ---

    suspend fun saveTransaction(userId: String, transaction: FinanceTransaction): Result<Unit> {
        val colPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = transaction.title.trim().take(100)
            require(cleanTitle.length >= 2) { "Descrição precisa de ao menos 2 caracteres." }
            require(transaction.amountCents >= 1L) { "Valor deve ser maior que zero." }
            require(transaction.dateKey.length == 10) { "Data inválida." }

            val col = userDoc(uid).collection("transactions")
            if (transaction.id.isBlank()) {
                col.document().set(transaction.copy(title = cleanTitle).toCreateMap(uid)).await()
            } else {
                col.document(transaction.id).update(
                    mapOf(
                        "title" to cleanTitle,
                        "type" to TransactionType.fromRaw(transaction.type).name,
                        "category" to transaction.category.trim().take(50).ifBlank { "Geral" },
                        "paymentMethod" to transaction.paymentMethod.trim().take(40).ifBlank { "PIX" },
                        "amountCents" to transaction.amountCents.coerceIn(1L, 100000000L),
                        "dateKey" to transaction.dateKey,
                        "appointmentId" to transaction.appointmentId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank())
            userDoc(uid).collection("transactions").document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Supplies / Stock ---

    suspend fun saveSupply(userId: String, supply: SupplyItem): Result<Unit> {
        val colPath = "users/$userId/supplies"
        return try {
            val uid = requireUserId(userId)
            val cleanName = supply.name.trim().take(80)
            require(cleanName.length >= 2) { "Nome do insumo precisa de ao menos 2 caracteres." }

            val col = userDoc(uid).collection("supplies")
            if (supply.id.isBlank()) {
                col.document().set(supply.copy(name = cleanName).toCreateMap(uid)).await()
            } else {
                col.document(supply.id).update(
                    mapOf(
                        "name" to cleanName,
                        "brand" to supply.brand.trim().take(60),
                        "category" to supply.category.trim().take(40).ifBlank { "Fios" },
                        "quantity" to supply.quantity.coerceIn(0L, 10000L),
                        "minQuantity" to supply.minQuantity.coerceIn(0L, 1000L),
                        "unitLabel" to supply.unitLabel.trim().take(30).ifBlank { "unid" },
                        "openedDateKey" to supply.openedDateKey.trim().take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun adjustSupplyQuantity(userId: String, supply: SupplyItem, delta: Long): Result<Unit> {
        val path = "users/$userId/supplies/${supply.id}"
        return try {
            val uid = requireUserId(userId)
            require(supply.id.isNotBlank())
            val nextQty = (supply.quantity + delta).coerceIn(0L, 10000L)
            userDoc(uid).collection("supplies").document(supply.id).update(
                mapOf(
                    "quantity" to nextQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupply(userId: String, supplyId: String): Result<Unit> {
        val path = "users/$userId/supplies/$supplyId"
        return try {
            val uid = requireUserId(userId)
            require(supplyId.isNotBlank())
            userDoc(uid).collection("supplies").document(supplyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Per-Client Lash Mapping Control ---

    suspend fun saveMappingRecordAndSyncClient(
        userId: String,
        record: LashMappingRecord
    ): Result<String> {
        val colPath = "users/$userId/mappings"
        return try {
            val uid = requireUserId(userId)
            val cleanClientName = record.clientName.trim().take(100)
            require(cleanClientName.length >= 2) { "Informe ou selecione o nome da cliente." }
            require(record.dateKey.length == 10) { "Data do mapping inválida." }

            val normalizedSizes = formatSectorSizes(parseSectorSizes(record.sectorSizes))
            val cleanStyle = record.mappingStyle.trim().take(50).ifBlank { "Gatinho" }
            val cleanCurvature = record.curvature.trim().take(20).ifBlank { "CC" }
            val cleanThickness = record.thickness.trim().take(20).ifBlank { "0.07" }
            val cleanAdhesive = record.adhesiveUsed.trim().take(60)
            val cleanTechnique = record.technique.trim().take(80).ifBlank { "Volume Brasileiro" }
            val cleanSpikes = record.spikesPattern.trim().take(100)
            val cleanNotes = record.notes.trim().take(300)
            val rating = record.retentionRating.coerceIn(1L, 5L)

            val clientsCol = userDoc(uid).collection("clients")
            val mappingsCol = userDoc(uid).collection("mappings")
            val mappingRef = if (record.id.isBlank()) mappingsCol.document() else mappingsCol.document(record.id)

            var resolvedClientId = record.clientId.trim()
            var clientCreated = false
            var clientExists = false
            val batch = db.batch()

            if (resolvedClientId.isNotBlank()) {
                clientExists = clientsCol.document(resolvedClientId).get().await().exists()
            } else {
                val existingClients = clientsCol.get().await().toObjects(LashClient::class.java)
                val matchedExisting = existingClients.firstOrNull {
                    it.fullName.trim().equals(cleanClientName, ignoreCase = true)
                }
                if (matchedExisting != null) {
                    resolvedClientId = matchedExisting.id
                    clientExists = true
                } else {
                    val newClientRef = clientsCol.document()
                    val newClient = LashClient(
                        fullName = cleanClientName,
                        mappingStyle = cleanStyle,
                        curvature = cleanCurvature,
                        thickness = cleanThickness,
                        sizesPattern = normalizedSizes,
                        adhesiveUsed = cleanAdhesive
                    )
                    batch.set(newClientRef, newClient.toCreateMap(uid))
                    resolvedClientId = newClientRef.id
                    clientCreated = true
                }
            }

            if (record.id.isBlank()) {
                val sanitized = record.copy(
                    clientId = resolvedClientId,
                    clientName = cleanClientName,
                    technique = cleanTechnique,
                    mappingStyle = cleanStyle,
                    curvature = cleanCurvature,
                    thickness = cleanThickness,
                    sectorSizes = normalizedSizes,
                    spikesPattern = cleanSpikes,
                    adhesiveUsed = cleanAdhesive,
                    retentionRating = rating,
                    notes = cleanNotes
                )
                batch.set(mappingRef, sanitized.toCreateMap(uid))
            } else {
                batch.update(
                    mappingRef,
                    mapOf(
                        "clientId" to resolvedClientId,
                        "clientName" to cleanClientName,
                        "dateKey" to record.dateKey.take(10),
                        "technique" to cleanTechnique,
                        "mappingStyle" to cleanStyle,
                        "curvature" to cleanCurvature,
                        "thickness" to cleanThickness,
                        "sectorSizes" to normalizedSizes,
                        "spikesPattern" to cleanSpikes,
                        "adhesiveUsed" to cleanAdhesive,
                        "retentionRating" to rating,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (clientExists && !clientCreated) {
                batch.update(
                    clientsCol.document(resolvedClientId),
                    mapOf(
                        "mappingStyle" to cleanStyle,
                        "curvature" to cleanCurvature,
                        "thickness" to cleanThickness,
                        "sizesPattern" to normalizedSizes,
                        "adhesiveUsed" to cleanAdhesive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(mappingRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMappingRecord(userId: String, mappingId: String): Result<Unit> {
        val path = "users/$userId/mappings/$mappingId"
        return try {
            val uid = requireUserId(userId)
            require(mappingId.isNotBlank())
            userDoc(uid).collection("mappings").document(mappingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
