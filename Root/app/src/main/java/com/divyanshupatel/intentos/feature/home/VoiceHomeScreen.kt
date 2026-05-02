package com.divyanshupatel.intentos.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.divyanshupatel.intentos.core.util.LottieAnimationView
import com.divyanshupatel.intentos.ui.theme.*

@Composable
fun VoiceHomeScreen(
        textInput: String,
        isListening: Boolean,
        rmsLevel: Float,
        isProcessing: Boolean,
        error: String?,
        onTextChanged: (String) -> Unit,
        onMicTap: () -> Unit,
        onSubmit: () -> Unit,
        onDismissError: () -> Unit
) {
        // Pulsing animation for processing state
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val pulseAlpha by
                infiniteTransition.animateFloat(
                        initialValue = 0.4f,
                        targetValue = 1f,
                        animationSpec =
                                infiniteRepeatable(
                                        animation = tween(800, easing = EaseInOut),
                                        repeatMode = RepeatMode.Reverse
                                ),
                        label = "pulseAlpha"
                )

        Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
                Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                        Spacer(modifier = Modifier.weight(1f))

                        // Mic area: Lottie when active (BIG), static icon when inactive
                        Box(
                                contentAlignment = Alignment.Center,
                                modifier =
                                        Modifier.size(if (isListening) 260.dp else 140.dp)
                                                .clickable(
                                                        interactionSource =
                                                                remember {
                                                                        MutableInteractionSource()
                                                                },
                                                        indication = null,
                                                        onClick = onMicTap
                                                )
                        ) {
                                if (isListening) {
                                        // ONLY Lottie — with dark center overlay to hide white blob
                                        // Speed driven by voice RMS level: idle=slow, loud=fast
                                        Box(modifier = Modifier.fillMaxSize()) {
                                                LottieAnimationView(
                                                        assetName = "mic_active.lottie",
                                                        modifier = Modifier.fillMaxSize(),
                                                        isPlaying = true,
                                                        loop = true,
                                                        speed = 0.3f + rmsLevel * 2.5f
                                                )
                                                // Dark radial gradient to mask white blob in the
                                                // center
                                                Box(
                                                        modifier =
                                                                Modifier.align(Alignment.Center)
                                                                        .size(100.dp)
                                                                        .background(
                                                                                brush =
                                                                                        androidx.compose
                                                                                                .ui
                                                                                                .graphics
                                                                                                .Brush
                                                                                                .radialGradient(
                                                                                                        colors =
                                                                                                                listOf(
                                                                                                                        DarkBackground
                                                                                                                                .copy(
                                                                                                                                        alpha =
                                                                                                                                                0.95f
                                                                                                                                ),
                                                                                                                        DarkBackground
                                                                                                                                .copy(
                                                                                                                                        alpha =
                                                                                                                                                0.7f
                                                                                                                                ),
                                                                                                                        androidx.compose
                                                                                                                                .ui
                                                                                                                                .graphics
                                                                                                                                .Color
                                                                                                                                .Transparent
                                                                                                                ),
                                                                                                        radius =
                                                                                                                140f
                                                                                                )
                                                                        )
                                                )
                                        }
                                } else {
                                        // Static mic icon when inactive
                                        val micColor by
                                                animateColorAsState(
                                                        targetValue =
                                                                if (isProcessing) PurpleAccent
                                                                else TextPrimary,
                                                        animationSpec = tween(200),
                                                        label = "micColor"
                                                )

                                        Icon(
                                                imageVector = Icons.Default.Mic,
                                                contentDescription = "Microphone",
                                                tint = micColor,
                                                modifier = Modifier.size(72.dp)
                                        )
                                }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Status text — no waveform bars anymore, Lottie handles the visual
                        Text(
                                text =
                                        when {
                                                isProcessing -> "Processing..."
                                                isListening -> "Listening..."
                                                else -> "What do you want to do?"
                                        },
                                style =
                                        TextStyle(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Normal,
                                                color =
                                                        when {
                                                                isProcessing ->
                                                                        PurpleAccent.copy(
                                                                                alpha = pulseAlpha
                                                                        )
                                                                isListening -> PurpleGlow
                                                                else -> TextSecondary
                                                        },
                                                textAlign = TextAlign.Center
                                        )
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        // Error message
                        if (error != null) {
                                Text(
                                        text = error,
                                        style =
                                                TextStyle(
                                                        fontSize = 13.sp,
                                                        color = RedStop.copy(alpha = 0.8f)
                                                ),
                                        modifier =
                                                Modifier.clickable { onDismissError() }
                                                        .padding(bottom = 12.dp)
                                )
                        }

                        // Text input field
                        Row(
                                modifier =
                                        Modifier.fillMaxWidth()
                                                .height(52.dp)
                                                .border(
                                                        1.dp,
                                                        DarkSurfaceVariant,
                                                        RoundedCornerShape(26.dp)
                                                )
                                                .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                                Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = PurpleAccent,
                                        modifier =
                                                Modifier.size(20.dp)
                                                        .clickable(
                                                                interactionSource =
                                                                        remember {
                                                                                MutableInteractionSource()
                                                                        },
                                                                indication = null,
                                                                onClick = onMicTap
                                                        )
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                BasicTextField(
                                        value = textInput,
                                        onValueChange = onTextChanged,
                                        modifier = Modifier.weight(1f),
                                        textStyle =
                                                TextStyle(fontSize = 15.sp, color = TextPrimary),
                                        cursorBrush = SolidColor(PurpleAccent),
                                        singleLine = true,
                                        decorationBox = { inner ->
                                                Box {
                                                        if (textInput.isEmpty()) {
                                                                Text(
                                                                        text =
                                                                                "Tell IntentOS what to do...",
                                                                        style =
                                                                                TextStyle(
                                                                                        fontSize =
                                                                                                15.sp,
                                                                                        color =
                                                                                                TextMuted
                                                                                )
                                                                )
                                                        }
                                                        inner()
                                                }
                                        }
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                if (textInput.isNotEmpty()) {
                                        Icon(
                                                imageVector = Icons.Default.ArrowForward,
                                                contentDescription = "Send",
                                                tint = PurpleAccent,
                                                modifier =
                                                        Modifier.size(22.dp)
                                                                .clickable(
                                                                        interactionSource =
                                                                                remember {
                                                                                        MutableInteractionSource()
                                                                                },
                                                                        indication = null,
                                                                        onClick = onSubmit
                                                                )
                                        )
                                }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                }
        }
}
