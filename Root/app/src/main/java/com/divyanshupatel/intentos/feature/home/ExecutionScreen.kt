package com.divyanshupatel.intentos.feature.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.divyanshupatel.intentos.core.planner.PlanStep
import com.divyanshupatel.intentos.ui.theme.*

enum class StepStatus {
    PENDING,
    EXECUTING,
    DONE,
    FAILED
}

@Composable
fun ExecutionScreen(
        steps: List<PlanStep>,
        currentStepIndex: Int,
        stepStatuses: List<StepStatus>,
        summary: String,
        onEmergencyStop: () -> Unit
) {
    // Pulsing dot for current step
    val infiniteTransition = rememberInfiniteTransition(label = "exec")
    val pulseAlpha by
            infiniteTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec =
                            infiniteRepeatable(
                                    animation = tween(600, easing = EaseInOut),
                                    repeatMode = RepeatMode.Reverse
                            ),
                    label = "pulse"
            )

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(top = 80.dp)) {
            // Title
            Text(
                    text = "Executing...",
                    style =
                            TextStyle(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                            )
            )

            if (summary.isNotEmpty()) {
                Text(
                        text = summary,
                        style = TextStyle(fontSize = 14.sp, color = TextMuted),
                        modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Steps with status indicators
            steps.forEachIndexed { index, step ->
                val status = stepStatuses.getOrElse(index) { StepStatus.PENDING }
                val isCurrent = index == currentStepIndex

                Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                                Modifier.fillMaxWidth()
                                        .alpha(
                                                when (status) {
                                                    StepStatus.PENDING -> 0.4f
                                                    StepStatus.EXECUTING -> 1f
                                                    StepStatus.DONE -> 0.7f
                                                    StepStatus.FAILED -> 0.6f
                                                }
                                        )
                ) {
                    // Status indicator
                    Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                    Modifier.size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                    when (status) {
                                                        StepStatus.PENDING -> DarkSurfaceVariant
                                                        StepStatus.EXECUTING ->
                                                                PurpleAccent.copy(
                                                                        alpha = pulseAlpha
                                                                )
                                                        StepStatus.DONE ->
                                                                GreenSuccess.copy(alpha = 0.8f)
                                                        StepStatus.FAILED ->
                                                                RedStop.copy(alpha = 0.8f)
                                                    }
                                            )
                    ) {
                        when (status) {
                            StepStatus.PENDING -> {
                                Text(
                                        text = "${index + 1}",
                                        style =
                                                TextStyle(
                                                        fontSize = 12.sp,
                                                        color = TextMuted,
                                                        fontWeight = FontWeight.Medium
                                                )
                                )
                            }
                            StepStatus.EXECUTING -> {
                                Icon(
                                        imageVector = Icons.Default.HourglassEmpty,
                                        contentDescription = "Executing",
                                        tint = DarkBackground,
                                        modifier = Modifier.size(16.dp)
                                )
                            }
                            StepStatus.DONE -> {
                                Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Done",
                                        tint = DarkBackground,
                                        modifier = Modifier.size(16.dp)
                                )
                            }
                            StepStatus.FAILED -> {
                                Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Failed",
                                        tint = DarkBackground,
                                        modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                                text = step.action,
                                style =
                                        TextStyle(
                                                fontSize = 16.sp,
                                                fontWeight =
                                                        if (isCurrent) FontWeight.SemiBold
                                                        else FontWeight.Normal,
                                                color =
                                                        if (isCurrent) TextPrimary
                                                        else TextSecondary
                                        )
                        )
                        Text(
                                text = step.description,
                                style = TextStyle(fontSize = 12.sp, color = TextMuted)
                        )
                    }
                }

                // Connector line between steps
                if (index < steps.lastIndex) {
                    Box(
                            modifier =
                                    Modifier.padding(start = 15.dp)
                                            .width(2.dp)
                                            .height(20.dp)
                                            .background(
                                                    if (status == StepStatus.DONE)
                                                            GreenSuccess.copy(alpha = 0.4f)
                                                    else DarkSurfaceVariant
                                            )
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Emergency Stop button
            Text(
                    text = "⏹ Emergency Stop",
                    style =
                            TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RedStop,
                                    textAlign = TextAlign.Center
                            ),
                    modifier =
                            Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RedStop.copy(alpha = 0.1f))
                                    .clickable(
                                            interactionSource =
                                                    remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onEmergencyStop
                                    )
                                    .padding(vertical = 16.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
