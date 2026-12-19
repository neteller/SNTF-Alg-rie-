package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ota.OtaConfig
import com.example.data.ota.OtaErrorCode
import com.example.data.ota.OtaStatus
import com.example.data.ota.OtaUiState
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtaSettingsSheet(
    otaState: OtaUiState,
    effectiveDateLabel: String,
    isArabic: Boolean,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onRollback: () -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onSaveManifestUrl: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    var urlDraft by remember(otaState.manifestUrl) { mutableStateOf(otaState.manifestUrl) }
    var urlExpanded by remember { mutableStateOf(otaState.status == OtaStatus.NOT_CONFIGURED) }

    LaunchedEffect(otaState.manifestUrl) {
        urlDraft = otaState.manifestUrl
    }

    val isBusy = otaState.status == OtaStatus.CHECKING ||
        otaState.status == OtaStatus.DOWNLOADING ||
        otaState.status == OtaStatus.VERIFYING ||
        otaState.status == OtaStatus.INSTALLING

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.otaSectionTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.actionClose
                    )
                }
            }

            // Version overview card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VersionRow(
                        label = strings.otaApkVersionLabel,
                        value = "v${otaState.appVersionName} (${otaState.appVersionCode})"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.otaDataVersionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "v${otaState.currentDataVersion} • $effectiveDateLabel",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (otaState.isUsingOtaData) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Text(
                                text = if (otaState.isUsingOtaData) strings.otaSourceGitHub else strings.otaSourceBuiltIn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (otaState.isUsingOtaData) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    val latestLabel = otaState.latestVersion?.let { "v$it" } ?: when (otaState.status) {
                        OtaStatus.UP_TO_DATE -> "v${otaState.currentDataVersion}"
                        else -> strings.otaNotCheckedYet
                    }
                    VersionRow(label = strings.otaLatestVersionLabel, value = latestLabel)
                    if (otaState.lastCheckEpochMs > 0L) {
                        val locale = if (isArabic) Locale.forLanguageTag("ar") else Locale.FRENCH
                        val formattedTime = remember(otaState.lastCheckEpochMs, isArabic) {
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                                .format(Date(otaState.lastCheckEpochMs))
                        }
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Dynamic status / notification / progress banner
            OtaStatusBanner(
                otaState = otaState,
                isArabic = isArabic,
                strings = strings
            )

            // Primary OTA actions
            if (otaState.status == OtaStatus.UPDATE_AVAILABLE) {
                Button(
                    onClick = onDownloadAndInstall,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ota_download_install_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.otaActionDownloadInstall)
                }
            }

            FilledTonalButton(
                onClick = onCheckUpdates,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ota_check_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (otaState.status == OtaStatus.CHECKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.otaActionCheck)
            }

            if (otaState.hasBackup) {
                OutlinedButton(
                    onClick = onRollback,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ota_rollback_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.otaActionRollback)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Auto-check toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = strings.otaAutoCheckTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.otaAutoCheckSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = otaState.autoCheckEnabled,
                    onCheckedChange = onToggleAutoCheck,
                    modifier = Modifier.testTag("ota_auto_check_switch")
                )
            }

            // Expandable GitHub source URL configuration
            TextButton(
                onClick = { urlExpanded = !urlExpanded },
                modifier = Modifier.testTag("ota_toggle_url_editor")
            ) {
                Text(strings.otaRepoUrlLabel)
            }
            AnimatedVisibility(visible = urlExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text(strings.otaRepoUrlLabel) },
                        supportingText = { Text(strings.otaRepoUrlHelper) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ota_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                urlDraft = OtaConfig.DEFAULT_MANIFEST_URL
                                onSaveManifestUrl(OtaConfig.DEFAULT_MANIFEST_URL)
                            }
                        ) {
                            Text(strings.otaActionResetUrl)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSaveManifestUrl(urlDraft) },
                            modifier = Modifier.testTag("ota_save_url_button")
                        ) {
                            Text(strings.otaActionSaveUrl)
                        }
                    }
                }
            }

            // Security & native Android limitation info card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.otaSecurityNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp).padding(top = 1.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.otaNativeLimitationTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.otaNativeLimitationBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun OtaStatusBanner(
    otaState: OtaUiState,
    isArabic: Boolean,
    strings: AppStrings
) {
    when (otaState.status) {
        OtaStatus.IDLE -> Unit
        OtaStatus.NOT_CONFIGURED -> StatusSurface(
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = MaterialTheme.colorScheme.onSurface,
            icon = Icons.Rounded.Info,
            title = strings.otaStatusNotConfigured
        )
        OtaStatus.CHECKING -> StatusSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.Refresh,
            title = strings.otaStatusChecking
        )
        OtaStatus.UP_TO_DATE -> StatusSurface(
            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.CheckCircle,
            title = strings.otaStatusUpToDate
        )
        OtaStatus.UPDATE_AVAILABLE -> {
            val manifest = otaState.latestManifest
            val notes = if (isArabic) {
                manifest?.releaseNotesAr?.ifBlank { manifest.releaseNotesFr }
            } else {
                manifest?.releaseNotesFr?.ifBlank { manifest.releaseNotesAr }
            }.orEmpty()
            val skipped = (manifest?.files?.size ?: 0) - otaState.filesToDownloadCount
            val sizeKb = formatBytes(otaState.bytesToDownload, isArabic)
            StatusSurface(
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = Icons.Rounded.SystemUpdate,
                title = "${strings.otaStatusUpdateAvailable} v${manifest?.dataVersion ?: ""}",
                body = buildString {
                    append(strings.otaDeltaSummary(otaState.filesToDownloadCount, skipped.coerceAtLeast(0)))
                    append(" • ")
                    append(sizeKb)
                    if (notes.isNotBlank()) {
                        append("\n")
                        append(notes)
                    }
                }
            )
        }
        OtaStatus.DOWNLOADING, OtaStatus.VERIFYING, OtaStatus.INSTALLING -> {
            val title = when (otaState.status) {
                OtaStatus.DOWNLOADING -> strings.otaStatusDownloading
                OtaStatus.VERIFYING -> strings.otaStatusVerifying
                else -> strings.otaStatusInstalling
            }
            val progress = otaState.progress
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ota_progress_card"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (otaState.status == OtaStatus.DOWNLOADING) {
                        LinearProgressIndicator(
                            progress = { progress.fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = progress.currentFile.ifBlank { "${progress.completedFiles}/${progress.totalFiles}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${formatBytes(progress.downloadedBytes, isArabic)} / ${formatBytes(progress.totalBytes, isArabic)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
        OtaStatus.UPDATED -> StatusSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.CheckCircle,
            title = strings.otaStatusUpdated
        )
        OtaStatus.ROLLED_BACK -> StatusSurface(
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            icon = Icons.Rounded.Restore,
            title = strings.otaStatusRolledBack
        )
        OtaStatus.ERROR -> {
            val msg = when (otaState.errorCode) {
                OtaErrorCode.OFFLINE -> strings.otaErrorOffline
                OtaErrorCode.INVALID_URL -> strings.otaErrorInvalidUrl
                OtaErrorCode.NETWORK_ERROR -> strings.otaErrorNetwork
                OtaErrorCode.HTTP_ERROR -> strings.otaErrorHttp
                OtaErrorCode.INVALID_MANIFEST -> strings.otaErrorManifest
                OtaErrorCode.INCOMPATIBLE_APP_VERSION -> strings.otaErrorIncompatible
                OtaErrorCode.SIGNATURE_INVALID -> strings.otaErrorSignature
                OtaErrorCode.INTEGRITY_FAILED -> strings.otaErrorIntegrity
                OtaErrorCode.VALIDATION_FAILED -> strings.otaErrorValidation
                OtaErrorCode.STORAGE_ERROR -> strings.otaErrorStorage
                OtaErrorCode.NOT_CONFIGURED -> strings.otaStatusNotConfigured
                OtaErrorCode.NONE -> strings.otaErrorNetwork
            }
            StatusSurface(
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                icon = Icons.Rounded.ErrorOutline,
                title = msg,
                body = otaState.errorDetail?.takeIf { it.isNotBlank() }
            )
        }
    }
}

@Composable
private fun StatusSurface(
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ota_status_banner"),
        shape = RoundedCornerShape(20.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp).padding(top = 1.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = content
                )
                if (!body.isNullOrBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long, isArabic: Boolean): String {
    if (bytes < 1024L) return if (isArabic) "$bytes بايت" else "$bytes o"
    val kb = bytes / 1024.0
    if (kb < 1024.0) {
        return if (isArabic) String.format(Locale.ROOT, "%.1f ك.ب", kb)
        else String.format(Locale.ROOT, "%.1f Ko", kb)
    }
    val mb = kb / 1024.0
    return if (isArabic) String.format(Locale.ROOT, "%.2f م.ب", mb)
    else String.format(Locale.ROOT, "%.2f Mo", mb)
}
