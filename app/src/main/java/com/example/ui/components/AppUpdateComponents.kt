package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.theme.AmberBeacon
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.AsphaltVoid
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateManager
import com.example.update.UpdateCheckState

@Composable
fun UpdateAvailableBanner(
    visible: Boolean,
    release: AppReleaseInfo?,
    onOpenDetails: () -> Unit,
    onDownloadClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && release != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        if (release != null) {
            Surface(
                color = AsphaltElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberBeacon.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .testTag("update_available_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AmberBeacon.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = "Pembaruan tersedia",
                            tint = AmberBeacon,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Update Tersedia • ${release.tagName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberBeacon,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Versi terpasang v${BuildConfig.VERSION_NAME}. Ketuk Unduh untuk versi terbaru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onOpenDetails,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberBeacon,
                            contentColor = AsphaltVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("update_banner_open_button")
                    ) {
                        Text("Detail", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Tutup notifikasi update",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    onDownloadClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sizeText = AppUpdateManager.formatSizeMb(release.apkSizeBytes)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AsphaltSurface,
        titleContentColor = Color.White,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Pembaruan NusaTaksi ${release.tagName}",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = AsphaltCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Versi terbaru: ${release.tagName}" +
                                if (sizeText.isNotBlank()) " • $sizeText" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldBright,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (release.publishedDate.isNotBlank()) {
                            Text(
                                text = "Dirilis: ${release.publishedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanBright
                            )
                        }
                    }
                }

                Text(
                    text = "Catatan Rilis:",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Text(
                    text = release.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = AsphaltVoid
                ),
                modifier = Modifier.testTag("dialog_download_update_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unduh APK Baru", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Nanti", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AppInfoAndUpdateCard(
    updateState: UpdateCheckState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val apkSha1 = remember(context) { AppUpdateManager.getApkSigningSha1(context) }
    val isSha1Match = apkSha1.equals(AppUpdateManager.EXPECTED_FIREBASE_SHA1, ignoreCase = true)
    var copiedSha1 by remember { mutableStateOf(false) }

    Surface(
        color = AsphaltCard,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = CyanBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Informasi & Pembaruan Aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (updateState) {
                is UpdateCheckState.Idle -> {
                    Text(
                        text = "Tekan Cek Pembaruan untuk memeriksa rilis APK terbaru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is UpdateCheckState.Checking -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Memeriksa versi terbaru di GitHub Releases...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanBright
                        )
                    }
                }
                is UpdateCheckState.UpToDate -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Aplikasi sudah versi terbaru (v${updateState.latestVersion}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBright
                        )
                    }
                }
                is UpdateCheckState.UpdateAvailable -> {
                    Surface(
                        color = AmberBeacon.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Tersedia Versi Baru: ${updateState.release.tagName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberBeacon,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = updateState.release.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(
                                onClick = { onDownloadUpdate(updateState.release) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberBeacon,
                                    contentColor = AsphaltVoid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_download_update_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unduh Pembaruan (${updateState.release.tagName})", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is UpdateCheckState.Error -> {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert
                    )
                }
            }

            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = updateState !is UpdateCheckState.Checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("check_update_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cek Pembaruan")
            }

            // Certificate diagnostic section
            Surface(
                color = AsphaltElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSha1Match) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isSha1Match) EmeraldBright else AmberBeacon,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSha1Match) {
                                "Sertifikat APK cocok dengan Firebase"
                            } else {
                                "SHA-1 APK berbeda dengan sertifikat Firebase"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSha1Match) EmeraldBright else AmberBeacon,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = apkSha1,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(apkSha1))
                            copiedSha1 = true
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiedSha1) "SHA-1 Disalin" else "Salin SHA-1")
                    }
                }
            }
        }
    }
}
