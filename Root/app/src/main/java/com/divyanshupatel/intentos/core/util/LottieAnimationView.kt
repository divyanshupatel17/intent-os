package com.divyanshupatel.intentos.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition

/**
 * Reusable Lottie animation composable. Load any Lottie file from assets by name.
 *
 * Usage: LottieAnimationView(
 * ```
 *       assetName = "mic_active.lottie",
 *       modifier = Modifier.size(120.dp),
 *       isPlaying = true,
 *       loop = true
 * ```
 * )
 */
@Composable
fun LottieAnimationView(
        assetName: String,
        modifier: Modifier = Modifier,
        isPlaying: Boolean = true,
        loop: Boolean = true,
        speed: Float = 1f
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(assetName))

    val animationState =
            animateLottieCompositionAsState(
                    composition = composition,
                    isPlaying = isPlaying,
                    iterations = if (loop) LottieConstants.IterateForever else 1,
                    speed = speed
            )

    LottieAnimation(
            composition = composition,
            progress = { animationState.progress },
            modifier = modifier
    )
}
