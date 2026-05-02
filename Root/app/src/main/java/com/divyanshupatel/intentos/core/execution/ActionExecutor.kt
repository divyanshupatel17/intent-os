package com.divyanshupatel.intentos.core.execution

import com.divyanshupatel.intentos.core.network.GroqApiService
import com.divyanshupatel.intentos.core.network.GroqChatRequest
import com.divyanshupatel.intentos.core.network.GroqClient
import com.divyanshupatel.intentos.core.network.GroqMessage
import com.divyanshupatel.intentos.core.planner.PlanStep
import com.divyanshupatel.intentos.core.util.AppLogger
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay

/**
 * Executes plan steps one-by-one using:
 * 1. AccessibilityService to read the widget tree
 * 2. Groq API to ground each step to a specific node
 * 3. AccessibilityService to perform the action
 */
class ActionExecutor(private val apiService: GroqApiService = GroqClient.apiService) {
    companion object {
        private const val TAG = "ActionExecutor"
    }

    private val gson = Gson()

    /** Grounding prompt: given a step + widget tree, tell us which node to interact with. */
    private val groundingPrompt =
            """
You are IntentOS's action grounding AI. Given an action step and the current screen's widget tree, determine which UI element to interact with and what action to take.

## INPUT
- "step": the action step to execute (has action name, description, category)
- "widget_tree": the current screen's UI elements with their properties

## OUTPUT
You MUST respond with valid JSON only. No markdown, no explanation.

### JSON Schema:
{
  "action_type": "<one of: CLICK, TYPE, SCROLL_DOWN, SCROLL_UP, BACK, HOME, TAP_COORDINATES, LAUNCH_APP, WAIT>",
  "target_text": "<text of the UI element to interact with, or null>",
  "target_desc": "<content description of the target, or null>",
  "target_id": "<view ID of the target, or null>",
  "input_data": "<text to type if action_type is TYPE, or package name if LAUNCH_APP, else null>",
  "tap_x": <x coordinate for TAP_COORDINATES, else null>,
  "tap_y": <y coordinate for TAP_COORDINATES, else null>,
  "confidence": <0.0-1.0 how confident you are>,
  "reasoning": "<brief explanation of why this element>"
}

## RULES
1. Prefer target_id > target_text > target_desc > tap_coordinates (most to least reliable)
2. For LAUNCH_APP, set input_data to the app's package name (e.g., "com.whatsapp")
3. For TYPE, set input_data to the exact text to enter
4. If no matching element exists, use SCROLL_DOWN to reveal more content
5. If the app needs to be opened first, use LAUNCH_APP
6. Always respond with valid JSON only
    """.trimIndent()

    data class GroundingResult(
            val actionType: String,
            val targetText: String?,
            val targetDesc: String?,
            val targetId: String?,
            val inputData: String?,
            val tapX: Float?,
            val tapY: Float?,
            val confidence: Float,
            val reasoning: String
    )

    /** Execute a single plan step. Returns true if the step was executed successfully. */
    suspend fun executeStep(step: PlanStep): Boolean {
        val service = IntentOSAccessibilityService.instance
        if (service == null) {
            AppLogger.e(TAG, "Accessibility service not running!")
            return false
        }

        AppLogger.i(TAG, "Executing step ${step.id}: ${step.action} [${step.category}]")

        // For APP_LAUNCH, try direct launch first
        if (step.category == "APP_LAUNCH") {
            return handleAppLaunch(step, service)
        }

        // Get current widget tree
        val widgetTree = service.dumpWidgetTree()
        if (widgetTree == null) {
            AppLogger.e(TAG, "No widget tree available")
            return false
        }

        // Ground the step via Groq
        val grounding = groundStep(step, widgetTree)
        if (grounding == null) {
            AppLogger.e(TAG, "Failed to ground step ${step.id}")
            return false
        }

        AppLogger.d(TAG, "Grounding: ${grounding.actionType} | confidence=${grounding.confidence}")
        AppLogger.d(TAG, "Reasoning: ${grounding.reasoning}")

        // Execute the grounded action
        val result =
                when (grounding.actionType) {
                    "CLICK" ->
                            service.clickNode(
                                    text = grounding.targetText,
                                    contentDescription = grounding.targetDesc,
                                    viewId = grounding.targetId
                            )
                    "TYPE" -> {
                        val text = grounding.inputData ?: ""
                        service.typeText(
                                inputText = text,
                                text = grounding.targetText,
                                contentDescription = grounding.targetDesc,
                                viewId = grounding.targetId
                        )
                    }
                    "SCROLL_DOWN" -> service.scrollForward()
                    "BACK" -> service.pressBack()
                    "HOME" -> service.pressHome()
                    "TAP_COORDINATES" -> {
                        val x = grounding.tapX ?: return false
                        val y = grounding.tapY ?: return false
                        service.tapAt(x, y)
                    }
                    "LAUNCH_APP" -> {
                        val pkg = grounding.inputData ?: return false
                        launchApp(service, pkg)
                    }
                    "WAIT" -> {
                        delay(1000)
                        true
                    }
                    else -> {
                        AppLogger.w(TAG, "Unknown action type: ${grounding.actionType}")
                        false
                    }
                }

        AppLogger.i(TAG, "Step ${step.id} result: $result")

        // Wait for UI to settle
        delay(800)
        return result
    }

    /** Ground a step using Groq API + widget tree. */
    private suspend fun groundStep(step: PlanStep, widgetTree: String): GroundingResult? {
        return try {
            val userMsg =
                    """
Action to perform:
- action: ${step.action}
- description: ${step.description}
- category: ${step.category}

Current screen widget tree:
$widgetTree
            """.trimIndent()

            val request =
                    GroqChatRequest(
                            messages =
                                    listOf(
                                            GroqMessage(role = "system", content = groundingPrompt),
                                            GroqMessage(role = "user", content = userMsg)
                                    )
                    )

            AppLogger.d(TAG, "Sending grounding request to Groq...")

            val response =
                    apiService.chatCompletion(
                            authorization = GroqClient.getAuthHeader(),
                            request = request
                    )

            val content = response.choices.firstOrNull()?.message?.content ?: return null
            AppLogger.v(TAG, "Grounding response: $content")

            parseGrounding(content)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Grounding failed", e)
            null
        }
    }

    private fun parseGrounding(json: String): GroundingResult? {
        return try {
            val mapType = object : TypeToken<Map<String, Any>>() {}.type
            val parsed: Map<String, Any> = gson.fromJson(json, mapType)

            GroundingResult(
                    actionType = parsed["action_type"] as? String ?: "CLICK",
                    targetText = parsed["target_text"] as? String,
                    targetDesc = parsed["target_desc"] as? String,
                    targetId = parsed["target_id"] as? String,
                    inputData = parsed["input_data"] as? String,
                    tapX = (parsed["tap_x"] as? Number)?.toFloat(),
                    tapY = (parsed["tap_y"] as? Number)?.toFloat(),
                    confidence = (parsed["confidence"] as? Number)?.toFloat() ?: 0.5f,
                    reasoning = parsed["reasoning"] as? String ?: ""
            )
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to parse grounding JSON", e)
            null
        }
    }

    private fun handleAppLaunch(step: PlanStep, service: IntentOSAccessibilityService): Boolean {
        // Try to determine package name from the step description/action
        val appName = step.action.replace("Open ", "").replace("Launch ", "").trim()
        val context = service.applicationContext

        // Use package manager to find the app
        val pm = context.packageManager
        val intent =
                pm.getLaunchIntentForPackage(guessPackageName(appName))
                        ?: pm.queryIntentActivities(
                                        android.content.Intent(android.content.Intent.ACTION_MAIN)
                                                .apply {
                                                    addCategory(
                                                            android.content.Intent.CATEGORY_LAUNCHER
                                                    )
                                                },
                                        0
                                )
                                .firstOrNull { resolveInfo ->
                                    resolveInfo
                                            .loadLabel(pm)
                                            .toString()
                                            .contains(appName, ignoreCase = true)
                                }
                                ?.let { resolveInfo ->
                                    pm.getLaunchIntentForPackage(
                                            resolveInfo.activityInfo.packageName
                                    )
                                }

        if (intent != null) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            AppLogger.i(TAG, "Launched app: $appName")
            return true
        }

        AppLogger.w(TAG, "Could not find app: $appName")
        return false
    }

    private fun launchApp(service: IntentOSAccessibilityService, packageName: String): Boolean {
        val context = service.applicationContext
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        return if (intent != null) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            AppLogger.i(TAG, "Launched package: $packageName")
            true
        } else {
            AppLogger.w(TAG, "Package not found: $packageName")
            false
        }
    }

    private fun guessPackageName(appName: String): String =
            when (appName.lowercase()) {
                "whatsapp" -> "com.whatsapp"
                "instagram" -> "com.instagram.android"
                "chrome" -> "com.android.chrome"
                "youtube" -> "com.google.android.youtube"
                "spotify" -> "com.spotify.music"
                "telegram" -> "org.telegram.messenger"
                "twitter", "x" -> "com.twitter.android"
                "gmail" -> "com.google.android.gm"
                "maps", "google maps" -> "com.google.android.apps.maps"
                "camera" -> "com.android.camera"
                "settings" -> "com.android.settings"
                "phone", "dialer" -> "com.android.dialer"
                "messages", "sms" -> "com.google.android.apps.messaging"
                "calendar" -> "com.google.android.calendar"
                "clock" -> "com.google.android.deskclock"
                "calculator" -> "com.google.android.calculator"
                "files" -> "com.google.android.apps.nbu.files"
                "photos", "google photos" -> "com.google.android.apps.photos"
                else -> "com.${appName.lowercase().replace(" ", "")}"
            }
}
