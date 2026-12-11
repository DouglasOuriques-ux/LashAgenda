package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FinanceTransaction
import com.example.data.StudioProfile
import com.example.data.TransactionType
import com.example.data.currentMonthPrefix
import com.example.data.formatBrl
import com.example.data.formatDateLongPt
import com.example.data.todayDateKey
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.isNoirSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertContainerDark
import com.example.ui.theme.CrimsonAlertContainerLight
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SageContainerDark
import com.example.ui.theme.SageContainerLight

@Composable
fun FinanceScreen(
    viewModel: LashAgendaViewModel,
    profileState: UiState<StudioProfile?>,
    transactionsState: UiState<List<FinanceTransaction>>
) {
    val studio = (profileState as? UiState.Success)?.data ?: StudioProfile()
    var filterType by remember { mutableStateOf<TransactionType?>(null) }
    var showNewTxSheet by remember { mutableStateOf(false) }
    var showGoalSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewTxSheet = true },
                containerColor = CrimsonRed,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_transaction_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento")
            }
        }
    ) { innerPadding ->
        when (transactionsState) {
            UiState.Loading -> LoadingStateBox(Modifier.padding(innerPadding))
            is UiState.Error -> Box(Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorStateCard(transactionsState.message)
            }
            is UiState.Success -> {
                val allTx = transactionsState.data
                val monthPrefix = remember { currentMonthPrefix() }
                val monthTx = allTx.filter { it.dateKey.startsWith(monthPrefix) }
                val monthIncome = monthTx.filter { it.typeEnum == TransactionType.RECEITA }.sumOf { it.amountCents }
                val monthExpense = monthTx.filter { it.typeEnum == TransactionType.DESPESA }.sumOf { it.amountCents }
                val netProfit = monthIncome - monthExpense
                val goalCents = studio.monthlyGoalCents.coerceAtLeast(100L)
                val goalProgress = (monthIncome.toFloat() / goalCents.toFloat()).coerceIn(0f, 1f)

                val paymentBreakdown = monthTx
                    .filter { it.typeEnum == TransactionType.RECEITA }
                    .groupBy { it.paymentMethod }
                    .mapValues { (_, list) -> list.sumOf { it.amountCents } }
                    .toList()
                    .sortedByDescending { it.second }

                val filteredList = if (filterType == null) allTx else allTx.filter { it.typeEnum == filterType }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Caixa & Metas",
                            subtitle = "Controle financeiro mensal do estúdio"
                        )
                    }

                    // Monthly Goal Noir Hero Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = NoirSurface,
                            border = BorderStroke(1.dp, NoirBorder)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Lucro Líquido do Mês",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite.copy(alpha = 0.72f)
                                        )
                                        Text(
                                            text = formatBrl(netProfit),
                                            style = MaterialTheme.typography.displaySmall,
                                            color = PureWhite
                                        )
                                    }
                                    IconButton(
                                        onClick = { showGoalSheet = true },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Editar meta mensal",
                                            tint = CrimsonRed
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Meta: ${formatBrl(studio.monthlyGoalCents)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "${(goalProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonRed
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { goalProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = CrimsonRed,
                                    trackColor = PureWhite.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryKpiCard(
                                title = "Entradas (Mês)",
                                amount = formatBrl(monthIncome),
                                isPositive = true,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryKpiCard(
                                title = "Despesas (Mês)",
                                amount = formatBrl(monthExpense),
                                isPositive = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (paymentBreakdown.isNotEmpty()) {
                        item {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Receitas por Pagamento",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    val maxVal = paymentBreakdown.maxOf { it.second }.coerceAtLeast(1L)
                                    paymentBreakdown.forEach { (method, total) ->
                                        val ratio = (total.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(method, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    formatBrl(total),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                            ) {
                                                drawRoundRect(
                                                    color = trackColor,
                                                    size = size,
                                                    cornerRadius = CornerRadius(8f, 8f)
                                                )
                                                drawRoundRect(
                                                    color = CrimsonRed,
                                                    topLeft = Offset.Zero,
                                                    size = Size(size.width * ratio, size.height),
                                                    cornerRadius = CornerRadius(8f, 8f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = filterType == null,
                                onClick = { filterType = null },
                                label = { Text("Todos") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                            FilterChip(
                                selected = filterType == TransactionType.RECEITA,
                                onClick = { filterType = TransactionType.RECEITA },
                                label = { Text("Receitas") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                            FilterChip(
                                selected = filterType == TransactionType.DESPESA,
                                onClick = { filterType = TransactionType.DESPESA },
                                label = { Text("Despesas") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonRed,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Paid,
                                title = "Sem lançamentos ainda",
                                subtitle = "Ao concluir um atendimento na Agenda ou registrar uma compra de insumos, seu fluxo de caixa aparece aqui.",
                                actionLabel = "Novo Lançamento",
                                onAction = { showNewTxSheet = true }
                            )
                        }
                    } else {
                        items(filteredList, key = { it.id }) { tx ->
                            TransactionItemCard(
                                tx = tx,
                                onDelete = { viewModel.deleteTransaction(tx.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewTxSheet) {
        NewTransactionSheet(
            onDismiss = { showNewTxSheet = false },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showNewTxSheet = false
            }
        )
    }

    if (showGoalSheet) {
        EditMonthlyGoalSheet(
            currentGoalCents = studio.monthlyGoalCents,
            onDismiss = { showGoalSheet = false },
            onSave = { newGoalCents ->
                viewModel.saveStudioProfile(studio.copy(monthlyGoalCents = newGoalCents))
                showGoalSheet = false
            }
        )
    }
}

@Composable
private fun SummaryKpiCard(
    title: String,
    amount: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isNoirSurface()
    val containerColor = if (isPositive) {
        if (isDark) SageContainerDark else SageContainerLight
    } else {
        if (isDark) CrimsonAlertContainerDark else CrimsonAlertContainerLight
    }
    val fgColor = if (isPositive) SageConfirmed else CrimsonAlert
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = containerColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPositive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
private fun TransactionItemCard(
    tx: FinanceTransaction,
    onDelete: () -> Unit
) {
    val isIncome = tx.typeEnum == TransactionType.RECEITA
    val isDark = isNoirSurface()
    val containerColor = if (isIncome) {
        if (isDark) SageContainerDark else SageContainerLight
    } else {
        if (isDark) CrimsonAlertContainerDark else CrimsonAlertContainerLight
    }
    val fgColor = if (isIncome) SageConfirmed else CrimsonAlert

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = containerColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isIncome) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${tx.category} • ${tx.paymentMethod} • ${formatDateLongPt(tx.dateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+ " else "- ") + formatBrl(tx.amountCents),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir lançamento")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewTransactionSheet(
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(TransactionType.RECEITA) }
    var title by remember { mutableStateOf("") }
    var amountReais by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Atendimento") }
    var paymentMethod by remember { mutableStateOf("PIX") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val categories = if (type == TransactionType.RECEITA) {
        listOf("Atendimento", "Sinal", "Curso/Mentoria", "Venda Home Care")
    } else {
        listOf("Adesivos & Fios", "Descartáveis", "Aluguel/Espaço", "Marketing", "Outros")
    }
    val methods = listOf("PIX", "Cartão Crédito", "Cartão Débito", "Dinheiro")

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
                    text = "Novo Lançamento",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                category = if (t == TransactionType.RECEITA) "Atendimento" else "Adesivos & Fios"
                            },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Descrição *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountReais,
                    onValueChange = { amountReais = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Valor (R$) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoria", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                Text("Forma de Pagamento", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(methods) { m ->
                        FilterChip(
                            selected = paymentMethod == m,
                            onClick = { paymentMethod = m },
                            label = { Text(m) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val cents = (amountReais.toLongOrNull() ?: 0L) * 100L
                        if (title.trim().length < 2) {
                            errorMsg = "Informe uma descrição."
                            return@Button
                        }
                        if (cents <= 0L) {
                            errorMsg = "Informe um valor maior que zero."
                            return@Button
                        }
                        onSave(
                            FinanceTransaction(
                                title = title.trim(),
                                type = type.name,
                                category = category,
                                paymentMethod = paymentMethod,
                                amountCents = cents,
                                dateKey = todayDateKey()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Registrar Lançamento", fontWeight = FontWeight.Bold)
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
private fun EditMonthlyGoalSheet(
    currentGoalCents: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var goalReais by remember { mutableStateOf((currentGoalCents / 100).toString()) }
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
            Text(
                text = "Meta de Faturamento Mensal",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = goalReais,
                onValueChange = { goalReais = it.filter { ch -> ch.isDigit() } },
                label = { Text("Meta mensal (R$)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val cents = ((goalReais.toLongOrNull() ?: 6000L) * 100L).coerceIn(10000L, 100000000L)
                    onSave(cents)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = PureWhite),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Salvar Meta", fontWeight = FontWeight.Bold)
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
