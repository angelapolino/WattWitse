package com.wattwise.app.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

data class OcrExtractionResult(
    val bestCandidate: String?,
    val allCandidates: List<String>,
    val rawText: String
)

class MeterOcrProcessor(private val context: Context) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractMeterReading(imageUri: Uri): Result<OcrExtractionResult> = runCatching {
        val image = InputImage.fromFilePath(context, imageUri)
        val visionText = recognizer.process(image).await()
        val raw = visionText.text.trim()
        if (raw.isBlank()) {
            return@runCatching OcrExtractionResult(
                bestCandidate = null,
                allCandidates = emptyList(),
                rawText = ""
            )
        }

        // Normalize common LCD OCR character confusions inside numeric tokens
        val candidates = linkedSetOf<String>()
        val numberRegex = Regex("""\b\d{1,7}(?:[.,]\d{1,2})?\b""")

        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val cleaned = line.text
                    .replace(",", ".")
                    .replace("O", "0")
                    .replace("o", "0")
                    .replace("I", "1")
                    .replace("l", "1")
                    .replace("S", "5")
                    .replace("B", "8")

                numberRegex.findAll(cleaned).forEach { match ->
                    val token = match.value
                    // Prefer 2+ digit numbers or decimals typical of kWh displays
                    if (token.length >= 2 || token.contains(".")) {
                        candidates.add(token)
                    }
                }
            }
        }

        val sortedCandidates = candidates.sortedByDescending { token ->
            // Prefer 3-7 digit readings (typical cumulative kWh meter values)
            val integerPart = token.substringBefore(".")
            val lengthScore = if (integerPart.length in 3..6) 10 else integerPart.length
            lengthScore
        }

        OcrExtractionResult(
            bestCandidate = sortedCandidates.firstOrNull(),
            allCandidates = sortedCandidates,
            rawText = raw
        )
    }
}
