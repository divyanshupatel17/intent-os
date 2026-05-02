package com.divyanshupatel.intentos.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.divyanshupatel.intentos.core.execution.ActionExecutor
import com.divyanshupatel.intentos.core.input.VoiceInputManager
import com.divyanshupatel.intentos.core.intent.IntentEngine
import com.divyanshupatel.intentos.core.planner.PlanResult
import com.divyanshupatel.intentos.core.util.AppLogger
import com.divyanshupatel.intentos.core.util.PermissionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class HomeScreenState {
    PERMISSION_SETUP, // Onboarding: grant all permissions
    VOICE_HOME, // Screen 1: Mic + text input
    PLAN_ANIMATING, // Screen 2: Animated step reveal
    EXECUTING // Screen 3: Step-by-step execution with progress
}

data class HomeUiState(
        val screenState: HomeScreenState = HomeScreenState.PERMISSION_SETUP,
        val textInput: String = "",
        val isListening: Boolean = false,
        val rmsLevel: Float = 0f,
        val isProcessing: Boolean = false,
        val planResult: PlanResult? = null,
        val error: String? = null,
        val needsPermission: Boolean = false,
        // Execution state
        val currentStepIndex: Int = 0,
        val stepStatuses: List<StepStatus> = emptyList(),
        // Permission states
        val hasAudioPermission: Boolean = false,
        val hasAccessibilityPermission: Boolean = false,
        val hasOverlayPermission: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HomeViewModel"
    }

    private val voiceInputManager = VoiceInputManager(application)
    private val intentEngine = IntentEngine()
    private val actionExecutor = ActionExecutor()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var executionJob: Job? = null

    init {
        AppLogger.i(TAG, "HomeViewModel initialized")
        refreshPermissions()

        viewModelScope.launch {
            voiceInputManager.isListening.collect { listening ->
                _uiState.value = _uiState.value.copy(isListening = listening)
            }
        }
        viewModelScope.launch {
            voiceInputManager.rmsLevel.collect { rms ->
                _uiState.value = _uiState.value.copy(rmsLevel = rms)
            }
        }
        viewModelScope.launch {
            voiceInputManager.result.collect { result ->
                result?.let {
                    AppLogger.i(TAG, "Voice result: \"$it\"")
                    _uiState.value = _uiState.value.copy(textInput = it)
                    processCommand(it)
                    voiceInputManager.clearResult()
                }
            }
        }
        viewModelScope.launch {
            voiceInputManager.error.collect { err ->
                _uiState.value = _uiState.value.copy(error = err)
            }
        }
    }

    // ─── Permission Handling ─────────────────────────────────

    fun refreshPermissions() {
        val context = getApplication<Application>()
        val perms = PermissionManager.checkAll(context)
        val hasAudio = voiceInputManager.hasAudioPermission()

        val allGranted = hasAudio && perms.accessibility && perms.overlay

        _uiState.value =
                _uiState.value.copy(
                        hasAudioPermission = hasAudio,
                        hasAccessibilityPermission = perms.accessibility,
                        hasOverlayPermission = perms.overlay,
                        screenState =
                                if (allGranted &&
                                                _uiState.value.screenState ==
                                                        HomeScreenState.PERMISSION_SETUP
                                )
                                        HomeScreenState.VOICE_HOME
                                else _uiState.value.screenState
                )

        AppLogger.d(
                TAG,
                "Permissions: audio=$hasAudio a11y=${perms.accessibility} overlay=${perms.overlay}"
        )
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _uiState.value = _uiState.value.copy(hasAudioPermission = granted, needsPermission = false)
        if (granted && _uiState.value.screenState == HomeScreenState.VOICE_HOME) {
            voiceInputManager.startListening()
        }
        refreshPermissions()
    }

    fun requestAccessibilityPermission() {
        val context = getApplication<Application>()
        PermissionManager.openAccessibilitySettings(context)
    }

    fun requestOverlayPermission() {
        val context = getApplication<Application>()
        PermissionManager.openOverlaySettings(context)
    }

    fun onSetupComplete() {
        AppLogger.i(TAG, "Permission setup complete → VOICE_HOME")
        _uiState.value = _uiState.value.copy(screenState = HomeScreenState.VOICE_HOME)
    }

    // ─── Voice / Text Input ──────────────────────────────────

    fun onTextInputChanged(text: String) {
        _uiState.value = _uiState.value.copy(textInput = text)
    }

    fun onMicTap() {
        if (_uiState.value.isListening) {
            voiceInputManager.stopListening()
        } else {
            if (!voiceInputManager.hasAudioPermission()) {
                _uiState.value = _uiState.value.copy(needsPermission = true)
                return
            }
            voiceInputManager.startListening()
        }
    }

    fun onSubmitText() {
        val text = _uiState.value.textInput.trim()
        if (text.isNotEmpty()) {
            AppLogger.i(TAG, "Text submitted: \"$text\"")
            processCommand(text)
        }
    }

    private fun processCommand(command: String) {
        viewModelScope.launch {
            AppLogger.i(TAG, "Processing: \"$command\"")
            _uiState.value = _uiState.value.copy(isProcessing = true, error = null)

            val result = intentEngine.processCommand(command)

            result.onSuccess { plan ->
                AppLogger.i(TAG, "Plan: ${plan.steps.size} steps")
                _uiState.value =
                        _uiState.value.copy(
                                isProcessing = false,
                                planResult = plan,
                                screenState = HomeScreenState.PLAN_ANIMATING
                        )
            }

            result.onFailure { error ->
                AppLogger.e(TAG, "Failed: ${error.message}")
                _uiState.value =
                        _uiState.value.copy(
                                isProcessing = false,
                                error = error.message ?: "Failed to process command"
                        )
            }
        }
    }

    // ─── Execution ───────────────────────────────────────────

    fun onPlanAnimationComplete() {
        AppLogger.d(TAG, "Animation done → starting execution")
        startExecution()
    }

    private fun startExecution() {
        val plan = _uiState.value.planResult ?: return
        AppLogger.i(TAG, "Starting execution of ${plan.steps.size} steps")

        val statuses = List(plan.steps.size) { StepStatus.PENDING }
        _uiState.value =
                _uiState.value.copy(
                        screenState = HomeScreenState.EXECUTING,
                        currentStepIndex = 0,
                        stepStatuses = statuses
                )

        executionJob =
                viewModelScope.launch {
                    plan.steps.forEachIndexed { index, step ->
                        val updatedStatuses = _uiState.value.stepStatuses.toMutableList()
                        updatedStatuses[index] = StepStatus.EXECUTING
                        _uiState.value =
                                _uiState.value.copy(
                                        currentStepIndex = index,
                                        stepStatuses = updatedStatuses
                                )

                        AppLogger.i(
                                TAG,
                                "Executing step ${index + 1}/${plan.steps.size}: ${step.action}"
                        )
                        val success = actionExecutor.executeStep(step)

                        val finalStatuses = _uiState.value.stepStatuses.toMutableList()
                        finalStatuses[index] = if (success) StepStatus.DONE else StepStatus.FAILED
                        _uiState.value = _uiState.value.copy(stepStatuses = finalStatuses)

                        if (!success) AppLogger.w(TAG, "Step ${index + 1} failed, continuing")
                    }

                    AppLogger.i(TAG, "Execution complete")
                    kotlinx.coroutines.delay(2000)
                    resetToHome()
                }
    }

    fun onEmergencyStop() {
        AppLogger.w(TAG, "EMERGENCY STOP")
        executionJob?.cancel()
        executionJob = null
        resetToHome()
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun resetToHome() {
        _uiState.value =
                HomeUiState(
                        screenState = HomeScreenState.VOICE_HOME,
                        hasAudioPermission = _uiState.value.hasAudioPermission,
                        hasAccessibilityPermission = _uiState.value.hasAccessibilityPermission,
                        hasOverlayPermission = _uiState.value.hasOverlayPermission
                )
    }

    override fun onCleared() {
        super.onCleared()
        executionJob?.cancel()
        voiceInputManager.destroy()
    }
}
