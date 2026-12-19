package com.example.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.io.File

sealed class InstallSessionStartResult {
    data object NeedsUnknownSourcesPermission : InstallSessionStartResult()
    data class SessionCommitted(val sessionId: Int) : InstallSessionStartResult()
    data class Failed(val error: AppUpdateError, val detail: String) : InstallSessionStartResult()
}

/**
 * Integrates the official Android `PackageInstaller` API (API 21+) to perform
 * in-place APK upgrades while preserving user data, Room database, and settings.
 *
 * NOTE: On standard non-privileged Android devices, `PackageInstaller` always presents
 * the official Android system confirmation dialog (`STATUS_PENDING_USER_ACTION`). Silent
 * background installation without user confirmation is not possible without system/DO privileges.
 */
object ApkInstaller {

    fun canRequestPackageInstalls(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun buildManageUnknownSourcesIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }

    fun startPackageInstallerSession(context: Context, apkFile: File): InstallSessionStartResult {
        if (!canRequestPackageInstalls(context)) {
            return InstallSessionStartResult.NeedsUnknownSourcesPermission
        }
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallSessionStartResult.Failed(
                AppUpdateError.INTEGRITY_FAILED,
                "Verified APK file missing"
            )
        }

        val packageInstaller = context.packageManager.packageInstaller
        var session: PackageInstaller.Session? = null
        var sessionId = -1
        return try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            apkFile.inputStream().use { input ->
                session.openWrite("update.apk", 0L, apkFile.length()).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    session.fsync(output)
                }
            }

            // Explicit package intent is required when combining FLAG_MUTABLE on Android 14+
            val callbackIntent = Intent(AppUpdateConfig.ACTION_APK_INSTALL_RESULT).apply {
                setPackage(context.packageName)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val statusReceiver = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                flags
            )
            session.commit(statusReceiver.intentSender)
            session.close()
            session = null
            InstallSessionStartResult.SessionCommitted(sessionId)
        } catch (se: SecurityException) {
            runCatching { session?.abandon() }
            if (sessionId >= 0) runCatching { packageInstaller.abandonSession(sessionId) }
            InstallSessionStartResult.NeedsUnknownSourcesPermission
        } catch (t: Throwable) {
            runCatching { session?.abandon() }
            if (sessionId >= 0) runCatching { packageInstaller.abandonSession(sessionId) }
            InstallSessionStartResult.Failed(
                AppUpdateError.INSTALL_FAILED,
                t.message ?: "Failed to start Android Package Installer"
            )
        }
    }
}

object AppUpdateNotifier {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                AppUpdateConfig.NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notification_channel_updates_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_updates_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun showUpdateAvailableNotification(
        context: Context,
        release: GitHubReleaseInfo,
        language: com.example.data.model.AppLanguage
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppUpdateConfig.EXTRA_OPEN_UPDATE_SHEET, true)
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, 1001, tapIntent, piFlags)

        val (title, body) = when (language) {
            com.example.data.model.AppLanguage.ARABIC ->
                "تحديث جديد متوفر: v${release.versionName}" to
                    "اضغط لتحميل الإصدار الجديد من GitHub وتثبيته دون فقدان بياناتك."
            com.example.data.model.AppLanguage.ENGLISH ->
                "Update available: v${release.versionName}" to
                    "Tap to download and install the new version from GitHub without losing your data."
            com.example.data.model.AppLanguage.FRENCH ->
                "Mise à jour disponible : v${release.versionName}" to
                    "Appuyez pour télécharger et installer la nouvelle version depuis GitHub."
        }

        val notification = NotificationCompat.Builder(context, AppUpdateConfig.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                AppUpdateConfig.NOTIFICATION_ID,
                notification
            )
        }
    }
}
