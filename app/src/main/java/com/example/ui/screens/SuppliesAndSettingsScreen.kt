package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.signOut
import com.example.data.StudioProfile
import com.example.data.SupplyItem
import com.example.data.todayDateKey
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.BadgeChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioLogoAvatar
import com.example.ui.components.encodeLogoUriToBase64
import com.example.ui.components.isNoirSurface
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

@Composable
fun SuppliesAndSettingsScreen(
    viewModel: LashAgendaViewModel,
    profileState: UiState<StudioProfile?>,
    suppliesState: UiState<List<SupplyItem>>,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isDark = isNoirSurface()

    val studio = (profileState as? UiState.Success)?.data ?: StudioProfile()
    var showProfileSheet by remember { mutableStateOf(false) }
    var editingSupply by remember { mutableStateOf<SupplyItem?>(null) }
    var showSupplySheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSupply = null
                    showSupplySheet = true
                },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_supply_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo insumo")
            }
        }
    ) { innerPadding ->
        when (suppliesState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(suppliesState.message)
            }
            is UiState.Success -> {
                val supplies = suppliesState.data
                val lowCount = supplies.count { it.lowStock }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Estúdio & Estoque",
                            subtitle = "Insumos de extensão e regras de agendamento"
                        )
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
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
                                        StudioLogoAvatar(
                                            studioName = studio.studioName,
                                            logoBase64 = studio.logoBase64,
                                            size = 44.dp,
                                            cornerRadius = 12.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(studio.studioName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${studio.designerName} • ${studio.workHoursSummary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showProfileSheet = true },
                                        modifier = Modifier.size(48.dp).testTag("edit_studio_profile_btn")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Editar estúdio")
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BadgeChip(
                                        text = "Sinal ${studio.depositPercent}%",
                                        containerColor = if (isDark) SageContainerDark else SageContainerLight,
                                        contentColor = SageConfirmed
                                    )
                                    BadgeChip(
                                        text = "Cancelamento ${studio.cancellationHours}h",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = CrimsonRed
                                    )
                                    if (studio.googleCalendarSyncEnabled) {
                                        BadgeChip(
                                            text = "Google Agenda",
                                            icon = Icons.Rounded.EventAvailable,
                                            containerColor = if (isDark) SageContainerDark else SageContainerLight,
                                            contentColor = SageConfirmed
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Estoque de Insumos",
                            subtitle = if (lowCount > 0) "$lowCount item(ns) no nível mínimo" else "Fios, adesivos, pads e pinças"
                        )
                    }

                    if (supplies.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Inventory2,
                                title = "Controle seus materiais",
                                subtitle = "Cadastre adesivos/colas (com alerta de 30 dias após aberto), caixas de fios e descartáveis.",
                                actionLabel = "Adicionar Insumo",
                                onAction = {
                                    editingSupply = null
                                    showSupplySheet = true
                                }
                            )
                        }
                    } else {
                        items(supplies, key = { it.id }) { item ->
                            SupplyItemCard(
                                item = item,
                                onIncrement = { viewModel.adjustSupplyQuantity(item, 1L) },
                                onDecrement = { viewModel.adjustSupplyQuantity(item, -1L) },
                                onEdit = {
                                    editingSupply = item
                                    showSupplySheet = true
                                },
                                onDelete = { viewModel.deleteSupply(item.id) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sign_out_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CrimsonRed)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sair da conta Google", color = CrimsonRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showSupplySheet) {
        SupplyFormSheet(
            existing = editingSupply,
            onDismiss = { showSupplySheet = false },
            onSave = { saved ->
                viewModel.saveSupply(saved)
                showSupplySheet = false
            }
        )
    }

    if (showProfileSheet) {
        StudioProfileSheet(
            existing = studio,
            onDismiss = { showProfileSheet = false },
            onToggleGoogleCalendar = { enable ->
                if (enable) {
                    viewModel.enableGoogleCalendarSync(context, studio)
                } else {
                    viewModel.disableGoogleCalendarSync(studio)
                }
            },
            onSave = { updated ->
                viewModel.saveStudioProfile(updated)
                showProfileSheet = false
            }
        )
    }
}

@Composable
private fun SupplyItemCard(
    item: SupplyItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = isNoirSurface()
    val openedDays = item.daysSinceOpened()
    val adhesiveExpired = item.category.contains("Adesivo", ignoreCase = true) && openedDays != null && openedDays >= 30L

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = listOfNotNull(
                            item.category,
                            item.brand.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar insumo")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir insumo")
                    }
                }
            }

            if (item.lowStock || adhesiveExpired) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.lowStock) {
                        BadgeChip(
                            text = "Estoque baixo (mín. ${item.minQuantity})",
                            icon = Icons.Rounded.WarningAmber,
                            containerColor = if (isDark) AmberContainerDark else AmberContainerLight,
                            contentColor = AmberPending
                        )
                    }
                    if (adhesiveExpired) {
                        BadgeChip(
                            text = "Cola aberta há ${openedDays}d — trocar!",
                            icon = Icons.Rounded.WarningAmber,
                            containerColor = if (isDark) CrimsonAlertContainerDark else CrimsonAlertContainerLight,
                            contentColor = CrimsonAlert
                        )
                    }
                }
            } else if (openedDays != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aberto há $openedDays dia(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SageConfirmed
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.quantity} ${item.unitLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.lowStock) AmberPending else MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        IconButton(
                            onClick = onDecrement,
                            enabled = item.quantity > 0L,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Diminuir quantidade")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        IconButton(
                            onClick = onIncrement,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Aumentar quantidade",
                                tint = CrimsonRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplyFormSheet(
    existing: SupplyItem?,
    onDismiss: () -> Unit,
    onSave: (SupplyItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Adesivo/Cola") }
    var quantity by remember { mutableStateOf((existing?.quantity ?: 1L).toString()) }
    var minQuantity by remember { mutableStateOf((existing?.minQuantity ?: 1L).toString()) }
    var unitLabel by remember { mutableStateOf(existing?.unitLabel ?: "frasco") }
    var openedDateKey by remember { mutableStateOf(existing?.openedDateKey ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Adesivo/Cola", "Fios", "Descartáveis", "Preparação", "Pinças")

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
                    text = if (existing == null) "Novo Insumo" else "Editar Insumo",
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
                    label = { Text("Material *") },
                    placeholder = { Text("Ex: Adesivo Elite HS-10") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Marca") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qtd atual") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minQuantity,
                        onValueChange = { minQuantity = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qtd mínima") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Unidade (frasco, caixa, pacote)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openedDateKey,
                    onValueChange = { openedDateKey = it.take(10) },
                    label = { Text("Data de abertura (opcional)") },
                    placeholder = { Text("AAAA-MM-DD") },
                    trailingIcon = {
                        TextButton(onClick = { openedDateKey = todayDateKey() }) {
                            Text("Hoje", color = CrimsonRed)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            errorMsg = "Informe o nome do material."
                            return@Button
                        }
                        onSave(
                            (existing ?: SupplyItem()).copy(
                                name = name.trim(),
                                brand = brand.trim(),
                                category = category,
                                quantity = (quantity.toLongOrNull() ?: 0L).coerceIn(0L, 10000L),
                                minQuantity = (minQuantity.toLongOrNull() ?: 1L).coerceIn(0L, 1000L),
                                unitLabel = unitLabel.trim().ifBlank { "unid" },
                                openedDateKey = openedDateKey.trim()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Salvar Insumo", fontWeight = FontWeight.Bold)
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
fun StudioProfileSheet(
    existing: StudioProfile,
    onDismiss: () -> Unit,
    onToggleGoogleCalendar: ((Boolean) -> Unit)? = null,
    onSave: (StudioProfile) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var studioName by remember { mutableStateOf(existing.studioName) }
    var designerName by remember { mutableStateOf(existing.designerName) }
    var bookingSlug by remember { mutableStateOf(existing.bookingSlug) }
    var city by remember { mutableStateOf(existing.city) }
    var bio by remember { mutableStateOf(existing.bio) }
    var workHours by remember { mutableStateOf(existing.workHoursSummary) }
    var depositPercent by remember { mutableStateOf(existing.depositPercent.toString()) }
    var cancelHours by remember { mutableStateOf(existing.cancellationHours.toString()) }
    var autoConfirm by remember { mutableStateOf(existing.autoConfirmOnline) }
    var logoBase64 by remember { mutableStateOf(existing.logoBase64) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeLogoUriToBase64(context, uri)
            if (encoded != null) {
                logoBase64 = encoded
            } else {
                Toast.makeText(context, "Não foi possível carregar essa imagem.", Toast.LENGTH_SHORT).show()
            }
        }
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
                Text(
                    text = "Perfil & Logo do Estúdio",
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioLogoAvatar(
                            studioName = studioName,
                            logoBase64 = logoBase64,
                            size = 64.dp,
                            cornerRadius = 16.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Logo da Empresa",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Aparece no topo do app e na vitrine",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("pick_studio_logo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = CrimsonRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (logoBase64.isBlank()) "Adicionar logo" else "Trocar logo")
                                }
                                if (logoBase64.isNotBlank()) {
                                    TextButton(onClick = { logoBase64 = "" }) {
                                        Text("Remover", color = CrimsonRed)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = studioName,
                    onValueChange = { studioName = it },
                    label = { Text("Nome do Estúdio *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = designerName,
                    onValueChange = { designerName = it },
                    label = { Text("Seu Nome (Lash Designer) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bookingSlug,
                    onValueChange = { bookingSlug = it },
                    label = { Text("Link da Vitrine (slug)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Cidade / Bairro") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = workHours,
                    onValueChange = { workHours = it },
                    label = { Text("Horário de Atendimento") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = depositPercent,
                        onValueChange = { depositPercent = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Sinal (%)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cancelHours,
                        onValueChange = { cancelHours = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Aviso (horas)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio da Vitrine") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { autoConfirm = !autoConfirm },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        Checkbox(
                            checked = autoConfirm,
                            onCheckedChange = { autoConfirm = it },
                            colors = CheckboxDefaults.colors(checkedColor = CrimsonRed, checkmarkColor = PureWhite)
                        )
                        Text("Confirmar agendamentos online automaticamente", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (onToggleGoogleCalendar != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleGoogleCalendar(!existing.googleCalendarSyncEnabled) }
                            .testTag("profile_google_calendar_toggle"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (existing.googleCalendarSyncEnabled) SageConfirmed.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                            Checkbox(
                                checked = existing.googleCalendarSyncEnabled,
                                onCheckedChange = { onToggleGoogleCalendar(it) },
                                colors = CheckboxDefaults.colors(checkedColor = SageConfirmed, checkmarkColor = PureWhite)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Espelhar agendamentos no Google Agenda",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (existing.googleCalendarSyncEnabled) {
                                        "Conectado • novos horários sincronizam com sua agenda Google"
                                    } else {
                                        "Toque para autorizar acesso ao seu Google Agenda"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (studioName.trim().length < 2 || designerName.trim().length < 2) {
                            errorMsg = "Nome do estúdio e da profissional são obrigatórios."
                            return@Button
                        }
                        onSave(
                            existing.copy(
                                studioName = studioName.trim(),
                                designerName = designerName.trim(),
                                bookingSlug = bookingSlug.trim(),
                                city = city.trim(),
                                bio = bio.trim(),
                                logoBase64 = logoBase64,
                                workHoursSummary = workHours.trim(),
                                depositPercent = (depositPercent.toLongOrNull() ?: 30L).coerceIn(0L, 100L),
                                cancellationHours = (cancelHours.toLongOrNull() ?: 24L).coerceIn(0L, 168L),
                                autoConfirmOnline = autoConfirm
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Salvar Configurações", fontWeight = FontWeight.Bold)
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
