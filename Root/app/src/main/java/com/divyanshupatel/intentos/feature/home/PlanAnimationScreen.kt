package com.divyanshupatel.intentos.feature.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.divyanshupatel.intentos.core.planner.PlanStep
import com.divyanshupatel.intentos.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun PlanAnimationScreen(steps: List<PlanStep>, summary: String, onAnimationComplete: () -> Unit) {
    // Track which steps are visible
    var visibleStepCount by remember { mutableIntStateOf(0) }
    var titleVisible by remember { mutableStateOf(false) }

    // Animate steps appearing one by one
    LaunchedEffect(steps) {
        delay(300) // Initial delay
        titleVisible = true
        delay(500) // Wait for title

        steps.forEachIndexed { index, _ ->
            delay(350) // Stagger each step
            visibleStepCount = index + 1
        }

        delay(600) // Brief pause after all steps shown
        onAnimationComplete()
    }

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(top = 80.dp)) {
            // Title: "I will do this"
            AnimatedVisibility(
                    visible = titleVisible,
                    enter =
                            fadeIn(tween(400)) +
                                    slideInVertically(
                                            initialOffsetY = { -20 },
                                            animationSpec = tween(400)
                                    )
            ) {
                Text(
                        text = "I will do this",
                        style =
                                TextStyle(
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                )
                )
            }

            if (summary.isNotEmpty()) {
                AnimatedVisibility(
                        visible = titleVisible,
                        enter = fadeIn(tween(400, delayMillis = 200))
                ) {
                    Text(
                            text = summary,
                            style = TextStyle(fontSize = 14.sp, color = TextMuted),
                            modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Steps appearing line by line
            steps.forEachIndexed { index, step ->
                AnimatedVisibility(
                        visible = index < visibleStepCount,
                        enter =
                                fadeIn(tween(300)) +
                                        slideInHorizontally(
                                                initialOffsetX = { 40 },
                                                animationSpec = tween(300, easing = EaseOut)
                                        )
                ) { PlanStepRow(step = step) }

                if (index < steps.lastIndex) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Processing dots at bottom
        Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val transition = rememberInfiniteTransition(label = "dots")
            repeat(3) { index ->
                val dotAlpha by
                        transition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1f,
                                animationSpec =
                                        infiniteRepeatable(
                                                animation = tween(500, delayMillis = index * 150),
                                                repeatMode = RepeatMode.Reverse
                                        ),
                                label = "dot_$index"
                        )
                Box(
                        modifier =
                                Modifier.size(6.dp)
                                        .alpha(dotAlpha)
                                        .background(
                                                PurpleAccent,
                                                shape =
                                                        androidx.compose.foundation.shape
                                                                .CircleShape
                                        )
                )
            }
        }
    }
}

@Composable
private fun PlanStepRow(step: PlanStep) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        // Step icon
        Icon(
                imageVector = step.icon,
                contentDescription = step.action,
                tint = PurpleAccent,
                modifier = Modifier.size(28.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                    text = step.action,
                    style =
                            TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                            )
            )
            Text(
                    text = step.category.replace("_", " "),
                    style =
                            TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextMuted,
                                    letterSpacing = 1.sp
                            )
            )
        }
    }
}
