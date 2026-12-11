package com.example.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.data.LashStudioRepository
import com.example.data.StudioProfile
import com.example.ui.LashAgendaViewModel
import com.example.ui.UiState
import com.example.ui.components.StudioLogoAvatar
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.MappingsHubScreen
import com.example.ui.screens.ServicesAndVitrineScreen
import com.example.ui.screens.StudioProfileSheet
import com.example.ui.screens.SuppliesAndSettingsScreen
import com.example.ui.theme.CrimsonRed
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class LashTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    AGENDA("agenda", "Agenda", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    CLIENTS("clients", "Clientes", Icons.Rounded.Group, Icons.Outlined.Group),
    MAPPING("mapping", "Mapping", Icons.Rounded.Visibility, Icons.Outlined.Visibility),
    VITRINE("vitrine", "Vitrine", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    FINANCE("finance", "Caixa", Icons.Rounded.Paid, Icons.Outlined.Paid)
}

private const val ROUTE_STUDIO = "studio"

@Composable
fun AppContent(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                currentUserId = user.uid,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    currentUserId: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val viewModel: LashAgendaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LashAgendaViewModel(LashStudioRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.studioProfile.collectAsStateWithLifecycle()
    val servicesState by viewModel.services.collectAsStateWithLifecycle()
    val clientsState by viewModel.clients.collectAsStateWithLifecycle()
    val appointmentsState by viewModel.appointments.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactions.collectAsStateWithLifecycle()
    val suppliesState by viewModel.supplies.collectAsStateWithLifecycle()
    val mappingsState by viewModel.mappings.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val calendarConsentIntent by viewModel.calendarConsentIntent.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val calendarConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onCalendarConsentResult(context, result.resultCode, result.data)
    }

    LaunchedEffect(calendarConsentIntent) {
        val sender = calendarConsentIntent ?: return@LaunchedEffect
        runCatching {
            calendarConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }.onFailure {
            viewModel.clearCalendarConsentIntent()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: LashTab.AGENDA.route
    val studioProfile = (profileState as? UiState.Success)?.data
    val studioName = studioProfile?.studioName ?: "LashAgenda"
    var showStudioProfileSheet by remember { mutableStateOf(false) }

    fun navigateToTab(tab: LashTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentRoute == ROUTE_STUDIO) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Voltar"
                                    )
                                }
                                Text(
                                    text = "Estúdio & Estoque",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showStudioProfileSheet = true }
                                    .padding(end = 8.dp)
                                    .testTag("top_bar_studio_profile_btn")
                            ) {
                                StudioLogoAvatar(
                                    studioName = studioName,
                                    logoBase64 = studioProfile?.logoBase64.orEmpty(),
                                    size = 38.dp,
                                    cornerRadius = 11.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = studioName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar perfil e logo do estúdio",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                IconButton(
                                    onClick = onToggleTheme,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("toggle_theme_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Alternar tema claro/escuro",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (currentRoute != ROUTE_STUDIO) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    IconButton(
                                        onClick = {
                                            navController.navigate(ROUTE_STUDIO) {
                                                launchSingleTop = true
                                            }
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("open_studio_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Inventory2,
                                            contentDescription = "Estúdio e estoque",
                                            tint = CrimsonRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            },
            bottomBar = {
                if (!useRail && currentRoute != ROUTE_STUDIO) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        LashTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonRed,
                                    selectedTextColor = CrimsonRed,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        LashTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonRed,
                                    selectedTextColor = CrimsonRed,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = LashTab.AGENDA.route
                    ) {
                        composable(LashTab.AGENDA.route) {
                            AgendaScreen(
                                viewModel = viewModel,
                                profileState = profileState,
                                appointmentsState = appointmentsState,
                                clientsState = clientsState,
                                servicesState = servicesState,
                                mappingsState = mappingsState,
                                transactionsState = transactionsState
                            )
                        }
                        composable(LashTab.CLIENTS.route) {
                            ClientsScreen(
                                viewModel = viewModel,
                                profileState = profileState,
                                clientsState = clientsState,
                                mappingsState = mappingsState
                            )
                        }
                        composable(LashTab.MAPPING.route) {
                            MappingsHubScreen(
                                viewModel = viewModel,
                                clientsState = clientsState,
                                mappingsState = mappingsState
                            )
                        }
                        composable(LashTab.VITRINE.route) {
                            ServicesAndVitrineScreen(
                                viewModel = viewModel,
                                profileState = profileState,
                                servicesState = servicesState
                            )
                        }
                        composable(LashTab.FINANCE.route) {
                            FinanceScreen(
                                viewModel = viewModel,
                                profileState = profileState,
                                transactionsState = transactionsState
                            )
                        }
                        composable(ROUTE_STUDIO) {
                            SuppliesAndSettingsScreen(
                                viewModel = viewModel,
                                profileState = profileState,
                                suppliesState = suppliesState,
                                onSignedOut = {}
                            )
                        }
                    }
                }
            }
        }

        if (showStudioProfileSheet) {
            val baseProfile = studioProfile ?: StudioProfile()
            StudioProfileSheet(
                existing = baseProfile,
                onDismiss = { showStudioProfileSheet = false },
                onToggleGoogleCalendar = { enable ->
                    if (enable) {
                        viewModel.enableGoogleCalendarSync(context, baseProfile)
                    } else {
                        viewModel.disableGoogleCalendarSync(baseProfile)
                    }
                },
                onSave = { updated ->
                    viewModel.saveStudioProfile(updated)
                    showStudioProfileSheet = false
                }
            )
        }
    }
}
