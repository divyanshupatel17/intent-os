package com.divyanshupatel.intentos.core.network

import com.google.gson.annotations.SerializedName

// --- Request Models ---

data class GroqChatRequest(
    val model: String = "llama-3.3-70b-versatile",
    val messages: List<GroqMessage>,
    val temperature: Double = 0.3,
    @SerializedName("max_tokens")
    val maxTokens: Int = 1024,
    @SerializedName("response_format")
    val responseFormat: ResponseFormat = ResponseFormat("json_object")
)

data class GroqMessage(
    val role: String,
    val content: String
)

data class ResponseFormat(
    val type: String
)

// --- Response Models ---

data class GroqChatResponse(
    val id: String,
    val choices: List<GroqChoice>,
    val usage: GroqUsage?
)

data class GroqChoice(
    val index: Int,
    val message: GroqMessage,
    @SerializedName("finish_reason")
    val finishReason: String?
)

data class GroqUsage(
    @SerializedName("prompt_tokens")
    val promptTokens: Int,
    @SerializedName("completion_tokens")
    val completionTokens: Int,
    @SerializedName("total_tokens")
    val totalTokens: Int
)
