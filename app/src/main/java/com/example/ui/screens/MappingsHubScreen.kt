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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LashClient
import com.example.data.LashMappingRecord
import com.example.data.formatDateLongPt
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
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.PureWhite

@Composable
fun MappingsHubScreen(
    viewModel: LashAgendaViewModel,
    clientsState: UiState<List<LashClient>>,
    mappingsState: UiState<List<LashMappingRecord>>
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeClientId by remember { mutableStateOf<String?>(null) }
    var showNewMappingDialog by remember { mutableStateOf(false) }

    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    val mappings = (mappingsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewMappingDialog = true },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_mapping_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Cadastrar novo mapping")
            }
        }
    ) { innerPadding ->
        when (mappingsState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(mappingsState.message)
            }
            is UiState.Success -> {
                val filteredMappings = mappings.filter { rec ->
                    searchQuery.isBlank() ||
                        rec.clientName.contains(searchQuery, ignoreCase = true) ||
                        rec.mappingStyle.contains(searchQuery, ignoreCase = true) ||
                        rec.technique.contains(searchQuery, ignoreCase = true)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SectionHeader(
                                    title = "Últimos mappings",
                                    subtitle = "${mappings.size} registro(s) salvos por cliente"
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { showNewMappingDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonRed,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("header_new_mapping_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Novo Mapping", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar por cliente, técnica ou estilo...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mapping_search_input")
                        )
                    }

                    if (clients.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Abrir controle de mapping da cliente:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(clients, key = { it.id }) { client ->
                                        FilterChip(
                                            selected = activeClientId == client.id,
                                            onClick = { activeClientId = client.id },
                                            label = { Text(client.fullName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = CrimsonRed,
                                                selectedLabelColor = PureWhite
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredMappings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Visibility,
                                title = "Nenhum mapping no histórico ainda",
                                subtitle = "Toque em Cadastrar Mapping (ou no botão +) para montar o diagrama por setores, curvatura e espessura.",
                                actionLabel = "Cadastrar Mapping",
                                onAction = { showNewMappingDialog = true }
                            )
                        }
                    } else {
                        items(filteredMappings, key = { it.id }) { record ->
                            MappingFeedCard(
                                record = record,
                                onClick = {
                                    val matched = clients.firstOrNull { it.id == record.clientId }
                                        ?: clients.firstOrNull { it.fullName.equals(record.clientName, ignoreCase = true) }
                                    if (matched != null) {
                                        activeClientId = matched.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewMappingDialog) {
        ClientMappingControlDialog(
            client = null,
            clientMappings = mappings,
            clients = clients,
            onDismiss = { showNewMappingDialog = false },
            onSaveMapping = { record ->
                viewModel.saveMappingRecord(record)
                showNewMappingDialog = false
            },
            onDeleteMapping = { mappingId -> viewModel.deleteMappingRecord(mappingId) }
        )
    }

    val targetId = activeClientId
    if (targetId != null) {
        val targetClient = clients.firstOrNull { it.id == targetId }
        if (targetClient != null) {
            ClientMappingControlDialog(
                client = targetClient,
                clientMappings = mappings.filter { it.clientId == targetClient.id },
                clients = clients,
                onDismiss = { activeClientId = null },
                onSaveMapping = { record -> viewModel.saveMappingRecord(record) },
                onDeleteMapping = { mappingId -> viewModel.deleteMappingRecord(mappingId) }
            )
        }
    }
}

@Composable
private fun MappingFeedCard(
    record: LashMappingRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("mapping_feed_card_${record.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = record.clientName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = record.clientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatDateLongPt(record.dateKey)} • ${record.technique}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                BadgeChip(
                    text = record.mappingStyle,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }

            LashMappingDiagramCanvas(
                sectorSizes = parseSectorSizes(record.sectorSizes),
                mappingStyle = record.mappingStyle,
                curvature = record.curvature,
                thickness = record.thickness,
                spikesPattern = record.spikesPattern,
                compact = true,
                showBottomPills = true
            )
        }
    }
}
