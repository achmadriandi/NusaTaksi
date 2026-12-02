package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.DriverProfile
import com.example.data.model.VehicleSpec
import com.example.data.repository.TaxiRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutDriver
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.UpdateAvailableBanner
import com.example.ui.screens.DriveMapScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.ProfileUiState
import com.example.ui.viewmodel.SimulatorViewModel
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateManager
import com.example.update.UpdateCheckState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun NusaTaksiRoot() {
    val context = LocalContext.current
    val appScope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }

    val triggerUpdateCheck: (Boolean) -> Unit = remember(appScope) {
        { showResultDialogIfAvailable ->
            appScope.launch {
                updateState = UpdateCheckState.Checking
                val result = AppUpdateManager.checkForUpdates()
                updateState = result
                if (result is UpdateCheckState.UpdateAvailable) {
                    bannerDismissed = false
                    if (showResultDialogIfAvailable) {
                        showUpdateDialog = true
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        triggerUpdateCheck(false)
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val availableRelease = (updateState as? UpdateCheckState.UpdateAvailable)?.release
    if (showUpdateDialog && availableRelease != null) {
        AppUpdateDialog(
            release = availableRelease,
            onDownloadClick = {
                AppUpdateManager.openDownloadPage(context, availableRelease)
            },
            onDismiss = { showUpdateDialog = false }
        )
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            updateState = updateState,
            onCheckUpdates = { triggerUpdateCheck(true) },
            onOpenUpdateDetails = { showUpdateDialog = true },
            onDownloadUpdate = { release -> AppUpdateManager.openDownloadPage(context, release) }
        )
    } else {
        key(user.uid) {
            AuthenticatedSimulatorApp(
                currentUserId = user.uid,
                displayName = user.displayName,
                userEmail = user.email,
                updateState = updateState,
                bannerDismissed = bannerDismissed,
                onDismissBanner = { bannerDismissed = true },
                onCheckUpdates = { triggerUpdateCheck(true) },
                onOpenUpdateDetails = { showUpdateDialog = true },
                onDownloadUpdate = { release -> AppUpdateManager.openDownloadPage(context, release) }
            )
        }
    }
}

@Composable
private fun AuthenticatedSimulatorApp(
    currentUserId: String,
    displayName: String?,
    userEmail: String?,
    updateState: UpdateCheckState,
    bannerDismissed: Boolean,
    onDismissBanner: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDetails: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SimulatorViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SimulatorViewModel(
                    repository = TaxiRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val initError by viewModel.initError.collectAsStateWithLifecycle()
    val fleet by viewModel.fleetState.collectAsStateWithLifecycle()
    val trips by viewModel.tripsState.collectAsStateWithLifecycle()
    val world by viewModel.world.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(selectedTab) {
        viewModel.setDrivingActive(selectedTab == 0)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    when (val pState = profileState) {
        is ProfileUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (initError != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Gagal Menyiapkan Garasi Cloud",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = initError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { viewModel.retryInitialization() }) {
                                Text("Coba Lagi")
                            }
                            OutlinedButton(onClick = { signOutDriver(credentialManager, scope) }) {
                                Text("Keluar Akun")
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                        Text(
                            text = "Menyiapkan armada NusaTaksi...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        is ProfileUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Koneksi Garasi Terkendala",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = pState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            signOutDriver(credentialManager, scope)
                        }
                    ) {
                        Text("Kembali ke Layar Masuk")
                    }
                }
            }
        }

        is ProfileUiState.Ready -> {
            val profile: DriverProfile = pState.profile
            val activeVehicle = fleet.firstOrNull { it.vehicleKey == profile.activeVehicleId }
                ?: fleet.firstOrNull()
                ?: com.example.data.model.FleetVehicle(
                    userId = currentUserId,
                    vehicleKey = VehicleSpec.LCGC_BRIO.key,
                    unlocked = true
                )
            val availableRelease = (updateState as? UpdateCheckState.UpdateAvailable)?.release

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val navItems = listOf(
                    Triple("Kemudi", Icons.Filled.Navigation, "nav_drive"),
                    Triple("Garasi", Icons.Filled.DirectionsCar, "nav_garage"),
                    Triple("Pendapatan", Icons.Filled.AccountBalanceWallet, "nav_earnings")
                )

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(containerColor = AsphaltSurface) {
                            navItems.forEachIndexed { idx, (label, icon, tag) ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = AsphaltVoid,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldPrimary
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.weight(1f)
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                SimulatorTabContent(
                                    selectedTab = selectedTab,
                                    profile = profile,
                                    activeVehicle = activeVehicle,
                                    fleet = fleet,
                                    trips = trips,
                                    world = world,
                                    isSaving = isSaving,
                                    userEmail = userEmail,
                                    updateState = updateState,
                                    onCheckUpdates = onCheckUpdates,
                                    onDownloadUpdate = onDownloadUpdate,
                                    viewModel = viewModel,
                                    onSignOut = { signOutDriver(credentialManager, scope) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                UpdateAvailableBanner(
                                    visible = availableRelease != null && !bannerDismissed && selectedTab != 0,
                                    release = availableRelease,
                                    onOpenDetails = onOpenUpdateDetails,
                                    onDownloadClick = { availableRelease?.let(onDownloadUpdate) },
                                    onDismiss = onDismissBanner,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                containerColor = AsphaltSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                navItems.forEachIndexed { idx, (label, icon, tag) ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AsphaltVoid,
                                            selectedTextColor = EmeraldPrimary,
                                            indicatorColor = EmeraldPrimary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            SimulatorTabContent(
                                selectedTab = selectedTab,
                                profile = profile,
                                activeVehicle = activeVehicle,
                                fleet = fleet,
                                trips = trips,
                                world = world,
                                isSaving = isSaving,
                                userEmail = userEmail,
                                updateState = updateState,
                                onCheckUpdates = onCheckUpdates,
                                onDownloadUpdate = onDownloadUpdate,
                                viewModel = viewModel,
                                onSignOut = { signOutDriver(credentialManager, scope) },
                                modifier = Modifier.fillMaxSize()
                            )
                            UpdateAvailableBanner(
                                visible = availableRelease != null && !bannerDismissed && selectedTab != 0,
                                release = availableRelease,
                                onOpenDetails = onOpenUpdateDetails,
                                onDownloadClick = { availableRelease?.let(onDownloadUpdate) },
                                onDismiss = onDismissBanner,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatorTabContent(
    selectedTab: Int,
    profile: DriverProfile,
    activeVehicle: com.example.data.model.FleetVehicle,
    fleet: List<com.example.data.model.FleetVehicle>,
    trips: List<com.example.data.model.TripRecord>,
    world: com.example.ui.viewmodel.SimWorldState,
    isSaving: Boolean,
    userEmail: String?,
    updateState: UpdateCheckState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    viewModel: SimulatorViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (selectedTab) {
        0 -> DriveMapScreen(
            profile = profile,
            vehicle = activeVehicle,
            world = world,
            onSetThrottle = viewModel::setThrottle,
            onSetBrake = viewModel::setBrake,
            onSetSteering = viewModel::setSteering,
            onToggleControlMode = viewModel::toggleControlMode,
            onCycleCameraMode = viewModel::cycleCameraMode,
            onCycleSteeringMode = viewModel::cycleSteeringMode,
            onSetGear = viewModel::setGear,
            onToggleHeadlights = viewModel::toggleHeadlights,
            onToggleWipers = viewModel::toggleWipers,
            onToggleLeftBlinker = viewModel::toggleLeftBlinker,
            onToggleRightBlinker = viewModel::toggleRightBlinker,
            onToggleHazard = viewModel::toggleHazard,
            onSetHorn = viewModel::setHorn,
            onToggleMute = viewModel::toggleSoundMuted,
            onToggleOnBid = viewModel::toggleOnBid,
            onSearchOrderNow = viewModel::searchOrderNow,
            onAcceptOrder = viewModel::acceptOrder,
            onDeclineOrder = viewModel::declineOrder,
            onCancelTrip = viewModel::cancelActiveTrip,
            onDismissSummary = viewModel::dismissTripSummary,
            onRouteToSpbu = viewModel::routeToNearestSpbu,
            onRefuel = viewModel::refuelNow,
            onSetWeather = viewModel::setWeatherManual,
            onSetTimePreset = viewModel::setTimeOfDayPreset,
            onToggleAutoEnvironment = viewModel::toggleAutoWeatherAndTime,
            modifier = modifier
        )

        1 -> GarageScreen(
            profile = profile,
            fleet = fleet,
            isSaving = isSaving,
            onSelectVehicle = viewModel::selectVehicle,
            onUnlockVehicle = viewModel::unlockVehicle,
            onUpgradePart = viewModel::upgradePart,
            onSaveCustomization = viewModel::saveCustomization,
            modifier = modifier
        )

        else -> EarningsScreen(
            profile = profile,
            userEmail = userEmail,
            trips = trips,
            updateState = updateState,
            onCheckUpdates = onCheckUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onSignOut = onSignOut,
            modifier = modifier
        )
    }
}
