package com.wattwise.app.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

data class OcrExtractionResult(
    val bestCandidate: String?,
    val allCandidates: List<String>,
    val rawText: String
)

private data class LineCandidateMatch(
    val value: String,
    val lineHeight: Int,
    val hasDecimal: Boolean,
    val hasKwhCue: Boolean,
    val isSpecLine: Boolean,
    val baseWeight: Int
)

class MeterOcrProcessor(private val context: Context) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractMeterReading(
        imageUri: Uri,
        focusOnCenterGuide: Boolean = true
    ): Result<OcrExtractionResult> = runCatching {
        val uprightBitmap = withContext(Dispatchers.IO) {
            decodeUprightBitmap(imageUri)
        } ?: error("Unable to load meter image.")

        try {
            extractFromUprightBitmap(
                upright = uprightBitmap,
                focusOnCenterGuide = focusOnCenterGuide,
                liveMode = false
            )
        } finally {
            if (!uprightBitmap.isRecycled) {
                uprightBitmap.recycle()
            }
        }
    }

    suspend fun extractMeterReadingFromBitmap(
        bitmap: Bitmap,
        focusOnCenterGuide: Boolean = true,
        liveMode: Boolean = true
    ): Result<OcrExtractionResult> = runCatching {
        extractFromUprightBitmap(
            upright = bitmap,
            focusOnCenterGuide = focusOnCenterGuide,
            liveMode = liveMode
        )
    }

    private suspend fun extractFromUprightBitmap(
        upright: Bitmap,
        focusOnCenterGuide: Boolean,
        liveMode: Boolean
    ): OcrExtractionResult {
        val candidateScores = linkedMapOf<String, Int>()
        val rawSegments = linkedSetOf<String>()

        val tempBitmaps = mutableListOf<Bitmap>()
        try {
            val primaryPasses = mutableListOf<Pair<Bitmap, Int>>()

            if (focusOnCenterGuide && upright.width >= 120 && upright.height >= 120) {
                val centerCrop = cropCenterGuide(upright).also { tempBitmaps.add(it) }
                val upscaledCrop = upscaleIfSmall(centerCrop, targetMinWidth = 1080).also {
                    if (it !== centerCrop) tempBitmaps.add(it)
                }
                val enhancedCrop = enhanceContrastGrayscale(upscaledCrop, contrast = 2.1f, invert = false)
                    .also { tempBitmaps.add(it) }
                primaryPasses.add(enhancedCrop to 24)
                primaryPasses.add(upscaledCrop to 22)

                if (!liveMode) {
                    val strongThresholdCrop = enhanceContrastGrayscale(upscaledCrop, contrast = 3.0f, invert = false)
                        .also { tempBitmaps.add(it) }
                    val invertedCrop = enhanceContrastGrayscale(upscaledCrop, contrast = 2.2f, invert = true)
                        .also { tempBitmaps.add(it) }
                    primaryPasses.add(strongThresholdCrop to 22)
                    primaryPasses.add(invertedCrop to 20)
                }
            } else {
                val fullTarget = upscaleIfSmall(upright, targetMinWidth = 1440).also {
                    if (it !== upright) tempBitmaps.add(it)
                }
                val enhancedFull = enhanceContrastGrayscale(fullTarget, contrast = 2.2f, invert = false)
                    .also { tempBitmaps.add(it) }
                val invertedFull = enhanceContrastGrayscale(fullTarget, contrast = 2.2f, invert = true)
                    .also { tempBitmaps.add(it) }
                primaryPasses.add(enhancedFull to 20)
                primaryPasses.add(fullTarget to 18)
                primaryPasses.add(invertedFull to 17)

                if (upright.width >= 240 && upright.height >= 240) {
                    val centerCrop = cropCenterRegion(upright, 0.74f, 0.42f)
                        .also { tempBitmaps.add(it) }
                    val zoomedCrop = upscaleIfSmall(centerCrop, targetMinWidth = 1200)
                        .also { if (it !== centerCrop) tempBitmaps.add(it) }
                    val enhancedZoomed = enhanceContrastGrayscale(zoomedCrop, contrast = 2.3f, invert = false)
                        .also { tempBitmaps.add(it) }
                    primaryPasses.add(enhancedZoomed to 23)

                    // Many boarding house meters place the LCD screen in the upper-center above specs
                    val upperCrop = cropOffsetRegion(
                        source = upright,
                        widthFraction = 0.74f,
                        heightFraction = 0.38f,
                        topFraction = 0.16f
                    ).also { tempBitmaps.add(it) }
                    val zoomedUpper = upscaleIfSmall(upperCrop, targetMinWidth = 1200)
                        .also { if (it !== upperCrop) tempBitmaps.add(it) }
                    val enhancedUpper = enhanceContrastGrayscale(zoomedUpper, contrast = 2.3f, invert = false)
                        .also { tempBitmaps.add(it) }
                    primaryPasses.add(enhancedUpper to 23)
                }
            }

            for ((bitmapPass, baseWeight) in primaryPasses) {
                val visionText = recognizer.process(InputImage.fromBitmap(bitmapPass, 0)).await()
                val textTrimmed = visionText.text.trim()
                if (textTrimmed.isNotBlank()) {
                    rawSegments.add(textTrimmed)
                    collectLargestCandidates(visionText, baseWeight, candidateScores)
                }
            }

            // Only fall back to full image if center framing box captured no usable big numbers
            if (focusOnCenterGuide && !liveMode && candidateScores.isEmpty()) {
                val fullTarget = upscaleIfSmall(upright, targetMinWidth = 1280).also {
                    if (it !== upright) tempBitmaps.add(it)
                }
                val enhancedFull = enhanceContrastGrayscale(fullTarget, contrast = 2.2f, invert = false)
                    .also { tempBitmaps.add(it) }
                for ((bitmapPass, weight) in listOf(enhancedFull to 12, fullTarget to 10)) {
                    val visionText = recognizer.process(InputImage.fromBitmap(bitmapPass, 0)).await()
                    val textTrimmed = visionText.text.trim()
                    if (textTrimmed.isNotBlank()) {
                        rawSegments.add(textTrimmed)
                        collectLargestCandidates(visionText, weight, candidateScores)
                    }
                }
            }

            // Fallback for sideways or EXIF-stripped uploaded photos when no big numbers matched yet
            if (!liveMode && candidateScores.isEmpty()) {
                val baseForRotate = upscaleIfSmall(upright, targetMinWidth = 1080).also {
                    if (it !== upright) tempBitmaps.add(it)
                }
                val enhancedBase = enhanceContrastGrayscale(baseForRotate, contrast = 2.2f, invert = false)
                    .also { tempBitmaps.add(it) }
                for (angle in listOf(90f, 270f)) {
                    val rotated = rotateBitmap(enhancedBase, angle).also { tempBitmaps.add(it) }
                    val visionText = recognizer.process(InputImage.fromBitmap(rotated, 0)).await()
                    val textTrimmed = visionText.text.trim()
                    if (textTrimmed.isNotBlank()) {
                        rawSegments.add(textTrimmed)
                        collectLargestCandidates(visionText, 16, candidateScores)
                    }
                    if (candidateScores.isNotEmpty()) break
                }
            }
        } finally {
            tempBitmaps.forEach { bmp ->
                if (!bmp.isRecycled && bmp !== upright) {
                    bmp.recycle()
                }
            }
        }

        val sortedCandidates = candidateScores.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenByDescending { it.key.contains(".") }
                    .thenByDescending { it.key.substringBefore(".").length }
            )
            .map { it.key }

        return OcrExtractionResult(
            bestCandidate = sortedCandidates.firstOrNull(),
            allCandidates = sortedCandidates.take(6),
            rawText = rawSegments.firstOrNull() ?: ""
        )
    }

    private fun collectLargestCandidates(
        visionText: Text,
        baseWeight: Int,
        scores: MutableMap<String, Int>
    ) {
        val numberRegex = Regex("""(?<!\d)\d{1,7}(?:\.\d{1,2})?(?!\d)""")
        val spacedDigitsRegex = Regex("""(?<!\d)(?:\d\s+){1,}\d(?:\s*\.\s*\d{1,2})?(?!\d)""")
        val dateOrTimeRegex = Regex("""\b\d{2,4}[-/:]\d{1,2}(?:[-/:]\d{1,4})?\b""")
        val ampOrVoltRegex = Regex("""(?i)(?:\d+\s*\(\d+\)\s*a\b|\b\d+\s*[va]\b|\b\d+\s*hz\b)""")
        val commonSpecNumbers = setOf("220", "230", "240", "110", "50", "60", "1600", "3200", "6400")

        val lineMatches = mutableListOf<LineCandidateMatch>()

        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val rawLine = line.text.trim()
                if (rawLine.isBlank()) continue

                val lineHeight = line.boundingBox?.height() ?: 0
                val lower = rawLine.lowercase()
                val isSpecLine = lower.contains("imp/") ||
                    lower.contains("hz") ||
                    lower.contains("220v") ||
                    lower.contains("230v") ||
                    lower.contains("240v") ||
                    lower.contains("model") ||
                    lower.contains("serial") ||
                    lower.contains("s/n") ||
                    lower.contains("cl.") ||
                    lower.contains("class") ||
                    lower.contains("iec") ||
                    lower.contains("phase") ||
                    lower.contains("wire") ||
                    lower.contains("kvar") ||
                    lower.contains("no.") ||
                    ampOrVoltRegex.containsMatchIn(rawLine) ||
                    dateOrTimeRegex.containsMatchIn(rawLine)

                val hasKwhCue = lower.contains("kwh") && !lower.contains("imp")

                // First normalize isolated single-character LCD confusions before merging spaced digits
                val preNormalizedTokens = rawLine
                    .replace("،", ".")
                    .replace("·", ".")
                    .replace("•", ".")
                    .split(Regex("""\s+"""))
                    .map { normalizeSingleLcdCharIfDigitContext(it, rawLine) }
                    .joinToString(" ")

                var prepared = preNormalizedTokens
                    .replace(Regex("""(?<=\d)\s*[.,]\s*(?=\d)"""), ".")

                // Merge spaced single 7-segment LCD digits (e.g. "0 1 4 2.5" -> "0142.5")
                prepared = spacedDigitsRegex.replace(prepared) { match ->
                    match.value.replace(Regex("""\s+"""), "")
                }

                // Clean individual tokens that contain 7-segment OCR character confusions
                val normalizedLine = prepared.split(Regex("""\s+""")).joinToString(" ") { token ->
                    normalizeLcdToken(token)
                }

                numberRegex.findAll(normalizedLine).forEach { match ->
                    val cleaned = stripLeadingZeros(match.value) ?: return@forEach
                    val intPart = cleaned.substringBefore(".")
                    val hasDecimal = cleaned.contains(".")

                    if (intPart.length < 2 && !hasDecimal && !hasKwhCue) return@forEach

                    lineMatches.add(
                        LineCandidateMatch(
                            value = cleaned,
                            lineHeight = lineHeight,
                            hasDecimal = hasDecimal,
                            hasKwhCue = hasKwhCue,
                            isSpecLine = isSpecLine,
                            baseWeight = baseWeight
                        )
                    )
                }
            }
        }

        if (lineMatches.isEmpty()) return

        // Measure the tallest non-spec numeric text in the image so small printed numbers get filtered out
        val maxBigLineHeight = lineMatches
            .filter { !it.isSpecLine && !(it.value in commonSpecNumbers && !it.hasDecimal && !it.hasKwhCue) }
            .maxOfOrNull { it.lineHeight }
            ?: lineMatches.maxOfOrNull { it.lineHeight }
            ?: 0

        for (item in lineMatches) {
            // Strictly reject small printed numbers when significantly larger meter display digits exist
            if (maxBigLineHeight >= 28 && item.lineHeight > 0 && item.lineHeight < (maxBigLineHeight * 0.52f)) {
                continue
            }

            val intPart = item.value.substringBefore(".")
            val heightRatio = if (maxBigLineHeight > 0 && item.lineHeight > 0) {
                (item.lineHeight.toFloat() / maxBigLineHeight.toFloat()).coerceIn(0f, 1f)
            } else {
                0.7f
            }

            var score = item.baseWeight + (heightRatio * 48f).roundToInt()
            if (item.hasKwhCue) score += 12
            if (item.hasDecimal) score += 10
            score += when (intPart.length) {
                in 3..6 -> 10
                2 -> 5
                else -> 1
            }
            if (item.isSpecLine) score -= 35
            if (!item.hasDecimal && !item.hasKwhCue && item.value in commonSpecNumbers) score -= 25

            if (score <= 0) continue

            val previous = scores[item.value]
            scores[item.value] = if (previous == null) score else max(previous, score) + 8
        }
    }

    private fun normalizeSingleLcdCharIfDigitContext(token: String, fullLine: String): String {
        if (token.length != 1) return token
        val hasDigitsInLine = fullLine.any { it.isDigit() }
        if (!hasDigitsInLine) return token
        return when (token[0]) {
            'O', 'o', 'D' -> "0"
            'I', 'l', '|', '!' -> "1"
            'Z', 'z' -> "2"
            'S', 's' -> "5"
            'G', 'b' -> "6"
            'B' -> "8"
            else -> token
        }
    }

    private fun normalizeLcdToken(rawToken: String): String {
        val stripped = rawToken
            .replace(Regex("""(?i)kwh$"""), "")
            .trim()
        if (stripped.isEmpty()) return rawToken

        val allowedChars = setOf(
            '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
            '.', ',', 'O', 'o', 'D', 'I', 'l', '|', '!', 'S', 's', 'B', 'Z', 'z', 'G', 'b', 'g', 'q'
        )
        val digitCount = stripped.count { it.isDigit() }
        if (digitCount == 0 || !stripped.all { it in allowedChars }) {
            return rawToken.replace(Regex("""(?i)kwh$"""), "")
        }

        return stripped
            .replace(',', '.')
            .replace('O', '0')
            .replace('o', '0')
            .replace('D', '0')
            .replace('I', '1')
            .replace('l', '1')
            .replace('|', '1')
            .replace('!', '1')
            .replace('Z', '2')
            .replace('z', '2')
            .replace('S', '5')
            .replace('s', '5')
            .replace('G', '6')
            .replace('b', '6')
            .replace('B', '8')
            .replace('g', '9')
            .replace('q', '9')
    }

    private fun stripLeadingZeros(raw: String): String? {
        if (raw.isBlank()) return null
        val parts = raw.split(".")
        val intRaw = parts[0].trimStart('0').ifEmpty { "0" }
        if (intRaw.length > 7) return null
        return if (parts.size == 2) {
            val decRaw = parts[1].take(2)
            "$intRaw.$decRaw"
        } else {
            intRaw
        }
    }

    private fun cropCenterGuide(source: Bitmap): Bitmap =
        cropCenterRegion(source, widthFraction = 0.85f, heightFraction = 0.24f)

    private fun cropCenterRegion(source: Bitmap, widthFraction: Float, heightFraction: Float): Bitmap {
        val cropWidth = (source.width * widthFraction).roundToInt().coerceIn(1, source.width)
        val cropHeight = (source.height * heightFraction).roundToInt().coerceIn(1, source.height)
        val left = ((source.width - cropWidth) / 2).coerceAtLeast(0)
        val top = ((source.height - cropHeight) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, cropWidth, cropHeight)
    }

    private fun cropOffsetRegion(
        source: Bitmap,
        widthFraction: Float,
        heightFraction: Float,
        topFraction: Float
    ): Bitmap {
        val cropWidth = (source.width * widthFraction).roundToInt().coerceIn(1, source.width)
        val cropHeight = (source.height * heightFraction).roundToInt().coerceIn(1, source.height)
        val left = ((source.width - cropWidth) / 2).coerceAtLeast(0)
        val top = (source.height * topFraction).roundToInt().coerceIn(0, (source.height - cropHeight).coerceAtLeast(0))
        return Bitmap.createBitmap(source, left, top, cropWidth, cropHeight)
    }

    private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun upscaleIfSmall(source: Bitmap, targetMinWidth: Int): Bitmap {
        if (source.width >= targetMinWidth) return source
        val scale = (targetMinWidth.toFloat() / source.width.toFloat()).coerceAtMost(3.0f)
        val newW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val newH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private fun enhanceContrastGrayscale(
        source: Bitmap,
        contrast: Float = 2.1f,
        invert: Boolean = false
    ): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        grayMatrix.postConcat(contrastMatrix)

        if (invert) {
            val invertMatrix = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            grayMatrix.postConcat(invertMatrix)
        }

        paint.colorFilter = ColorMatrixColorFilter(grayMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun decodeUprightBitmap(uri: Uri): Bitmap? {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 2048) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return raw

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }
}
