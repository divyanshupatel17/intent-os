package com.divyanshupatel.intentos.core.intent

data class IntentResult(
    val intent: String,
    val targetApp: String?,
    val entities: Map<String, String> = emptyMap(),
    val confidence: Float = 0f,
    val rawText: String = ""
)
