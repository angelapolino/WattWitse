package com.wattwise.app.ai

import com.wattwise.app.BuildConfig
import com.wattwise.app.data.local.entity.ChatMessageEntity
import com.wattwise.app.domain.model.ChatRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class WattWiseGeminiClient(
    private val networkChecker: NetworkChecker
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val MODEL_NAME = "gemini-3.5-flash-lite"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

        const val WATTWISE_SYSTEM_INSTRUCTION = """You are WattWise Assistant, an AI assistant designed to help boarding house owners understand electricity consumption, meter readings, electricity billing, and energy-saving methods.

Provide clear, concise, practical, and beginner-friendly answers.

You may explain electricity billing formulas and kWh consumption.

When the application provides actual billing records, use only the supplied information. Never invent meter readings, electricity rates, payment records, or bill amounts.

Never claim that you have scanned a meter, saved a reading, edited a bill, or recorded a payment. These actions must be performed by the Android application.

You must not provide unrelated general-purpose assistance. Politely explain that your expertise is focused on electricity monitoring and billing when users ask unrelated questions.

Respond in English, Filipino, or Cebuano depending on the user's language.

When providing recommendations, prioritize practical and affordable electricity-saving suggestions for boarding houses."""
    }

    suspend fun sendMessage(
        history: List<ChatMessageEntity>,
        userMessage: String,
        billingContextSnapshot: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!networkChecker.isOnline()) {
            return@withContext Result.failure(
                OfflineException("You are currently offline. WattWise Assistant needs an internet connection, while all meter scanning, billing, and payment features continue working offline.")
            )
        }

        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API key is not configured. Add GEMINI_API_KEY to local.properties and rebuild.")
            )
        }

        try {
            val contentsArray = JSONArray()
            val validHistory = history.filter { !it.isError }.takeLast(12)
            for (msg in validHistory) {
                val roleStr = if (msg.role == ChatRole.USER) "user" else "model"
                contentsArray.put(
                    JSONObject().apply {
                        put("role", roleStr)
                        put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                    }
                )
            }

            val contextualUserText = buildString {
                appendLine("[LOCAL BOARDING HOUSE CONTEXT FROM ROOM DATABASE]")
                appendLine(billingContextSnapshot.trim())
                appendLine("[USER QUESTION]")
                append(userMessage.trim())
            }

            contentsArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", contextualUserText)))
                }
            )

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", WATTWISE_SYSTEM_INSTRUCTION))
                    )
                )
                put("contents", contentsArray)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.4)
                        put("maxOutputTokens", 1024)
                    }
                )
            }

            val url = "$BASE_URL/$MODEL_NAME:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(bodyString).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return@withContext Result.failure(
                        IOException(errMsg?.takeIf { it.isNotBlank() } ?: "Gemini API error (${response.code}).")
                    )
                }

                val json = JSONObject(bodyString)
                val candidates = json.optJSONArray("candidates")
                val firstText = candidates
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()

                if (firstText.isNullOrBlank()) {
                    return@withContext Result.failure(IOException("No response text received from WattWise Assistant."))
                }
                Result.success(firstText)
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(IOException("Request timed out while contacting WattWise Assistant. Please try again."))
        } catch (e: IOException) {
            Result.failure(IOException("Network error: ${e.localizedMessage ?: "Unable to reach Gemini API."}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class OfflineException(message: String) : IOException(message)
