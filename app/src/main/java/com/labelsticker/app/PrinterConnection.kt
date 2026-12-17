package com.labelsticker.app

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bixolon.labelprinter.BixolonLabelPrinter

object BixolonPrinterManager {
    @Volatile private var printer: BixolonLabelPrinter? = null
    @Volatile var connectedName: String? = null
        private set

    fun isConnected(): Boolean = try { printer?.isConnected() == true } catch (_: Exception) { false }

    fun findPaired(context: android.content.Context): List<BluetoothDevice> {
        val sdk = printer ?: BixolonLabelPrinter(context.applicationContext).also { printer = it }
        return sdk.findBluetoothPrinters().toList()
    }

    fun connect(context: android.content.Context, device: BluetoothDevice): Boolean {
        val sdk = BixolonLabelPrinter(context.applicationContext)
        val result = sdk.connect(device.address)
        if (sdk.isConnected()) {
            printer?.disconnect()
            printer = sdk
            connectedName = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
            return true
        }
        throw IllegalStateException(result.ifBlank { "پرنٹر سے رابطہ نہیں ہو سکا" })
    }

    fun printLabel(context: android.content.Context, label: SavedLabel, copies: Int = 1): String {
        val sdk = printer ?: throw IllegalStateException("پہلے پرنٹر منسلک کریں")
        if (!sdk.isConnected()) throw IllegalStateException("پرنٹر کا رابطہ ختم ہوگیا")
        val dpi = 203f
        val widthDots = (label.width / 25.4f * dpi).toInt().coerceAtLeast(1)
        val heightDots = (label.height / 25.4f * dpi).toInt().coerceAtLeast(1)
        val backgroundColors = intArrayOf(
            android.graphics.Color.WHITE,
            android.graphics.Color.rgb(255, 243, 205),
            android.graphics.Color.rgb(234, 242, 255),
            android.graphics.Color.rgb(232, 245, 233)
        )
        val bitmap = android.graphics.Bitmap.createBitmap(widthDots, heightDots, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(backgroundColors[label.colorIndex.coerceIn(0, 3)])
        val framePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(23, 35, 61); style = android.graphics.Paint.Style.STROKE; strokeWidth = when (label.frameStyle) { 2 -> 8f; 3 -> 4f; else -> 3f } }
        when (label.frameStyle) {
            1, 2 -> canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, framePaint)
            3 -> { canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, framePaint); canvas.drawRect(12f, 12f, widthDots - 12f, heightDots - 12f, framePaint) }
            4 -> { framePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 6f), 0f); canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, framePaint) }
            5 -> { val c = minOf(widthDots, heightDots) * 0.12f; canvas.drawLine(2f, 2f, c, 2f, framePaint); canvas.drawLine(2f, 2f, 2f, c, framePaint); canvas.drawLine(widthDots-2f, 2f, widthDots-c, 2f, framePaint); canvas.drawLine(widthDots-2f, 2f, widthDots-2f, c, framePaint); canvas.drawLine(2f, heightDots-2f, c, heightDots-2f, framePaint); canvas.drawLine(2f, heightDots-2f, 2f, heightDots-c, framePaint); canvas.drawLine(widthDots-2f, heightDots-2f, widthDots-c, heightDots-2f, framePaint); canvas.drawLine(widthDots-2f, heightDots-2f, widthDots-2f, heightDots-c, framePaint) }
        }
        canvas.save()
        canvas.clipRect(0f, 0f, widthDots.toFloat(), heightDots.toFloat())
        label.resolvedElements().forEach { element ->
            val centerX = widthDots * element.x.coerceIn(0f, 1f)
            val centerY = heightDots * element.y.coerceIn(0f, 1f)
            val targetWidth = widthDots * element.width.coerceIn(.01f, 1f)
            val targetHeight = heightDots * element.height.coerceIn(.01f, 1f)
            canvas.save()
            canvas.rotate(element.rotation, centerX, centerY)
            canvas.scale(if (element.flipX) -1f else 1f, if (element.flipY) -1f else 1f, centerX, centerY)
            when (element.type) {
                ElementType.IMAGE -> try {
                    val source = context.contentResolver.openInputStream(android.net.Uri.parse(element.content))?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                    if (source != null) {
                        val left = (source.width * element.cropLeft).toInt().coerceIn(0, source.width - 1)
                        val top = (source.height * element.cropTop).toInt().coerceIn(0, source.height - 1)
                        val cropW = (source.width * element.cropWidth).toInt().coerceIn(1, source.width - left)
                        val cropH = (source.height * element.cropHeight).toInt().coerceIn(1, source.height - top)
                        val cropped = android.graphics.Bitmap.createBitmap(source, left, top, cropW, cropH)
                        val fitScale = minOf(targetWidth / cropped.width.toFloat(), targetHeight / cropped.height.toFloat())
                        val drawW = cropped.width * fitScale
                        val drawH = cropped.height * fitScale
                        val dest = android.graphics.RectF(centerX-drawW/2f, centerY-drawH/2f, centerX+drawW/2f, centerY+drawH/2f)
                        canvas.drawBitmap(cropped, null, dest, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
                        if (cropped !== source) cropped.recycle()
                        source.recycle()
                    }
                } catch (e: Exception) { throw IllegalStateException("گیلری کی تصویر نہیں کھل سکی: ${e.message}") }
                ElementType.TEXT, ElementType.DATE -> {
                    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = element.color
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = (element.fontSize * dpi / 160f).coerceIn(8f, targetHeight * .8f)
                        typeface = if (element.bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
                    }
                    val lines = element.content.lines()
                    val lineHeight = p.fontMetrics.descent - p.fontMetrics.ascent
                    var baseline = centerY - (lineHeight * lines.size) / 2f - p.fontMetrics.ascent
                    lines.forEach { line ->
                        var shown = line
                        while (p.measureText(shown) > targetWidth && shown.isNotEmpty()) shown = shown.dropLast(1)
                        canvas.drawText(shown, centerX, baseline, p)
                        baseline += lineHeight
                    }
                }
                ElementType.QR, ElementType.BARCODE -> {
                    val format = if (element.type == ElementType.QR) com.google.zxing.BarcodeFormat.QR_CODE else com.google.zxing.BarcodeFormat.CODE_128
                    val matrix = com.google.zxing.MultiFormatWriter().encode(
                        element.content, format, targetWidth.toInt().coerceAtLeast(1), targetHeight.toInt().coerceAtLeast(1)
                    )
                    val codeBitmap = android.graphics.Bitmap.createBitmap(matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888)
                    for (x in 0 until matrix.width) for (y in 0 until matrix.height) {
                        codeBitmap.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                    }
                    canvas.drawBitmap(codeBitmap, centerX - targetWidth / 2f, centerY - targetHeight / 2f, null)
                    codeBitmap.recycle()
                }
            }
            canvas.restore()
        }
        canvas.restore()
        // Draw the selected frame last so artwork and text cannot cover it.
        val finalFramePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(23, 35, 61)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = when (label.frameStyle) { 2 -> 8f; 3 -> 4f; else -> 3f }
        }
        when (label.frameStyle) {
            1, 2 -> canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, finalFramePaint)
            3 -> {
                canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, finalFramePaint)
                canvas.drawRect(12f, 12f, widthDots - 12f, heightDots - 12f, finalFramePaint)
            }
            4 -> {
                finalFramePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 6f), 0f)
                canvas.drawRect(3f, 3f, widthDots - 3f, heightDots - 3f, finalFramePaint)
            }
            5 -> {
                val corner = minOf(widthDots, heightDots) * 0.12f
                canvas.drawLine(2f, 2f, corner, 2f, finalFramePaint)
                canvas.drawLine(2f, 2f, 2f, corner, finalFramePaint)
                canvas.drawLine(widthDots - 2f, 2f, widthDots - corner, 2f, finalFramePaint)
                canvas.drawLine(widthDots - 2f, 2f, widthDots - 2f, corner, finalFramePaint)
                canvas.drawLine(2f, heightDots - 2f, corner, heightDots - 2f, finalFramePaint)
                canvas.drawLine(2f, heightDots - 2f, 2f, heightDots - corner, finalFramePaint)
                canvas.drawLine(widthDots - 2f, heightDots - 2f, widthDots - corner, heightDots - 2f, finalFramePaint)
                canvas.drawLine(widthDots - 2f, heightDots - 2f, widthDots - 2f, heightDots - corner, finalFramePaint)
            }
        }
        try {
            val prefs = context.getSharedPreferences("label_sticker_designs", 0)
            val direction = prefs.getString("print_direction", "Top to bottom") ?: "Top to bottom"
            val speedValue = prefs.getString("print_speed", "4.0") ?: "4.0"
            val speedCode = when (speedValue) {
                "2.5" -> BixolonLabelPrinter.SPEED_25IPS
                "3.0" -> BixolonLabelPrinter.SPEED_30IPS
                "5.0" -> BixolonLabelPrinter.SPEED_50IPS
                "6.0" -> BixolonLabelPrinter.SPEED_60IPS
                else -> BixolonLabelPrinter.SPEED_40IPS
            }
            val mediaType = when (prefs.getString("media_type", "GAP")) {
                "Continuous" -> BixolonLabelPrinter.MEDIA_TYPE_CONTINUOUS
                "Black Mark" -> BixolonLabelPrinter.MEDIA_TYPE_BLACK_MARK
                else -> BixolonLabelPrinter.MEDIA_TYPE_GAP
            }
            val printingType = if (prefs.getString("sensor_type", "Direct Thermal") == "Thermal Transfer")
                BixolonLabelPrinter.PRINTING_TYPE_THERMAL_TRANSFER
            else BixolonLabelPrinter.PRINTING_TYPE_DIRECT_THERMAL
            val marginParts = (prefs.getString("print_margin", "0:0") ?: "0:0").split(":")
            val horizontalMargin = marginParts.getOrNull(0)?.toIntOrNull() ?: 0
            val verticalMargin = marginParts.getOrNull(1)?.toIntOrNull() ?: 0
            val printerOffset = (prefs.getString("printer_offset", "1") ?: "1").toIntOrNull()?.coerceIn(-100, 100) ?: 1
            val tearOffset = (prefs.getString("tear_offset", "1") ?: "1").toIntOrNull()?.coerceIn(-100, 100) ?: 1
            val setCount = prefs.getInt("print_sets", 1).coerceIn(1, 999)
            val density = prefs.getInt("print_density", 14).coerceIn(0, 20)

            sdk.setOrientation(if (direction == "Bottom to top") BixolonLabelPrinter.ORIENTATION_BOTTOM_TO_TOP else BixolonLabelPrinter.ORIENTATION_TOP_TO_BOTTOM)
            sdk.setPrintingType(printingType)
            sdk.setSpeed(speedCode)
            sdk.setDensity(density)
            sdk.setMargin(horizontalMargin, verticalMargin)
            sdk.setOffset(printerOffset)
            sdk.setCutterPosition(tearOffset)
            sdk.clearBuffer()
            sdk.setWidth(widthDots)
            sdk.setLength(heightDots, 0, mediaType, 0)
            val drawResult = sdk.drawBitmap(bitmap, 0, 0, widthDots, heightDots, true)
            if (drawResult != 0) throw IllegalStateException("لیبل تیار نہیں ہو سکا، کوڈ: $drawResult")
            if (prefs.getString("cutting_option", "Tear off") == "Cut") {
                sdk.setAutoCutter(true, prefs.getInt("auto_counting", 1).coerceAtLeast(1))
            } else {
                sdk.setAutoCutter(false, 1)
            }
            val printResult = sdk.print(setCount, copies.coerceIn(1, 999))
            if (printResult != 0) throw IllegalStateException("پرنٹ کمانڈ ناکام، کوڈ: $printResult")
            return "$copies اسٹیکر پرنٹ کرنے کی کمانڈ بھیج دی گئی"
        } finally {
            bitmap.recycle()
        }
    }

    fun disconnect() {
        printer?.disconnect()
        printer = null
        connectedName = null
    }
}

@Composable
fun PrinterConnectionDialog(onDismiss: () -> Unit, onConnected: (String) -> Unit) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun scan() {
        loading = true
        error = null
        try {
            devices = BixolonPrinterManager.findPaired(context)
            if (devices.isEmpty()) error = "کوئی جوڑا ہوا پرنٹر نہیں ملا۔ پہلے موبائل کی بلوٹوتھ سیٹنگ میں پرنٹر جوڑیں۔"
        } catch (e: Exception) {
            error = e.message ?: "پرنٹر تلاش نہیں ہو سکا"
        }
        loading = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scan() else error = "بلوٹوتھ کی اجازت ضروری ہے"
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else scan()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بلوٹوتھ پرنٹر") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) CircularProgressIndicator()
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(devices) { device ->
                        val name = try { device.name ?: "نامعلوم پرنٹر" } catch (_: SecurityException) { "پرنٹر" }
                        TextButton(
                            onClick = {
                                try {
                                    if (BixolonPrinterManager.connect(context, device)) {
                                        onConnected(BixolonPrinterManager.connectedName ?: name)
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, e.message ?: "کنکشن ناکام", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(name)
                                Text(device.address, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { scan() }) { Text("دوبارہ تلاش کریں") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بند کریں") } }
    )
}
