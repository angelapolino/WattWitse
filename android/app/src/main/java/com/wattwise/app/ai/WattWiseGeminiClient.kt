package com.wattwise.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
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
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlin.math.max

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

    suspend fun readMeterDigitsFromUri(
        context: Context,
        imageUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!networkChecker.isOnline()) {
            return@withContext Result.failure(OfflineException("Internet connection is required for Smart AI Scan."))
        }

        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }

        val base64Jpeg = encodeScaledUprightJpegBase64(context, imageUri)
            ?: return@withContext Result.failure(IOException("Unable to read image for Smart AI Scan."))

        val prompt = """Look carefully at this electricity meter (kwentador) photo.
Read ONLY the large main cumulative kilowatt-hour (kWh) consumption number shown on the main LCD screen or main mechanical digit drums.
Ignore all smaller printed text and specs such as voltage (220V, 230V), amperage (5(60)A, 60A), frequency (50Hz, 60Hz), impulse rates (1600 imp/kWh), serial numbers, model codes, dates, and room labels.
Remove leading zeros before the whole number (for example, 00142.5 -> 142.5, 00000.0 -> 0.0).
Reply with ONLY the numeric value (digits and optional decimal point). If the main display digits are unreadable, reply with UNREADABLE."""

        try {
            val parts = JSONArray().apply {
                put(JSONObject().put("text", prompt))
                put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64Jpeg)
                        }
                    )
                )
            }

            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", parts)
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.0)
                        put("maxOutputTokens", 32)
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
                        IOException(errMsg?.takeIf { it.isNotBlank() } ?: "AI scan error (${response.code}).")
                    )
                }

                val text = JSONObject(bodyString)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    .orEmpty()

                if (text.isBlank() || text.contains("UNREADABLE", ignoreCase = true)) {
                    return@withContext Result.failure(IOException("Could not clearly read the main meter numbers."))
                }

                val cleaned = text.replace(",", "").replace(" ", "")
                val match = Regex("""\d{1,7}(?:\.\d{1,2})?""").find(cleaned)?.value
                    ?: return@withContext Result.failure(IOException("No numeric meter value found."))

                val partsNum = match.split(".")
                val intNorm = partsNum[0].trimStart('0').ifEmpty { "0" }
                val finalReading = if (partsNum.size == 2) "$intNorm.${partsNum[1]}" else intNorm
                Result.success(finalReading)
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(IOException("Smart AI Scan timed out. Please try again."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun encodeScaledUprightJpegBase64(context: Context, uri: Uri): String? {
        return runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1280) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val upright = if (degrees == 0f) {
                raw
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            }

            val out = ByteArrayOutputStream()
            upright.compress(Bitmap.CompressFormat.JPEG, 85, out)
            if (!upright.isRecycled) upright.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }
}

class OfflineException(message: String) : IOException(message)

