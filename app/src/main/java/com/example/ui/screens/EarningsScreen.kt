package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DriverProfile
import com.example.data.model.TimePhase
import com.example.data.model.TripRecord
import com.example.data.model.VehicleSpec
import com.example.data.model.WeatherType
import com.example.ui.components.AppInfoAndUpdateCard
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.util.formatDistance
import com.example.ui.util.formatRupiah
import com.example.update.AppReleaseInfo
import com.example.update.UpdateCheckState

@Composable
fun EarningsScreen(
    profile: DriverProfile,
    userEmail: String?,
    trips: List<TripRecord>,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckUpdates: () -> Unit = {},
    onDownloadUpdate: (AppReleaseInfo) -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Penghasilan & Karier",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = userEmail ?: profile.driverName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Keluar akun", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Keluar")
                    }
                }
            }

            // Main Wallet & Career Card
            item {
                Surface(
                    color = AsphaltSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Saldo Dompet Driver",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatRupiah(profile.balance),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = EmeraldBright
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = EmeraldBright)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CareerMetricCard(
                                label = "Total Pendapatan",
                                value = formatRupiah(profile.totalEarnings),
                                tint = CyanBright,
                                modifier = Modifier.weight(1f)
                            )
                            CareerMetricCard(
                                label = "Total Order",
                                value = "${profile.totalTrips} Trip",
                                tint = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            CareerMetricCard(
                                label = "Rating Driver",
                                value = String.format("%.2f ★", profile.averageRating),
                                tint = AmberBeacon,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                AppInfoAndUpdateCard(
                    updateState = updateState,
                    onCheckUpdates = onCheckUpdates,
                    onDownloadUpdate = onDownloadUpdate
                )
            }

            item {
                Text(
                    text = "Riwayat Perjalanan Penumpang",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (trips.isEmpty()) {
                item {
                    Surface(
                        color = AsphaltCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Belum ada riwayat perjalanan",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Buka tab Kemudi, terima order masuk, dan antarkan penumpang untuk mulai menghasilkan Rupiah.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(trips, key = { it.id.ifBlank { "${it.passengerName}_${it.totalFare}_${it.distanceMeters}" } }) { trip ->
                    TripHistoryCard(trip = trip)
                }
            }
        }
    }
}

@Composable
private fun CareerMetricCard(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AsphaltCard,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = tint, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TripHistoryCard(trip: TripRecord) {
    val weatherLabel = WeatherType.fromRaw(trip.weatherAtTrip).labelId
    val timeLabel = TimePhase.entries.firstOrNull { it.name == trip.timePhase }?.labelId ?: "Siang"
    val carName = VehicleSpec.fromKey(trip.vehicleKey).displayName

    Surface(
        color = AsphaltCard,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.LocalTaxi, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Text(trip.passengerName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Text(
                    text = "+${formatRupiah(trip.totalFare)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "${trip.pickupName} → ${trip.dropoffName}",
                style = MaterialTheme.typography.bodyMedium,
                color = CyanBright
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$carName • ${formatDistance(trip.distanceMeters.toInt())} • $weatherLabel • $timeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = AmberBeacon, modifier = Modifier.size(14.dp))
                    Text(
                        text = String.format("%.1f", trip.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberBeacon
                    )
                }
            }

            if (trip.weatherBonus > 0 || trip.tipAmount > 0) {
                Surface(
                    color = AsphaltElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Dasar: ${formatRupiah(trip.baseFare)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Cuaca/Malam: +${formatRupiah(trip.weatherBonus)}", fontSize = 11.sp, color = AmberBeacon)
                        Text("Tips: +${formatRupiah(trip.tipAmount)}", fontSize = 11.sp, color = EmeraldBright)
                    }
                }
            }
        }
    }
}
