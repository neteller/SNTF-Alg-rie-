package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.update.AppUpdateConfig
import com.example.data.update.AppUpdateError
import com.example.data.update.AppUpdateStatus
import com.example.data.update.AppUpdateUiState
import com.example.data.update.AppUpdateValidator
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateSettingsSheet(
    updateState: AppUpdateUiState,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onSaveRepo: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val normalizedSlug = remember(updateState.repoInput) {
        AppUpdateValidator.normalizeRepoSlug(updateState.repoInput)
    }
    val releasesPageUrl = remember(normalizedSlug) {
        normalizedSlug?.let { AppUpdateValidator.buildReleasesPageUrl(it) }
    }
    var repoDraft by remember(updateState.repoInput) { mutableStateOf(updateState.repoInput) }
    var repoExpanded by remember {
        mutableStateOf(updateState.status == AppUpdateStatus.NOT_CONFIGURED)
    }

    LaunchedEffect(updateState.repoInput) {
        repoDraft = updateState.repoInput
    }

    val isBusy = updateState.status == AppUpdateStatus.CHECKING ||
        updateState.status == AppUpdateStatus.DOWNLOADING ||
        updateState.status == AppUpdateStatus.VERIFYING ||
        updateState.status == AppUpdateStatus.INSTALLING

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
            // Sheet Header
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
                            text = strings.updateSectionTitle,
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

            // Language Selector Card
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            AppLanguage.FRENCH to "Français",
                            AppLanguage.ENGLISH to "English",
                            AppLanguage.ARABIC to "العربية"
                        ).forEach { (lang, label) ->
                            val selected = currentLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_language_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Current & Latest Versions Card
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
                    VersionMetaRow(
                        label = strings.updateCurrentVersionLabel,
                        value = "v${updateState.currentVersionName} (build ${updateState.currentVersionCode})"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    val latest = updateState.latestRelease
                    val latestValue = when {
                        latest != null -> buildString {
                            append("v${latest.versionName}")
                            if (latest.versionCode != null) append(" (build ${latest.versionCode})")
                        }
                        updateState.status == AppUpdateStatus.UP_TO_DATE ->
                            "v${updateState.currentVersionName} (build ${updateState.currentVersionCode})"
                        else -> strings.updateNotCheckedYet
                    }
                    VersionMetaRow(
                        label = strings.updateLatestVersionLabel,
                        value = latestValue
                    )
                    if (latest != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        if (latest.publishedAt.isNotBlank()) {
                            VersionMetaRow(
                                label = strings.updatePublishedAtLabel,
                                value = formatIsoDate(latest.publishedAt, currentLanguage)
                            )
                        }
                        VersionMetaRow(
                            label = strings.updateFileSizeLabel,
                            value = formatBytes(latest.apkSizeBytes, currentLanguage)
                        )
                        if (latest.expectedSha256.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.updateSha256Label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${latest.expectedSha256.take(16)}…",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Status / Notification / Progress Banner
            UpdateStatusBanner(
                updateState = updateState,
                language = currentLanguage,
                strings = strings
            )

            // Release Notes Card when a newer release exists
            val latestRelease = updateState.latestRelease
            if (latestRelease != null &&
                latestRelease.releaseNotes.isNotBlank() &&
                (updateState.status == AppUpdateStatus.UPDATE_AVAILABLE ||
                    updateState.status == AppUpdateStatus.READY_TO_INSTALL ||
                    updateState.status == AppUpdateStatus.PERMISSION_REQUIRED ||
                    updateState.status == AppUpdateStatus.DOWNLOADING ||
                    updateState.status == AppUpdateStatus.VERIFYING)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.updateNotesTitle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = latestRelease.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Primary Action Buttons
            when (updateState.status) {
                AppUpdateStatus.UPDATE_AVAILABLE -> {
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("update_download_install_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.updateActionDownloadInstall)
                    }
                }
                AppUpdateStatus.READY_TO_INSTALL -> {
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("update_install_now_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.updateActionInstallNow)
                    }
                }
                AppUpdateStatus.PERMISSION_REQUIRED -> {
                    Button(
                        onClick = onGrantInstallPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("update_grant_permission_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.updateActionGrantPermission)
                    }
                }
                else -> Unit
            }

            FilledTonalButton(
                onClick = onCheckUpdates,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("update_check_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (updateState.status == AppUpdateStatus.CHECKING) {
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
                Text(strings.updateActionCheck)
            }

            if (releasesPageUrl != null && AppUpdateValidator.isSafeGitHubUrl(releasesPageUrl)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(releasesPageUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_github_releases_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.updateActionOpenReleases)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Auto-Check Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = strings.updateAutoCheckTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.updateAutoCheckSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = updateState.autoCheckEnabled,
                    onCheckedChange = onToggleAutoCheck,
                    modifier = Modifier.testTag("update_auto_check_switch")
                )
            }

            // GitHub Repository Configuration
            TextButton(
                onClick = { repoExpanded = !repoExpanded },
                modifier = Modifier.testTag("update_toggle_repo_editor")
            ) {
                Text(strings.updateRepoInputLabel)
            }
            AnimatedVisibility(visible = repoExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text(strings.updateRepoInputLabel) },
                        supportingText = { Text(strings.updateRepoInputHelper) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_repo_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                repoDraft = AppUpdateConfig.DEFAULT_GITHUB_REPO
                                onSaveRepo(AppUpdateConfig.DEFAULT_GITHUB_REPO)
                            }
                        ) {
                            Text(strings.updateActionResetRepo)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSaveRepo(repoDraft) },
                            modifier = Modifier.testTag("update_save_repo_button")
                        ) {
                            Text(strings.updateActionSaveRepo)
                        }
                    }
                }
            }

            // Native Android Constraints & Signing Transparency Note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.updateRequirementsTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.updateRequirementsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionMetaRow(label: String, value: String) {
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
private fun UpdateStatusBanner(
    updateState: AppUpdateUiState,
    language: AppLanguage,
    strings: AppStrings
) {
    when (updateState.status) {
        AppUpdateStatus.IDLE -> Unit
        AppUpdateStatus.NOT_CONFIGURED -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = MaterialTheme.colorScheme.onSurface,
            icon = Icons.Rounded.Info,
            title = strings.updateStatusNotConfigured
        )
        AppUpdateStatus.CHECKING -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.Refresh,
            title = strings.updateStatusChecking
        )
        AppUpdateStatus.UP_TO_DATE -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.CheckCircle,
            title = strings.updateStatusUpToDate
        )
        AppUpdateStatus.UPDATE_AVAILABLE -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.SystemUpdate,
            title = "${strings.updateStatusAvailable} v${updateState.latestRelease?.versionName ?: ""}"
        )
        AppUpdateStatus.DOWNLOADING -> {
            val progress = updateState.progress
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_progress_card"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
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
                        Text(
                            text = strings.updateStatusDownloading,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${progress.percent}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = updateState.latestRelease?.apkAssetName ?: "APK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${formatBytes(progress.downloadedBytes, language)} / ${formatBytes(progress.totalBytes, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
        AppUpdateStatus.VERIFYING, AppUpdateStatus.INSTALLING -> {
            val label = if (updateState.status == AppUpdateStatus.VERIFYING) {
                strings.updateStatusVerifying
            } else {
                strings.updateStatusInstalling
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_progress_card"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
        AppUpdateStatus.PERMISSION_REQUIRED -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            icon = Icons.Rounded.Security,
            title = strings.updateStatusPermissionRequired
        )
        AppUpdateStatus.READY_TO_INSTALL -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.InstallMobile,
            title = strings.updateStatusReadyToInstall
        )
        AppUpdateStatus.UPDATED -> StatusBannerSurface(
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = Icons.Rounded.CheckCircle,
            title = strings.updateStatusUpdated,
            body = updateState.justUpdatedVersionName?.let { "v$it" }
        )
        AppUpdateStatus.ERROR -> {
            val msg = when (updateState.error) {
                AppUpdateError.OFFLINE -> strings.updateErrorOffline
                AppUpdateError.INVALID_REPO -> strings.updateErrorInvalidRepo
                AppUpdateError.HTTP_ERROR -> strings.updateErrorHttp
                AppUpdateError.RATE_LIMITED -> strings.updateErrorRateLimited
                AppUpdateError.REPO_NOT_FOUND -> strings.updateErrorRepoNotFound
                AppUpdateError.NO_RELEASES_PUBLISHED -> strings.updateErrorNoReleasesPublished
                AppUpdateError.NO_APK_IN_RELEASE -> strings.updateErrorNoApkAsset
                AppUpdateError.NO_RELEASE_OR_APK -> strings.updateErrorNoRelease
                AppUpdateError.MISSING_SHA256 -> strings.updateErrorMissingSha256
                AppUpdateError.NETWORK_ERROR -> strings.updateErrorNetwork
                AppUpdateError.INTEGRITY_FAILED -> strings.updateErrorIntegrity
                AppUpdateError.INCOMPATIBLE_PACKAGE -> strings.updateErrorPackage
                AppUpdateError.INCOMPATIBLE_VERSION -> strings.updateErrorVersion
                AppUpdateError.INCOMPATIBLE_SDK -> strings.updateErrorSdk
                AppUpdateError.SIGNATURE_MISMATCH -> strings.updateErrorSignature
                AppUpdateError.PERMISSION_DENIED -> strings.updateErrorPermissionDenied
                AppUpdateError.INSTALL_CANCELLED -> strings.updateErrorCancelled
                AppUpdateError.INSTALL_FAILED -> strings.updateErrorInstallFailed
                AppUpdateError.STORAGE_ERROR -> strings.updateErrorStorage
                AppUpdateError.NOT_CONFIGURED -> strings.updateStatusNotConfigured
                AppUpdateError.NONE -> strings.updateErrorHttp
            }
            StatusBannerSurface(
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                icon = Icons.Rounded.ErrorOutline,
                title = msg,
                body = updateState.errorDetail?.takeIf { it.isNotBlank() }
            )
        }
    }
}

@Composable
private fun StatusBannerSurface(
    container: Color,
    content: Color,
    icon: ImageVector,
    title: String,
    body: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_status_banner"),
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

private fun formatBytes(bytes: Long, language: AppLanguage): String {
    if (bytes < 1024L) {
        return when (language) {
            AppLanguage.ARABIC -> "$bytes بايت"
            AppLanguage.ENGLISH -> "$bytes bytes"
            AppLanguage.FRENCH -> "$bytes o"
        }
    }
    val kb = bytes / 1024.0
    if (kb < 1024.0) {
        return when (language) {
            AppLanguage.ARABIC -> String.format(Locale.ROOT, "%.1f ك.ب", kb)
            AppLanguage.ENGLISH -> String.format(Locale.ROOT, "%.1f KB", kb)
            AppLanguage.FRENCH -> String.format(Locale.ROOT, "%.1f Ko", kb)
        }
    }
    val mb = kb / 1024.0
    return when (language) {
        AppLanguage.ARABIC -> String.format(Locale.ROOT, "%.2f م.ب", mb)
        AppLanguage.ENGLISH -> String.format(Locale.ROOT, "%.2f MB", mb)
        AppLanguage.FRENCH -> String.format(Locale.ROOT, "%.2f Mo", mb)
    }
}

private fun formatIsoDate(isoDate: String, language: AppLanguage): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date: Date = parser.parse(isoDate) ?: return isoDate
        val locale = when (language) {
            AppLanguage.ARABIC -> Locale.forLanguageTag("ar")
            AppLanguage.ENGLISH -> Locale.ENGLISH
            AppLanguage.FRENCH -> Locale.FRENCH
        }
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(date)
    }.getOrDefault(isoDate)
}
