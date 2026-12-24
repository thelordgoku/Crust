package com.example.core

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.example.service.CrustAccessibilityService

class CrustPermissionManager(private val context: Context) {

    fun snapshot(screenCaptureAuthorized: Boolean = false): PermissionSnapshot {
        return PermissionSnapshot(
            overlayGranted = hasOverlayPermission(),
            accessibilityEnabled = isAccessibilityServiceEnabled(),
            microphoneGranted = hasMicrophonePermission(),
            notificationsGranted = hasNotificationPermission(),
            isDefaultAssistant = isDefaultAssistant(),
            screenCaptureAuthorized = screenCaptureAuthorized
        )
    }

    fun isDefaultAssistant(): Boolean {
        return runCatching {
            val assistSetting = Settings.Secure.getString(context.contentResolver, "assistant").orEmpty()
            val voiceSetting = Settings.Secure.getString(context.contentResolver, "voice_interaction_service").orEmpty()
            assistSetting.contains(context.packageName) || voiceSetting.contains(context.packageName)
        }.getOrDefault(false)
    }

    fun hasOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (CrustAccessibilityService.isConnected.value) return true
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        val expectedPackage = context.packageName
        val expectedClass = CrustAccessibilityService::class.java.name
        return enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo
            serviceInfo != null &&
                serviceInfo.packageName == expectedPackage &&
                (serviceInfo.name == expectedClass || serviceInfo.name.endsWith("CrustAccessibilityService"))
        }
    }

    fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun createOverlaySettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createAppDetailsSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createDefaultAssistantSettingsIntent(): Intent {
        return Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
