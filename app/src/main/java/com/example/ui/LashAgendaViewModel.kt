package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calendar.CalendarAuthStatus
import com.example.calendar.GoogleCalendarSyncService
import com.example.data.AppointmentStatus
import com.example.data.FinanceTransaction
import com.example.data.LashAppointment
import com.example.data.LashClient
import com.example.data.LashMappingRecord
import com.example.data.LashService
import com.example.data.LashStudioRepository
import com.example.data.StudioProfile
import com.example.data.SupplyItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

private sealed interface PendingCalendarAction {
    data class EnableProfile(val profile: StudioProfile) : PendingCalendarAction
    data class UpsertAppointment(
        val appointment: LashAppointment,
        val studioName: String,
        val baseFeedback: String? = null
    ) : PendingCalendarAction
    data class DeleteEvent(
        val eventId: String,
        val clearAppointmentId: String? = null
    ) : PendingCalendarAction
}

class LashAgendaViewModel(
    private val repository: LashStudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _calendarConsentIntent = MutableStateFlow<IntentSender?>(null)
    val calendarConsentIntent: StateFlow<IntentSender?> = _calendarConsentIntent.asStateFlow()

    private var pendingCalendarAction: PendingCalendarAction? = null

    init {
        viewModelScope.launch {
            val displayName = Firebase.auth.currentUser?.displayName
            repository.ensureStudioProfileInitialized(currentUserId, displayName)
                .onFailure { err ->
                    Log.w(TAG, "Profile init note: ${err.message}")
                }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorLabel, rootError)
                emit(UiState.Error(rootError.message ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val studioProfile: StateFlow<UiState<StudioProfile?>> =
        repository.observeStudioProfile(currentUserId)
            .toUiStateFlow("Erro ao carregar perfil do estúdio")

    val services: StateFlow<UiState<List<LashService>>> =
        repository.observeServices(currentUserId)
            .toUiStateFlow("Erro ao carregar catálogo de serviços")

    val clients: StateFlow<UiState<List<LashClient>>> =
        repository.observeClients(currentUserId)
            .toUiStateFlow("Erro ao carregar clientes")

    val appointments: StateFlow<UiState<List<LashAppointment>>> =
        repository.observeAppointments(currentUserId)
            .toUiStateFlow("Erro ao carregar agenda")

    val transactions: StateFlow<UiState<List<FinanceTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toUiStateFlow("Erro ao carregar lançamentos financeiros")

    val supplies: StateFlow<UiState<List<SupplyItem>>> =
        repository.observeSupplies(currentUserId)
            .toUiStateFlow("Erro ao carregar estoque de insumos")

    val mappings: StateFlow<UiState<List<LashMappingRecord>>> =
        repository.observeMappings(currentUserId)
            .toUiStateFlow("Erro ao carregar histórico de mappings")

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearCalendarConsentIntent() {
        _calendarConsentIntent.value = null
    }

    private fun launchMutation(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            block()
                .onSuccess { _feedbackMessage.value = successMsg }
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Não foi possível salvar." }
        }
    }

    fun enableGoogleCalendarSync(context: Context, currentProfile: StudioProfile) {
        viewModelScope.launch {
            when (val status = GoogleCalendarSyncService.authorizeCalendarAccess(context)) {
                is CalendarAuthStatus.Authorized -> {
                    repository.saveStudioProfile(
                        currentUserId,
                        currentProfile.copy(googleCalendarSyncEnabled = true)
                    ).onSuccess {
                        _feedbackMessage.value = "Google Agenda conectado! Novos horários serão espelhados."
                    }.onFailure { err ->
                        _feedbackMessage.value = err.message ?: "Erro ao ativar Google Agenda."
                    }
                }
                is CalendarAuthStatus.NeedsConsent -> {
                    pendingCalendarAction = PendingCalendarAction.EnableProfile(currentProfile)
                    _calendarConsentIntent.value = status.intentSender
                }
                is CalendarAuthStatus.Error -> {
                    _feedbackMessage.value = status.message
                }
            }
        }
    }

    fun disableGoogleCalendarSync(currentProfile: StudioProfile) {
        launchMutation("Espelhamento com o Google Agenda desativado.") {
            repository.saveStudioProfile(
                currentUserId,
                currentProfile.copy(googleCalendarSyncEnabled = false)
            )
        }
    }

    fun onCalendarConsentResult(context: Context, resultCode: Int, data: Intent?) {
        _calendarConsentIntent.value = null
        val action = pendingCalendarAction
        pendingCalendarAction = null

        val token = GoogleCalendarSyncService.extractTokenFromIntent(context, data)
        if (token.isNullOrBlank()) {
            _feedbackMessage.value = if (resultCode == Activity.RESULT_OK) {
                "Não foi possível obter a autorização do Google Agenda."
            } else {
                "Permissão do Google Agenda não concedida."
            }
            return
        }

        if (action == null) return
        viewModelScope.launch {
            when (action) {
                is PendingCalendarAction.EnableProfile -> {
                    repository.saveStudioProfile(
                        currentUserId,
                        action.profile.copy(googleCalendarSyncEnabled = true)
                    ).onSuccess {
                        _feedbackMessage.value = "Google Agenda conectado! Novos horários serão espelhados."
                    }.onFailure { err ->
                        _feedbackMessage.value = err.message ?: "Erro ao salvar preferência do Google Agenda."
                    }
                }
                is PendingCalendarAction.UpsertAppointment -> {
                    performUpsertWithToken(
                        accessToken = token,
                        appointment = action.appointment,
                        studioName = action.studioName,
                        baseFeedback = action.baseFeedback
                    )
                }
                is PendingCalendarAction.DeleteEvent -> {
                    GoogleCalendarSyncService.deleteAppointmentEvent(token, action.eventId)
                        .onSuccess {
                            if (!action.clearAppointmentId.isNullOrBlank()) {
                                repository.updateAppointmentCalendarEventId(
                                    currentUserId,
                                    action.clearAppointmentId,
                                    ""
                                )
                            }
                            _feedbackMessage.value = "Evento removido do Google Agenda."
                        }
                        .onFailure { err ->
                            _feedbackMessage.value = err.message ?: "Erro ao remover do Google Agenda."
                        }
                }
            }
        }
    }

    fun syncAppointmentToGoogleCalendar(
        context: Context,
        appointment: LashAppointment,
        studioName: String
    ) {
        viewModelScope.launch {
            authorizeAndUpsertAppointment(
                context = context,
                appointment = appointment,
                studioName = studioName,
                baseFeedback = null
            )
        }
    }

    private suspend fun authorizeAndUpsertAppointment(
        context: Context,
        appointment: LashAppointment,
        studioName: String,
        baseFeedback: String?
    ) {
        when (val status = GoogleCalendarSyncService.authorizeCalendarAccess(context)) {
            is CalendarAuthStatus.Authorized -> {
                performUpsertWithToken(
                    accessToken = status.accessToken,
                    appointment = appointment,
                    studioName = studioName,
                    baseFeedback = baseFeedback
                )
            }
            is CalendarAuthStatus.NeedsConsent -> {
                pendingCalendarAction = PendingCalendarAction.UpsertAppointment(
                    appointment = appointment,
                    studioName = studioName,
                    baseFeedback = baseFeedback
                )
                _calendarConsentIntent.value = status.intentSender
            }
            is CalendarAuthStatus.Error -> {
                _feedbackMessage.value = if (baseFeedback != null) {
                    "$baseFeedback (Google Agenda: ${status.message})"
                } else {
                    status.message
                }
            }
        }
    }

    private suspend fun performUpsertWithToken(
        accessToken: String,
        appointment: LashAppointment,
        studioName: String,
        baseFeedback: String?
    ) {
        GoogleCalendarSyncService.upsertAppointmentEvent(accessToken, appointment, studioName)
            .onSuccess { eventId ->
                repository.updateAppointmentCalendarEventId(currentUserId, appointment.id, eventId)
                _feedbackMessage.value = if (baseFeedback != null) {
                    "${baseFeedback.removeSuffix("!")} e espelhado no Google Agenda!"
                } else {
                    if (appointment.googleCalendarEventId.isBlank()) {
                        "Espelhado no Google Agenda!"
                    } else {
                        "Evento atualizado no Google Agenda!"
                    }
                }
            }
            .onFailure { err ->
                _feedbackMessage.value = if (baseFeedback != null) {
                    "$baseFeedback Falha ao espelhar no Google Agenda: ${err.message}"
                } else {
                    err.message ?: "Falha ao sincronizar com o Google Agenda."
                }
            }
    }

    private suspend fun deleteFromGoogleCalendarIfLinked(
        context: Context?,
        eventId: String,
        clearAppointmentId: String? = null
    ) {
        if (context == null || eventId.isBlank()) return
        when (val status = GoogleCalendarSyncService.authorizeCalendarAccess(context)) {
            is CalendarAuthStatus.Authorized -> {
                GoogleCalendarSyncService.deleteAppointmentEvent(status.accessToken, eventId)
                    .onSuccess {
                        if (!clearAppointmentId.isNullOrBlank()) {
                            repository.updateAppointmentCalendarEventId(currentUserId, clearAppointmentId, "")
                        }
                    }
                    .onFailure { err ->
                        Log.w(TAG, "Failed deleting Google Calendar event: ${err.message}")
                    }
            }
            is CalendarAuthStatus.NeedsConsent -> {
                pendingCalendarAction = PendingCalendarAction.DeleteEvent(eventId, clearAppointmentId)
                _calendarConsentIntent.value = status.intentSender
            }
            is CalendarAuthStatus.Error -> {
                Log.w(TAG, "Calendar auth skipped on delete: ${status.message}")
            }
        }
    }

    fun saveStudioProfile(profile: StudioProfile) {
        launchMutation("Configurações do estúdio salvas!") {
            repository.saveStudioProfile(currentUserId, profile)
        }
    }

    fun saveService(service: LashService) {
        val msg = if (service.id.isBlank()) "Procedimento adicionado ao catálogo!" else "Procedimento atualizado!"
        launchMutation(msg) {
            repository.saveService(currentUserId, service)
        }
    }

    fun loadStandardCatalog() {
        launchMutation("Catálogo padrão de cílios carregado!") {
            repository.loadStandardLashCatalog(currentUserId)
        }
    }

    fun deleteService(serviceId: String) {
        launchMutation("Procedimento removido.") {
            repository.deleteService(currentUserId, serviceId)
        }
    }

    fun saveClient(client: LashClient) {
        val msg = if (client.id.isBlank()) "Cliente cadastrada com sucesso!" else "Ficha da cliente atualizada!"
        launchMutation(msg) {
            repository.saveClient(currentUserId, client)
        }
    }

    fun deleteClient(clientId: String) {
        launchMutation("Cliente removida.") {
            repository.deleteClient(currentUserId, clientId)
        }
    }

    fun createAppointment(
        appointment: LashAppointment,
        autoRegisterClient: Boolean = true,
        saveCustomMapping: Boolean = false,
        mirrorToGoogleCalendar: Boolean = false,
        context: Context? = null,
        studioName: String = "LashAgenda"
    ) {
        viewModelScope.launch {
            repository.createAppointment(currentUserId, appointment, autoRegisterClient, saveCustomMapping)
                .onSuccess { outcome ->
                    val baseMsg = when {
                        outcome.clientCreated && outcome.mappingSaved ->
                            "Horário agendado, cliente e mapping salvos!"
                        outcome.clientCreated ->
                            "Horário agendado e cliente cadastrada na ficha!"
                        outcome.mappingSaved ->
                            "Horário agendado e novo mapping salvo no catálogo!"
                        else -> "Horário agendado!"
                    }
                    if (mirrorToGoogleCalendar && context != null) {
                        authorizeAndUpsertAppointment(
                            context = context,
                            appointment = outcome.resolvedAppointment,
                            studioName = studioName,
                            baseFeedback = baseMsg
                        )
                    } else {
                        _feedbackMessage.value = baseMsg
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Não foi possível salvar."
                }
        }
    }

    fun updateAppointmentStatus(
        appointment: LashAppointment,
        status: AppointmentStatus,
        context: Context? = null
    ) {
        val msg = when (status) {
            AppointmentStatus.CONFIRMADO -> "Horário confirmado!"
            AppointmentStatus.FALTOU -> "Marcado como falta."
            AppointmentStatus.CANCELADO -> "Agendamento cancelado."
            else -> "Status atualizado."
        }
        viewModelScope.launch {
            repository.updateAppointmentStatus(currentUserId, appointment, status)
                .onSuccess {
                    _feedbackMessage.value = msg
                    if (status == AppointmentStatus.CANCELADO && appointment.googleCalendarEventId.isNotBlank()) {
                        deleteFromGoogleCalendarIfLinked(
                            context = context,
                            eventId = appointment.googleCalendarEventId,
                            clearAppointmentId = appointment.id
                        )
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Não foi possível salvar."
                }
        }
    }

    fun toggleDepositPaid(appointment: LashAppointment) {
        val msg = if (!appointment.depositPaid) "Sinal marcado como pago!" else "Sinal marcado como pendente."
        launchMutation(msg) {
            repository.toggleDepositPaid(currentUserId, appointment)
        }
    }

    fun markReminderSent(appointmentId: String) {
        viewModelScope.launch {
            repository.markReminderSent(currentUserId, appointmentId)
        }
    }

    fun completeAppointment(
        appointment: LashAppointment,
        paymentMethod: String,
        maintenanceDays: Long,
        client: LashClient?
    ) {
        launchMutation("Atendimento concluído e receita lançada no caixa!") {
            repository.completeAppointmentWithCheckout(
                userId = currentUserId,
                appointment = appointment,
                paymentMethod = paymentMethod,
                maintenanceDays = maintenanceDays,
                client = client
            )
        }
    }

    fun deleteAppointment(
        appointmentId: String,
        googleCalendarEventId: String = "",
        context: Context? = null
    ) {
        viewModelScope.launch {
            repository.deleteAppointment(currentUserId, appointmentId)
                .onSuccess {
                    _feedbackMessage.value = "Agendamento excluído."
                    if (googleCalendarEventId.isNotBlank()) {
                        deleteFromGoogleCalendarIfLinked(
                            context = context,
                            eventId = googleCalendarEventId
                        )
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.message ?: "Não foi possível excluir."
                }
        }
    }

    fun saveTransaction(transaction: FinanceTransaction) {
        launchMutation("Lançamento financeiro registrado!") {
            repository.saveTransaction(currentUserId, transaction)
        }
    }

    fun deleteTransaction(transactionId: String) {
        launchMutation("Lançamento removido.") {
            repository.deleteTransaction(currentUserId, transactionId)
        }
    }

    fun saveSupply(supply: SupplyItem) {
        val msg = if (supply.id.isBlank()) "Insumo adicionado ao estoque!" else "Insumo atualizado!"
        launchMutation(msg) {
            repository.saveSupply(currentUserId, supply)
        }
    }

    fun adjustSupplyQuantity(supply: SupplyItem, delta: Long) {
        viewModelScope.launch {
            repository.adjustSupplyQuantity(currentUserId, supply, delta)
                .onFailure { err -> _feedbackMessage.value = err.message ?: "Erro ao ajustar estoque." }
        }
    }

    fun deleteSupply(supplyId: String) {
        launchMutation("Insumo removido.") {
            repository.deleteSupply(currentUserId, supplyId)
        }
    }

    fun saveMappingRecord(record: LashMappingRecord) {
        val msg = if (record.id.isBlank()) {
            "Mapping salvo no histórico e aplicado na ficha!"
        } else {
            "Registro de mapping atualizado!"
        }
        launchMutation(msg) {
            repository.saveMappingRecordAndSyncClient(currentUserId, record)
        }
    }

    fun deleteMappingRecord(mappingId: String) {
        launchMutation("Registro de mapping excluído.") {
            repository.deleteMappingRecord(currentUserId, mappingId)
        }
    }

    private companion object {
        const val TAG = "LashAgendaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
