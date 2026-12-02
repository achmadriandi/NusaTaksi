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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Radar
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.city.JakartaCityMap
import com.example.data.model.CityLandmarkType
import com.example.data.model.DriverProfile
import com.example.data.model.DrivingControlMode
import com.example.data.model.FleetVehicle
import com.example.data.model.HeadlightColor
import com.example.data.model.RoofAccessory
import com.example.data.model.TimePhase
import com.example.data.model.TripPhase
import com.example.data.model.WeatherType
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
import com.example.ui.util.parseHexColor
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

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Live Full-Bleed City Map & Driving Simulation Canvas
        LiveCityDrivingCanvas(
            world = world,
            vehicle = vehicle,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top HUD: Saldo, Time/Weather Pill, GPS Turn Banner, Fuel Gauge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: Balance + Weather/Day-Night + On-Bid Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Balance & Plate badge
                Surface(
                    color = AsphaltVoid.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

                // Weather & Time Cycle Pill (Tappable to open simulator controls)
                Surface(
                    color = AsphaltVoid.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(1.dp, AmberBeacon.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable { showEnvSheet = true }
                        .testTag("weather_time_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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

            // GPS Turn-by-Turn Navigation Banner + Mini-Map Radar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = AsphaltSurface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, CyanNav.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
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
                                    modifier = Modifier.size(17.dp)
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

                        // Active trip comfort & argo progress bar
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
                                        "Argo Jalan • Nyaman ${world.passengerComfort.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberBeacon
                                )
                                TextButton(
                                    onClick = onCancelTrip,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Batalkan", color = CoralAlert, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Live Mini-Map Radar
                MiniMapRadar(
                    world = world,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                )
            }

            // Fuel / Battery warning or SPBU arrival prompt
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

        // 3. Bottom Control Deck & Order Dispatch Overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Incoming Order Offer Card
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

            // Telemetry Strip: Speedometer, Fuel Bar, On-Bid, Auto-GPS Toggle
            Surface(
                color = AsphaltVoid.copy(alpha = 0.90f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Speedometer
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${world.speedKmh.roundToInt()}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "km/j",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // Fuel Gauge
                    Column(
                        modifier = Modifier.width(86.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (vehicle.spec().isElectric) Icons.Filled.Bolt else Icons.Filled.LocalGasStation,
                                contentDescription = null,
                                tint = if (world.fuelLevelFloat < 25f) CoralAlert else EmeraldPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${world.fuelLevelFloat.roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (world.fuelLevelFloat / 100f).coerceIn(0f, 1f) },
                            color = if (world.fuelLevelFloat < 25f) CoralAlert else EmeraldPrimary,
                            trackColor = AsphaltCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                        )
                    }

                    // Mode Toggle (Manual vs Pandu GPS)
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

                    // On-Bid / Search Order button
                    if (world.tripPhase == TripPhase.IDLE && world.incomingOffer == null) {
                        IconButton(
                            onClick = onSearchOrderNow,
                            modifier = Modifier
                                .size(48.dp)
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
            }

            // Manual Driving Pedals & Steering Controls (hidden in Auto-GPS mode for clean view)
            if (world.controlMode == DrivingControlMode.MANUAL) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left / Right Steering Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldControlButton(
                            label = "KIRI",
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            containerColor = AsphaltVoid.copy(alpha = 0.88f),
                            contentColor = Color.White,
                            borderColor = Color.White.copy(alpha = 0.22f),
                            onPressChange = { pressed -> onSetSteering(if (pressed) -1f else 0f) },
                            modifier = Modifier
                                .size(width = 74.dp, height = 62.dp)
                                .testTag("steer_left_button")
                        )
                        HoldControlButton(
                            label = "KANAN",
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            containerColor = AsphaltVoid.copy(alpha = 0.88f),
                            contentColor = Color.White,
                            borderColor = Color.White.copy(alpha = 0.22f),
                            onPressChange = { pressed -> onSetSteering(if (pressed) 1f else 0f) },
                            modifier = Modifier
                                .size(width = 74.dp, height = 62.dp)
                                .testTag("steer_right_button")
                        )
                    }

                    // Brake & Gas Pedals
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldControlButton(
                            label = "REM",
                            icon = null,
                            containerColor = CoralAlert.copy(alpha = 0.88f),
                            contentColor = Color.White,
                            borderColor = Color.White.copy(alpha = 0.25f),
                            onPressChange = onSetBrake,
                            modifier = Modifier
                                .size(width = 72.dp, height = 62.dp)
                                .testTag("brake_pedal_button")
                        )
                        HoldControlButton(
                            label = "GAS",
                            icon = null,
                            containerColor = EmeraldPrimary.copy(alpha = 0.94f),
                            contentColor = AsphaltVoid,
                            borderColor = EmeraldBright,
                            onPressChange = onSetThrottle,
                            modifier = Modifier
                                .size(width = 88.dp, height = 62.dp)
                                .testTag("gas_pedal_button")
                        )
                    }
                }
            }
        }
    }

    // Completed Trip Summary Dialog
    world.lastTripSummary?.let { summary ->
        TripSummaryDialog(summary = summary, onDismiss = onDismissSummary)
    }

    // Dynamic Weather & Day-Night Cycle Sheet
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
private fun HoldControlButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        color = if (pressed) containerColor.copy(alpha = 1f) else containerColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(if (pressed) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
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
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (icon != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(26.dp))
                    Text(text = label, style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(text = label, style = MaterialTheme.typography.titleMedium, color = contentColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IncomingOrderCard(
    offer: com.example.data.model.ActiveOrder,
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

@Composable
private fun MiniMapRadar(
    world: SimWorldState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(AsphaltVoid.copy(alpha = 0.88f))) {
        val sx = size.width / JakartaCityMap.WORLD_SIZE
        val sy = size.height / JakartaCityMap.WORLD_SIZE

        JakartaCityMap.edges.forEach { edge ->
            val a = JakartaCityMap.nodeById[edge.fromId] ?: return@forEach
            val b = JakartaCityMap.nodeById[edge.toId] ?: return@forEach
            drawLine(
                color = Color(0xFF475569),
                start = Offset(a.x * sx, a.y * sy),
                end = Offset(b.x * sx, b.y * sy),
                strokeWidth = 2f
            )
        }

        // GPS Route on radar
        if (world.gpsRoute.isNotEmpty()) {
            var prev = Offset(world.carX * sx, world.carY * sy)
            world.gpsRoute.forEach { node ->
                val next = Offset(node.x * sx, node.y * sy)
                drawLine(CyanBright, prev, next, strokeWidth = 3f)
                prev = next
            }
            val dest = world.gpsRoute.last()
            drawCircle(
                color = if (world.tripPhase == TripPhase.GOING_TO_PICKUP) EmeraldBright else AmberBeacon,
                radius = 5f,
                center = Offset(dest.x * sx, dest.y * sy)
            )
        }

        // Player dot
        drawCircle(
            color = Color.White,
            radius = 5.5f,
            center = Offset(world.carX * sx, world.carY * sy)
        )
        drawCircle(
            color = EmeraldPrimary,
            radius = 3.5f,
            center = Offset(world.carX * sx, world.carY * sy)
        )
    }
}

@Composable
private fun LiveCityDrivingCanvas(
    world: SimWorldState,
    vehicle: FleetVehicle,
    modifier: Modifier = Modifier
) {
    val bodyColor = parseHexColor(vehicle.paintColorHex)
    val headlightColor = HeadlightColor.fromRaw(vehicle.headlightColor).beamColor
    val roofAccessory = RoofAccessory.fromRaw(vehicle.roofAccessory)

    Canvas(modifier = modifier) {
        val camZoom = 0.92f
        val halfW = size.width / 2f
        val halfH = size.height / 2f
        val camOffsetX = halfW - world.carX * camZoom
        val camOffsetY = halfH - world.carY * camZoom

        // Compute Day-Night sky/ground colors smoothly
        val darkness = world.timePhase.ambientDarkness
        val dayGround = Color(0xFF26382E)
        val duskGround = Color(0xFF242336)
        val nightGround = Color(0xFF0A101D)
        val groundColor = when (world.timePhase) {
            TimePhase.PAGI -> lerp(dayGround, Color(0xFF2B4138), 0.5f)
            TimePhase.SIANG -> dayGround
            TimePhase.SENJA -> duskGround
            TimePhase.MALAM -> nightGround
        }
        drawRect(color = groundColor)

        fun toScreen(wx: Float, wy: Float): Offset =
            Offset(wx * camZoom + camOffsetX, wy * camZoom + camOffsetY)

        // Stylized Jakarta city blocks & parks
        drawCityBlocks(camZoom, camOffsetX, camOffsetY, darkness)

        // Roads
        val asphaltBase = lerp(Color(0xFF334155), Color(0xFF172030), darkness)
        val wetAsphalt = if (world.weather.rainIntensity > 0f) {
            lerp(asphaltBase, Color(0xFF0F172A), 0.35f)
        } else asphaltBase

        JakartaCityMap.edges.forEach { edge ->
            val a = JakartaCityMap.nodeById[edge.fromId] ?: return@forEach
            val b = JakartaCityMap.nodeById[edge.toId] ?: return@forEach
            val pA = toScreen(a.x, a.y)
            val pB = toScreen(b.x, b.y)
            val roadW = (if (edge.lanes >= 3) 64f else 48f) * camZoom

            // Road shoulder
            drawLine(
                color = if (edge.isToll) Color(0xFF64748B) else Color(0xFF475569),
                start = pA,
                end = pB,
                strokeWidth = roadW + 8f,
                cap = StrokeCap.Round
            )
            // Asphalt
            drawLine(
                color = wetAsphalt,
                start = pA,
                end = pB,
                strokeWidth = roadW,
                cap = StrokeCap.Round
            )
            // Dashed center lane divider
            drawLine(
                color = if (edge.isToll) AmberBeacon.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.45f),
                start = pA,
                end = pB,
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
            )
        }

        // Landmarks & Streetlights
        JakartaCityMap.nodes.forEach { node ->
            val pt = toScreen(node.x, node.y)
            if (pt.x < -150f || pt.x > size.width + 150f || pt.y < -150f || pt.y > size.height + 150f) return@forEach

            // Intersection asphalt pad
            drawCircle(color = wetAsphalt, radius = 34f * camZoom, center = pt)

            // Night streetlamp glow
            if (darkness > 0.2f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AmberBeacon.copy(alpha = 0.25f * darkness), Color.Transparent),
                        center = pt,
                        radius = 75f * camZoom
                    ),
                    radius = 75f * camZoom,
                    center = pt
                )
            }

            // Landmark marker ring
            val markerColor = when (node.type) {
                CityLandmarkType.SPBU -> EmeraldBright
                CityLandmarkType.AIRPORT -> CyanBright
                CityLandmarkType.MONUMENT -> AmberBeacon
                CityLandmarkType.STATION -> Color(0xFFA78BFA)
                CityLandmarkType.MALL -> Color(0xFFF472B6)
                else -> Color(0xFF94A3B8)
            }
            if (node.type != CityLandmarkType.INTERSECTION) {
                drawCircle(
                    color = markerColor.copy(alpha = 0.22f),
                    radius = 28f * camZoom,
                    center = pt
                )
                drawCircle(
                    color = markerColor,
                    radius = 9f * camZoom,
                    center = pt
                )
            }
        }

        // Real-Time GPS Route Line
        if (world.gpsRoute.isNotEmpty()) {
            val routePath = Path().apply {
                val startPt = toScreen(world.carX, world.carY)
                moveTo(startPt.x, startPt.y)
                world.gpsRoute.forEach { wp ->
                    val p = toScreen(wp.x, wp.y)
                    lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = routePath,
                color = CyanNav.copy(alpha = 0.35f),
                style = Stroke(width = 18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = routePath,
                color = CyanBright,
                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Target destination beacon
            val destNode = world.gpsRoute.last()
            val destPt = toScreen(destNode.x, destNode.y)
            val pinColor = when (world.tripPhase) {
                TripPhase.GOING_TO_PICKUP -> EmeraldBright
                TripPhase.PICKED_UP -> AmberBeacon
                else -> CyanBright
            }
            drawCircle(
                color = pinColor.copy(alpha = 0.28f),
                radius = 48f * camZoom,
                center = destPt
            )
            drawCircle(
                color = pinColor,
                radius = 14f * camZoom,
                center = destPt
            )
        }

        // Traffic Cars
        world.trafficCars.forEach { tCar ->
            val (pos, angle) = JakartaCityMap.trafficPositionAndAngle(tCar)
            val sPt = toScreen(pos.x, pos.y)
            if (sPt.x < -80f || sPt.x > size.width + 80f || sPt.y < -80f || sPt.y > size.height + 80f) return@forEach
            rotate(degrees = (angle * 180f / PI).toFloat(), pivot = sPt) {
                if (darkness > 0.25f) {
                    drawHeadlightBeam(sPt, Color(0xFFFEF08A), 65f * camZoom, darkness * 0.5f)
                }
                drawRoundRect(
                    color = tCar.color,
                    topLeft = Offset(sPt.x - 16f * camZoom, sPt.y - 9f * camZoom),
                    size = Size(32f * camZoom, 18f * camZoom),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(sPt.x - 4f * camZoom, sPt.y - 7f * camZoom),
                    size = Size(12f * camZoom, 14f * camZoom),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        // Player's Customized Taxi Car
        val carScreen = toScreen(world.carX, world.carY)
        rotate(degrees = (world.carHeadingRad * 180f / PI).toFloat(), pivot = carScreen) {
            if (darkness > 0.18f || world.weather.rainIntensity > 0.4f) {
                val beamStrength = (darkness + world.weather.rainIntensity * 0.35f).coerceIn(0.25f, 0.9f)
                drawHeadlightBeam(carScreen, headlightColor, 145f * camZoom, beamStrength)
            }

            // Car shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(carScreen.x - 22f * camZoom, carScreen.y - 12f * camZoom),
                size = Size(48f * camZoom, 28f * camZoom),
                cornerRadius = CornerRadius(8f, 8f)
            )

            // Main body
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(carScreen.x - 23f * camZoom, carScreen.y - 13f * camZoom),
                size = Size(46f * camZoom, 26f * camZoom),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Windshield & cabin glass
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(carScreen.x - 10f * camZoom, carScreen.y - 10f * camZoom),
                size = Size(22f * camZoom, 20f * camZoom),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Roof paint cap
            drawRoundRect(
                color = bodyColor.copy(alpha = 0.9f),
                topLeft = Offset(carScreen.x - 7f * camZoom, carScreen.y - 8f * camZoom),
                size = Size(13f * camZoom, 16f * camZoom),
                cornerRadius = CornerRadius(3f, 3f)
            )
            // Roof accessory (taxi beacon / LED bar)
            when (roofAccessory) {
                RoofAccessory.TAXI_LAMP -> drawRoundRect(
                    color = AmberBeacon,
                    topLeft = Offset(carScreen.x - 2f * camZoom, carScreen.y - 5f * camZoom),
                    size = Size(6f * camZoom, 10f * camZoom),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                RoofAccessory.LED_BAR -> drawRoundRect(
                    color = CyanBright,
                    topLeft = Offset(carScreen.x + 1f * camZoom, carScreen.y - 8f * camZoom),
                    size = Size(4f * camZoom, 16f * camZoom),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                RoofAccessory.ROOF_RACK -> drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(carScreen.x - 6f * camZoom, carScreen.y - 7f * camZoom),
                    size = Size(11f * camZoom, 14f * camZoom),
                    style = Stroke(width = 2f)
                )
                RoofAccessory.NONE -> Unit
            }

            // Headlights & Taillights
            drawCircle(headlightColor, radius = 3f, center = Offset(carScreen.x + 21f * camZoom, carScreen.y - 8f * camZoom))
            drawCircle(headlightColor, radius = 3f, center = Offset(carScreen.x + 21f * camZoom, carScreen.y + 8f * camZoom))
            val brakeGlow = if (world.brakePressed) Color(0xFFFF1E1E) else Color(0xFF991B1B)
            drawCircle(brakeGlow, radius = 3f, center = Offset(carScreen.x - 21f * camZoom, carScreen.y - 8f * camZoom))
            drawCircle(brakeGlow, radius = 3f, center = Offset(carScreen.x - 21f * camZoom, carScreen.y + 8f * camZoom))
        }

        // Dynamic Weather Overlays (Cloud haze, Rain streaks, Storm lightning)
        if (world.weather == WeatherType.BERAWAN) {
            drawRect(color = Color(0xFF64748B).copy(alpha = 0.14f))
        }
        if (world.weather.rainIntensity > 0f) {
            drawRect(color = Color(0xFF0F172A).copy(alpha = 0.18f * world.weather.rainIntensity))
            val activeDrops = (world.rainDrops.size * world.weather.rainIntensity).roundToInt()
            world.rainDrops.take(activeDrops).forEach { drop ->
                val sx = drop.x * size.width
                val sy = drop.y * size.height
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = drop.alpha),
                    start = Offset(sx, sy),
                    end = Offset(sx - 6f, sy + drop.length),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }
        }
        if (world.lightningFlashAlpha > 0f) {
            drawRect(color = Color.White.copy(alpha = world.lightningFlashAlpha * 0.45f))
        }
    }
}

private fun DrawScope.drawHeadlightBeam(
    origin: Offset,
    color: Color,
    length: Float,
    alpha: Float
) {
    val beamPath = Path().apply {
        moveTo(origin.x + 18f, origin.y - 8f)
        lineTo(origin.x + length, origin.y - length * 0.38f)
        lineTo(origin.x + length, origin.y + length * 0.38f)
        lineTo(origin.x + 18f, origin.y + 8f)
        close()
    }
    drawPath(
        path = beamPath,
        brush = Brush.horizontalGradient(
            colors = listOf(color.copy(alpha = alpha * 0.55f), Color.Transparent),
            startX = origin.x + 15f,
            endX = origin.x + length
        )
    )
}

private fun DrawScope.drawCityBlocks(
    zoom: Float,
    camX: Float,
    camY: Float,
    darkness: Float
) {
    val blockColor = lerp(Color(0xFF1E293B), Color(0xFF131B2E), darkness)
    val litWindowColor = AmberBeacon.copy(alpha = if (darkness > 0.2f) darkness * 0.65f else 0.08f)
    val step = 420f
    var gx = 160f
    while (gx < JakartaCityMap.WORLD_SIZE - 180f) {
        var gy = 160f
        while (gy < JakartaCityMap.WORLD_SIZE - 180f) {
            val sx = gx * zoom + camX
            val sy = gy * zoom + camY
            val w = 135f * zoom
            val h = 115f * zoom
            if (sx + w > -50f && sx < size.width + 50f && sy + h > -50f && sy < size.height + 50f) {
                drawRoundRect(
                    color = blockColor,
                    topLeft = Offset(sx, sy),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Small building window highlights
                drawRect(
                    color = litWindowColor,
                    topLeft = Offset(sx + 16f * zoom, sy + 18f * zoom),
                    size = Size(18f * zoom, 12f * zoom)
                )
                drawRect(
                    color = litWindowColor,
                    topLeft = Offset(sx + 56f * zoom, sy + 42f * zoom),
                    size = Size(22f * zoom, 12f * zoom)
                )
            }
            gy += step
        }
        gx += step
    }
}
