package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraMode
import com.example.data.model.DrivingControlMode
import com.example.data.model.GearMode
import com.example.data.model.SteeringMode
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.viewmodel.SimWorldState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TiltSteeringSensorEffect(
    enabled: Boolean,
    onSteer: (Float) -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(enabled, context) {
        if (!enabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    // Use lateral gravity tilt; works naturally in portrait or landscape grip
                    val x = event.values.getOrNull(0) ?: 0f
                    val y = event.values.getOrNull(1) ?: 0f
                    val raw = if (abs(y) > abs(x)) -x / 4.8f else y / 4.8f
                    val deadzoned = if (abs(raw) < 0.08f) 0f else raw.coerceIn(-1f, 1f)
                    onSteer(deadzoned)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    }
}

@Composable
fun CockpitAndWeatherOverlay(
    world: SimWorldState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        // 1. Dynamic Rain Streaks & Storm Flash across viewport
        if (world.weather.rainIntensity > 0f) {
            val activeDrops = (world.rainDrops.size * world.weather.rainIntensity).roundToInt()
            world.rainDrops.take(activeDrops).forEach { drop ->
                val sx = drop.x * size.width
                val sy = drop.y * size.height
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = drop.alpha * 0.85f),
                    start = Offset(sx, sy),
                    end = Offset(sx - 7f, sy + drop.length * 1.15f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }
        if (world.lightningFlashAlpha > 0f) {
            drawRect(color = Color.White.copy(alpha = world.lightningFlashAlpha * 0.35f))
        }

        // 2. Collision bump vignette
        if (world.collisionWarningTimer > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, CoralAlert.copy(alpha = 0.36f * world.collisionWarningTimer)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.65f
                )
            )
        }

        // 3. Realistic Cabin A-Pillars, Sun Visor & Animated Windshield Wipers (COCKPIT view)
        if (world.cameraMode == CameraMode.COCKPIT) {
            // Left & Right A-Pillars
            val pillarW = size.width * 0.036f
            val leftPillar = Path().apply {
                moveTo(0f, 0f)
                lineTo(pillarW * 1.4f, 0f)
                lineTo(pillarW * 0.6f, size.height * 0.82f)
                lineTo(0f, size.height * 0.86f)
                close()
            }
            val rightPillar = Path().apply {
                moveTo(size.width, 0f)
                lineTo(size.width - pillarW * 1.4f, 0f)
                lineTo(size.width - pillarW * 0.6f, size.height * 0.82f)
                lineTo(size.width, size.height * 0.86f)
                close()
            }
            drawPath(leftPillar, color = Color(0xFF0A0E17).copy(alpha = 0.86f))
            drawPath(rightPillar, color = Color(0xFF0A0E17).copy(alpha = 0.86f))

            // Top tinted sun strip
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF05080F).copy(alpha = 0.72f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.10f
                ),
                size = Size(size.width, size.height * 0.10f)
            )

            // Animated Dual Windshield Wipers
            val sweepNorm = if (world.wiperPhase <= 1f) world.wiperPhase else 2f - world.wiperPhase
            val wiperAngleDeg = -72f + sweepNorm * 116f
            val baseY = size.height * 0.77f
            val bladeLen = size.height * 0.24f
            for (pivotX in listOf(size.width * 0.30f, size.width * 0.62f)) {
                rotate(degrees = wiperAngleDeg, pivot = Offset(pivotX, baseY)) {
                    drawLine(
                        color = Color(0xFF1E293B),
                        start = Offset(pivotX, baseY),
                        end = Offset(pivotX, baseY - bladeLen),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(pivotX - 1f, baseY - bladeLen * 0.25f),
                        end = Offset(pivotX - 1f, baseY - bladeLen),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Lower Dashboard Cowl Trim
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF080C14).copy(alpha = 0.90f)),
                    startY = size.height * 0.70f,
                    endY = size.height * 0.83f
                ),
                topLeft = Offset(0f, size.height * 0.70f),
                size = Size(size.width, size.height * 0.30f)
            )
        }
    }
}

@Composable
fun InteractiveSteeringWheel(
    steeringInput: Float,
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragAngleVisual by remember { mutableFloatStateOf(0f) }
    val displayDegrees = (steeringInput * 155f)

    Box(
        modifier = modifier
            .size(134.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var lastAngle = atan2(down.position.y - cy, down.position.x - cx)
                    var accum = dragAngleVisual

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val curAngle = atan2(change.position.y - cy, change.position.x - cx)
                        var delta = curAngle - lastAngle
                        while (delta > PI) delta -= (2 * PI).toFloat()
                        while (delta < -PI) delta += (2 * PI).toFloat()
                        lastAngle = curAngle
                        accum = (accum + delta).coerceIn(-1.45f, 1.45f)
                        dragAngleVisual = accum
                        onSteerChange((accum / 1.45f).coerceIn(-1f, 1f))
                        change.consume()
                    }
                    dragAngleVisual = 0f
                    onSteerChange(0f)
                }
            }
            .testTag("steering_wheel_control")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.44f
            val center = Offset(size.width / 2f, size.height / 2f)

            rotate(degrees = displayDegrees, pivot = center) {
                // Outer leather rim
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 22f)
                )
                drawCircle(
                    color = Color(0xFF334155),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 16f)
                )
                // Red top 12-o'clock center marker stripe
                drawArc(
                    color = CoralAlert,
                    startAngle = -99f,
                    sweepAngle = 18f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 17f, cap = StrokeCap.Butt)
                )

                // 3 metallic spokes
                for (spokeDeg in listOf(0f, 180f, 90f)) {
                    val rad = spokeDeg * PI.toFloat() / 180f
                    drawLine(
                        color = Color(0xFF475569),
                        start = center,
                        end = Offset(
                            center.x + cos(rad) * (radius - 6f),
                            center.y + sin(rad) * (radius - 6f)
                        ),
                        strokeWidth = 15f,
                        cap = StrokeCap.Round
                    )
                }

                // Center horn hub
                drawCircle(
                    color = Color(0xFF1E293B),
                    radius = radius * 0.36f,
                    center = center
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = radius * 0.36f,
                    center = center,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = radius * 0.14f,
                    center = center
                )
            }
        }
    }
}

@Composable
fun RealisticPedalButton(
    label: String,
    isGas: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val activeColor = if (isGas) EmeraldPrimary else CoralAlert
    val baseColor = if (isGas) Color(0xFF0F2922) else Color(0xFF2D1218)

    Surface(
        color = if (pressed) activeColor.copy(alpha = 0.92f) else baseColor.copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(
                width = if (pressed) 2.5.dp else 1.5.dp,
                color = if (pressed) Color.White else activeColor.copy(alpha = 0.75f),
                shape = RoundedCornerShape(14.dp)
            )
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val stripeCount = 5
                val gap = size.height / (stripeCount + 1)
                for (i in 1..stripeCount) {
                    val y = gap * i
                    drawLine(
                        color = if (pressed) AsphaltVoid.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.18f),
                        start = Offset(4f, y),
                        end = Offset(size.width - 4f, y),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (pressed && isGas) AsphaltVoid else Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun GearShifterStrip(
    currentGear: GearMode,
    onSelectGear: (GearMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AsphaltVoid.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GearMode.entries.forEach { g ->
                val selected = g == currentGear
                val bg = when {
                    selected && g == GearMode.D -> EmeraldPrimary
                    selected && g == GearMode.R -> AmberBeacon
                    selected && g == GearMode.P -> CoralAlert
                    selected -> CyanBright
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .clickable { onSelectGear(g) }
                        .testTag("gear_${g.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = g.labelId,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) AsphaltVoid else Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
fun AnalogInstrumentCluster(
    world: SimWorldState,
    isElectric: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AsphaltVoid.copy(alpha = 0.90f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left turn indicator
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Sein Kiri",
                tint = if (world.leftBlinker || world.hazardOn) EmeraldBright else Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(20.dp)
            )

            // Mini Analog Speed & RPM Dial
            Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6f
                    drawArc(
                        color = AsphaltCard,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    val rpmNorm = ((world.rpm - 700f) / 6000f).coerceIn(0.03f, 1f)
                    val sweep = 260f * rpmNorm
                    drawArc(
                        color = if (rpmNorm > 0.82f) CoralAlert else EmeraldBright,
                        startAngle = 140f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${world.speedKmh.roundToInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "km/j",
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Gear + RPM + Fuel readout
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val gearText = when (world.gear) {
                    GearMode.D -> "D${world.virtualGearNumber}"
                    GearMode.R -> "R"
                    GearMode.N -> "N"
                    GearMode.P -> "P"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = gearText,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (world.gear == GearMode.R) AmberBeacon else EmeraldBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(world.rpm / 1000f).let { String.format("%.1f", it) }}k RPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanBright
                    )
                }
                Text(
                    text = (if (isElectric) "Baterai " else "BBM ") + "${world.fuelLevelFloat.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (world.fuelLevelFloat < 25f) CoralAlert else Color.White.copy(alpha = 0.85f)
                )
            }

            // Right turn indicator
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Sein Kanan",
                tint = if (world.rightBlinker || world.hazardOn) EmeraldBright else Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CockpitSwitchBar(
    world: SimWorldState,
    onCycleCamera: () -> Unit,
    onCycleSteering: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleLeftBlinker: () -> Unit,
    onToggleRightBlinker: () -> Unit,
    onToggleHazard: () -> Unit,
    onSetHorn: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AsphaltVoid.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardMiniButton(
                icon = Icons.Filled.Cameraswitch,
                label = world.cameraMode.labelId,
                active = true,
                activeTint = CyanBright,
                onClick = onCycleCamera,
                modifier = Modifier.testTag("cycle_camera_button")
            )
            if (world.controlMode == DrivingControlMode.MANUAL) {
                DashboardMiniButton(
                    icon = if (world.steeringMode == SteeringMode.TILT) Icons.Filled.ScreenRotation else Icons.Filled.SportsEsports,
                    label = world.steeringMode.labelId,
                    active = true,
                    activeTint = EmeraldBright,
                    onClick = onCycleSteering,
                    modifier = Modifier.testTag("cycle_steering_button")
                )
            }
            DashboardMiniButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                label = "Sein",
                active = world.leftBlinker,
                activeTint = AmberBeacon,
                onClick = onToggleLeftBlinker
            )
            DashboardMiniButton(
                icon = Icons.Filled.Warning,
                label = "Hazard",
                active = world.hazardOn,
                activeTint = CoralAlert,
                onClick = onToggleHazard
            )
            DashboardMiniButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                label = "Sein",
                active = world.rightBlinker,
                activeTint = AmberBeacon,
                onClick = onToggleRightBlinker
            )
            DashboardMiniButton(
                icon = Icons.Filled.Highlight,
                label = if (world.highBeamOn) "Jauh" else if (world.headlightsOn) "Lampu" else "Off",
                active = world.headlightsOn,
                activeTint = if (world.highBeamOn) CyanBright else AmberBeacon,
                onClick = onToggleHeadlights
            )
            DashboardMiniButton(
                icon = Icons.Filled.WaterDrop,
                label = "Wiper",
                active = world.wipersOn || world.weather.rainIntensity > 0f,
                activeTint = CyanBright,
                onClick = onToggleWipers
            )
            // Holdable Horn button
            Surface(
                color = if (world.hornPressed) AmberBeacon else AsphaltCard,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(42.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onSetHorn(true)
                            waitForUpOrCancellation()
                            onSetHorn(false)
                        }
                    }
                    .testTag("horn_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = "Klakson",
                        tint = if (world.hornPressed) AsphaltVoid else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Klakson",
                        fontSize = 9.sp,
                        color = if (world.hornPressed) AsphaltVoid else Color.White
                    )
                }
            }
            DashboardMiniButton(
                icon = if (world.soundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                label = if (world.soundMuted) "Bisukan" else "Suara",
                active = !world.soundMuted,
                activeTint = EmeraldBright,
                onClick = onToggleMute
            )
        }
    }
}

@Composable
private fun DashboardMiniButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) activeTint.copy(alpha = 0.20f) else AsphaltCard,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(42.dp)
            .border(
                1.dp,
                if (active) activeTint.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeTint else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = if (active) activeTint else Color.White.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}
