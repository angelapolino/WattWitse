package com.wattwise.app.domain.usecase

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.wattwise.app.data.local.entity.BillEntity
import com.wattwise.app.data.local.entity.PaymentEntity
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReceiptImageFormat(val extension: String, val mimeType: String, val compressFormat: Bitmap.CompressFormat) {
    PNG("png", "image/png", Bitmap.CompressFormat.PNG),
    JPG("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG)
}

object ReceiptBitmapGenerator {

    fun generateBitmap(
        boardingHouseName: String,
        bill: BillEntity,
        latestPayment: PaymentEntity?
    ): Bitmap {
        val width = 1080
        val height = 1620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background (Warm Alabaster matching UI)
        canvas.drawColor(Color.parseColor("#FBF9F6"))

        // Top Maroon Header Band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7F0E0E")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 270f, headerPaint)

        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4DCDC")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(boardingHouseName.ifBlank { "WattWise Boarding House" }, 72f, 115f, whiteTitle)
        canvas.drawText("OFFICIAL ELECTRICITY BILLING RECEIPT", 72f, 170f, whiteSub)
        canvas.drawText("Receipt #WW-${bill.billId.toString().padStart(5, '0')}", 72f, 222f, whiteSub)

        // Main Card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3F0EC")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6E1DC")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val cardRect = RectF(54f, 310f, width - 54f, height - 110f)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6A6560")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1918")
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7F0E0E")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDD7D0")
            strokeWidth = 2f
        }

        val leftX = 104f
        val rightX = width - 104f
        var y = 390f

        fun drawRow(label: String, value: String, boldHighlight: Boolean = false) {
            canvas.drawText(label, leftX, y, labelPaint)
            if (boldHighlight) {
                val hi = Paint(valuePaint).apply {
                    color = Color.parseColor("#7F0E0E")
                    textSize = 38f
                }
                canvas.drawText(value, rightX, y, hi)
            } else {
                canvas.drawText(value, rightX, y, valuePaint)
            }
            y += 62f
        }

        fun drawDivider() {
            y += 10f
            canvas.drawLine(leftX, y, rightX, y, dividerPaint)
            y += 46f
        }

        val txDate = latestPayment?.paymentDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(bill.createdAt))
        val remaining = (bill.totalBillAmount.toBigDecimal() - bill.totalPaidAmount.toBigDecimal())
            .coerceAtLeast(BigDecimal.ZERO)

        canvas.drawText("TENANT & ROOM DETAILS", leftX, y, sectionPaint)
        y += 52f
        drawRow("Tenant Name", bill.tenantNameSnapshot)
        drawRow("Room", bill.roomNameSnapshot)
        drawRow("Billing Period", bill.billingPeriod)
        drawRow("Transaction Date", txDate)
        drawDivider()

        canvas.drawText("METER & CONSUMPTION", leftX, y, sectionPaint)
        y += 52f
        drawRow("Previous Reading", "${"%.2f".format(bill.previousReadingKwh)} kWh")
        drawRow("Current Reading", "${"%.2f".format(bill.currentReadingKwh)} kWh")
        drawRow("Billed Consumption", "${"%.2f".format(bill.billedConsumptionKwh)} kWh")
        drawRow("Rate per kWh", "₱${bill.appliedRatePerKwh}/kWh")
        drawDivider()

        canvas.drawText("CHARGES & PAYMENT SUMMARY", leftX, y, sectionPaint)
        y += 52f
        drawRow("Base Electricity Cost", CalculateBillUseCase.formatPeso(bill.baseElectricityCost))
        drawRow("Additional Charges", CalculateBillUseCase.formatPeso(bill.additionalCharges))
        drawRow("Discounts", "-${CalculateBillUseCase.formatPeso(bill.discounts)}")
        drawRow("Total Bill", CalculateBillUseCase.formatPeso(bill.totalBillAmount), boldHighlight = true)
        drawRow("Payment Amount", CalculateBillUseCase.formatPeso(latestPayment?.amountPaid ?: bill.totalPaidAmount))
        drawRow("Total Paid to Date", CalculateBillUseCase.formatPeso(bill.totalPaidAmount))
        drawRow("Remaining Balance", CalculateBillUseCase.formatPeso(remaining), boldHighlight = true)
        drawRow("Payment Status", bill.status.label.uppercase())

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6A6560")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated offline by WattWise • Accurate Local Billing Record",
            width / 2f,
            height - 48f,
            footerPaint
        )

        return bitmap
    }

    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String,
        format: ReceiptImageFormat
    ): Result<Uri> = runCatching {
        val fileName = "${fileNamePrefix}_${System.currentTimeMillis()}.${format.extension}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WattWiseReceipts")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry.")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(format.compressFormat, 95, out)
            } ?: throw IllegalStateException("Unable to write receipt image.")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "WattWiseReceipts"
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(format.compressFormat, 95, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun createShareUri(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String,
        format: ReceiptImageFormat
    ): Result<Uri> = runCatching {
        val cacheDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(cacheDir, "${fileNamePrefix}_${System.currentTimeMillis()}.${format.extension}")
        FileOutputStream(file).use { out ->
            bitmap.compress(format.compressFormat, 95, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
