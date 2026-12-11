package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppointmentSource
import com.example.data.AppointmentStatus
import com.example.data.LashAppointment
import com.example.data.LashService
import com.example.data.ServiceCategory
import com.example.data.StudioProfile
import com.example.data.dateKeyWithOffset
import com.example.data.formatBrl
import com.example.data.formatDateHeaderPt
import com.example.data.formatDurationPt
import com.example.data.todayDateKey
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.BadgeChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioLogoAvatar
import com.example.ui.components.copyToClipboard
import com.example.ui.components.isNoirSurface
import com.example.ui.components.shareBookingLink
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SageContainerDark
import com.example.ui.theme.SageContainerLight

@Composable
fun ServicesAndVitrineScreen(
    viewModel: LashAgendaViewModel,
    profileState: UiState<StudioProfile?>,
    servicesState: UiState<List<LashService>>
) {
    val context = LocalContext.current
    val isDark = isNoirSurface()
    val studio = (profileState as? UiState.Success)?.data ?: StudioProfile()
    var editingService by remember { mutableStateOf<LashService?>(null) }
    var showServiceSheet by remember { mutableStateOf(false) }
    var showPublicBookingPreview by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingService = null
                    showServiceSheet = true
                },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_service_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo procedimento")
            }
        }
    ) { innerPadding ->
        when (servicesState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(servicesState.message)
            }
            is UiState.Success -> {
                val services = servicesState.data
                val bookingUrl = "https://lashagenda.app/s/${studio.bookingSlug}"

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Vitrine & Link 24/7",
                            subtitle = "Cartão digital e agendamento online sem pausar atendimentos"
                        )
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(155.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_studio_hero),
                                        contentDescription = "Capa da vitrine do estúdio",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                                                )
                                            )
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioLogoAvatar(
                                            studioName = studio.studioName,
                                            logoBase64 = studio.logoBase64,
                                            size = 46.dp,
                                            cornerRadius = 12.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = studio.studioName,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = PureWhite
                                            )
                                            Text(
                                                text = buildString {
                                                    append(studio.designerName)
                                                    if (studio.city.isNotBlank()) append(" • ${studio.city}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PureWhite.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = studio.bio.ifBlank { "Especialista em extensão de cílios e visagismo do olhar." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        BadgeChip(
                                            text = "Sinal ${studio.depositPercent}%",
                                            icon = Icons.Rounded.Shield,
                                            containerColor = if (isDark) SageContainerDark else SageContainerLight,
                                            contentColor = SageConfirmed
                                        )
                                        BadgeChip(
                                            text = "Aviso ${studio.cancellationHours}h antes",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = CrimsonRed
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Link,
                                                contentDescription = null,
                                                tint = CrimsonRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = bookingUrl,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    copyToClipboard(context, "Link LashAgenda", bookingUrl)
                                                    Toast.makeText(context, "Link copiado para a bio!", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copiar link",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { shareBookingLink(context, studio.studioName, studio.bookingSlug) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(46.dp).testTag("share_booking_link_btn")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Enviar Link")
                                        }
                                        Button(
                                            onClick = { showPublicBookingPreview = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrimsonRed,
                                                contentColor = PureWhite
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(46.dp).testTag("preview_online_booking_btn")
                                        ) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Simular Reserva")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PortfolioStyleCard(
                                imageRes = R.drawable.img_lash_classic,
                                title = "Fio a Fio & Brasileiro",
                                subtitle = "Naturalidade & leveza",
                                modifier = Modifier.weight(1f)
                            )
                            PortfolioStyleCard(
                                imageRes = R.drawable.img_lash_volume,
                                title = "Volume Russo & Mega",
                                subtitle = "Densidade & glamour",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Catálogo de Cílios",
                            subtitle = "Duração, valor e ciclo de manutenção",
                            trailing = {
                                if (services.isEmpty()) {
                                    TextButton(onClick = { viewModel.loadStandardCatalog() }) {
                                        Text("Carregar Padrões", color = CrimsonRed)
                                    }
                                }
                            }
                        )
                    }

                    if (services.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Spa,
                                title = "Seu catálogo está vazio",
                                subtitle = "Adicione técnicas como Volume Brasileiro, Fio a Fio ou Lash Lifting, ou carregue o catálogo pronto em 1 toque.",
                                actionLabel = "Carregar 5 Técnicas Padrão",
                                onAction = { viewModel.loadStandardCatalog() }
                            )
                        }
                    } else {
                        items(services, key = { it.id }) { service ->
                            ServiceCatalogCard(
                                service = service,
                                onEdit = {
                                    editingService = service
                                    showServiceSheet = true
                                },
                                onDelete = { viewModel.deleteService(service.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showServiceSheet) {
        ServiceFormSheet(
            existing = editingService,
            onDismiss = { showServiceSheet = false },
            onSave = { saved ->
                viewModel.saveService(saved)
                showServiceSheet = false
            }
        )
    }

    if (showPublicBookingPreview) {
        val activeServices = (servicesState as? UiState.Success)?.data?.filter { it.active }.orEmpty()
        OnlineBookingSimulatorSheet(
            studio = studio,
            services = activeServices,
            onDismiss = { showPublicBookingPreview = false },
            onSubmitBooking = { apt ->
                viewModel.createAppointment(
                    appointment = apt,
                    mirrorToGoogleCalendar = studio.googleCalendarSyncEnabled,
                    context = context,
                    studioName = studio.studioName
                )
                showPublicBookingPreview = false
            }
        )
    }
}

@Composable
private fun PortfolioStyleCard(
    imageRes: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            )
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ServiceCatalogCard(
    service: LashService,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BadgeChip(
                        text = service.categoryEnum.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = CrimsonRed
                    )
                    if (!service.active) {
                        BadgeChip(
                            text = "Oculto",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = service.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (service.description.isNotBlank()) {
                    Text(
                        text = service.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${formatBrl(service.priceCents)} • ${formatDurationPt(service.durationMinutes)} • Retorno ${service.maintenanceDays}d",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonRed
                )
            }
            Column {
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar procedimento")
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir procedimento")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceFormSheet(
    existing: LashService?,
    onDismiss: () -> Unit,
    onSave: (LashService) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: ServiceCategory.APLICACAO) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var duration by remember { mutableStateOf((existing?.durationMinutes ?: 120L).toString()) }
    var priceReais by remember { mutableStateOf(((existing?.priceCents ?: 18000L) / 100).toString()) }
    var maintenanceDays by remember { mutableStateOf((existing?.maintenanceDays ?: 21L).toString()) }
    var depositRequired by remember { mutableStateOf(existing?.depositRequired ?: true) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                Text(
                    text = if (existing == null) "Novo Procedimento" else "Editar Procedimento",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da técnica *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoria", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ServiceCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceReais,
                        onValueChange = { priceReais = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Valor (R$)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duração (min)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = maintenanceDays,
                    onValueChange = { maintenanceDays = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Dias para retorno/manutenção") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição para a vitrine") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { depositRequired = !depositRequired },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        Checkbox(
                            checked = depositRequired,
                            onCheckedChange = { depositRequired = it },
                            colors = CheckboxDefaults.colors(checkedColor = CrimsonRed, checkmarkColor = PureWhite)
                        )
                        Text("Exigir sinal na reserva", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { active = !active },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        Checkbox(
                            checked = active,
                            onCheckedChange = { active = it },
                            colors = CheckboxDefaults.colors(checkedColor = CrimsonRed, checkmarkColor = PureWhite)
                        )
                        Text("Visível no link de agendamento", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            errorMsg = "Informe o nome do procedimento."
                            return@Button
                        }
                        onSave(
                            (existing ?: LashService()).copy(
                                name = name.trim(),
                                category = category.name,
                                description = description.trim(),
                                durationMinutes = (duration.toLongOrNull() ?: 120L).coerceIn(15L, 480L),
                                priceCents = (priceReais.toLongOrNull() ?: 0L) * 100L,
                                maintenanceDays = (maintenanceDays.toLongOrNull() ?: 21L).coerceIn(0L, 60L),
                                depositRequired = depositRequired,
                                active = active
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Salvar Procedimento", fontWeight = FontWeight.Bold)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineBookingSimulatorSheet(
    studio: StudioProfile,
    services: List<LashService>,
    onDismiss: () -> Unit,
    onSubmitBooking: (LashAppointment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf(services.firstOrNull()) }
    var selectedDate by remember { mutableStateOf(todayDateKey()) }
    var selectedTime by remember { mutableStateOf("15:00") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dates = remember { (0..4).map { dateKeyWithOffset(it) } }
    val times = listOf("09:00", "11:00", "14:00", "15:00", "17:30")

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
                        text = "Simular Reserva Online",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = studio.studioName,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonRed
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
                Text(
                    text = "Veja como sua cliente escolhe o serviço e horário 24/7 pelo link da bio:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (services.isEmpty()) {
                    Text(
                        text = "Procedimento padrão: Volume Brasileiro (R$ 180)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(services) { svc ->
                            FilterChip(
                                selected = selectedService?.id == svc.id,
                                onClick = { selectedService = svc },
                                label = { Text("${svc.name} • ${formatBrl(svc.priceCents)}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(dates) { d ->
                        val (dn, dnum) = formatDateHeaderPt(d)
                        FilterChip(
                            selected = selectedDate == d,
                            onClick = { selectedDate = d },
                            label = { Text("$dn $dnum") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(times) { t ->
                        FilterChip(
                            selected = selectedTime == t,
                            onClick = { selectedTime = t },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Nome da cliente *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("WhatsApp") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (clientName.trim().length < 2) {
                            errorMsg = "Informe o nome para confirmar a reserva."
                            return@Button
                        }
                        val svcName = selectedService?.name ?: "Volume Brasileiro"
                        val svcDuration = selectedService?.durationMinutes ?: 120L
                        val svcPrice = selectedService?.priceCents ?: 18000L
                        val depositCents = if (selectedService?.depositRequired != false) {
                            (svcPrice * studio.depositPercent) / 100L
                        } else 0L
                        val initialStatus = if (studio.autoConfirmOnline) {
                            AppointmentStatus.CONFIRMADO.name
                        } else {
                            AppointmentStatus.PENDENTE.name
                        }
                        onSubmitBooking(
                            LashAppointment(
                                clientName = clientName.trim(),
                                clientPhone = clientPhone.trim(),
                                serviceId = selectedService?.id ?: "",
                                serviceName = svcName,
                                dateKey = selectedDate,
                                startTime = selectedTime,
                                durationMinutes = svcDuration,
                                priceCents = svcPrice,
                                depositCents = depositCents,
                                depositPaid = false,
                                status = initialStatus,
                                source = AppointmentSource.LINK_ONLINE.name,
                                notes = "Agendado via Vitrine Online"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Confirmar Reserva", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Fechar")
                }
            }
        }
    }
}
