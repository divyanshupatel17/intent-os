package com.divyanshupatel.intentos.core.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.divyanshupatel.intentos.core.execution.IntentOSAccessibilityService

/**
 * Checks and helps request all necessary permissions:
 * - Accessibility Service
 * - Overlay (SYSTEM_ALERT_WINDOW)
 * - Audio (RECORD_AUDIO) — handled separately in HomeScreen
 */
object PermissionManager {

    private const val TAG = "PermissionMgr"

    /** Check if Accessibility Service is enabled. */
    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices =
                am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
        val isEnabled =
                enabledServices.any {
                    it.resolveInfo.serviceInfo.name == IntentOSAccessibilityService::class.java.name
                }
        AppLogger.d(TAG, "Accessibility enabled: $isEnabled")
        return isEnabled
    }

    /** Check if overlay permission is granted. */
    fun hasOverlayPermission(context: Context): Boolean {
        val has = Settings.canDrawOverlays(context)
        AppLogger.d(TAG, "Overlay permission: $has")
        return has
    }

    /** Open Accessibility settings so user can enable IntentOS. */
    fun openAccessibilitySettings(context: Context) {
        AppLogger.i(TAG, "Opening Accessibility settings")
        val intent =
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
        context.startActivity(intent)
    }

    /** Open overlay permission settings. */
    fun openOverlaySettings(context: Context) {
        AppLogger.i(TAG, "Opening overlay settings")
        val intent =
                Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                        )
                        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
    }

    data class PermissionStatus(val accessibility: Boolean, val overlay: Boolean) {
        val allGranted: Boolean
            get() = accessibility && overlay
    }

    /** Get all permission statuses at once. */
    fun checkAll(context: Context): PermissionStatus {
        return PermissionStatus(
                accessibility = isAccessibilityEnabled(context),
                overlay = hasOverlayPermission(context)
        )
    }
}
