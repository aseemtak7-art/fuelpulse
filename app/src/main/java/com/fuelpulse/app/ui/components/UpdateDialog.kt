package com.fuelpulse.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fuelpulse.app.ui.theme.AsphaltBg
import com.fuelpulse.app.ui.theme.AsphaltCard
import com.fuelpulse.app.ui.theme.AsphaltCardHigh
import com.fuelpulse.app.ui.theme.FuelAmber
import com.fuelpulse.app.ui.theme.ReserveRed
import com.fuelpulse.app.ui.theme.SafeEmerald
import com.fuelpulse.app.ui.theme.TextMuted
import com.fuelpulse.app.ui.theme.TextPrimary
import com.fuelpulse.app.ui.theme.TextSecondary
import com.fuelpulse.app.update.AppUpdateInfo
import com.fuelpulse.app.update.UpdateHelper
import com.fuelpulse.app.update.UpdateUiState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun InAppUpdateDialog(
    state: UpdateUiState,
    currentVersion: String,
    canInstallPackages: Boolean,
    hinglish: Boolean,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        is UpdateUiState.Available -> {
            val info = state.info
            val cleanedNotes = UpdateHelper.cleanNotesForDisplay(info.releaseNotes)
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = AsphaltCardHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = FuelAmber,
                        modifier = Modifier.size(30.dp)
                    )
                },
                title = {
                    Text(
                        text = if (hinglish) "Naya Update Aaya Hai!" else "New Update Available",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AsphaltCard)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "v$currentVersion → v${info.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FuelAmber,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hinglish) "Aapka saara fuel data safe rahega" else "All your logs & vehicles stay safe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            info.fileSizeBytes?.let { bytes ->
                                Text(
                                    text = UpdateHelper.formatBytes(bytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        if (cleanedNotes.isNotEmpty()) {
                            Text(
                                text = cleanedNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onStartDownload(info) },
                        colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                    ) {
                        Text(if (hinglish) "Update Now" else "Download & Update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(if (hinglish) "Baad me" else "Later", color = TextSecondary)
                    }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            val pctText = state.progress?.let { "${(it * 100f).roundToInt()}%" } ?: "..."
            val sizeLine = if (state.totalBytes > 0L) {
                "${UpdateHelper.formatBytes(state.downloadedBytes)} / ${UpdateHelper.formatBytes(state.totalBytes)} · $pctText"
            } else {
                "${UpdateHelper.formatBytes(state.downloadedBytes)} downloaded"
            }
            AlertDialog(
                onDismissRequest = { /* Keep open while downloading */ },
                containerColor = AsphaltCardHigh,
                title = {
                    Text(
                        text = if (hinglish) "Update Download Ho Raha Hai..." else "Downloading Update...",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "FuelPulse v${state.info.versionName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = FuelAmber
                        )
                        if (state.progress != null) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                color = FuelAmber,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        } else {
                            LinearProgressIndicator(
                                color = FuelAmber,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                        Text(
                            text = sizeLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onCancelDownload) {
                        Text(if (hinglish) "Cancel" else "Cancel", color = ReserveRed)
                    }
                }
            )
        }

        is UpdateUiState.Verifying -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = AsphaltCardHigh,
                title = {
                    Text(
                        text = if (hinglish) "APK Verify Ho Raha Hai..." else "Verifying Update...",
                        color = TextPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            color = SafeEmerald,
                            trackColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Text(
                            text = if (hinglish) "Security check chal raha hai, bas ek second..." else "Checking APK integrity before install...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = AsphaltCardHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SafeEmerald,
                        modifier = Modifier.size(30.dp)
                    )
                },
                title = {
                    Text(
                        text = if (hinglish) "Update Install Ke Liye Ready!" else "Ready to Install",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (hinglish) {
                                "FuelPulse v${state.info.versionName} download ho chuka hai."
                            } else {
                                "FuelPulse v${state.info.versionName} has been downloaded and verified."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (!canInstallPackages) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hinglish) {
                                    "First time update ke liye Settings me 'Allow from this source' ON karna hoga, phir wapas aakar Install dabao."
                                } else {
                                    "For first-time in-app updates, enable 'Allow from this source' in Settings, then return and tap Install."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = FuelAmber
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (canInstallPackages) {
                                onInstallApk(state.apkFile)
                            } else {
                                onOpenInstallPermission()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SafeEmerald, contentColor = AsphaltBg)
                    ) {
                        Text(
                            if (canInstallPackages) {
                                if (hinglish) "Install Now" else "Install Update"
                            } else {
                                if (hinglish) "Allow & Continue" else "Open Settings"
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(if (hinglish) "Baad me" else "Later", color = TextSecondary)
                    }
                }
            )
        }

        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = AsphaltCardHigh,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ReserveRed,
                        modifier = Modifier.size(30.dp)
                    )
                },
                title = {
                    Text(
                        text = if (hinglish) "Update Error" else "Update Failed",
                        color = TextPrimary
                    )
                },
                text = {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val retryInfo = state.recoverableInfo
                            if (retryInfo != null) onStartDownload(retryInfo) else onRetryCheck()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FuelAmber, contentColor = AsphaltBg)
                    ) {
                        Text(if (hinglish) "Dobara Try" else "Retry")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(if (hinglish) "Close" else "Close", color = TextSecondary)
                    }
                }
            )
        }

        UpdateUiState.Idle, UpdateUiState.Checking, is UpdateUiState.UpToDate -> Unit
    }
}
