package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LashAppointment
import com.example.data.LashClient
import com.example.data.LashMappingRecord
import com.example.data.MappingPreset
import com.example.data.formatDateLongPt
import com.example.data.formatSectorSizes
import com.example.data.parseSectorSizes
import com.example.data.todayDateKey
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertContainerDark
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DarkMutedText
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirSurfaceElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SageContainerDark
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LashMappingDiagramCanvas(
    sectorSizes: List<Int>,
    mappingStyle: String,
    curvature: String,
    thickness: String,
    spikesPattern: String = "",
    compact: Boolean = false,
    showBottomPills: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeSizes = remember(sectorSizes) {
        if (sectorSizes.size == 6) sectorSizes.map { it.coerceIn(6, 16) } else parseSectorSizes("")
    }
    val hasSpikes = spikesPattern.isNotBlank() ||
        mappingStyle.contains("Kim", ignoreCase = true) ||
        mappingStyle.contains("Fox", ignoreCase = true) ||
        mappingStyle.contains("Wispy", ignoreCase = true)
    val maxSize = remember(safeSizes) { safeSizes.maxOrNull() ?: 12 }
    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = NoirSurface,
        border = BorderStroke(1.dp, NoirBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mappingStyle.ifBlank { "Gatinho" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                if (hasSpikes) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CrimsonRed.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Spikes",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 118.dp else 156.dp)
            ) {
                val w = size.width
                val h = size.height
                val leftX = w * 0.10f
                val rightX = w * 0.90f
                val cornerY = h * 0.72f
                val upperPeakY = h * 0.50f
                val lowerPeakY = h * 0.93f

                fun upperArchX(t: Float): Float = leftX + (rightX - leftX) * t
                fun upperArchY(t: Float): Float {
                    val omt = 1f - t
                    return omt * omt * cornerY + 2f * omt * t * upperPeakY + t * t * cornerY
                }

                // Subtle iris/pupil outline inside the eye (matches reference image 3 & 6)
                val irisRadius = (h * 0.135f).coerceAtLeast(10f)
                val irisCenter = Offset(w * 0.50f, (upperPeakY + lowerPeakY) * 0.49f)
                drawCircle(
                    color = PureWhite.copy(alpha = 0.18f),
                    radius = irisRadius,
                    center = irisCenter,
                    style = Stroke(width = 1.6f)
                )

                // Lower eyelid arch closing the eye silhouette
                val lowerPath = Path().apply {
                    moveTo(leftX, cornerY)
                    quadraticTo(w * 0.50f, lowerPeakY, rightX, cornerY)
                }
                drawPath(
                    path = lowerPath,
                    color = PureWhite.copy(alpha = 0.35f),
                    style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                )

                // Upper eyelid arch
                val upperPath = Path().apply {
                    moveTo(leftX, cornerY)
                    quadraticTo(w * 0.50f, upperPeakY, rightX, cornerY)
                }
                drawPath(
                    path = upperPath,
                    color = PureWhite,
                    style = Stroke(width = if (compact) 2.2f else 2.8f, cap = StrokeCap.Round)
                )

                // Lash strands + floating circular mm badges across 6 sectors
                val maxStrandLen = h * 0.36f
                val nodeRadius = if (compact) 11.dp.toPx() else 13.dp.toPx()

                for (i in 0 until 6) {
                    val sectorStart = i / 6f
                    val sectorEnd = (i + 1) / 6f
                    val mm = safeSizes[i]
                    val normalizedMm = ((mm - 6).coerceIn(0, 10)) / 10f
                    val lashLen = maxStrandLen * (0.45f + normalizedMm * 0.55f)

                    val strandCount = if (compact) 4 else 5
                    for (s in 0 until strandCount) {
                        val frac = (s + 0.5f) / strandCount
                        val t = sectorStart + (sectorEnd - sectorStart) * frac
                        val sx = upperArchX(t)
                        val sy = upperArchY(t)
                        val angleDeg = -90.0 + (t - 0.5) * 62.0
                        val rad = Math.toRadians(angleDeg)
                        val ex = sx + (cos(rad) * lashLen).toFloat()
                        val ey = sy + (sin(rad) * lashLen).toFloat()
                        val cx = (sx + ex) * 0.5f + ((t - 0.5f) * 6f)
                        val cy = sy + (ey - sy) * 0.58f

                        val lashPath = Path().apply {
                            moveTo(sx, sy)
                            quadraticTo(cx, cy, ex, ey)
                        }
                        drawPath(
                            path = lashPath,
                            color = PureWhite.copy(alpha = 0.90f),
                            style = Stroke(width = if (compact) 1.5f else 1.9f, cap = StrokeCap.Round)
                        )
                    }

                    // Highlighted Crimson Red spikes for Kim K / Fox Eyes / custom spikes
                    val isSpikeSector = when {
                        mappingStyle.contains("Fox", ignoreCase = true) -> i == 4 || i == 5
                        else -> i == 1 || i == 3 || i == 4
                    }
                    if (hasSpikes && isSpikeSector) {
                        val tSpike = (sectorStart + sectorEnd) * 0.5f
                        val sx = upperArchX(tSpike)
                        val sy = upperArchY(tSpike)
                        val spikeLen = lashLen * 1.18f
                        val rad = Math.toRadians(-90.0 + (tSpike - 0.5) * 62.0)
                        val ex = sx + (cos(rad) * spikeLen).toFloat()
                        val ey = sy + (sin(rad) * spikeLen).toFloat()
                        drawLine(
                            color = CrimsonRed,
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = if (compact) 2.2f else 2.8f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Circular numbered mm badge floating above sector tip (matches Image 3 & 6)
                    val tMid = (sectorStart + sectorEnd) * 0.5f
                    val mx = upperArchX(tMid)
                    val my = upperArchY(tMid)
                    val angleMid = Math.toRadians(-90.0 + (tMid - 0.5) * 62.0)
                    val nodeDistance = lashLen + nodeRadius + 4.dp.toPx()
                    val nodeCenter = Offset(
                        x = (mx + (cos(angleMid) * nodeDistance).toFloat()).coerceIn(nodeRadius + 2f, w - nodeRadius - 2f),
                        y = (my + (sin(angleMid) * nodeDistance).toFloat()).coerceIn(nodeRadius + 2f, h - nodeRadius - 2f)
                    )
                    val isPeak = mm == maxSize

                    drawCircle(
                        color = if (isPeak) CrimsonRed else NoirSurfaceElevated,
                        radius = nodeRadius,
                        center = nodeCenter
                    )
                    drawCircle(
                        color = if (isPeak) PureWhite.copy(alpha = 0.85f) else NoirBorder,
                        radius = nodeRadius,
                        center = nodeCenter,
                        style = Stroke(width = 1.4f)
                    )

                    val measured = textMeasurer.measure(
                        text = mm.toString(),
                        style = TextStyle(
                            color = PureWhite,
                            fontSize = if (compact) 10.sp else 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = nodeCenter.x - measured.size.width / 2f,
                            y = nodeCenter.y - measured.size.height / 2f
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "interno",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkMutedText
                )
                Text(
                    text = "externo",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkMutedText
                )
            }

            if (showBottomPills) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (curvature.isNotBlank()) {
                        MappingSpecPill("Curva $curvature")
                    }
                    if (thickness.isNotBlank()) {
                        MappingSpecPill("${thickness} mm")
                    }
                    MappingSpecPill(formatSectorSizes(safeSizes))
                }
            }
        }
    }
}

@Composable
fun MappingSpecPill(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = NoirSurfaceElevated,
        border = BorderStroke(1.dp, NoirBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientMappingControlDialog(
    client: LashClient?,
    clientMappings: List<LashMappingRecord>,
    clients: List<LashClient> = emptyList(),
    onDismiss: () -> Unit,
    onSaveMapping: (LashMappingRecord) -> Unit,
    onDeleteMapping: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClientId by remember(client?.id) { mutableStateOf(client?.id.orEmpty()) }
    var clientNameInput by remember(client?.id) { mutableStateOf(client?.fullName.orEmpty()) }
    var clientDropdownExpanded by remember { mutableStateOf(false) }
    var clientErrorMsg by remember { mutableStateOf<String?>(null) }

    val resolvedClient = remember(client, clients, selectedClientId, clientNameInput) {
        client ?: clients.firstOrNull {
            (selectedClientId.isNotBlank() && it.id == selectedClientId) ||
                (clientNameInput.trim().isNotBlank() && it.fullName.trim().equals(clientNameInput.trim(), ignoreCase = true))
        }
    }
    val displayedHistory = remember(resolvedClient, client, clientMappings) {
        if (client != null) {
            clientMappings
        } else if (resolvedClient != null) {
            clientMappings.filter { it.clientId == resolvedClient.id }
        } else {
            emptyList()
        }
    }
    val latestRecord = displayedHistory.firstOrNull()
    val stateKey = client?.id ?: "new_standalone"

    var editingRecordId by remember(stateKey) { mutableStateOf("") }
    var mappingStyle by remember(stateKey) {
        mutableStateOf(client?.mappingStyle?.ifBlank { null } ?: latestRecord?.mappingStyle ?: "Gatinho")
    }
    var curvature by remember(stateKey) {
        mutableStateOf(client?.curvature?.ifBlank { null } ?: latestRecord?.curvature ?: "CC")
    }
    var thickness by remember(stateKey) {
        mutableStateOf(client?.thickness?.ifBlank { null } ?: latestRecord?.thickness ?: "0.07")
    }
    var technique by remember(stateKey) {
        mutableStateOf(latestRecord?.technique ?: "Volume Brasileiro")
    }
    var sectorSizes by remember(stateKey) {
        mutableStateOf(
            parseSectorSizes(
                client?.sizesPattern?.ifBlank { null } ?: latestRecord?.sectorSizes ?: "8-9-10-11-12-11"
            )
        )
    }
    var spikesPattern by remember(stateKey) {
        mutableStateOf(latestRecord?.spikesPattern ?: "")
    }
    var adhesiveUsed by remember(stateKey) {
        mutableStateOf(client?.adhesiveUsed?.ifBlank { null } ?: latestRecord?.adhesiveUsed ?: "")
    }
    var retentionRating by remember(stateKey) {
        mutableLongStateOf(latestRecord?.retentionRating ?: 5L)
    }
    var notes by remember(stateKey) {
        mutableStateOf(latestRecord?.notes ?: "")
    }

    val techniqueOptions = listOf("Volume Brasileiro", "Fio a Fio", "Volume Russo", "Mega Volume", "Fox / Wispy")
    val curvatureOptions = listOf("C", "CC", "D", "L", "M")
    val thicknessOptions = listOf("0.03", "0.05", "0.07", "0.10", "0.15", "0.20")
    val sectorLabels = listOf(
        "Setor 1 (Int.)",
        "Setor 2",
        "Setor 3",
        "Setor 4",
        "Setor 5",
        "Setor 6 (Ext.)"
    )

    val daysSinceVisit = remember(resolvedClient?.lastVisitEpochMs) {
        val lastMs = resolvedClient?.lastVisitEpochMs ?: 0L
        if (lastMs > 0L) {
            TimeUnit.MILLISECONDS.toDays(
                (System.currentTimeMillis() - lastMs).coerceAtLeast(0L)
            )
        } else null
    }
    val needsNewApplication = daysSinceVisit != null && daysSinceVisit >= 25L
    val headerTitle = resolvedClient?.fullName ?: clientNameInput.trim().ifBlank { "Novo Mapping" }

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
            // Header inspired by Image 3
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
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
                                text = headerTitle.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (resolvedClient != null) {
                                buildString {
                                    append("${displayedHistory.size} mapping(s)")
                                    if (resolvedClient.eyeShape.isNotBlank()) append(" • Olhos ${resolvedClient.eyeShape}")
                                }
                            } else {
                                "Selecione ou digite uma cliente"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                BadgeChip(
                    text = if (needsNewApplication) "Aplicação nova" else "Controle Mapping",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_mapping_dialog_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar controle de mapping")
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp),
                color = MaterialTheme.colorScheme.outline
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (client == null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExposedDropdownMenuBox(
                                expanded = clientDropdownExpanded && clients.isNotEmpty(),
                                onExpandedChange = {
                                    if (clients.isNotEmpty()) {
                                        clientDropdownExpanded = !clientDropdownExpanded
                                    }
                                }
                            ) {
                                OutlinedTextField(
                                    value = clientNameInput,
                                    onValueChange = { typed ->
                                        clientNameInput = typed
                                        clientErrorMsg = null
                                        val matched = clients.firstOrNull {
                                            it.fullName.trim().equals(typed.trim(), ignoreCase = true)
                                        }
                                        selectedClientId = matched?.id.orEmpty()
                                        if (clients.isNotEmpty()) clientDropdownExpanded = true
                                    },
                                    label = { Text("Cliente *") },
                                    placeholder = { Text("Selecione ou digite o nome da cliente") },
                                    trailingIcon = {
                                        if (clients.isNotEmpty()) {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientDropdownExpanded)
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryEditable, true)
                                        .testTag("mapping_client_selector_input")
                                )
                                if (clients.isNotEmpty()) {
                                    val filteredClients = clients.filter {
                                        clientNameInput.isBlank() ||
                                            it.fullName.contains(clientNameInput.trim(), ignoreCase = true)
                                    }
                                    ExposedDropdownMenu(
                                        expanded = clientDropdownExpanded && filteredClients.isNotEmpty(),
                                        onDismissRequest = { clientDropdownExpanded = false }
                                    ) {
                                        filteredClients.forEach { candidate ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(candidate.fullName, fontWeight = FontWeight.SemiBold)
                                                        val hint = candidate.mappingSummary()
                                                        if (hint.isNotBlank()) {
                                                            Text(
                                                                text = hint,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    selectedClientId = candidate.id
                                                    clientNameInput = candidate.fullName
                                                    clientErrorMsg = null
                                                    clientDropdownExpanded = false
                                                    val candidateLatest = clientMappings.firstOrNull { it.clientId == candidate.id }
                                                    if (candidate.mappingStyle.isNotBlank()) {
                                                        mappingStyle = candidate.mappingStyle
                                                    } else if (candidateLatest != null) {
                                                        mappingStyle = candidateLatest.mappingStyle
                                                    }
                                                    if (candidate.curvature.isNotBlank()) {
                                                        curvature = candidate.curvature
                                                    } else if (candidateLatest != null) {
                                                        curvature = candidateLatest.curvature
                                                    }
                                                    if (candidate.thickness.isNotBlank()) {
                                                        thickness = candidate.thickness
                                                    } else if (candidateLatest != null) {
                                                        thickness = candidateLatest.thickness
                                                    }
                                                    val candidateSizes = candidate.sizesPattern.ifBlank {
                                                        candidateLatest?.sectorSizes.orEmpty()
                                                    }
                                                    if (candidateSizes.isNotBlank()) {
                                                        sectorSizes = parseSectorSizes(candidateSizes)
                                                    }
                                                    if (candidate.adhesiveUsed.isNotBlank()) {
                                                        adhesiveUsed = candidate.adhesiveUsed
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (resolvedClient != null) {
                                    "Cliente selecionada: o mapping será salvo na ficha e histórico dela."
                                } else {
                                    "Se for cliente nova, a ficha será criada automaticamente junto com o mapping."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Maintenance / Allergy Warning Card (Image 3 style)
                if (needsNewApplication || (resolvedClient?.allergyNotes?.isNotBlank() == true)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isNoirSurface()) CrimsonAlertContainerDark else MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (needsNewApplication && daysSinceVisit != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = CrimsonAlert,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$daysSinceVisit dias desde o último atendimento",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonAlert
                                        )
                                    }
                                    Text(
                                        text = "Passou de 25 dias: avaliar aplicação nova.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                val allergyText = resolvedClient?.allergyNotes.orEmpty()
                                if (allergyText.isNotBlank()) {
                                    Text(
                                        text = "Atenção / Sensibilidade: $allergyText",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CrimsonAlert
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Eye Mapping Diagram (Image 3 style)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (latestRecord != null) {
                                "Mapping em edição • Último: ${formatDateLongPt(latestRecord.dateKey)}"
                            } else {
                                "Diagrama do Olho • Tempo Real"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LashMappingDiagramCanvas(
                            sectorSizes = sectorSizes,
                            mappingStyle = mappingStyle,
                            curvature = curvature,
                            thickness = thickness,
                            spikesPattern = spikesPattern,
                            compact = false,
                            showBottomPills = true
                        )
                    }
                }

                // Quick Repeat CTA when client already has a saved mapping (Image 3)
                if (latestRecord != null) {
                    item {
                        OutlinedButton(
                            onClick = {
                                onSaveMapping(
                                    latestRecord.copy(
                                        id = "",
                                        dateKey = todayDateKey()
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("repeat_last_mapping_btn"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CrimsonRed)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = CrimsonRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Repetir último mapping hoje",
                                color = CrimsonRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 1-Tap Style Presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Modelos Rápidos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(MappingPreset.entries) { preset ->
                                val selected = mappingStyle.equals(preset.label, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        mappingStyle = preset.label
                                        sectorSizes = preset.sizes
                                        spikesPattern = preset.spikesHint
                                    },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonRed,
                                        selectedLabelColor = PureWhite
                                    ),
                                    modifier = Modifier.testTag("mapping_preset_${preset.name.lowercase()}")
                                )
                            }
                        }
                        MappingPreset.fromLabel(mappingStyle)?.let { matched ->
                            Text(
                                text = "${matched.label}: ${matched.effectTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = mappingStyle,
                            onValueChange = { mappingStyle = it },
                            label = { Text("Nome do Estilo / Mapping *") },
                            placeholder = { Text("Ex: Gatinho, Fox Wispy, Personalizado") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mapping_custom_style_input")
                        )
                    }
                }

                // Interactive 6-Sector Editor
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ajuste por Setor (mm)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        for (rowIndex in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (colIndex in 0..2) {
                                    val sectorIdx = rowIndex * 3 + colIndex
                                    val currentMm = sectorSizes[sectorIdx]
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = sectorLabels[sectorIdx],
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        val mutable = sectorSizes.toMutableList()
                                                        mutable[sectorIdx] = (currentMm - 1).coerceIn(6, 16)
                                                        sectorSizes = mutable
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("sector_dec_$sectorIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Remove,
                                                        contentDescription = "Diminuir setor ${sectorIdx + 1}",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "$currentMm",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CrimsonRed
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val mutable = sectorSizes.toMutableList()
                                                        mutable[sectorIdx] = (currentMm + 1).coerceIn(6, 16)
                                                        sectorSizes = mutable
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("sector_inc_$sectorIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Aumentar setor ${sectorIdx + 1}",
                                                        modifier = Modifier.size(16.dp)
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

                // Technical Attributes (chips + custom editing)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Técnica", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(techniqueOptions) { opt ->
                                FilterChip(
                                    selected = technique.equals(opt, ignoreCase = true),
                                    onClick = { technique = opt },
                                    label = { Text(opt) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonRed,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        Text("Curvatura", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(curvatureOptions) { opt ->
                                FilterChip(
                                    selected = curvature.equals(opt, ignoreCase = true),
                                    onClick = { curvature = opt },
                                    label = { Text(opt) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonRed,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        Text("Espessura (mm)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(thicknessOptions) { opt ->
                                FilterChip(
                                    selected = thickness.equals(opt, ignoreCase = true),
                                    onClick = { thickness = opt },
                                    label = { Text(opt) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonRed,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = technique,
                                onValueChange = { technique = it },
                                label = { Text("Técnica") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = curvature,
                                onValueChange = { curvature = it },
                                label = { Text("Curv.") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(0.75f)
                            )
                            OutlinedTextField(
                                value = thickness,
                                onValueChange = { thickness = it },
                                label = { Text("Espess.") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(0.85f)
                            )
                        }
                    }
                }

                // Adhesive, Spikes, Retention & Notes
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = adhesiveUsed,
                            onValueChange = { adhesiveUsed = it },
                            label = { Text("Cola / Adesivo utilizado") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = spikesPattern,
                            onValueChange = { spikesPattern = it },
                            label = { Text("Spikes / Camadas (opcional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Retenção:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row {
                                (1L..5L).forEach { star ->
                                    IconButton(
                                        onClick = { retentionRating = star },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("retention_star_$star")
                                    ) {
                                        Icon(
                                            imageVector = if (star <= retentionRating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Nota $star",
                                            tint = if (star <= retentionRating) CrimsonRed else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Observações técnicas (umidade, olho sensível...)") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (clientErrorMsg != null) {
                            Text(
                                text = clientErrorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                val finalClientName = resolvedClient?.fullName ?: clientNameInput.trim()
                                if (finalClientName.length < 2) {
                                    clientErrorMsg = "Informe ou selecione o nome da cliente."
                                    return@Button
                                }
                                clientErrorMsg = null
                                onSaveMapping(
                                    LashMappingRecord(
                                        id = editingRecordId,
                                        clientId = resolvedClient?.id.orEmpty(),
                                        clientName = finalClientName,
                                        dateKey = todayDateKey(),
                                        technique = technique.trim().ifBlank { "Volume Brasileiro" },
                                        mappingStyle = mappingStyle.trim().ifBlank { "Gatinho" },
                                        curvature = curvature.trim().ifBlank { "CC" },
                                        thickness = thickness.trim().ifBlank { "0.07" },
                                        sectorSizes = formatSectorSizes(sectorSizes),
                                        spikesPattern = spikesPattern.trim(),
                                        adhesiveUsed = adhesiveUsed.trim(),
                                        retentionRating = retentionRating,
                                        notes = notes.trim()
                                    )
                                )
                                editingRecordId = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_mapping_record_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Salvar Mapping & Atualizar Ficha",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // History Section
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = CrimsonRed
                        )
                        Text(
                            text = "Histórico de Mappings (${displayedHistory.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (displayedHistory.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "Nenhum mapping registrado para esta cliente ainda. Ajuste o diagrama acima e toque em Salvar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(displayedHistory, key = { it.id }) { record ->
                        MappingHistoryCard(
                            record = record,
                            onReapply = {
                                editingRecordId = ""
                                mappingStyle = record.mappingStyle
                                curvature = record.curvature
                                thickness = record.thickness
                                technique = record.technique
                                sectorSizes = record.parsedSectors()
                                spikesPattern = record.spikesPattern
                                adhesiveUsed = record.adhesiveUsed
                                retentionRating = record.retentionRating
                                notes = record.notes
                            },
                            onDelete = { onDeleteMapping(record.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MappingHistoryCard(
    record: LashMappingRecord,
    onReapply: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatDateLongPt(record.dateKey)} • ${record.mappingStyle}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${record.technique} • Curv. ${record.curvature} • ${record.thickness} mm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BadgeChip(
                        text = "${record.retentionRating}/5",
                        icon = Icons.Rounded.Star,
                        containerColor = if (isNoirSurface()) SageContainerDark else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = SageConfirmed
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Excluir registro de mapping"
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Setores: ${record.parsedSectors().joinToString(" - ")} mm",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            if (record.adhesiveUsed.isNotBlank()) {
                Text(
                    text = "Adesivo: ${record.adhesiveUsed}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (record.notes.isNotBlank()) {
                Text(
                    text = record.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onReapply,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Carregar no Editor", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentMappingPreviewDialog(
    appointment: LashAppointment,
    onDismiss: () -> Unit
) {
    val sizes = remember(appointment.mappingSnapshot) {
        parseSectorSizes(appointment.mappingSnapshot)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Mapping • ${appointment.clientName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = appointment.serviceName,
                style = MaterialTheme.typography.titleSmall,
                color = CrimsonRed
            )
            LashMappingDiagramCanvas(
                sectorSizes = sizes,
                mappingStyle = appointment.mappingSnapshot.ifBlank { "Mapping do Horário" },
                curvature = "",
                thickness = "",
                compact = false
            )
            if (appointment.notes.isNotBlank()) {
                Text(
                    text = appointment.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Fechar")
            }
        }
    }
}
