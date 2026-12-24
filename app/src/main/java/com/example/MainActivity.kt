package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.LedgerViewModel
import com.example.ui.screens.*
import com.example.ui.theme.ClydeTheme
import com.example.ui.theme.LocalClydeColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsStore = remember { PreferencesStore(applicationContext) }
            val prefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            ClydeTheme(prefs = prefs) {
                ClydeRootApp(prefsStore = prefsStore)
            }
        }
    }
}

@Composable
private fun ClydeRootApp(prefsStore: PreferencesStore) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) isGuestMode = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user == null && !isGuestMode -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onGuestMode = { isGuestMode = true }
            )
        }
        isGuestMode && user == null -> {
            key("local_guest") {
                val vm: LedgerViewModel = viewModel(
                    key = "local_guest",
                    factory = viewModelFactory {
                        initializer {
                            LedgerViewModel(
                                repo = null,
                                prefsStore = prefsStore,
                                currentUserId = "local_guest",
                                authDisplayName = "Guest Tester",
                                authEmail = "Local Guest Mode (Testing)",
                                authPhotoUrl = "",
                                isGuestMode = true
                            )
                        }
                    }
                )
                ClydeMainShell(
                    viewModel = vm,
                    authEmail = "Local Guest Mode (Testing)",
                    authPhotoUrl = "",
                    onExitGuest = { isGuestMode = false }
                )
            }
        }
        else -> {
            val uid = user!!.uid
            key(uid) {
                val vm: LedgerViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            LedgerViewModel(
                                repo = LedgerRepository(db),
                                prefsStore = prefsStore,
                                currentUserId = uid,
                                authDisplayName = user.displayName ?: "CLYDE User",
                                authEmail = user.email.orEmpty(),
                                authPhotoUrl = user.photoUrl?.toString().orEmpty(),
                                isGuestMode = false
                            )
                        }
                    }
                )
                ClydeMainShell(
                    viewModel = vm,
                    authEmail = user.email.orEmpty(),
                    authPhotoUrl = user.photoUrl?.toString().orEmpty(),
                    onExitGuest = {}
                )
            }
        }
    }
}

@Composable
private fun ClydeMainShell(
    viewModel: LedgerViewModel,
    authEmail: String,
    authPhotoUrl: String,
    onExitGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val ext = LocalClydeColors.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val txState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val archived by viewModel.archivedState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val tagConfig by viewModel.tagConfig.collectAsStateWithLifecycle()
    val paymentStash by viewModel.paymentStash.collectAsStateWithLifecycle()
    val lookedUpStash by viewModel.lookedUpStash.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val cityResults by viewModel.cityResults.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val transactions = (txState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()

    val ownerName = userSettings?.displayName?.ifBlank { "CLYDE" } ?: "CLYDE"

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var detailCustomerId by remember { mutableStateOf<String?>(null) }

    var showQuickEntry by remember { mutableStateOf(false) }
    var quickEntryCustId by remember { mutableStateOf<String?>(null) }
    var showPaymentStash by remember { mutableStateOf(false) }
    var showWeatherModal by remember { mutableStateOf(false) }

    val openQuickEntry: (String?) -> Unit = { cid ->
        quickEntryCustId = cid
        showQuickEntry = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (subScreen == SubScreen.NONE) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val items = listOf(
                        Triple(AppTab.HOME, "Home", Pair(Icons.Rounded.Home, Icons.Outlined.Home)),
                        Triple(AppTab.CUSTOMERS, "Accounts", Pair(Icons.Rounded.People, Icons.Outlined.People)),
                        Triple(AppTab.GOALS, "Goals", Pair(Icons.Rounded.Savings, Icons.Outlined.Savings)),
                        Triple(AppTab.SETTINGS, "Settings", Pair(Icons.Rounded.Settings, Icons.Outlined.Settings))
                    )
                    items.forEach { (tab, label, icons) ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(if (selected) icons.first else icons.second, label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ext.accent,
                                selectedTextColor = ext.accent,
                                indicatorColor = ext.accentSoft
                            ),
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (subScreen == SubScreen.NONE && (currentTab == AppTab.HOME || currentTab == AppTab.CUSTOMERS)) {
                FloatingActionButton(
                    onClick = { openQuickEntry(null) },
                    containerColor = ext.accent,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.testTag("fab_quick_entry")
                ) {
                    Icon(Icons.Rounded.Add, "Quick Entry")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Surface Loading / Error states subtly without blocking app structure
            if (customersState is UiState.Loading && transactions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.accent)
                }
            } else {
                when (subScreen) {
                    SubScreen.ANALYTICS -> AnalyticsScreen(
                        prefs = prefs,
                        customers = customers,
                        transactions = transactions,
                        onBack = { subScreen = SubScreen.NONE }
                    )
                    SubScreen.REMINDERS -> RemindersScreen(
                        prefs = prefs,
                        customers = customers,
                        goals = goals,
                        reminders = reminders,
                        onAddReminder = viewModel::addReminder,
                        onToggle = viewModel::toggleReminder,
                        onDelete = viewModel::deleteReminder,
                        onBack = { subScreen = SubScreen.NONE }
                    )
                    SubScreen.CUSTOMER_DETAIL -> {
                        val cust = customers.firstOrNull { it.id == detailCustomerId }
                        if (cust == null) {
                            subScreen = SubScreen.NONE
                        } else {
                            CustomerDetailScreen(
                                customer = cust,
                                prefs = prefs,
                                transactions = transactions,
                                archivedTransactions = archived,
                                paymentStash = paymentStash,
                                onBack = { subScreen = SubScreen.NONE },
                                onTogglePin = { viewModel.togglePinCustomer(cust) },
                                onUpdateCustomer = { viewModel.updateCustomerInfo(cust.id, it) },
                                onOpenQuickEntry = { openQuickEntry(cust.id) },
                                onQuickSettle = { amt ->
                                    viewModel.addTransaction(
                                        cust, "payment", amt, "1-Tap Card Settlement", "Card", "card", com.example.util.todayIsoDate()
                                    )
                                },
                                onEditTx = viewModel::editTransaction,
                                onDeleteTx = viewModel::deleteTransaction,
                                onArchiveOld = viewModel::mergeCustomerStatements,
                                onNotify = viewModel::emitToast
                            )
                        }
                    }
                    SubScreen.NONE -> when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            ownerName = ownerName,
                            weather = weather,
                            prefs = prefs,
                            selectedDate = selectedDate,
                            onChangeDate = viewModel::setSelectedDate,
                            customers = customers,
                            transactions = transactions,
                            reminders = reminders,
                            onOpenQuickEntry = openQuickEntry,
                            onOpenAnalytics = { subScreen = SubScreen.ANALYTICS },
                            onOpenReminders = { subScreen = SubScreen.REMINDERS },
                            onOpenPaymentStash = { showPaymentStash = true },
                            onOpenWeatherModal = { showWeatherModal = true },
                            onOpenCustomerDetail = { c ->
                                detailCustomerId = c.id
                                subScreen = SubScreen.CUSTOMER_DETAIL
                            }
                        )
                        AppTab.CUSTOMERS -> CustomersScreen(
                            prefs = prefs,
                            customers = customers,
                            onAddCustomer = { name, phone, photo, type, day, sms ->
                                viewModel.addCustomer(name, phone, photo, type, day, sms)
                            },
                            onOpenCustomerDetail = { c ->
                                detailCustomerId = c.id
                                subScreen = SubScreen.CUSTOMER_DETAIL
                            },
                            onTogglePin = viewModel::togglePinCustomer,
                            onSoftDelete = viewModel::softDeleteCustomer,
                            onOpenQuickEntry = openQuickEntry,
                            onNotify = viewModel::emitToast
                        )
                        AppTab.GOALS -> GoalsScreen(
                            prefs = prefs,
                            goals = goals,
                            customers = customers,
                            onCreateGoal = viewModel::createGoal,
                            onAddContribution = viewModel::addGoalContribution,
                            onDeleteContribution = viewModel::deleteGoalContribution,
                            onUpdateGoal = viewModel::updateGoal,
                            onDeleteGoal = viewModel::deleteGoal
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            ownerName = ownerName,
                            ownerEmail = authEmail,
                            ownerPhotoUrl = authPhotoUrl,
                            prefs = prefs,
                            customers = customers,
                            transactions = transactions,
                            archived = archived,
                            goals = goals,
                            reminders = reminders,
                            tagConfig = tagConfig,
                            onUpdatePrefs = viewModel::updatePrefs,
                            onUpdateDisplayName = viewModel::updateDisplayName,
                            onSaveTags = viewModel::saveTagConfig,
                            onRestoreCustomer = viewModel::restoreCustomer,
                            onDeleteCustomerPermanently = viewModel::deleteCustomerPermanently,
                            onEmptyTrash = viewModel::emptyTrash,
                            onFactoryReset = viewModel::factoryReset,
                            onSignOut = {
                                if (viewModel.isGuestMode) onExitGuest()
                                else signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showQuickEntry) {
        QuickEntryModal(
            prefs = prefs,
            customers = customers,
            recentTransactions = transactions.take(15),
            tagsForType = viewModel::effectiveTags,
            preselectedCustomerId = quickEntryCustId,
            onDismiss = { showQuickEntry = false },
            onCreateCustomerInline = { name, onId ->
                viewModel.addCustomer(name, "", "", "standard", 15L, "", onCreated = onId)
            },
            onConfirm = { cust, type, amt, desc, tag, icon, date ->
                viewModel.addTransaction(cust, type, amt, desc, tag, icon, date)
            }
        )
    }

    if (showPaymentStash) {
        PaymentStashModal(
            ownerName = ownerName,
            uid = viewModel.currentUserId,
            stash = paymentStash,
            lookedUpStash = lookedUpStash,
            onDismiss = { showPaymentStash = false },
            onSaveStash = viewModel::savePaymentStash,
            onLookupQrId = viewModel::lookupPaymentStash,
            onClearLookup = viewModel::clearLookedUpStash,
            onNotify = viewModel::emitToast
        )
    }

    if (showWeatherModal) {
        WeatherLocationModal(
            weather = weather,
            results = cityResults,
            onSearch = viewModel::searchCities,
            onSelectCity = { city -> viewModel.refreshWeather(city.latitude, city.longitude, city.name) },
            onDismiss = { showWeatherModal = false }
        )
    }
}
