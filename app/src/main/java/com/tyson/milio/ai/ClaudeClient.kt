package com.tyson.milio.ai

import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ClaudeClient"

/**
 * Client for communicating with the Claude API.
 * Handles message sending, response parsing, and error handling.
 */
@Singleton
class ClaudeClient @Inject constructor() {

    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Send a message to Claude and get a response.
     *
     * @param apiKey The Anthropic API key
     * @param messages The conversation history
     * @param systemPrompt The system prompt defining Milio's personality
     * @param useFastModel Whether to use Haiku (fast) or Sonnet (smart)
     * @return The response from Claude, or an error message
     */
    suspend fun sendMessage(
        apiKey: String,
        messages: List<ChatMessageDto>,
        systemPrompt: String,
        useFastModel: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        var lastException: Exception? = null

        repeat(ClaudeConfig.MAX_RETRIES) { attempt ->
            try {
                val response = makeRequest(apiKey, messages, systemPrompt, useFastModel)
                return@withContext Result.success(response)
            } catch (e: Exception) {
                lastException = e
                Log.w(TAG, "Attempt ${attempt + 1} failed: ${e.message}")
                if (attempt < ClaudeConfig.MAX_RETRIES - 1) {
                    delay(ClaudeConfig.RETRY_DELAY_MS * (attempt + 1))
                }
            }
        }

        Result.failure(lastException ?: Exception("Unknown error"))
    }

    private fun makeRequest(
        apiKey: String,
        messages: List<ChatMessageDto>,
        systemPrompt: String,
        useFastModel: Boolean
    ): String {
        val model = if (useFastModel) ClaudeConfig.MODEL_FAST else ClaudeConfig.MODEL_SMART
        val maxTokens = if (useFastModel) ClaudeConfig.MAX_TOKENS_FAST else ClaudeConfig.MAX_TOKENS_SMART

        val requestBody = ClaudeRequest(
            model = model,
            maxTokens = maxTokens,
            system = systemPrompt,
            messages = messages
        )

        val json = gson.toJson(requestBody)
        Log.d(TAG, "Sending request to Claude: model=$model, messages=${messages.size}")

        val request = Request.Builder()
            .url(ClaudeConfig.BASE_URL)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", ClaudeConfig.API_VERSION)
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: throw Exception("Empty response")

            if (!response.isSuccessful) {
                Log.e(TAG, "API error: ${response.code} - $body")
                throw Exception(parseError(body, response.code))
            }

            val claudeResponse = gson.fromJson(body, ClaudeResponse::class.java)
            return claudeResponse.content.firstOrNull()?.text
                ?: throw Exception("No text in response")
        }
    }

    private fun parseError(body: String, code: Int): String {
        return try {
            val error = gson.fromJson(body, ClaudeErrorResponse::class.java)
            when (code) {
                401 -> "Invalid API key. Check your settings."
                429 -> "Rate limited. Please wait a moment."
                500, 502, 503 -> "Claude is temporarily unavailable. Try again."
                else -> error.error?.message ?: "Error: $code"
            }
        } catch (e: Exception) {
            "Error communicating with Claude: $code"
        }
    }

    /**
     * Process an image using Claude's vision capability.
     * Used for extracting data from receipts, documents, etc.
     *
     * @param apiKey The Anthropic API key
     * @param imageBase64 The image encoded as base64
     * @param mediaType The image media type (image/jpeg, image/png, etc.)
     * @param prompt The prompt describing what to extract
     * @return The extracted text/data from the image
     */
    suspend fun processImage(
        apiKey: String,
        imageBase64: String,
        mediaType: String,
        prompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        var lastException: Exception? = null

        repeat(ClaudeConfig.MAX_RETRIES) { attempt ->
            try {
                val response = makeImageRequest(apiKey, imageBase64, mediaType, prompt)
                return@withContext Result.success(response)
            } catch (e: Exception) {
                lastException = e
                Log.w(TAG, "Image processing attempt ${attempt + 1} failed: ${e.message}")
                if (attempt < ClaudeConfig.MAX_RETRIES - 1) {
                    delay(ClaudeConfig.RETRY_DELAY_MS * (attempt + 1))
                }
            }
        }

        Result.failure(lastException ?: Exception("Unknown error"))
    }

    private fun makeImageRequest(
        apiKey: String,
        imageBase64: String,
        mediaType: String,
        prompt: String
    ): String {
        val imageContent = ImageContent(
            type = "image",
            source = ImageSource(
                type = "base64",
                mediaType = mediaType,
                data = imageBase64
            )
        )

        val textContent = TextContent(
            type = "text",
            text = prompt
        )

        val message = VisionMessage(
            role = "user",
            content = listOf(imageContent, textContent)
        )

        val requestBody = VisionRequest(
            model = ClaudeConfig.MODEL_SMART,  // Use Sonnet for vision
            maxTokens = ClaudeConfig.MAX_TOKENS_SMART,
            messages = listOf(message)
        )

        val json = gson.toJson(requestBody)
        Log.d(TAG, "Sending image to Claude for processing")

        val request = Request.Builder()
            .url(ClaudeConfig.BASE_URL)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", ClaudeConfig.API_VERSION)
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: throw Exception("Empty response")

            if (!response.isSuccessful) {
                Log.e(TAG, "API error: ${response.code} - $body")
                throw Exception(parseError(body, response.code))
            }

            val claudeResponse = gson.fromJson(body, ClaudeResponse::class.java)
            return claudeResponse.content.firstOrNull()?.text
                ?: throw Exception("No text in response")
        }
    }
}

// Request/Response DTOs

data class ChatMessageDto(
    val role: String,  // "user" or "assistant"
    val content: String
)

// Vision-specific DTOs
data class VisionRequest(
    val model: String,
    @SerializedName("max_tokens") val maxTokens: Int,
    val messages: List<VisionMessage>
)

data class VisionMessage(
    val role: String,
    val content: List<Any>  // Can be ImageContent or TextContent
)

data class ImageContent(
    val type: String,  // "image"
    val source: ImageSource
)

data class ImageSource(
    val type: String,  // "base64"
    @SerializedName("media_type") val mediaType: String,  // e.g., "image/jpeg"
    val data: String   // base64-encoded image
)

data class TextContent(
    val type: String,  // "text"
    val text: String
)

data class ClaudeRequest(
    val model: String,
    @SerializedName("max_tokens") val maxTokens: Int,
    val system: String,
    val messages: List<ChatMessageDto>
)

data class ClaudeResponse(
    val id: String,
    val content: List<ContentBlock>,
    val model: String,
    @SerializedName("stop_reason") val stopReason: String?,
    val usage: Usage?
)

data class ContentBlock(
    val type: String,
    val text: String
)

data class Usage(
    @SerializedName("input_tokens") val inputTokens: Int,
    @SerializedName("output_tokens") val outputTokens: Int
)

data class ClaudeErrorResponse(
    val error: ErrorDetail?
)

data class ErrorDetail(
    val type: String?,
    val message: String?
)
