package com.divyanshupatel.intentos.core.intent

import com.divyanshupatel.intentos.core.network.GroqApiService
import com.divyanshupatel.intentos.core.network.GroqChatRequest
import com.divyanshupatel.intentos.core.network.GroqClient
import com.divyanshupatel.intentos.core.network.GroqMessage
import com.divyanshupatel.intentos.core.planner.PlanResult
import com.divyanshupatel.intentos.core.planner.PlanStep
import com.divyanshupatel.intentos.core.planner.StepIcons
import com.divyanshupatel.intentos.core.util.AppLogger
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class IntentEngine(private val apiService: GroqApiService = GroqClient.apiService) {
    companion object {
        private const val TAG = "IntentEngine"
    }

    private val gson = Gson()

    /**
     * Detailed system prompt with full app context, expected JSON schema, multiple examples, and
     * edge case instructions.
     */
    private val systemPrompt =
            """
You are IntentOS — an on-device AI assistant for Android that automates phone tasks using Accessibility APIs.

## YOUR ROLE
You receive a natural language command from the user and must convert it into a precise, ordered, step-by-step execution plan that will be executed on their Android device via Accessibility Services (clicking UI elements, typing text, navigating apps, toggling settings, etc.).

## CONTEXT ABOUT THE APP
- IntentOS runs on the user's Android phone
- It can open any installed app, navigate UI elements, click buttons, type text, scroll, swipe
- It can toggle device settings (WiFi, Bluetooth, DND, Brightness, Volume)
- It can search contacts, make calls, send messages via WhatsApp/SMS/Telegram
- It can open URLs, search Google, play music on Spotify/YouTube Music
- It can set alarms, timers, reminders via Clock/Calendar apps
- The user sees each step before confirming execution

## OUTPUT FORMAT
You MUST respond with a valid JSON object. No markdown, no code fences, no explanation. Only raw JSON.

### JSON Schema:
{
  "summary": "<one-line human-readable summary of what you will do>",
  "steps": [
    {
      "action": "<short imperative action label, e.g. 'Open WhatsApp', 'Type message', 'Tap Send'>",
      "description": "<detailed description of exactly what will happen in this step>",
      "category": "<one of the categories below>",
      "target_app": "<app name if applicable, else null>",
      "data": "<any specific data like contact name, message text, URL, setting name — else null>"
    }
  ]
}

### Categories (use exactly one per step):
- APP_LAUNCH — opening/switching to an app
- CONTACT_SEARCH — finding a contact by name
- INPUT_ACTION — typing text into a field
- EXECUTE — tapping a button (send, confirm, submit, play)
- SEARCH — using search bar within an app
- SETTING — toggling a device setting (WiFi, DND, Bluetooth, Volume, Brightness)
- NAVIGATION — scrolling, swiping, going back, opening a menu
- AUDIO — playing/pausing/skipping media
- NOTIFICATION — interacting with notifications

## EXAMPLES

### Example 1
User: "Send a message to John on WhatsApp saying I'll be late"
{
  "summary": "Send WhatsApp message to John",
  "steps": [
    {"action": "Open WhatsApp", "description": "Launch WhatsApp messaging app", "category": "APP_LAUNCH", "target_app": "WhatsApp", "data": null},
    {"action": "Search for John", "description": "Tap search icon and type 'John' to find the contact", "category": "CONTACT_SEARCH", "target_app": "WhatsApp", "data": "John"},
    {"action": "Open chat", "description": "Tap on John's chat to open the conversation", "category": "NAVIGATION", "target_app": "WhatsApp", "data": "John"},
    {"action": "Type message", "description": "Tap message input field and type 'I'll be late'", "category": "INPUT_ACTION", "target_app": "WhatsApp", "data": "I'll be late"},
    {"action": "Send message", "description": "Tap the send button to deliver the message", "category": "EXECUTE", "target_app": "WhatsApp", "data": null}
  ]
}

### Example 2
User: "Turn on Do Not Disturb"
{
  "summary": "Enable Do Not Disturb mode",
  "steps": [
    {"action": "Open Settings", "description": "Open Android system settings", "category": "APP_LAUNCH", "target_app": "Settings", "data": null},
    {"action": "Find Sound settings", "description": "Navigate to Sound & vibration settings", "category": "NAVIGATION", "target_app": "Settings", "data": "Sound"},
    {"action": "Enable DND", "description": "Toggle Do Not Disturb to ON", "category": "SETTING", "target_app": "Settings", "data": "Do Not Disturb"}
  ]
}

### Example 3
User: "Play Discover Weekly on Spotify"
{
  "summary": "Play Discover Weekly playlist on Spotify",
  "steps": [
    {"action": "Open Spotify", "description": "Launch Spotify music app", "category": "APP_LAUNCH", "target_app": "Spotify", "data": null},
    {"action": "Search playlist", "description": "Tap search and type 'Discover Weekly'", "category": "SEARCH", "target_app": "Spotify", "data": "Discover Weekly"},
    {"action": "Play playlist", "description": "Tap on Discover Weekly playlist and press play", "category": "AUDIO", "target_app": "Spotify", "data": "Discover Weekly"}
  ]
}

## RULES
1. Always respond with valid JSON only — no markdown fences, no extra text
2. Steps must be in logical execution order
3. Each step should be atomic — one distinct action per step
4. Use the most specific category that fits
5. Include target_app when the step involves a specific app
6. Include data when the step involves specific content (names, text, URLs, settings)
7. Keep action labels short (2-4 words) and imperative
8. Keep descriptions clear and specific about what UI interaction will happen
9. If the command is ambiguous, make reasonable assumptions (e.g., "message" defaults to WhatsApp)
10. For settings toggles, include the settings navigation steps
    """.trimIndent()

    suspend fun processCommand(userInput: String): Result<PlanResult> {
        AppLogger.i(TAG, "Processing command: \"$userInput\"")

        return try {
            val request =
                    GroqChatRequest(
                            messages =
                                    listOf(
                                            GroqMessage(role = "system", content = systemPrompt),
                                            GroqMessage(role = "user", content = userInput)
                                    )
                    )

            AppLogger.d(TAG, "Sending request to Groq API (model: ${request.model})")
            AppLogger.v(
                    TAG,
                    "Request body: messages=${request.messages.size}, temp=${request.temperature}, maxTokens=${request.maxTokens}"
            )

            val response =
                    apiService.chatCompletion(
                            authorization = GroqClient.getAuthHeader(),
                            request = request
                    )

            AppLogger.d(
                    TAG,
                    "Groq response received: ${response.choices.size} choices, usage=${response.usage?.totalTokens} tokens"
            )

            val content = response.choices.firstOrNull()?.message?.content
            if (content == null) {
                AppLogger.e(TAG, "Empty response from Groq API")
                return Result.failure(Exception("Empty response from AI"))
            }

            AppLogger.v(TAG, "Raw Groq response content: $content")

            val parsed = parsePlanFromJson(content)
            AppLogger.i(
                    TAG,
                    "Plan parsed successfully: ${parsed.steps.size} steps, summary=\"${parsed.summary}\""
            )
            parsed.steps.forEachIndexed { i, step ->
                AppLogger.d(
                        TAG,
                        "  Step ${i + 1}: [${step.category}] ${step.action} — ${step.description}"
                )
            }

            Result.success(parsed)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to process command: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun parsePlanFromJson(json: String): PlanResult {
        AppLogger.v(TAG, "Parsing JSON response...")

        val mapType = object : TypeToken<Map<String, Any>>() {}.type
        val parsed: Map<String, Any> = gson.fromJson(json, mapType)

        val summary = parsed["summary"] as? String ?: ""
        val stepsRaw = parsed["steps"] as? List<*> ?: emptyList<Any>()

        AppLogger.d(TAG, "Parsed raw: summary=\"$summary\", stepsCount=${stepsRaw.size}")

        val steps =
                stepsRaw
                        .mapIndexed { index, stepRaw ->
                            val stepMap = stepRaw as? Map<*, *>
                            if (stepMap == null) {
                                AppLogger.w(TAG, "Step $index is not a valid map, skipping")
                                return@mapIndexed null
                            }

                            val action = stepMap["action"] as? String ?: "Step ${index + 1}"
                            val description = stepMap["description"] as? String ?: ""
                            val category = stepMap["category"] as? String ?: "EXECUTE"
                            val targetApp = stepMap["target_app"] as? String
                            val data = stepMap["data"] as? String

                            AppLogger.v(
                                    TAG,
                                    "  Raw step $index: action=$action, cat=$category, app=$targetApp, data=$data"
                            )

                            PlanStep(
                                    id = index + 1,
                                    action = action,
                                    description = description,
                                    category = category,
                                    icon = StepIcons.forCategory(category)
                            )
                        }
                        .filterNotNull()

        return PlanResult(steps = steps, summary = summary)
    }
}
