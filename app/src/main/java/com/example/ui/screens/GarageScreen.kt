package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DriverProfile
import com.example.data.model.FleetVehicle
import com.example.data.model.HeadlightColor
import com.example.data.model.NusaPaintPresets
import com.example.data.model.RimStyle
import com.example.data.model.RoofAccessory
import com.example.data.model.UpgradePart
import com.example.data.model.VehicleSpec
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanNav
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.util.formatRupiah
import com.example.ui.util.parseHexColor
import kotlin.math.roundToInt

@Composable
fun GarageScreen(
    profile: DriverProfile,
    fleet: List<FleetVehicle>,
    isSaving: Boolean,
    onSelectVehicle: (FleetVehicle) -> Unit,
    onUnlockVehicle: (FleetVehicle) -> Unit,
    onUpgradePart: (FleetVehicle, UpgradePart) -> Unit,
    onSaveCustomization: (FleetVehicle, String, RimStyle, RoofAccessory, HeadlightColor, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val orderedFleet = remember(fleet) {
        VehicleSpec.entries.map { spec ->
            fleet.firstOrNull { it.vehicleKey == spec.key }
                ?: FleetVehicle(
                    userId = profile.userId,
                    vehicleKey = spec.key,
                    unlocked = spec == VehicleSpec.LCGC_BRIO
                )
        }
    }

    var inspectedKey by remember(profile.activeVehicleId) { mutableStateOf(profile.activeVehicleId) }
    val selectedVehicle = orderedFleet.firstOrNull { it.vehicleKey == inspectedKey } ?: orderedFleet.first()
    val spec = selectedVehicle.spec()

    var subTab by remember { mutableIntStateOf(0) }

    // Draft customization state bound to inspected vehicle
    var draftPaintHex by remember(selectedVehicle.vehicleKey, selectedVehicle.paintColorHex) {
        mutableStateOf(selectedVehicle.paintColorHex)
    }
    var draftRim by remember(selectedVehicle.vehicleKey, selectedVehicle.rimStyle) {
        mutableStateOf(RimStyle.fromRaw(selectedVehicle.rimStyle))
    }
    var draftRoof by remember(selectedVehicle.vehicleKey, selectedVehicle.roofAccessory) {
        mutableStateOf(RoofAccessory.fromRaw(selectedVehicle.roofAccessory))
    }
    var draftHeadlight by remember(selectedVehicle.vehicleKey, selectedVehicle.headlightColor) {
        mutableStateOf(HeadlightColor.fromRaw(selectedVehicle.headlightColor))
    }
    var draftPlate by remember(selectedVehicle.vehicleKey, selectedVehicle.plateNumber) {
        mutableStateOf(selectedVehicle.plateNumber)
    }

    LaunchedEffect(profile.activeVehicleId) {
        if (orderedFleet.none { it.vehicleKey == inspectedKey }) {
            inspectedKey = profile.activeVehicleId
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Title + Saldo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Garasi & Bengkel",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Kustomisasi & tingkatkan performa armada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = AsphaltCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = formatRupiah(profile.balance),
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Live Garage Showroom Card with Generated Workshop Backdrop
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_garage_workshop),
                        contentDescription = "Latar bengkel NusaTaksi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(AsphaltVoid.copy(alpha = 0.35f), AsphaltVoid.copy(alpha = 0.90f))
                                )
                            )
                    )

                    // Live Vector Preview of the Car
                    SideProfileCarPreview(
                        spec = spec,
                        paintColor = parseHexColor(if (subTab == 1) draftPaintHex else selectedVehicle.paintColorHex),
                        rimStyle = if (subTab == 1) draftRim else RimStyle.fromRaw(selectedVehicle.rimStyle),
                        roofAccessory = if (subTab == 1) draftRoof else RoofAccessory.fromRaw(selectedVehicle.roofAccessory),
                        headlightColor = if (subTab == 1) draftHeadlight else HeadlightColor.fromRaw(selectedVehicle.headlightColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .align(Alignment.TopCenter)
                    )

                    // Car Name, Category & License Plate
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${spec.category} • Bonus Tarif ${((spec.fareBonusMultiplier - 1.0) * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldBright
                            )
                        }
                        Surface(
                            color = Color(0xFF0F172A),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                text = (if (subTab == 1) draftPlate else selectedVehicle.plateNumber).ifBlank { "B 1428 NTK" },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Fleet Picker Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    orderedFleet.forEach { item ->
                        val itemSpec = item.spec()
                        val isInspected = item.vehicleKey == selectedVehicle.vehicleKey
                        val isActive = item.vehicleKey == profile.activeVehicleId
                        Surface(
                            color = if (isInspected) AsphaltElevated else AsphaltSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .width(154.dp)
                                .border(
                                    width = if (isInspected) 2.dp else 1.dp,
                                    color = if (isInspected) EmeraldPrimary else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { inspectedKey = item.vehicleKey }
                                .testTag("fleet_card_${item.vehicleKey}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (item.unlocked) Icons.Filled.DirectionsCar else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isActive) EmeraldBright else if (item.unlocked) Color.White else AmberBeacon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (isActive) {
                                        Text(
                                            text = "AKTIF",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = itemSpec.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = if (item.unlocked) itemSpec.category else formatRupiah(itemSpec.unlockCost),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.unlocked) MaterialTheme.colorScheme.onSurfaceVariant else AmberBeacon
                                )
                            }
                        }
                    }
                }

                // Unlock or Select Active Vehicle Action
                if (!selectedVehicle.unlocked) {
                    Surface(
                        color = AsphaltCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Button(
                                onClick = { onUnlockVehicle(selectedVehicle) },
                                enabled = !isSaving && profile.balance >= spec.unlockCost,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberBeacon, contentColor = AsphaltVoid),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("unlock_vehicle_button")
                            ) {
                                Text(
                                    text = "Beli Armada (${formatRupiah(spec.unlockCost)})",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    if (selectedVehicle.vehicleKey != profile.activeVehicleId) {
                        Button(
                            onClick = { onSelectVehicle(selectedVehicle) },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = AsphaltVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("activate_vehicle_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Gunakan ${spec.displayName} untuk Narik", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Sub-Tabs: Upgrade Performa vs Kustomisasi Tampilan
                    TabRow(
                        selectedTabIndex = subTab,
                        containerColor = AsphaltSurface,
                        contentColor = EmeraldBright,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    ) {
                        Tab(
                            selected = subTab == 0,
                            onClick = { subTab = 0 },
                            text = { Text("Upgrade Performa") },
                            icon = { Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("tab_upgrades")
                        )
                        Tab(
                            selected = subTab == 1,
                            onClick = { subTab = 1 },
                            text = { Text("Kustomisasi") },
                            icon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("tab_customize")
                        )
                    }

                    if (subTab == 0) {
                        // Performance Stats Summary
                        Surface(
                            color = AsphaltSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatMini("Top Speed", "${selectedVehicle.topSpeedKmh().roundToInt()} km/j")
                                StatMini("Handling", String.format("%.2fx", selectedVehicle.handlingScore()))
                                StatMini("Bonus GPS", "+${((selectedVehicle.gpsBonusMultiplier() - 1.0) * 100).roundToInt()}%")
                            }
                        }

                        // 4 Upgrade Cards
                        val upgrades = listOf(
                            UpgradePart.ENGINE to selectedVehicle.engineLevel,
                            UpgradePart.HANDLING to selectedVehicle.handlingLevel,
                            UpgradePart.EFFICIENCY to selectedVehicle.efficiencyLevel,
                            UpgradePart.GPS to selectedVehicle.gpsLevel
                        )
                        upgrades.forEach { (part, level) ->
                            val cost = selectedVehicle.upgradeCostFor(level)
                            val isMax = level >= 5L
                            Surface(
                                color = AsphaltCard,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyanNav.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Speed, contentDescription = null, tint = CyanBright)
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${part.labelId} • Lv.$level/5", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(part.descId, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            for (pip in 1..5) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (pip <= level) EmeraldPrimary else AsphaltVoid)
                                                )
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { onUpgradePart(selectedVehicle, part) },
                                        enabled = !isSaving && !isMax && profile.balance >= cost,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isMax) AsphaltElevated else EmeraldPrimary,
                                            contentColor = AsphaltVoid
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("upgrade_${part.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = if (isMax) "MAX" else formatRupiah(cost),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMax) Color.White else AsphaltVoid
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Customization Controls
                        Surface(
                            color = AsphaltCard,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text("Warna Cat & Livery", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NusaPaintPresets.forEach { preset ->
                                        val isPicked = draftPaintHex.equals(preset.hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(preset.hex))
                                                .border(
                                                    width = if (isPicked) 3.dp else 1.dp,
                                                    color = if (isPicked) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                )
                                                .clickable { draftPaintHex = preset.hex },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isPicked) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = preset.name,
                                                    tint = if (preset.hex == "#E2E8F0") AsphaltVoid else Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                Text("Gaya Velg", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RimStyle.entries.forEach { rim ->
                                        FilterChip(
                                            selected = draftRim == rim,
                                            onClick = { draftRim = rim },
                                            label = { Text(rim.labelId) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = EmeraldPrimary,
                                                selectedLabelColor = AsphaltVoid
                                            )
                                        )
                                    }
                                }

                                Text("Aksesori Atap", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RoofAccessory.entries.forEach { acc ->
                                        FilterChip(
                                            selected = draftRoof == acc,
                                            onClick = { draftRoof = acc },
                                            label = { Text(acc.labelId) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AmberBeacon,
                                                selectedLabelColor = AsphaltVoid
                                            )
                                        )
                                    }
                                }

                                Text("Lampu Depan", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HeadlightColor.entries.forEach { hl ->
                                        FilterChip(
                                            selected = draftHeadlight == hl,
                                            onClick = { draftHeadlight = hl },
                                            label = { Text(hl.labelId) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = CyanBright,
                                                selectedLabelColor = AsphaltVoid
                                            )
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = draftPlate,
                                    onValueChange = { if (it.length <= 12) draftPlate = it.uppercase() },
                                    label = { Text("Plat Nomor Kustom") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("plate_number_input")
                                )

                                Button(
                                    onClick = {
                                        onSaveCustomization(
                                            selectedVehicle,
                                            draftPaintHex,
                                            draftRim,
                                            draftRoof,
                                            draftHeadlight,
                                            draftPlate
                                        )
                                    },
                                    enabled = !isSaving,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = AsphaltVoid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("save_customization_button")
                                ) {
                                    Text("Simpan Kustomisasi", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = EmeraldBright, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SideProfileCarPreview(
    spec: VehicleSpec,
    paintColor: Color,
    rimStyle: RimStyle,
    roofAccessory: RoofAccessory,
    headlightColor: HeadlightColor,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.62f
        val bodyLen = when (spec) {
            VehicleSpec.LCGC_BRIO -> 205f
            VehicleSpec.MPV_AVANZA -> 238f
            VehicleSpec.SEDAN_CIVIC -> 235f
            VehicleSpec.EV_IONIQ -> 240f
        }
        val bodyH = if (spec == VehicleSpec.MPV_AVANZA) 62f else 52f

        // Garage floor glow
        drawOval(
            color = EmeraldPrimary.copy(alpha = 0.22f),
            topLeft = Offset(cx - bodyLen * 0.62f, cy + 20f),
            size = Size(bodyLen * 1.24f, 26f)
        )

        // Headlight glow beam
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(headlightColor.beamColor.copy(alpha = 0.7f), Color.Transparent),
                startX = cx + bodyLen * 0.48f,
                endX = cx + bodyLen * 0.85f
            ),
            topLeft = Offset(cx + bodyLen * 0.45f, cy - 12f),
            size = Size(120f, 36f)
        )

        // Lower body
        drawRoundRect(
            color = paintColor,
            topLeft = Offset(cx - bodyLen / 2f, cy - bodyH * 0.55f),
            size = Size(bodyLen, bodyH * 0.75f),
            cornerRadius = CornerRadius(18f, 18f)
        )

        // Cabin / roof
        val cabinLen = if (spec == VehicleSpec.MPV_AVANZA) bodyLen * 0.66f else bodyLen * 0.52f
        val cabinOffsetX = if (spec == VehicleSpec.MPV_AVANZA) -bodyLen * 0.34f else -bodyLen * 0.28f
        drawRoundRect(
            color = paintColor,
            topLeft = Offset(cx + cabinOffsetX, cy - bodyH * 1.05f),
            size = Size(cabinLen, bodyH * 0.62f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        // Windows
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx + cabinOffsetX + 10f, cy - bodyH * 0.94f),
            size = Size(cabinLen - 20f, bodyH * 0.42f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Roof accessory
        when (roofAccessory) {
            RoofAccessory.TAXI_LAMP -> drawRoundRect(
                color = AmberBeacon,
                topLeft = Offset(cx - 16f, cy - bodyH * 1.24f),
                size = Size(32f, 11f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            RoofAccessory.LED_BAR -> drawRoundRect(
                color = CyanBright,
                topLeft = Offset(cx - 24f, cy - bodyH * 1.18f),
                size = Size(48f, 8f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            RoofAccessory.ROOF_RACK -> drawRoundRect(
                color = Color(0xFFCBD5E1),
                topLeft = Offset(cx - cabinLen * 0.35f, cy - bodyH * 1.17f),
                size = Size(cabinLen * 0.7f, 7f),
                style = Stroke(width = 3f)
            )
            RoofAccessory.NONE -> Unit
        }

        // Headlight & taillight lenses
        drawCircle(
            color = headlightColor.beamColor,
            radius = 6f,
            center = Offset(cx + bodyLen / 2f - 8f, cy - bodyH * 0.22f)
        )
        drawCircle(
            color = Color(0xFFEF4444),
            radius = 5.5f,
            center = Offset(cx - bodyLen / 2f + 8f, cy - bodyH * 0.22f)
        )

        // Wheels & Rims
        val rimColor = when (rimStyle) {
            RimStyle.STANDAR -> Color(0xFF94A3B8)
            RimStyle.SPORT -> Color(0xFFE2E8F0)
            RimStyle.GOLD -> AmberBeacon
            RimStyle.AERO -> CyanBright
        }
        listOf(cx - bodyLen * 0.30f, cx + bodyLen * 0.30f).forEach { wx ->
            val wy = cy + bodyH * 0.22f
            drawCircle(color = Color(0xFF090D16), radius = 21f, center = Offset(wx, wy))
            drawCircle(color = rimColor, radius = 12f, center = Offset(wx, wy))
            drawCircle(color = AsphaltVoid, radius = 5f, center = Offset(wx, wy))
        }
    }
}
