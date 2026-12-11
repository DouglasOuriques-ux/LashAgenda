package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppointmentSource
import com.example.data.AppointmentStatus
import com.example.data.FinanceTransaction
import com.example.data.LashAppointment
import com.example.data.LashClient
import com.example.data.LashMappingRecord
import com.example.data.LashService
import com.example.data.MAPPING_DROPDOWN_OPTIONS
import com.example.data.MAPPING_NAO_INFORMADO
import com.example.data.StudioProfile
import com.example.data.TransactionType
import com.example.data.buildCalendarMonthGrid
import com.example.data.currentMonthPrefix
import com.example.data.dateKeyFromEpochUtc
import com.example.data.dateKeyWithOffset
import com.example.data.formatBrl
import com.example.data.formatDateHeaderPt
import com.example.data.formatDateLongPt
import com.example.data.formatDurationPt
import com.example.data.formatMonthYearPt
import com.example.data.shiftYearMonth
import com.example.data.todayDateKey
import com.example.data.yearMonthFromDateKey
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.AppointmentMappingPreviewDialog
import com.example.ui.components.BadgeChip
import com.example.ui.components.ClientMappingControlDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusPill
import com.example.ui.components.isNoirSurface
import com.example.ui.components.openWhatsAppMessage
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.AmberContainerLight
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SageContainerDark
import com.example.ui.theme.SageContainerLight
import com.example.ui.theme.WhatsAppGreen
import java.util.concurrent.TimeUnit

private enum class AgendaFilter(val label: String) {
    TODOS("Todos"),
    PENDENTES("Pendentes"),
    CONFIRMADOS("Confirmados"),
    ONLINE("Link Online")
}

private enum class AgendaViewMode(val label: String) {
    SEMANA("Semana"),
    CALENDARIO("Calendário")
}

private data class WhatsAppDraft(
    val clientName: String,
    val phone: String,
    val message: String,
    val appointmentId: String = ""
)

@Composable
fun AgendaScreen(
    viewModel: LashAgendaViewModel,
    profileState: UiState<StudioProfile?>,
    appointmentsState: UiState<List<LashAppointment>>,
    clientsState: UiState<List<LashClient>>,
    servicesState: UiState<List<LashService>>,
    mappingsState: UiState<List<LashMappingRecord>>,
    transactionsState: UiState<List<FinanceTransaction>>
) {
    val context = LocalContext.current
    val todayKey = remember { todayDateKey() }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var viewMode by remember { mutableStateOf(AgendaViewMode.SEMANA) }
    val initialYm = remember(todayKey) { yearMonthFromDateKey(todayKey) }
    var calendarYear by remember { mutableIntStateOf(initialYm.first) }
    var calendarMonth by remember { mutableIntStateOf(initialYm.second) }
    var selectedFilter by remember { mutableStateOf(AgendaFilter.TODOS) }
    var showNewSheet by remember { mutableStateOf(false) }
    var checkoutTarget by remember { mutableStateOf<LashAppointment?>(null) }
    var mappingClientTargetId by remember { mutableStateOf<String?>(null) }
    var previewMappingAppointment by remember { mutableStateOf<LashAppointment?>(null) }
    var whatsAppDraft by remember { mutableStateOf<WhatsAppDraft?>(null) }

    val baseDateStrip = remember { (-1..12).map { dateKeyWithOffset(it) } }
    val dateStrip = remember(baseDateStrip, selectedDateKey) {
        if (selectedDateKey in baseDateStrip) baseDateStrip else (listOf(selectedDateKey) + baseDateStrip).distinct().sorted()
    }
    val studio = (profileState as? UiState.Success)?.data
    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    val services = (servicesState as? UiState.Success)?.data.orEmpty()
    val allMappings = (mappingsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    val monthPrefix = remember { currentMonthPrefix() }
    val monthIncomeCents = remember(transactions, monthPrefix) {
        transactions
            .filter { it.dateKey.startsWith(monthPrefix) && it.typeEnum == TransactionType.RECEITA }
            .sumOf { it.amountCents }
    }

    val dueThreshold = remember { System.currentTimeMillis() + TimeUnit.DAYS.toMillis(3) }
    val maintenanceReminders = remember(clients, dueThreshold) {
        clients.filter { it.nextMaintenanceEpochMs in 1..dueThreshold }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewSheet = true },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_appointment_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo agendamento")
            }
        }
    ) { innerPadding ->
        when (appointmentsState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(appointmentsState.message)
            }
            is UiState.Success -> {
                val allAppointments = appointmentsState.data
                val dayAppointments = allAppointments.filter { it.dateKey == selectedDateKey }
                val filteredDay = when (selectedFilter) {
                    AgendaFilter.TODOS -> dayAppointments
                    AgendaFilter.PENDENTES -> dayAppointments.filter { it.statusEnum == AppointmentStatus.PENDENTE }
                    AgendaFilter.CONFIRMADOS -> dayAppointments.filter { it.statusEnum == AppointmentStatus.CONFIRMADO }
                    AgendaFilter.ONLINE -> dayAppointments.filter { it.sourceEnum == AppointmentSource.LINK_ONLINE }
                }

                val activeDay = dayAppointments.filter {
                    it.statusEnum != AppointmentStatus.CANCELADO && it.statusEnum != AppointmentStatus.FALTOU
                }
                val expectedCents = activeDay.sumOf { it.priceCents }

                val appointmentCountsByDate = remember(allAppointments) {
                    allAppointments
                        .filter {
                            it.statusEnum != AppointmentStatus.CANCELADO &&
                                it.statusEnum != AppointmentStatus.FALTOU
                        }
                        .groupingBy { it.dateKey }
                        .eachCount()
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    // Header greeting + 2 KPI cards
                    item {
                        AgendaDashboardHeader(
                            selectedDateKey = selectedDateKey,
                            isToday = selectedDateKey == todayKey,
                            monthIncomeCents = monthIncomeCents,
                            expectedDayCents = expectedCents,
                            totalDay = activeDay.size
                        )
                    }

                    // Google Calendar Quick Sync Card
                    item {
                        val isDark = isNoirSurface()
                        val calendarEnabled = studio?.googleCalendarSyncEnabled == true
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    val baseProfile = studio ?: StudioProfile()
                                    if (calendarEnabled) {
                                        viewModel.disableGoogleCalendarSync(baseProfile)
                                    } else {
                                        viewModel.enableGoogleCalendarSync(context, baseProfile)
                                    }
                                }
                                .testTag("agenda_google_calendar_toggle"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (calendarEnabled) SageConfirmed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(34.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (calendarEnabled) {
                                        if (isDark) SageContainerDark else SageContainerLight
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.EventAvailable,
                                            contentDescription = null,
                                            tint = if (calendarEnabled) SageConfirmed else CrimsonRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (calendarEnabled) {
                                            "Google Agenda conectado"
                                        } else {
                                            "Conectar Google Agenda"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (calendarEnabled) {
                                            "Novos agendamentos são espelhados automaticamente"
                                        } else {
                                            "Toque para espelhar seus horários na sua agenda Google"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BadgeChip(
                                    text = if (calendarEnabled) "Ativo" else "Conectar",
                                    containerColor = if (calendarEnabled) {
                                        if (isDark) SageContainerDark else SageContainerLight
                                    } else {
                                        CrimsonRed
                                    },
                                    contentColor = if (calendarEnabled) SageConfirmed else PureWhite
                                )
                            }
                        }
                    }

                    // View mode switcher: Semana vs Calendário
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgendaViewMode.entries.forEach { mode ->
                                    val selected = viewMode == mode
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { viewMode = mode }
                                            .testTag("agenda_view_mode_${mode.name.lowercase()}"),
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) CrimsonRed else MaterialTheme.colorScheme.surface,
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (mode == AgendaViewMode.SEMANA) {
                                                    Icons.Rounded.ViewWeek
                                                } else {
                                                    Icons.Rounded.CalendarMonth
                                                },
                                                contentDescription = null,
                                                tint = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedDateKey != todayKey) {
                                TextButton(
                                    onClick = {
                                        selectedDateKey = todayKey
                                        val (y, m) = yearMonthFromDateKey(todayKey)
                                        calendarYear = y
                                        calendarMonth = m
                                    },
                                    modifier = Modifier.testTag("agenda_jump_today_btn")
                                ) {
                                    Text("Ir para hoje", color = CrimsonRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Date Strip or Full Monthly Calendar
                    item {
                        AnimatedContent(targetState = viewMode, label = "agenda_date_view") { mode ->
                            if (mode == AgendaViewMode.SEMANA) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(dateStrip) { dateKey ->
                                        val (dayName, dayNum) = formatDateHeaderPt(dateKey)
                                        val countOnDay = appointmentCountsByDate[dateKey] ?: 0
                                        val isSelected = dateKey == selectedDateKey
                                        Surface(
                                            modifier = Modifier
                                                .width(62.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    selectedDateKey = dateKey
                                                    val (y, m) = yearMonthFromDateKey(dateKey)
                                                    calendarYear = y
                                                    calendarMonth = m
                                                }
                                                .testTag("date_chip_$dateKey"),
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) CrimsonRed else MaterialTheme.colorScheme.surface,
                                            border = if (isSelected) null else BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = if (dateKey == todayKey) "Hoje" else dayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) PureWhite.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = dayNum,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                countOnDay == 0 -> Color.Transparent
                                                                isSelected -> PureWhite
                                                                else -> CrimsonRed
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                MonthlyAgendaCalendarCard(
                                    year = calendarYear,
                                    month0 = calendarMonth,
                                    todayKey = todayKey,
                                    selectedDateKey = selectedDateKey,
                                    appointmentCounts = appointmentCountsByDate,
                                    onPreviousMonth = {
                                        val (ny, nm) = shiftYearMonth(calendarYear, calendarMonth, -1)
                                        calendarYear = ny
                                        calendarMonth = nm
                                    },
                                    onNextMonth = {
                                        val (ny, nm) = shiftYearMonth(calendarYear, calendarMonth, 1)
                                        calendarYear = ny
                                        calendarMonth = nm
                                    },
                                    onSelectDate = { pickedKey ->
                                        selectedDateKey = pickedKey
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Filter Chips
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AgendaFilter.entries) { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(filter.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonRed,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (filteredDay.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.CalendarToday,
                                    title = "Nenhum atendimento nesta data",
                                    subtitle = "Toque em + para agendar uma cliente manualmente ou compartilhe seu link na aba Vitrine.",
                                    actionLabel = "Novo Agendamento",
                                    onAction = { showNewSheet = true }
                                )
                            }
                        }
                    } else {
                        items(filteredDay, key = { it.id }) { apt ->
                            val matchedClient = clients.firstOrNull { it.id == apt.clientId }
                                ?: clients.firstOrNull { it.fullName.equals(apt.clientName, ignoreCase = true) }
                            AppointmentTimelineCard(
                                appointment = apt,
                                canOpenMapping = matchedClient != null || apt.mappingSnapshot.isNotBlank(),
                                hasLinkedClient = matchedClient != null,
                                onOpenMapping = {
                                    if (matchedClient != null) {
                                        mappingClientTargetId = matchedClient.id
                                    } else {
                                        previewMappingAppointment = apt
                                    }
                                },
                                onConfirm = {
                                    viewModel.updateAppointmentStatus(apt, AppointmentStatus.CONFIRMADO, context)
                                },
                                onMarkNoShow = {
                                    viewModel.updateAppointmentStatus(apt, AppointmentStatus.FALTOU, context)
                                },
                                onCancel = {
                                    viewModel.updateAppointmentStatus(apt, AppointmentStatus.CANCELADO, context)
                                },
                                onDelete = {
                                    viewModel.deleteAppointment(apt.id, apt.googleCalendarEventId, context)
                                },
                                onSyncGoogleCalendar = {
                                    viewModel.syncAppointmentToGoogleCalendar(
                                        context = context,
                                        appointment = apt,
                                        studioName = studio?.studioName ?: "LashAgenda"
                                    )
                                },
                                onToggleDeposit = {
                                    viewModel.toggleDepositPaid(apt)
                                },
                                onCompleteClick = {
                                    checkoutTarget = apt
                                },
                                onWhatsAppClick = {
                                    val msg = buildString {
                                        append("Oi, ${apt.clientName}! Tudo bem? ")
                                        append("Passando para lembrar do seu horário de ${apt.serviceName} ")
                                        append("no dia ${formatDateLongPt(apt.dateKey)} às ${apt.startTime} ")
                                        append("no ${studio?.studioName ?: "nosso estúdio"}. ")
                                        if ((studio?.cancellationHours ?: 0L) > 0L) {
                                            append("Caso precise reagendar, avise com ${studio?.cancellationHours}h de antecedência. ")
                                        }
                                        append("Confirma sua presença?")
                                    }
                                    whatsAppDraft = WhatsAppDraft(
                                        clientName = apt.clientName,
                                        phone = apt.clientPhone,
                                        message = msg,
                                        appointmentId = apt.id
                                    )
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // "Para lembrar hoje" Maintenance Section (Image 4 & Image 5 style)
                    if (maintenanceReminders.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Para lembrar hoje",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                BadgeChip(
                                    text = "${maintenanceReminders.size}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = CrimsonRed
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        items(maintenanceReminders.take(5), key = { "rem_${it.id}" }) { client ->
                            val bookingUrl = "https://lashagenda.app/s/${studio?.bookingSlug ?: "meu-estudio"}"
                            val daysSince = if (client.lastVisitEpochMs > 0L) {
                                TimeUnit.MILLISECONDS.toDays(
                                    (System.currentTimeMillis() - client.lastVisitEpochMs).coerceAtLeast(0L)
                                )
                            } else 21L
                            val overdue = daysSince >= 25L
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        val msg = if (overdue) {
                                            "Oi, ${client.fullName}! Sentimos sua falta por aqui! Como já passou do prazo da manutenção ($daysSince dias), o próximo atendimento é uma aplicação nova. Separei uns horários para você: $bookingUrl"
                                        } else {
                                            "Oi, ${client.fullName}! Já está pertinho da sua manutenção dos cílios para manter seu olhar impecável! Escolha seu horário aqui: $bookingUrl"
                                        }
                                        whatsAppDraft = WhatsAppDraft(
                                            clientName = client.fullName,
                                            phone = client.phone,
                                            message = msg
                                        )
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = client.fullName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = client.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (overdue) {
                                                "$daysSince dias • passou da manutenção"
                                            } else {
                                                "Manutenção próxima"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (overdue) CrimsonRed else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = CircleShape,
                                        color = WhatsAppGreen
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Enviar lembrete",
                                                tint = ObsidianBlack,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSheet) {
        NewAppointmentSheet(
            initialDateKey = selectedDateKey,
            clients = clients,
            services = services,
            mappings = allMappings,
            defaultDepositPercent = studio?.depositPercent ?: 30L,
            defaultGoogleCalendarSync = studio?.googleCalendarSyncEnabled ?: false,
            onDismiss = { showNewSheet = false },
            onSave = { newApt, autoRegisterClient, saveCustomMapping, mirrorToGoogleCalendar ->
                viewModel.createAppointment(
                    appointment = newApt,
                    autoRegisterClient = autoRegisterClient,
                    saveCustomMapping = saveCustomMapping,
                    mirrorToGoogleCalendar = mirrorToGoogleCalendar,
                    context = context,
                    studioName = studio?.studioName ?: "LashAgenda"
                )
                selectedDateKey = newApt.dateKey
                val (y, m) = yearMonthFromDateKey(newApt.dateKey)
                calendarYear = y
                calendarMonth = m
                showNewSheet = false
            }
        )
    }

    checkoutTarget?.let { apt ->
        val matchedClient = clients.firstOrNull { it.id == apt.clientId }
            ?: clients.firstOrNull { it.fullName.equals(apt.clientName, ignoreCase = true) }
        val matchedService = services.firstOrNull { it.id == apt.serviceId }
            ?: services.firstOrNull { it.name.equals(apt.serviceName, ignoreCase = true) }
        CheckoutAppointmentSheet(
            appointment = apt,
            maintenanceDays = matchedService?.maintenanceDays ?: 21L,
            onDismiss = { checkoutTarget = null },
            onConfirmCheckout = { method ->
                viewModel.completeAppointment(
                    appointment = apt,
                    paymentMethod = method,
                    maintenanceDays = matchedService?.maintenanceDays ?: 21L,
                    client = matchedClient
                )
                checkoutTarget = null
            }
        )
    }

    val targetClientId = mappingClientTargetId
    if (targetClientId != null) {
        val targetClient = clients.firstOrNull { it.id == targetClientId }
        if (targetClient != null) {
            ClientMappingControlDialog(
                client = targetClient,
                clientMappings = allMappings.filter { it.clientId == targetClient.id },
                onDismiss = { mappingClientTargetId = null },
                onSaveMapping = { record -> viewModel.saveMappingRecord(record) },
                onDeleteMapping = { mappingId -> viewModel.deleteMappingRecord(mappingId) }
            )
        }
    }

    previewMappingAppointment?.let { apt ->
        AppointmentMappingPreviewDialog(
            appointment = apt,
            onDismiss = { previewMappingAppointment = null }
        )
    }

    whatsAppDraft?.let { draft ->
        WhatsAppReminderSheet(
            draft = draft,
            onDismiss = { whatsAppDraft = null },
            onOpenWhatsApp = { finalMessage ->
                openWhatsAppMessage(context, draft.phone, finalMessage)
                if (draft.appointmentId.isNotBlank()) {
                    viewModel.markReminderSent(draft.appointmentId)
                }
                whatsAppDraft = null
            }
        )
    }
}

@Composable
private fun AgendaDashboardHeader(
    selectedDateKey: String,
    isToday: Boolean,
    monthIncomeCents: Long,
    expectedDayCents: Long,
    totalDay: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = if (isToday) formatDateLongPt(selectedDateKey) else "Agenda selecionada",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isToday) "Agenda de hoje" else formatDateLongPt(selectedDateKey),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "$totalDay cliente(s)",
                style = MaterialTheme.typography.labelMedium,
                color = CrimsonRed,
                fontWeight = FontWeight.Bold
            )
        }

        // 2 clean KPI cards (Image 4 style)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Entrou no mês",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBrl(monthIncomeCents),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "A receber no dia",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBrl(expectedDayCents),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyAgendaCalendarCard(
    year: Int,
    month0: Int,
    todayKey: String,
    selectedDateKey: String,
    appointmentCounts: Map<String, Int>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = remember(year, month0) { buildCalendarMonthGrid(year, month0) }
    val monthTitle = remember(year, month0) { formatMonthYearPt(year, month0) }
    val weekdays = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.size(48.dp).testTag("cal_prev_month_btn")
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mês anterior")
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.size(48.dp).testTag("cal_next_month_btn")
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Próximo mês")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f).height(46.dp))
                        } else {
                            val isSelected = day.dateKey == selectedDateKey
                            val isToday = day.dateKey == todayKey
                            val count = appointmentCounts[day.dateKey] ?: 0
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDate(day.dateKey) }
                                    .testTag("cal_day_${day.dateKey}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) CrimsonRed else Color.Transparent,
                                border = if (isToday && !isSelected) {
                                    BorderStroke(1.2.dp, CrimsonRed)
                                } else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = day.dayNumber.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSelected -> PureWhite
                                            isToday -> CrimsonRed
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (count > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) PureWhite else CrimsonRed)
                                            )
                                            if (count > 1) {
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) PureWhite else CrimsonRed
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(5.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentTimelineCard(
    appointment: LashAppointment,
    canOpenMapping: Boolean,
    hasLinkedClient: Boolean,
    onOpenMapping: () -> Unit,
    onConfirm: () -> Unit,
    onMarkNoShow: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onSyncGoogleCalendar: () -> Unit,
    onToggleDeposit: () -> Unit,
    onCompleteClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isDark = isNoirSurface()
    val isActive = appointment.statusEnum == AppointmentStatus.PENDENTE ||
        appointment.statusEnum == AppointmentStatus.CONFIRMADO

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time & duration block (Image 4 & 7)
                Column(
                    modifier = Modifier.width(58.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = appointment.startTime,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatDurationPt(appointment.durationMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Crimson vertical accent divider
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CrimsonRed)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appointment.clientName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${appointment.serviceName} • ${formatBrl(appointment.priceCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canOpenMapping) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenMapping)
                            .testTag("apt_mapping_btn_${appointment.id}"),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = CrimsonRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Mapping",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonRed
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Mais opções")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isActive) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (appointment.googleCalendarEventId.isBlank()) {
                                            "Espelhar no Google Agenda"
                                        } else {
                                            "Atualizar no Google Agenda"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Sync, null) },
                                onClick = {
                                    menuExpanded = false
                                    onSyncGoogleCalendar()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Marcar Falta (No-Show)") },
                                leadingIcon = { Icon(Icons.Rounded.EventBusy, null) },
                                onClick = {
                                    menuExpanded = false
                                    onMarkNoShow()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cancelar Horário") },
                                leadingIcon = { Icon(Icons.Rounded.EventBusy, null) },
                                onClick = {
                                    menuExpanded = false
                                    onCancel()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Excluir Registro") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(appointment.statusEnum)

                if (appointment.googleCalendarEventId.isNotBlank()) {
                    BadgeChip(
                        text = "Google Agenda",
                        icon = Icons.Rounded.EventAvailable,
                        containerColor = if (isDark) SageContainerDark else SageContainerLight,
                        contentColor = SageConfirmed
                    )
                }

                if (appointment.sourceEnum == AppointmentSource.LINK_ONLINE) {
                    BadgeChip(
                        text = "Link 24/7",
                        icon = Icons.Rounded.Link,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (appointment.depositCents > 0L && isActive) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleDeposit),
                        shape = RoundedCornerShape(50),
                        color = if (appointment.depositPaid) {
                            if (isDark) SageContainerDark else SageContainerLight
                        } else {
                            if (isDark) AmberContainerDark else AmberContainerLight
                        }
                    ) {
                        Text(
                            text = if (appointment.depositPaid) {
                                "Sinal pago"
                            } else {
                                "Sinal ${formatBrl(appointment.depositCents)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (appointment.depositPaid) SageConfirmed else AmberPending,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (appointment.mappingSnapshot.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mapping: ${appointment.mappingSnapshot}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isActive) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onWhatsAppClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (appointment.reminderSent) "Reenviar" else "Lembrar",
                            maxLines = 1
                        )
                    }

                    if (appointment.statusEnum == AppointmentStatus.PENDENTE) {
                        OutlinedButton(
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SageConfirmed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Confirmar", maxLines = 1)
                        }
                    }

                    Button(
                        onClick = onCompleteClick,
                        modifier = Modifier.weight(1.1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Concluir", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatsAppReminderSheet(
    draft: WhatsAppDraft,
    onDismiss: () -> Unit,
    onOpenWhatsApp: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = isNoirSurface()
    var message by remember(draft) { mutableStateOf(draft.message) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Mensagem pronta para ${draft.clientName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Abre no WhatsApp com o texto já escrito.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) SageContainerDark else SageContainerLight,
                border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            Button(
                onClick = { onOpenWhatsApp(message) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir no WhatsApp", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Agora não")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private const val MAPPING_PERSONALIZADO = "Personalizado (digitar)..."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewAppointmentSheet(
    initialDateKey: String,
    clients: List<LashClient>,
    services: List<LashService>,
    mappings: List<LashMappingRecord>,
    defaultDepositPercent: Long,
    defaultGoogleCalendarSync: Boolean,
    onDismiss: () -> Unit,
    onSave: (LashAppointment, Boolean, Boolean, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClientId by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var autoRegisterNewClient by remember { mutableStateOf(true) }
    var selectedServiceId by remember { mutableStateOf(services.firstOrNull()?.id ?: "") }
    var serviceName by remember { mutableStateOf(services.firstOrNull()?.name ?: "Volume Brasileiro") }
    var durationMinutes by remember { mutableStateOf((services.firstOrNull()?.durationMinutes ?: 120L).toString()) }
    var priceReais by remember { mutableStateOf(((services.firstOrNull()?.priceCents ?: 18000L) / 100).toString()) }
    var dateKey by remember { mutableStateOf(initialDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf("14:00") }
    var selectedMappingOption by remember { mutableStateOf(MAPPING_NAO_INFORMADO) }
    var customMappingText by remember { mutableStateOf("") }
    var saveCustomMappingToCatalog by remember { mutableStateOf(true) }
    var mirrorToGoogleCalendar by remember(defaultGoogleCalendarSync) {
        mutableStateOf(defaultGoogleCalendarSync)
    }
    var mappingDropdownExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val matchedClient = remember(clients, selectedClientId, clientName) {
        clients.firstOrNull { selectedClientId.isNotBlank() && it.id == selectedClientId }
            ?: clients.firstOrNull {
                clientName.trim().length >= 2 && it.fullName.trim().equals(clientName.trim(), ignoreCase = true)
            }
    }

    val clientSavedMappingLabel = remember(matchedClient) {
        matchedClient?.mappingSummary()?.takeIf { it.isNotBlank() }?.let { "Ficha atual: $it" }
    }

    val userSavedMappingOptions = remember(mappings) {
        mappings
            .map { "${it.mappingStyle} • Curv. ${it.curvature}" }
            .distinct()
    }

    val mappingMenuItems = remember(clientSavedMappingLabel, userSavedMappingOptions) {
        buildList {
            add(MAPPING_NAO_INFORMADO)
            if (clientSavedMappingLabel != null) {
                add(clientSavedMappingLabel)
            }
            userSavedMappingOptions.forEach { opt ->
                if (!contains(opt)) add(opt)
            }
            MAPPING_DROPDOWN_OPTIONS.filter { it != MAPPING_NAO_INFORMADO }.forEach { opt ->
                if (!contains(opt)) add(opt)
            }
            add(MAPPING_PERSONALIZADO)
        }
    }

    val quickTimes = listOf("09:00", "10:30", "13:30", "15:00", "16:30", "18:00")
    val quickDates = remember(dateKey) {
        val base = (0..5).map { dateKeyWithOffset(it) }
        if (dateKey in base) base else (listOf(dateKey) + base).distinct().sorted()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Novo Agendamento",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Reserva manual com cadastro integrado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outline)

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (clients.isNotEmpty()) {
                    Text("Selecionar cliente cadastrada", style = MaterialTheme.typography.labelMedium, color = CrimsonRed)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(clients) { c ->
                            FilterChip(
                                selected = matchedClient?.id == c.id,
                                onClick = {
                                    selectedClientId = c.id
                                    clientName = c.fullName
                                    clientPhone = c.phone
                                    selectedMappingOption = if (c.mappingSummary().isNotBlank()) {
                                        "Ficha atual: ${c.mappingSummary()}"
                                    } else {
                                        MAPPING_NAO_INFORMADO
                                    }
                                },
                                label = { Text(c.fullName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { typed ->
                        clientName = typed
                        if (selectedClientId.isNotBlank()) {
                            val current = clients.firstOrNull { it.id == selectedClientId }
                            if (current == null || !current.fullName.equals(typed.trim(), ignoreCase = true)) {
                                selectedClientId = ""
                            }
                        }
                    },
                    label = { Text("Nome da Cliente *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("apt_client_name_input")
                )

                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("WhatsApp (com DDD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (clientName.trim().length >= 2) {
                    if (matchedClient != null) {
                        BadgeChip(
                            text = "Cliente já cadastrada • ficha vinculada",
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = CrimsonRed
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { autoRegisterNewClient = !autoRegisterNewClient }
                                .testTag("apt_auto_register_client_toggle"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (autoRegisterNewClient) CrimsonRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = autoRegisterNewClient,
                                    onCheckedChange = { autoRegisterNewClient = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = CrimsonRed,
                                        checkmarkColor = PureWhite
                                    )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            tint = CrimsonRed,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Cadastrar cliente automaticamente",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Salva na aba Clientes junto com WhatsApp e mapping",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (services.isNotEmpty()) {
                    Text("Procedimento do catálogo", style = MaterialTheme.typography.labelMedium, color = CrimsonRed)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(services.filter { it.active }) { svc ->
                            FilterChip(
                                selected = selectedServiceId == svc.id,
                                onClick = {
                                    selectedServiceId = svc.id
                                    serviceName = svc.name
                                    durationMinutes = svc.durationMinutes.toString()
                                    priceReais = (svc.priceCents / 100).toString()
                                },
                                label = { Text("${svc.name} (${formatBrl(svc.priceCents)})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = serviceName,
                    onValueChange = { serviceName = it },
                    label = { Text("Procedimento *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = durationMinutes,
                        onValueChange = { durationMinutes = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duração (min)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceReais,
                        onValueChange = { priceReais = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Valor (R$)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Data do atendimento", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonRed)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Escolher no calendário", color = CrimsonRed)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickDates) { d ->
                        val (dn, dnum) = formatDateHeaderPt(d)
                        FilterChip(
                            selected = dateKey == d,
                            onClick = { dateKey = d },
                            label = { Text("$dn $dnum") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Horário", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickTimes) { t ->
                        FilterChip(
                            selected = startTime == t,
                            onClick = { startTime = t },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it.take(5) },
                    label = { Text("Horário personalizado (HH:MM)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Dropdown Menu for Mapping / Curvature (with "Não informado")
                ExposedDropdownMenuBox(
                    expanded = mappingDropdownExpanded,
                    onExpandedChange = { mappingDropdownExpanded = !mappingDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedMappingOption,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Mapping / Curvatura") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = mappingDropdownExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("apt_mapping_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = mappingDropdownExpanded,
                        onDismissRequest = { mappingDropdownExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mappingMenuItems.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        fontWeight = if (option == selectedMappingOption) FontWeight.Bold else FontWeight.Normal,
                                        color = if (option == selectedMappingOption) CrimsonRed else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    selectedMappingOption = option
                                    mappingDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedMappingOption == MAPPING_PERSONALIZADO) {
                    OutlinedTextField(
                        value = customMappingText,
                        onValueChange = { customMappingText = it },
                        label = { Text("Descreva o mapping personalizado") },
                        placeholder = { Text("Ex: Wispy Fox • Curv. L • 8-12mm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { saveCustomMappingToCatalog = !saveCustomMappingToCatalog }
                            .testTag("apt_save_custom_mapping_toggle"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (saveCustomMappingToCatalog) CrimsonRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = saveCustomMappingToCatalog,
                                onCheckedChange = { saveCustomMappingToCatalog = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = CrimsonRed,
                                    checkmarkColor = PureWhite
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Salvar novo mapping no histórico e menu",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Fica disponível na aba Mapping e nos próximos agendamentos (sem duplicar a cliente)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { mirrorToGoogleCalendar = !mirrorToGoogleCalendar }
                        .testTag("apt_sync_google_calendar_toggle"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (mirrorToGoogleCalendar) SageConfirmed.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = mirrorToGoogleCalendar,
                            onCheckedChange = { mirrorToGoogleCalendar = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = SageConfirmed,
                                checkmarkColor = PureWhite
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = SageConfirmed,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Espelhar no Google Agenda",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Cria o evento com horário e procedimento na sua agenda Google",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        if (clientName.trim().length < 2) {
                            errorMsg = "Informe o nome completo da cliente."
                            return@Button
                        }
                        if (serviceName.trim().length < 2) {
                            errorMsg = "Informe o nome do procedimento."
                            return@Button
                        }
                        if (!Regex("^\\d{2}:\\d{2}$").matches(startTime)) {
                            errorMsg = "Use o formato HH:MM para o horário (ex: 14:00)."
                            return@Button
                        }
                        val priceCents = (priceReais.toLongOrNull() ?: 0L) * 100L
                        val depositCents = (priceCents * defaultDepositPercent) / 100L
                        val finalMappingSnapshot = when {
                            selectedMappingOption == MAPPING_NAO_INFORMADO -> ""
                            selectedMappingOption == MAPPING_PERSONALIZADO -> customMappingText.trim()
                            selectedMappingOption.startsWith("Ficha atual: ") ->
                                selectedMappingOption.removePrefix("Ficha atual: ").trim()
                            else -> selectedMappingOption
                        }
                        val shouldSaveCustomMapping = selectedMappingOption == MAPPING_PERSONALIZADO &&
                            customMappingText.isNotBlank() &&
                            saveCustomMappingToCatalog
                        onSave(
                            LashAppointment(
                                clientId = matchedClient?.id ?: "",
                                clientName = clientName.trim(),
                                clientPhone = clientPhone.trim().ifBlank { matchedClient?.phone.orEmpty() },
                                serviceId = selectedServiceId,
                                serviceName = serviceName.trim(),
                                dateKey = dateKey,
                                startTime = startTime,
                                durationMinutes = (durationMinutes.toLongOrNull() ?: 120L).coerceIn(15L, 480L),
                                priceCents = priceCents,
                                depositCents = depositCents,
                                depositPaid = false,
                                status = AppointmentStatus.PENDENTE.name,
                                source = AppointmentSource.MANUAL.name,
                                mappingSnapshot = finalMappingSnapshot,
                                notes = notes.trim()
                            ),
                            autoRegisterNewClient,
                            shouldSaveCustomMapping,
                            mirrorToGoogleCalendar
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_appointment_button")
                ) {
                    Text("Confirmar Agendamento", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateKey = dateKeyFromEpochUtc(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Selecionar", color = CrimsonRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutAppointmentSheet(
    appointment: LashAppointment,
    maintenanceDays: Long,
    onDismiss: () -> Unit,
    onConfirmCheckout: (String) -> Unit
) {
    val methods = listOf("PIX", "Cartão Crédito", "Cartão Débito", "Dinheiro")
    var selectedMethod by remember { mutableStateOf("PIX") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Paid, contentDescription = null, tint = SageConfirmed)
                Text("Concluir & Receber", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "${appointment.clientName} • ${appointment.serviceName}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Valor a lançar no caixa: ${formatBrl(appointment.priceCents)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SageConfirmed
            )
            Text("Forma de pagamento", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(methods) { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRed,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
            Text(
                text = "Ao concluir, o valor entra no Caixa, soma 1 selo de fidelidade e programa o retorno para daqui a $maintenanceDays dias.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { onConfirmCheckout(selectedMethod) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Confirmar Recebimento", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Voltar")
            }
        }
    }
}
