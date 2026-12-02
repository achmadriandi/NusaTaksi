package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.TaxiAudioEngine
import com.example.data.city.JakartaCityMap
import com.example.data.model.ActiveOrder
import com.example.data.model.DriverProfile
import com.example.data.model.DrivingControlMode
import com.example.data.model.FleetVehicle
import com.example.data.model.GearMode
import com.example.data.model.SteeringMode
import com.example.data.model.TimePhase
import com.example.data.model.TripPhase
import com.example.data.model.WeatherType
import com.example.sim3d.Taxi3DViewport
import com.example.ui.components.AnalogInstrumentCluster
import com.example.ui.components.CockpitAndWeatherOverlay
import com.example.ui.components.CockpitSwitchBar
import com.example.ui.components.GearShifterStrip
import com.example.ui.components.InteractiveSteeringWheel
import com.example.ui.components.RealisticPedalButton
import com.example.ui.components.TiltSteeringSensorEffect
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanNav
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.util.formatDistance
import com.example.ui.util.formatGameClock
import com.example.ui.util.formatRupiah
import com.example.ui.viewmodel.CompletedTripSummary
import com.example.ui.viewmodel.SimWorldState
import kotlin.math.PI
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveMapScreen(
    profile: DriverProfile,
    vehicle: FleetVehicle,
    world: SimWorldState,
    onSetThrottle: (Boolean) -> Unit,
    onSetBrake: (Boolean) -> Unit,
    onSetSteering: (Float) -> Unit,
    onToggleControlMode: () -> Unit,
    onCycleCameraMode: () -> Unit,
    onCycleSteeringMode: () -> Unit,
    onSetGear: (GearMode) -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleLeftBlinker: () -> Unit,
    onToggleRightBlinker: () -> Unit,
    onToggleHazard: () -> Unit,
    onSetHorn: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleOnBid: () -> Unit,
    onSearchOrderNow: () -> Unit,
    onAcceptOrder: () -> Unit,
    onDeclineOrder: () -> Unit,
    onCancelTrip: () -> Unit,
    onDismissSummary: () -> Unit,
    onRouteToSpbu: () -> Unit,
    onRefuel: (Boolean) -> Unit,
    onSetWeather: (WeatherType) -> Unit,
    onSetTimePreset: (Int) -> Unit,
    onToggleAutoEnvironment: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEnvSheet by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioEngine = remember { TaxiAudioEngine() }

    SideEffect {
        audioEngine.isMuted = world.soundMuted
        audioEngine.updateTelemetry(
            rpm = world.rpm,
            throttlePressed = world.throttlePressed,
            hornPressed = world.hornPressed,
            blinkerActive = world.leftBlinker || world.rightBlinker || world.hazardOn,
            electricVehicle = vehicle.spec().isElectric
        )
    }

    DisposableEffect(lifecycleOwner, audioEngine) {
        audioEngine.start()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioEngine.resume()
                Lifecycle.Event.ON_PAUSE -> audioEngine.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.release()
        }
    }

    TiltSteeringSensorEffect(
        enabled = world.controlMode == DrivingControlMode.MANUAL && world.steeringMode == SteeringMode.TILT,
        onSteer = onSetSteering
    )

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Real 3D OpenGL ES 2.0 Jakarta Simulator World
        Taxi3DViewport(
            world = world,
            vehicle = vehicle,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Cabin A-Pillars, Sweeping Wipers, Rain & Collision Overlay
        CockpitAndWeatherOverlay(
            world = world,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Top HUD: Saldo, Time/Weather Pill, GPS Banner & Rotating Mini-Map
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = AsphaltVoid.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalTaxi,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = formatRupiah(profile.balance),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${vehicle.spec().displayName} • ${vehicle.plateNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = AsphaltVoid.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(1.dp, AmberBeacon.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable { showEnvSheet = true }
                        .testTag("weather_time_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val envIcon = when {
                            world.weather.rainIntensity > 0f -> Icons.Filled.Thunderstorm
                            world.timePhase == TimePhase.MALAM -> Icons.Filled.NightsStay
                            else -> Icons.Filled.WbSunny
                        }
                        Icon(
                            imageVector = envIcon,
                            contentDescription = "Pengaturan cuaca dan waktu",
                            tint = if (world.weather.rainIntensity > 0f) CyanBright else AmberBeacon,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${world.weather.labelId} • ${world.timePhase.labelId}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${formatGameClock(world.gameHour, world.gameMinute)} • ${
                                    String.format("%.2fx", world.totalSurgeMultiplier)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberBeacon
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = AsphaltSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, CyanNav.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (world.tripPhase) {
                                            TripPhase.GOING_TO_PICKUP -> EmeraldPrimary
                                            TripPhase.PICKED_UP -> AmberBeacon
                                            else -> CyanNav
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = null,
                                    tint = AsphaltVoid,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = world.turnInstruction,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (world.remainingDistanceM > 0) {
                                    Text(
                                        text = "Sisa jarak: ${formatDistance(world.remainingDistanceM)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanBright
                                    )
                                }
                            }
                        }

                        val order = world.activeOrder
                        if (order != null && (world.tripPhase == TripPhase.GOING_TO_PICKUP || world.tripPhase == TripPhase.PICKED_UP)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (world.tripPhase == TripPhase.GOING_TO_PICKUP)
                                        "Menjemput • Est. ${formatRupiah(order.estimatedTotal)}"
                                    else
                                        "Argo: ${formatRupiah(world.currentArgoFare)} • Nyaman ${world.passengerComfort.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberBeacon
                                )
                                TextButton(
                                    onClick = onCancelTrip,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Batalkan", color = CoralAlert, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Heading-Up GPS Mini-Map Radar
                HeadingUpMiniMap(
                    world = world,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                )
            }

            if (world.nearSpbuNode != null && world.fuelLevelFloat < 96f) {
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (vehicle.spec().isElectric) Icons.Filled.EvStation else Icons.Filled.LocalGasStation,
                                contentDescription = null,
                                tint = AsphaltVoid
                            )
                            Text(
                                text = "Tiba di ${world.nearSpbuNode.name} • Isi penuh 100%",
                                style = MaterialTheme.typography.labelLarge,
                                color = AsphaltVoid
                            )
                        }
                        Button(
                            onClick = { onRefuel(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = AsphaltVoid, contentColor = EmeraldBright),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("refuel_station_button")
                        ) {
                            Text("Isi Penuh", fontSize = 12.sp)
                        }
                    }
                }
            } else if (world.fuelLevelFloat <= 22f) {
                Surface(
                    color = CoralAlert.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (vehicle.spec().isElectric) "Baterai kritis (${world.fuelLevelFloat.roundToInt()}%)!"
                            else "BBM menipis (${world.fuelLevelFloat.roundToInt()}%)!",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = onRouteToSpbu) {
                                Text("Rute SPBU", color = AmberBeacon, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onRefuel(true) }) {
                                Text("Isi Darurat", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 4. Bottom Realistic BUSSID-Style Cockpit & Driving Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = world.incomingOffer != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                world.incomingOffer?.let { offer ->
                    IncomingOrderCard(
                        offer = offer,
                        secondsLeft = world.offerSecondsLeft,
                        onAccept = onAcceptOrder,
                        onDecline = onDeclineOrder
                    )
                }
            }

            // Cockpit Switches & Mode Strip (scrollable for narrow phones)
            Row(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CockpitSwitchBar(
                    world = world,
                    onCycleCamera = onCycleCameraMode,
                    onCycleSteering = onCycleSteeringMode,
                    onToggleHeadlights = onToggleHeadlights,
                    onToggleWipers = onToggleWipers,
                    onToggleLeftBlinker = onToggleLeftBlinker,
                    onToggleRightBlinker = onToggleRightBlinker,
                    onToggleHazard = onToggleHazard,
                    onSetHorn = onSetHorn,
                    onToggleMute = onToggleMute
                )

                FilterChip(
                    selected = world.controlMode == DrivingControlMode.AUTO_GPS,
                    onClick = onToggleControlMode,
                    label = {
                        Text(
                            text = world.controlMode.labelId,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (world.controlMode == DrivingControlMode.AUTO_GPS)
                                Icons.Filled.AutoAwesome else Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanNav,
                        selectedLabelColor = AsphaltVoid,
                        selectedLeadingIconColor = AsphaltVoid
                    ),
                    modifier = Modifier.testTag("toggle_control_mode")
                )

                if (world.tripPhase == TripPhase.IDLE && world.incomingOffer == null) {
                    IconButton(
                        onClick = onSearchOrderNow,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (world.isOnBid) EmeraldPrimary else AsphaltCard)
                            .testTag("search_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Order Penumpang",
                            tint = if (world.isOnBid) AsphaltVoid else Color.White
                        )
                    }
                } else {
                    FilterChip(
                        selected = world.isOnBid,
                        onClick = onToggleOnBid,
                        label = { Text(if (world.isOnBid) "On-Bid" else "Off", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = AsphaltVoid
                        )
                    )
                }
            }

            // Main Bottom Cockpit Deck: Steering Wheel/Buttons | Instrument Cluster | Gear + Pedals
            Row(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (world.controlMode == DrivingControlMode.MANUAL) {
                    when (world.steeringMode) {
                        SteeringMode.WHEEL -> InteractiveSteeringWheel(
                            steeringInput = world.steeringInput,
                            onSteerChange = onSetSteering
                        )
                        SteeringMode.BUTTONS -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HoldSteerButton(
                                label = "KIRI",
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                onPressChange = { pressed -> onSetSteering(if (pressed) -1f else 0f) },
                                modifier = Modifier
                                    .size(width = 68.dp, height = 68.dp)
                                    .testTag("steer_left_button")
                            )
                            HoldSteerButton(
                                label = "KANAN",
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                onPressChange = { pressed -> onSetSteering(if (pressed) 1f else 0f) },
                                modifier = Modifier
                                    .size(width = 68.dp, height = 68.dp)
                                    .testTag("steer_right_button")
                            )
                        }
                        SteeringMode.TILT -> Surface(
                            color = AsphaltVoid.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Tilt HP Aktif", style = MaterialTheme.typography.labelMedium, color = EmeraldBright)
                                Text(
                                    text = "Miringkan perangkat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }

                AnalogInstrumentCluster(
                    world = world,
                    isElectric = vehicle.spec().isElectric,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                if (world.controlMode == DrivingControlMode.MANUAL) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        GearShifterStrip(
                            currentGear = world.gear,
                            onSelectGear = onSetGear
                        )
                        RealisticPedalButton(
                            label = "REM",
                            isGas = false,
                            onPressChange = onSetBrake,
                            modifier = Modifier
                                .size(width = 58.dp, height = 76.dp)
                                .testTag("brake_pedal_button")
                        )
                        RealisticPedalButton(
                            label = "GAS",
                            isGas = true,
                            onPressChange = onSetThrottle,
                            modifier = Modifier
                                .size(width = 64.dp, height = 98.dp)
                                .testTag("gas_pedal_button")
                        )
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
            }
        }
    }

    world.lastTripSummary?.let { summary ->
        TripSummaryDialog(summary = summary, onDismiss = onDismissSummary)
    }

    if (showEnvSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEnvSheet = false },
            containerColor = AsphaltSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Cuaca Dinamis & Siklus Waktu",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Hujan & malam hari memberi bonus tarif lebih besar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = world.autoWeatherAndTime,
                        onCheckedChange = { onToggleAutoEnvironment() },
                        colors = SwitchDefaults.colors(checkedThumbColor = AsphaltVoid, checkedTrackColor = EmeraldPrimary)
                    )
                }

                Text(
                    text = if (world.autoWeatherAndTime) "Mode: Siklus Otomatis Aktif" else "Mode: Pilihan Manual",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldBright
                )

                Text("Pilih Cuaca", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherType.entries.take(3).forEach { w ->
                        FilterChip(
                            selected = world.weather == w,
                            onClick = { onSetWeather(w) },
                            label = { Text("${w.labelId} (${w.fareMultiplier}x)", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherType.entries.drop(3).forEach { w ->
                        FilterChip(
                            selected = world.weather == w,
                            onClick = { onSetWeather(w) },
                            label = { Text("${w.labelId} (${w.fareMultiplier}x)", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Siklus Siang - Malam", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Pagi" to 7, "Siang" to 12, "Senja" to 17, "Malam" to 22).forEach { (label, hr) ->
                        FilterChip(
                            selected = TimePhase.fromHour(world.gameHour).labelId == label,
                            onClick = { onSetTimePreset(hr) },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HoldSteerButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = if (pressed) EmeraldPrimary.copy(alpha = 0.9f) else AsphaltVoid.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (pressed) AsphaltVoid else Color.White,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) AsphaltVoid else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HeadingUpMiniMap(
    world: SimWorldState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(AsphaltVoid.copy(alpha = 0.88f))) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val scale = size.minDimension / 900f
        val rotDeg = (-world.carHeadingRad * 180f / PI.toFloat()) - 90f

        rotate(degrees = rotDeg, pivot = center) {
            fun mapPt(wx: Float, wy: Float): Offset =
                Offset(center.x + (wx - world.carX) * scale, center.y + (wy - world.carY) * scale)

            JakartaCityMap.edges.forEach { edge ->
                val a = JakartaCityMap.nodeById[edge.fromId] ?: return@forEach
                val b = JakartaCityMap.nodeById[edge.toId] ?: return@forEach
                drawLine(
                    color = Color(0xFF475569),
                    start = mapPt(a.x, a.y),
                    end = mapPt(b.x, b.y),
                    strokeWidth = 3f
                )
            }

            if (world.gpsRoute.isNotEmpty()) {
                var prev = center
                world.gpsRoute.forEach { wp ->
                    val next = mapPt(wp.x, wp.y)
                    drawLine(CyanBright, prev, next, strokeWidth = 4f)
                    prev = next
                }
                val destPt = mapPt(world.gpsRoute.last().x, world.gpsRoute.last().y)
                drawCircle(
                    color = if (world.tripPhase == TripPhase.GOING_TO_PICKUP) EmeraldBright else AmberBeacon,
                    radius = 5.5f,
                    center = destPt
                )
            }
        }

        // Player directional arrow pointing straight up in heading-up radar
        val arrow = Path().apply {
            moveTo(center.x, center.y - 7f)
            lineTo(center.x - 5f, center.y + 5f)
            lineTo(center.x, center.y + 2f)
            lineTo(center.x + 5f, center.y + 5f)
            close()
        }
        drawPath(arrow, color = EmeraldBright)
    }
}

@Composable
private fun IncomingOrderCard(
    offer: ActiveOrder,
    secondsLeft: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        color = AsphaltSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .border(1.5.dp, EmeraldPrimary, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.PersonPin, contentDescription = null, tint = EmeraldPrimary)
                    Column {
                        Text(
                            text = "Order Masuk • ${offer.passengerName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = AmberBeacon, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${offer.passengerRating} • ${formatDistance(offer.distanceMeters)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(color = AmberBeacon.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "${secondsLeft}d • ${String.format("%.2fx", offer.surgeMultiplier)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberBeacon,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (secondsLeft / 15f).coerceIn(0f, 1f) },
                color = EmeraldPrimary,
                trackColor = AsphaltCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )

            Text(
                text = "Jemput: ${offer.pickupNode.name}\nTujuan: ${offer.dropoffNode.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Text(
                text = "\"${offer.note}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Estimasi Argo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatRupiah(offer.estimatedTotal),
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldBright
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDecline,
                        modifier = Modifier.testTag("decline_order_button")
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tolak")
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = AsphaltVoid),
                        modifier = Modifier.testTag("accept_order_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Terima", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TripSummaryDialog(
    summary: CompletedTripSummary,
    onDismiss: () -> Unit
) {
    val trip = summary.trip
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AsphaltSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                Text("Penumpang Tiba di Tujuan!", color = Color.White)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${trip.pickupName} → ${trip.dropoffName}", color = CyanBright, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tarif Dasar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRupiah(trip.baseFare), color = Color.White)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bonus Cuaca & Waktu", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+${formatRupiah(trip.weatherBonus)}", color = AmberBeacon)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tips (Nyaman ${summary.comfortScore}%)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("+${formatRupiah(trip.tipAmount)}", color = EmeraldBright)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Pendapatan", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(formatRupiah(trip.totalFare), color = EmeraldBright, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = AmberBeacon, modifier = Modifier.size(18.dp))
                    Text("Rating dari ${trip.passengerName}: ${trip.rating} / 5.0", color = AmberBeacon)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = AsphaltVoid)
            ) {
                Text("Lanjut Narik", fontWeight = FontWeight.Bold)
            }
        }
    )
}
