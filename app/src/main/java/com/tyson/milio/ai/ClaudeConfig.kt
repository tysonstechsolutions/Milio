package com.tyson.milio.ai

/**
 * Configuration for Claude API integration.
 */
object ClaudeConfig {
    const val BASE_URL = "https://api.anthropic.com/v1/messages"
    const val MODEL_FAST = "claude-3-5-haiku-20241022"
    const val MODEL_SMART = "claude-sonnet-4-20250514"
    const val API_VERSION = "2023-06-01"

    // Token limits
    const val MAX_TOKENS_FAST = 1024
    const val MAX_TOKENS_SMART = 4096

    // Retry configuration
    const val MAX_RETRIES = 3
    const val RETRY_DELAY_MS = 1000L
}
