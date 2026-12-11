package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LashClient
import com.example.data.LashMappingRecord
import com.example.data.MappingPreset
import com.example.data.StudioProfile
import com.example.data.formatEpochDateBr
import com.example.data.formatSectorSizes
import com.example.data.parseSectorSizes
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.BadgeChip
import com.example.ui.components.ClientMappingControlDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LashMappingDiagramCanvas
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.isNoirSurface
import com.example.ui.components.openWhatsAppMessage
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.AmberContainerLight
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertContainerDark
import com.example.ui.theme.CrimsonAlertContainerLight
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SageContainerDark
import com.example.ui.theme.SageContainerLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun ClientsScreen(
    viewModel: LashAgendaViewModel,
    profileState: UiState<StudioProfile?>,
    clientsState: UiState<List<LashClient>>,
    mappingsState: UiState<List<LashMappingRecord>>
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showOnlyMaintenanceDue by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<LashClient?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var mappingControlClientId by remember { mutableStateOf<String?>(null) }

    val studioName = (profileState as? UiState.Success)?.data?.studioName ?: "nosso estúdio"
    val allMappings = (mappingsState as? UiState.Success)?.data.orEmpty()
    val todayDayMonth = remember { SimpleDateFormat("dd/MM", Locale.forLanguageTag("pt-BR")).format(Date()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingClient = null
                    showFormSheet = true
                },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_client_fab")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "Nova cliente")
            }
        }
    ) { innerPadding ->
        when (clientsState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(clientsState.message)
            }
            is UiState.Success -> {
                val allClients = clientsState.data
                val now = System.currentTimeMillis()
                val dueThreshold = now + TimeUnit.DAYS.toMillis(3)

                val maintenanceDueClients = allClients.filter {
                    it.nextMaintenanceEpochMs in 1..dueThreshold
                }
                val birthdayClients = allClients.filter {
                    it.birthDate.startsWith(todayDayMonth)
                }

                val filtered = allClients.filter { client ->
                    val matchesSearch = searchQuery.isBlank() ||
                        client.fullName.contains(searchQuery, ignoreCase = true) ||
                        client.mappingStyle.contains(searchQuery, ignoreCase = true) ||
                        client.phone.contains(searchQuery)
                    val matchesFilter = !showOnlyMaintenanceDue ||
                        (client.nextMaintenanceEpochMs in 1..dueThreshold)
                    matchesSearch && matchesFilter
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Clientes & Anamnese",
                            subtitle = "${allClients.size} fichas cadastradas"
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar por nome, telefone ou mapping...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("client_search_input")
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showOnlyMaintenanceDue,
                                onClick = { showOnlyMaintenanceDue = false },
                                label = { Text("Todas (${allClients.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                            FilterChip(
                                selected = showOnlyMaintenanceDue,
                                onClick = { showOnlyMaintenanceDue = true },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Manutenção (${maintenanceDueClients.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    if (birthdayClients.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Cake,
                                            contentDescription = null,
                                            tint = CrimsonRed
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Aniversariante hoje!",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = birthdayClients.joinToString(", ") { it.fullName },
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            val first = birthdayClients.first()
                                            openWhatsAppMessage(
                                                context,
                                                first.phone,
                                                "Feliz aniversário, ${first.fullName}! O $studioName deseja um dia incrível e preparou um mimo especial para sua próxima aplicação de cílios!"
                                            )
                                        }
                                    ) {
                                        Text("Parabenizar", color = CrimsonRed, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PersonAdd,
                                title = "Nenhuma cliente encontrada",
                                subtitle = "Cadastre suas clientes com ficha de anamnese, curvatura, cola e tamanhos de mapping.",
                                actionLabel = "Cadastrar Cliente",
                                onAction = {
                                    editingClient = null
                                    showFormSheet = true
                                }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { client ->
                            val isMaintenanceDue = client.nextMaintenanceEpochMs in 1..dueThreshold
                            val clientMappingHistory = allMappings.filter { it.clientId == client.id }
                            ClientAnamnesisCard(
                                client = client,
                                mappingHistoryCount = clientMappingHistory.size,
                                latestMapping = clientMappingHistory.firstOrNull(),
                                isMaintenanceDue = isMaintenanceDue,
                                onEdit = {
                                    editingClient = client
                                    showFormSheet = true
                                },
                                onOpenMapping = {
                                    mappingControlClientId = client.id
                                },
                                onDelete = { viewModel.deleteClient(client.id) },
                                onSendMaintenance = {
                                    openWhatsAppMessage(
                                        context,
                                        client.phone,
                                        "Oi ${client.fullName}! Já está na hora da sua manutenção dos cílios no $studioName para manter seu olhar impecável! Quer reservar um horário essa semana?"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        ClientFormSheet(
            existing = editingClient,
            onDismiss = { showFormSheet = false },
            onSave = { saved ->
                viewModel.saveClient(saved)
                showFormSheet = false
            }
        )
    }

    val targetClientId = mappingControlClientId
    if (targetClientId != null && clientsState is UiState.Success) {
        val targetClient = clientsState.data.firstOrNull { it.id == targetClientId }
        if (targetClient != null) {
            val clientHistory = allMappings.filter { it.clientId == targetClient.id }
            ClientMappingControlDialog(
                client = targetClient,
                clientMappings = clientHistory,
                onDismiss = { mappingControlClientId = null },
                onSaveMapping = { record -> viewModel.saveMappingRecord(record) },
                onDeleteMapping = { mappingId -> viewModel.deleteMappingRecord(mappingId) }
            )
        }
    }
}

@Composable
private fun ClientAnamnesisCard(
    client: LashClient,
    mappingHistoryCount: Int,
    latestMapping: LashMappingRecord?,
    isMaintenanceDue: Boolean,
    onEdit: () -> Unit,
    onOpenMapping: () -> Unit,
    onDelete: () -> Unit,
    onSendMaintenance: () -> Unit
) {
    val isDark = isNoirSurface()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = client.fullName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = client.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (client.phone.isNotBlank()) {
                            Text(
                                text = client.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar ficha")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir cliente")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (client.anamnesisSigned) {
                    BadgeChip(
                        text = "Anamnese OK",
                        icon = Icons.Rounded.VerifiedUser,
                        containerColor = if (isDark) SageContainerDark else SageContainerLight,
                        contentColor = SageConfirmed
                    )
                } else {
                    BadgeChip(
                        text = "Anamnese Pendente",
                        icon = Icons.Rounded.WarningAmber,
                        containerColor = if (isDark) AmberContainerDark else AmberContainerLight,
                        contentColor = AmberPending
                    )
                }

                if (isMaintenanceDue) {
                    BadgeChip(
                        text = "Manutenção: ${formatEpochDateBr(client.nextMaintenanceEpochMs)}",
                        containerColor = if (isDark) CrimsonAlertContainerDark else CrimsonAlertContainerLight,
                        contentColor = CrimsonAlert
                    )
                } else if (client.nextMaintenanceEpochMs > 0L) {
                    BadgeChip(
                        text = "Retorno: ${formatEpochDateBr(client.nextMaintenanceEpochMs)}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val mapping = client.mappingSummary()
            val hasVisualMapping = mapping.isNotBlank() || latestMapping != null
            if (hasVisualMapping) {
                Spacer(modifier = Modifier.height(10.dp))
                val activeSizes = parseSectorSizes(
                    client.sizesPattern.ifBlank { latestMapping?.sectorSizes ?: "" }
                )
                LashMappingDiagramCanvas(
                    sectorSizes = activeSizes,
                    mappingStyle = client.mappingStyle.ifBlank { latestMapping?.mappingStyle ?: "Gatinho" },
                    curvature = client.curvature.ifBlank { latestMapping?.curvature ?: "CC" },
                    thickness = client.thickness.ifBlank { latestMapping?.thickness ?: "0.07" },
                    spikesPattern = latestMapping?.spikesPattern ?: "",
                    compact = true,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenMapping)
                )
            }

            if (client.adhesiveUsed.isNotBlank() || client.allergyNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (client.adhesiveUsed.isNotBlank()) {
                            Text(
                                text = "Adesivo: ${client.adhesiveUsed}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (client.allergyNotes.isNotBlank()) {
                            Text(
                                text = "Atenção/Alergias: ${client.allergyNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAlert,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Fidelidade:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                repeat(5) { idx ->
                    val filled = idx < client.loyaltyStamps.toInt()
                    Icon(
                        imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (filled) CrimsonRed else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenMapping,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("client_mapping_btn_${client.id}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CrimsonRed),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (mappingHistoryCount > 0) "Mapping ($mappingHistoryCount)" else "Controle Mapping",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonRed,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onSendMaintenance,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Manutenção", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientFormSheet(
    existing: LashClient?,
    onDismiss: () -> Unit,
    onSave: (LashClient) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var birthDate by remember { mutableStateOf(existing?.birthDate ?: "") }
    var eyeShape by remember { mutableStateOf(existing?.eyeShape?.ifBlank { "Amendoados" } ?: "Amendoados") }
    var mappingStyle by remember { mutableStateOf(existing?.mappingStyle?.ifBlank { "Gatinho" } ?: "Gatinho") }
    var curvature by remember { mutableStateOf(existing?.curvature?.ifBlank { "CC" } ?: "CC") }
    var thickness by remember { mutableStateOf(existing?.thickness?.ifBlank { "0.07" } ?: "0.07") }
    var sizesPattern by remember { mutableStateOf(existing?.sizesPattern?.ifBlank { "8-9-10-11-12-11" } ?: "8-9-10-11-12-11") }
    var adhesiveUsed by remember { mutableStateOf(existing?.adhesiveUsed ?: "") }
    var allergyNotes by remember { mutableStateOf(existing?.allergyNotes ?: "") }
    var anamnesisSigned by remember { mutableStateOf(existing?.anamnesisSigned ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val mappingOptions = listOf("Gatinho", "Boneca", "Esquilo", "Kim K", "Fox Eyes", "Natural")
    val curvatureOptions = listOf("C", "CC", "D", "L", "M")
    val thicknessOptions = listOf("0.03", "0.05", "0.07", "0.10", "0.15")
    val eyeShapes = listOf("Amendoados", "Redondos", "Caídos", "Fundos", "Juntos")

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
                        text = if (existing == null) "Nova Cliente & Anamnese" else "Editar Ficha da Cliente",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Dados pessoais, visagismo e segurança",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar cadastro")
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp),
                color = MaterialTheme.colorScheme.outline
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "1. DADOS PESSOAIS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonRed
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nome completo *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("client_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("WhatsApp") },
                        placeholder = { Text("(11) 99999-0000") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it.take(10) },
                        label = { Text("Nascimento") },
                        placeholder = { Text("dd/mm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "2. VISAGISMO & MAPPING PADRÃO",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonRed
                )

                Text("Formato dos Olhos", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(eyeShapes) { shape ->
                        FilterChip(
                            selected = eyeShape == shape,
                            onClick = { eyeShape = shape },
                            label = { Text(shape) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Estilo de Mapping", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(mappingOptions) { m ->
                        FilterChip(
                            selected = mappingStyle == m,
                            onClick = {
                                mappingStyle = m
                                MappingPreset.fromLabel(m)?.let { preset ->
                                    sizesPattern = formatSectorSizes(preset.sizes)
                                }
                            },
                            label = { Text(m) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Curvatura", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(curvatureOptions) { c ->
                        FilterChip(
                            selected = curvature == c,
                            onClick = { curvature = c },
                            label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                Text("Espessura (mm)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(thicknessOptions) { t ->
                        FilterChip(
                            selected = thickness == t,
                            onClick = { thickness = t },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = sizesPattern,
                    onValueChange = { sizesPattern = it },
                    label = { Text("Tamanhos por setor (mm)") },
                    placeholder = { Text("8-9-10-11-12-11") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = adhesiveUsed,
                    onValueChange = { adhesiveUsed = it },
                    label = { Text("Cola / Adesivo utilizado") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "3. SEGURANÇA & ANAMNESE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonRed
                )

                OutlinedTextField(
                    value = allergyNotes,
                    onValueChange = { allergyNotes = it },
                    label = { Text("Alergias, lentes ou sensibilidade") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { anamnesisSigned = !anamnesisSigned },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Checkbox(
                            checked = anamnesisSigned,
                            onCheckedChange = { anamnesisSigned = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = CrimsonRed,
                                checkmarkColor = PureWhite
                            )
                        )
                        Text(
                            text = "Termo de Anamnese assinado pela cliente",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        if (fullName.trim().length < 2) {
                            errorMsg = "Informe o nome da cliente."
                            return@Button
                        }
                        onSave(
                            (existing ?: LashClient()).copy(
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                birthDate = birthDate.trim(),
                                eyeShape = eyeShape.trim(),
                                mappingStyle = mappingStyle.trim(),
                                curvature = curvature.trim(),
                                thickness = thickness.trim(),
                                sizesPattern = sizesPattern.trim(),
                                adhesiveUsed = adhesiveUsed.trim(),
                                allergyNotes = allergyNotes.trim(),
                                anamnesisSigned = anamnesisSigned
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_client_button")
                ) {
                    Text("Salvar Ficha", fontWeight = FontWeight.Bold)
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
