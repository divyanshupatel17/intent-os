package com.divyanshupatel.intentos.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.divyanshupatel.intentos.ui.theme.*

/**
 * Full-screen permission onboarding shown on first launch. Guides the user through granting all 3
 * required permissions with clear reasons and step-by-step instructions.
 */
@Composable
fun PermissionSetupScreen(
        hasAudioPermission: Boolean,
        hasAccessibilityPermission: Boolean,
        hasOverlayPermission: Boolean,
        onRequestAudio: () -> Unit,
        onRequestAccessibility: () -> Unit,
        onRequestOverlay: () -> Unit,
        onContinue: () -> Unit
) {
    val allGranted = hasAudioPermission && hasAccessibilityPermission && hasOverlayPermission

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Column(
                modifier =
                        Modifier.fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 28.dp)
                                .padding(top = 60.dp, bottom = 32.dp)
        ) {
            // Header
            Text(
                    text = "Setup IntentOS",
                    style =
                            TextStyle(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                            )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                    text =
                            "IntentOS needs a few permissions to automate your phone. Each one is essential for the app to work.",
                    style = TextStyle(fontSize = 15.sp, color = TextSecondary, lineHeight = 22.sp)
            )

            Spacer(modifier = Modifier.height(36.dp))

            // ── Permission 1: Microphone ──
            PermissionCard(
                    icon = Icons.Default.Mic,
                    title = "Microphone",
                    reason = "Lets you give voice commands — tap the mic and speak naturally.",
                    isGranted = hasAudioPermission,
                    buttonText = "Allow Microphone",
                    instructions = null, // System dialog handles this
                    onClick = onRequestAudio
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Permission 2: Accessibility Service ──
            PermissionCard(
                    icon = Icons.Default.PhoneAndroid,
                    title = "Accessibility Service",
                    reason =
                            "Required to read screen content, tap buttons, type text, and navigate apps on your behalf.",
                    isGranted = hasAccessibilityPermission,
                    buttonText = "Open Accessibility Settings",
                    instructions =
                            listOf(
                                    "Tap \"Open Accessibility Settings\" below",
                                    "Scroll down and find \"Downloaded apps\" or \"Installed services\"",
                                    "Find and tap \"IntentOS\"",
                                    "Toggle the switch ON",
                                    "Tap \"Allow\" on the confirmation dialog",
                                    "Come back to this app"
                            ),
                    onClick = onRequestAccessibility
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Permission 3: Display Overlay ──
            PermissionCard(
                    icon = Icons.Default.Visibility,
                    title = "Display Over Other Apps",
                    reason =
                            "Allows IntentOS to show execution progress while controlling other apps.",
                    isGranted = hasOverlayPermission,
                    buttonText = "Open Overlay Settings",
                    instructions =
                            listOf(
                                    "Tap \"Open Overlay Settings\" below",
                                    "Find \"IntentOS\" in the list",
                                    "Toggle \"Allow display over other apps\" ON",
                                    "Come back to this app"
                            ),
                    onClick = onRequestOverlay
            )

            Spacer(modifier = Modifier.weight(1f))

            // ── Continue Button ──
            if (allGranted) {
                Text(
                        text = "All set! Let's go →",
                        style =
                                TextStyle(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DarkBackground,
                                        textAlign = TextAlign.Center
                                ),
                        modifier =
                                Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PurpleAccent)
                                        .clickable(
                                                interactionSource =
                                                        remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = onContinue
                                        )
                                        .padding(vertical = 16.dp)
                )
            } else {
                Text(
                        text = "Grant all permissions to continue",
                        style =
                                TextStyle(
                                        fontSize = 14.sp,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center
                                ),
                        modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionCard(
        icon: ImageVector,
        title: String,
        reason: String,
        isGranted: Boolean,
        buttonText: String,
        instructions: List<String>?,
        onClick: () -> Unit
) {
    val borderColor by
            animateColorAsState(
                    targetValue =
                            if (isGranted) GreenSuccess.copy(alpha = 0.5f) else DarkSurfaceVariant,
                    label = "border"
            )

    Column(
            modifier =
                    Modifier.fillMaxWidth()
                            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                            .background(DarkSurface, RoundedCornerShape(16.dp))
                            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Icon
            Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                            Modifier.size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                            if (isGranted) GreenSuccess.copy(alpha = 0.15f)
                                            else PurpleSubtle.copy(alpha = 0.5f)
                                    )
            ) {
                if (isGranted) {
                    Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Granted",
                            tint = GreenSuccess,
                            modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = PurpleAccent,
                            modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                        text = title,
                        style =
                                TextStyle(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                )
                )
                Text(
                        text = if (isGranted) "Granted ✓" else "Required",
                        style =
                                TextStyle(
                                        fontSize = 12.sp,
                                        color =
                                                if (isGranted) GreenSuccess
                                                else RedStop.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Medium
                                )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Reason
        Text(
                text = reason,
                style = TextStyle(fontSize = 13.sp, color = TextSecondary, lineHeight = 19.sp)
        )

        // Step-by-step instructions (for non-system-dialog permissions)
        if (!isGranted && instructions != null) {
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                    text = "How to enable:",
                    style =
                            TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PurpleGlow,
                                    letterSpacing = 0.5.sp
                            )
            )

            Spacer(modifier = Modifier.height(6.dp))

            instructions.forEachIndexed { index, step ->
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(
                            text = "${index + 1}.",
                            style =
                                    TextStyle(
                                            fontSize = 12.sp,
                                            color = PurpleAccent,
                                            fontWeight = FontWeight.Medium
                                    ),
                            modifier = Modifier.width(20.dp)
                    )
                    Text(
                            text = step,
                            style =
                                    TextStyle(
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            lineHeight = 17.sp
                                    )
                    )
                }
            }
        }

        // Action button (only if not granted)
        if (!isGranted) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier =
                            Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PurpleAccent.copy(alpha = 0.15f))
                                    .clickable(
                                            interactionSource =
                                                    remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onClick
                                    )
                                    .padding(vertical = 12.dp)
            ) {
                Text(
                        text = buttonText,
                        style =
                                TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PurpleAccent
                                )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = PurpleAccent,
                        modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
