package com.divyanshupatel.intentos.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.divyanshupatel.intentos.ui.theme.*

@Composable
fun HomeScreen(viewModel: HomeViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Permission launcher for RECORD_AUDIO
    val permissionLauncher =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted
                ->
                viewModel.onAudioPermissionResult(granted)
            }

    // Launch permission request when needed (from mic tap on voice home)
    LaunchedEffect(uiState.needsPermission) {
        if (uiState.needsPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Re-check permissions when user returns from settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
            containerColor = DarkBackground,
            bottomBar = {
                // Only show bottom bar when not in permission setup
                if (uiState.screenState != HomeScreenState.PERMISSION_SETUP) {
                    NavigationBar(
                            containerColor = DarkSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.height(56.dp)
                    ) {
                        NavigationBarItem(
                                selected = true,
                                onClick = {},
                                icon = {
                                    Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = "Home",
                                            modifier = Modifier.size(22.dp)
                                    )
                                },
                                colors =
                                        NavigationBarItemDefaults.colors(
                                                selectedIconColor = PurpleAccent,
                                                unselectedIconColor = IconDefault,
                                                indicatorColor = PurpleSubtle.copy(alpha = 0.3f)
                                        )
                        )
                    }
                }
            }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues).background(DarkBackground)) {
            AnimatedContent(
                    targetState = uiState.screenState,
                    transitionSpec = {
                        fadeIn(tween(300)) +
                                slideInVertically(
                                        initialOffsetY = { 30 },
                                        animationSpec = tween(300)
                                ) togetherWith fadeOut(tween(200))
                    },
                    label = "screenTransition"
            ) { screenState ->
                when (screenState) {
                    HomeScreenState.PERMISSION_SETUP -> {
                        PermissionSetupScreen(
                                hasAudioPermission = uiState.hasAudioPermission,
                                hasAccessibilityPermission = uiState.hasAccessibilityPermission,
                                hasOverlayPermission = uiState.hasOverlayPermission,
                                onRequestAudio = {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onRequestAccessibility = viewModel::requestAccessibilityPermission,
                                onRequestOverlay = viewModel::requestOverlayPermission,
                                onContinue = viewModel::onSetupComplete
                        )
                    }
                    HomeScreenState.VOICE_HOME -> {
                        VoiceHomeScreen(
                                textInput = uiState.textInput,
                                isListening = uiState.isListening,
                                rmsLevel = uiState.rmsLevel,
                                isProcessing = uiState.isProcessing,
                                error = uiState.error,
                                onTextChanged = viewModel::onTextInputChanged,
                                onMicTap = viewModel::onMicTap,
                                onSubmit = viewModel::onSubmitText,
                                onDismissError = viewModel::dismissError
                        )
                    }
                    HomeScreenState.PLAN_ANIMATING -> {
                        val plan = uiState.planResult
                        if (plan != null) {
                            PlanAnimationScreen(
                                    steps = plan.steps,
                                    summary = plan.summary,
                                    onAnimationComplete = viewModel::onPlanAnimationComplete
                            )
                        }
                    }
                    HomeScreenState.EXECUTING -> {
                        val plan = uiState.planResult
                        if (plan != null) {
                            ExecutionScreen(
                                    steps = plan.steps,
                                    currentStepIndex = uiState.currentStepIndex,
                                    stepStatuses = uiState.stepStatuses,
                                    summary = plan.summary,
                                    onEmergencyStop = viewModel::onEmergencyStop
                            )
                        }
                    }
                }
            }
        }
    }
}
