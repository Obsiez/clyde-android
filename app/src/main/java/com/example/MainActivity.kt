package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.AppTab
import com.example.data.LedgerRepository
import com.example.data.PreferencesStore
import com.example.data.SubScreen
import com.example.data.UiState
import com.example.data.mapToCustomTag
import com.example.ui.LedgerViewModel
import com.example.ui.components.BiometricLockScreen
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.FloatingNeuNavBar
import com.example.ui.icons.SolarIcons
import com.example.util.NotificationHelper
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PaymentStashModal
import com.example.ui.screens.QuickEntryModal
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherLocationModal
import com.example.ui.screens.signOutUser
import com.example.ui.theme.ClydeTheme
import com.example.ui.theme.LocalClydeColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            val prefsStore = remember { PreferencesStore(applicationContext) }
            val prefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            ClydeTheme(prefs = prefs) {
                ClydeRootApp(prefsStore = prefsStore, prefs = prefs)
            }
        }
    }
}

@Composable
private fun ClydeRootApp(prefsStore: PreferencesStore, prefs: AppPreferences) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var sessionUnlocked by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.dailyReminderEnabled, prefs.dailyReminderHour, prefs.dailyReminderMinute) {
        if (prefs.dailyReminderEnabled) {
            NotificationHelper.scheduleDailyReminder(context, prefs.dailyReminderHour, prefs.dailyReminderMinute)
        } else {
            NotificationHelper.cancelDailyReminder(context)
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) isGuestMode = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val toggleDarkMode: () -> Unit = {
        scope.launch { prefsStore.update { it.copy(darkMode = !it.darkMode) } }
    }

    val user = currentUser
    when {
        prefs.biometricEnabled && !sessionUnlocked && (user != null || isGuestMode) -> {
            BiometricLockScreen(onUnlocked = { sessionUnlocked = true })
        }
        user == null && !isGuestMode -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    sessionUnlocked = true
                    currentUser = Firebase.auth.currentUser
                },
                onGuestMode = {
                    isGuestMode = true
                    sessionUnlocked = true
                },
                onToggleDarkMode = toggleDarkMode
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
        viewModel.toast.collect { ev ->
            val result = snackbarHostState.showSnackbar(
                message = ev.message,
                actionLabel = ev.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                ev.onAction?.invoke()
            }
        }
    }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val transactions = (txState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val reminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val customTags = remember(tagConfig) { tagConfig?.customTags.orEmpty().map(::mapToCustomTag) }

    val ownerName = userSettings?.displayName?.ifBlank { "CLYDE" } ?: "CLYDE"

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var detailCustomerId by remember { mutableStateOf<String?>(null) }

    var showQuickEntry by remember { mutableStateOf(false) }
    var quickEntryCustId by remember { mutableStateOf<String?>(null) }
    var showPaymentStash by remember { mutableStateOf(false) }
    var showWeatherModal by remember { mutableStateOf(false) }
    var showBiometricPreview by remember { mutableStateOf(false) }

    val openQuickEntry: (String?) -> Unit = { cid ->
        quickEntryCustId = cid
        showQuickEntry = true
    }

    val navItems = remember {
        listOf(
            FloatingNavItem(AppTab.HOME.name.lowercase(), "Home", SolarIcons.Home, SolarIcons.HomeBold),
            FloatingNavItem(AppTab.CUSTOMERS.name.lowercase(), "Accounts", SolarIcons.Users, SolarIcons.UsersBold),
            FloatingNavItem(AppTab.GOALS.name.lowercase(), "Goals", SolarIcons.Goals, SolarIcons.GoalsBold),
            FloatingNavItem(AppTab.SETTINGS.name.lowercase(), "Settings", SolarIcons.Settings, SolarIcons.Settings)
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (customersState is UiState.Loading && transactions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.accent)
                }
            } else {
                AnimatedContent(
                    targetState = Pair(subScreen, currentTab),
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 28 }) togetherWith
                            fadeOut(tween(160))
                    },
                    label = "screen_transition"
                ) { (activeSub, activeTab) ->
                    when (activeSub) {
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
                            onUpdatePrefs = viewModel::updatePrefs,
                            onNotify = { msg -> viewModel.emitToast(msg) },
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
                                    customTags = customTags,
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
                                    onNotify = { msg -> viewModel.emitToast(msg) }
                                )
                            }
                        }
                        SubScreen.NONE -> when (activeTab) {
                            AppTab.HOME -> HomeScreen(
                                ownerName = ownerName,
                                weather = weather,
                                prefs = prefs,
                                selectedDate = selectedDate,
                                onChangeDate = viewModel::setSelectedDate,
                                customers = customers,
                                transactions = transactions,
                                reminders = reminders,
                                tagConfig = tagConfig,
                                onUpdateDashboardOrder = { order ->
                                    viewModel.updatePrefs { it.copy(dashboardOrder = order) }
                                },
                                onLockPreview = { showBiometricPreview = true },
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
                                onNotify = { msg -> viewModel.emitToast(msg) }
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
                                isGuestMode = viewModel.isGuestMode,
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

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (subScreen == SubScreen.NONE) 94.dp else 20.dp)
            )

            if (subScreen == SubScreen.NONE) {
                FloatingNeuNavBar(
                    items = navItems,
                    selectedKey = currentTab.name.lowercase(),
                    onSelect = { key ->
                        AppTab.entries.firstOrNull { it.name.equals(key, ignoreCase = true) }?.let { currentTab = it }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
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
            onNotify = { msg -> viewModel.emitToast(msg) },
            onNotifyWithUndo = { msg, label, action -> viewModel.emitToast(msg, label, action) }
        )
    }

    if (showBiometricPreview) {
        BiometricLockScreen(onUnlocked = { showBiometricPreview = false })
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
