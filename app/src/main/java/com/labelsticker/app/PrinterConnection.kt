package com.labelsticker.app

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bixolon.labelprinter.BixolonLabelPrinter
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object BixolonPrinterManager {
    @Volatile private var printer: BixolonLabelPrinter? = null
    @Volatile var connectedName: String? = null
        private set

    fun isConnected(): Boolean = try { printer?.isConnected() == true } catch (_: Exception) { false }

    fun findPaired(context: android.content.Context): List<BluetoothDevice> {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw IllegalStateException("Bluetooth is not available on this phone.")

        return try {
            // Keep the Android paired-device list, including printers that are powered off.
            val devices = adapter.bondedDevices?.toMutableList() ?: mutableListOf()

            // Also run the BIXOLON discovery used by the original working list. This restores
            // nearby printer results while retaining paired printers that are currently offline.
            if (adapter.isEnabled) {
                try {
                    val sdk = printer ?: BixolonLabelPrinter(context.applicationContext).also { printer = it }
                    sdk.findBluetoothPrinters().toList().forEach { discovered ->
                        if (devices.none { it.address == discovered.address }) devices.add(discovered)
                    }
                } catch (_: Exception) {
                    // Keep the Android paired-device results even if discovery is unavailable.
                } catch (_: LinkageError) {
                    // Keep the Android paired-device results if the printer SDK is unavailable.
                }
            }

            // Keep the last selected printer visible if Android temporarily returns an empty
            // bonded-device list and the SDK discovery has not found it yet.
            val savedAddress = context.getSharedPreferences("label_sticker_designs", 0)
                .getString("printer_address", null)
            if (!savedAddress.isNullOrBlank() && devices.none { it.address == savedAddress }) {
                try {
                    devices.add(adapter.getRemoteDevice(savedAddress))
                } catch (_: IllegalArgumentException) {
                    // Ignore an invalid previously saved address.
                }
            }

            if (devices.isEmpty() && !adapter.isEnabled) {
                throw IllegalStateException("Turn on Bluetooth on your phone, then tap Search.")
            }
            devices.distinctBy { it.address }
        } catch (e: SecurityException) {
            throw IllegalStateException("Allow Nearby devices permission to show paired printers.", e)
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Could not read paired Bluetooth devices. Check Bluetooth settings.", e)
        }
    }

    fun reconnectSaved(context: android.content.Context): Boolean {
        val address = context.getSharedPreferences("label_sticker_designs", 0).getString("printer_address", null) ?: return false
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
        val device = try { adapter.bondedDevices?.firstOrNull { it.address == address } } catch (_: SecurityException) { null } ?: return false
        return connect(context, device)
    }

    fun connect(context: android.content.Context, device: BluetoothDevice): Boolean {
        // BIXOLON connects asynchronously. Wait for its connection event instead of
        // checking isConnected() immediately after calling connect().
        val connectedEvent = java.util.concurrent.atomic.AtomicBoolean(false)
        val stateChanged = java.util.concurrent.CountDownLatch(1)
        val callback = android.os.Handler(android.os.Looper.getMainLooper()) { message ->
            if (message.what == BixolonLabelPrinter.MESSAGE_STATE_CHANGE) {
                when (message.arg1) {
                    BixolonLabelPrinter.STATE_CONNECTED -> {
                        connectedEvent.set(true)
                        stateChanged.countDown()
                    }
                    BixolonLabelPrinter.STATE_NONE -> stateChanged.countDown()
                }
            }
            true
        }
        val sdk = try {
            BixolonLabelPrinter(context.applicationContext, callback, null).also {
                it.connect(device.address)
            }
        } catch (e: SecurityException) {
            throw IllegalStateException("Bluetooth permission is required. Allow Nearby devices access.", e)
        } catch (e: Exception) {
            throw IllegalStateException("Could not start printer connection: ${e.message ?: "unknown error"}", e)
        } catch (e: LinkageError) {
            throw IllegalStateException("There is a problem with the printer service.", e)
        }

        try {
            val deadline = System.currentTimeMillis() + 15_000L
            while (System.currentTimeMillis() < deadline) {
                if (connectedEvent.get() && sdk.isConnected()) break
                if (sdk.isConnected()) {
                    connectedEvent.set(true)
                    break
                }
                if (stateChanged.count == 0L && !connectedEvent.get()) {
                    throw IllegalStateException("Printer rejected the Bluetooth connection. Check that it is paired and switched on.")
                }
                Thread.sleep(250L)
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IllegalStateException("Printer connection was interrupted.", e)
        } catch (e: SecurityException) {
            throw IllegalStateException("Bluetooth permission is required. Allow Nearby devices access.", e)
        }

        if (connectedEvent.get() && sdk.isConnected()) {
            try { printer?.disconnect() } catch (_: Exception) {}
            printer = sdk
            connectedName = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
            context.getSharedPreferences("label_sticker_designs", 0).edit().putString("printer_address", device.address).apply()
            return true
        }
        try { sdk.disconnect() } catch (_: Exception) {}
        throw IllegalStateException("Printer did not respond within 15 seconds. Make sure it is paired in phone Bluetooth settings and turned on.")
    }

    fun printLabel(context: android.content.Context, label: SavedLabel, copies: Int = 1): String {
        var currentPrinter = printer
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            throw IllegalStateException("Bluetooth printer not found. Please check your printer and try again.")
        }
        if (currentPrinter == null || !isConnected()) {
            if (!reconnectSaved(context)) {
                throw IllegalStateException("Bluetooth printer not found. Please check your printer and try again.")
            }
            currentPrinter = printer
        }
        val sdk = currentPrinter ?: throw IllegalStateException("Bluetooth printer not found. Please check your printer and try again.")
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
        if (label.frameStyle > 0) {
            val inset = (2f * dpi / 25.4f).toInt().coerceAtLeast(2).toFloat()
            val framePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = if (label.frameStyle == 3) 3f else 1.2f
                pathEffect = when (label.frameStyle) {
                    4 -> android.graphics.DashPathEffect(floatArrayOf(8f, 5f), 0f)
                    5 -> android.graphics.DashPathEffect(floatArrayOf(1f, 3f), 0f)
                    else -> null
                }
            }
            canvas.drawRect(inset, inset, widthDots - inset, heightDots - inset, framePaint)
            if (label.frameStyle == 2) canvas.drawRect(inset + 5f, inset + 5f, widthDots - inset - 5f, heightDots - inset - 5f, framePaint)
            if (label.frameStyle == 6) {
                val corner = (10f * dpi / 25.4f).coerceAtLeast(8f)
                val path = android.graphics.Path().apply {
                    moveTo(inset, inset + corner); lineTo(inset, inset); lineTo(inset + corner, inset)
                    moveTo(widthDots - inset - corner, inset); lineTo(widthDots - inset, inset); lineTo(widthDots - inset, inset + corner)
                    moveTo(inset, heightDots - inset - corner); lineTo(inset, heightDots - inset); lineTo(inset + corner, heightDots - inset)
                    moveTo(widthDots - inset - corner, heightDots - inset); lineTo(widthDots - inset, heightDots - inset); lineTo(widthDots - inset, heightDots - inset - corner)
                }
                canvas.drawPath(path, framePaint)
            }
        }
        label.imageUri?.let { imagePath ->
            try {
                val source = context.contentResolver.openInputStream(android.net.Uri.parse(imagePath))?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
                if (source != null) {
                    val imageScale = label.imageScale.coerceIn(1f, 3f)
                    val baseScale = maxOf(widthDots.toFloat() / source.width, heightDots.toFloat() / source.height)
                    val drawWidth = source.width * baseScale * imageScale
                    val drawHeight = source.height * baseScale * imageScale
                    val centerX = widthDots / 2f + label.imageOffsetX.coerceIn(-1f, 1f) * widthDots
                    val centerY = heightDots / 2f + label.imageOffsetY.coerceIn(-1f, 1f) * heightDots
                    val destination = android.graphics.RectF(
                        centerX - drawWidth / 2f,
                        centerY - drawHeight / 2f,
                        centerX + drawWidth / 2f,
                        centerY + drawHeight / 2f
                    )
                    canvas.save()
                    canvas.clipRect(0, 0, widthDots, heightDots)
                    canvas.drawBitmap(source, null, destination, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
                    canvas.restore()
                    source.recycle()
                }
            } catch (e: Exception) {
                throw IllegalStateException("Could not open gallery image: ${e.message}")
            }
        }
        fun drawCode(value: String?, qr: Boolean, scale: Float, offsetX: Float, offsetY: Float) {
            if (value.isNullOrBlank()) return
            val format = if (qr) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
            val baseWidth = if (qr) (widthDots * 0.42f).toInt().coerceAtLeast(80) else (widthDots * 0.88f).toInt().coerceAtLeast(120)
            val baseHeight = if (qr) baseWidth else (heightDots * 0.32f).toInt().coerceAtLeast(45)
            val codeWidth = (baseWidth * scale.coerceIn(0.3f, 4f)).toInt().coerceAtLeast(20)
            val codeHeight = (baseHeight * scale.coerceIn(0.3f, 4f)).toInt().coerceAtLeast(20)
            val hints = hashMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
            val matrix = MultiFormatWriter().encode(value, format, codeWidth, codeHeight, hints)
            val codeBitmap = android.graphics.Bitmap.createBitmap(matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888)
            for (x in 0 until matrix.width) for (y in 0 until matrix.height) codeBitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            val centerX = widthDots / 2f + offsetX.coerceIn(-1f, 1f) * widthDots
            val centerY = heightDots / 2f + offsetY.coerceIn(-1f, 1f) * heightDots
            canvas.drawBitmap(codeBitmap, centerX - codeWidth / 2f, centerY - codeHeight / 2f, null)
            codeBitmap.recycle()
        }
        try {
            val qr = label.qrValue ?: label.codeValue?.takeIf { label.codeType == "QR" }
            val barcode = label.barcodeValue ?: label.codeValue?.takeIf { label.codeType == "BARCODE" }
            drawCode(qr, true, label.qrScale, label.qrOffsetX, label.qrOffsetY)
            drawCode(barcode, false, label.barcodeScale, label.barcodeOffsetX, label.barcodeOffsetY)
        } catch (e: Exception) {
            throw IllegalStateException("Could not generate QR code or barcode: ${e.message}")
        }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = if (label.fontFamily == "AIHD") android.graphics.Color.BLACK else android.graphics.Color.rgb(23, 35, 61)
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (label.fontSize * dpi / 160f).coerceIn(12f, heightDots * 0.65f)
            val base = when (label.fontFamily) {
                "Serif" -> android.graphics.Typeface.SERIF
                "Mono" -> android.graphics.Typeface.MONOSPACE
                else -> android.graphics.Typeface.SANS_SERIF
            }
            typeface = android.graphics.Typeface.create(base, if (label.bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        val maxWidth = widthDots * 0.9f
        while (paint.measureText(label.text) > maxWidth && paint.textSize > 8f) paint.textSize -= 1f
        val words = label.text.lines()
        val lineHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent
        val totalHeight = lineHeight * words.size
        var baseline = (heightDots - totalHeight) / 2f - paint.fontMetrics.ascent + label.textOffsetY.coerceIn(-1f, 1f) * heightDots
        words.forEach { line ->
            canvas.drawText(line, widthDots / 2f + label.textOffsetX.coerceIn(-1f, 1f) * widthDots, baseline, paint)
            baseline += lineHeight
        }
        if (!label.secondText.isNullOrBlank()) {
            val secondPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(23, 35, 61)
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = (label.secondFontSize * dpi / 160f).coerceIn(12f, heightDots * 0.65f)
                val base = when (label.fontFamily) {
                    "Serif" -> android.graphics.Typeface.SERIF
                    "Mono" -> android.graphics.Typeface.MONOSPACE
                    else -> android.graphics.Typeface.SANS_SERIF
                }
                typeface = android.graphics.Typeface.create(base, if (label.secondBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            }
            val secondLines = label.secondText.lines()
            val secondLineHeight = secondPaint.fontMetrics.descent - secondPaint.fontMetrics.ascent
            var secondBaseline = (heightDots - secondLineHeight * secondLines.size) / 2f - secondPaint.fontMetrics.ascent +
                label.secondOffsetY.coerceIn(-1f, 1f) * heightDots
            secondLines.forEach { line ->
                canvas.drawText(line, widthDots / 2f + label.secondOffsetX.coerceIn(-1f, 1f) * widthDots, secondBaseline, secondPaint)
                secondBaseline += secondLineHeight
            }
        }

        // Render every additional editor object into the same physical label bitmap.
        DesignObject.decode(label.extraObjectsJson).forEach { item ->
            val centerX = widthDots / 2f + item.offsetX.coerceIn(-1f, 1f) * widthDots
            val centerY = heightDots / 2f + item.offsetY.coerceIn(-1f, 1f) * heightDots
            if (item.type == "TEXT" && item.text.isNotBlank()) {
                val extraPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(23, 35, 61)
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = (item.fontSize * dpi / 160f).coerceIn(12f, heightDots * 0.65f)
                    val base = when (item.fontFamily) {
                        "Serif" -> android.graphics.Typeface.SERIF
                        "Mono" -> android.graphics.Typeface.MONOSPACE
                        else -> android.graphics.Typeface.SANS_SERIF
                    }
                    typeface = android.graphics.Typeface.create(base, if (item.bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                    if (item.fontFamily == "Wide" || item.fontFamily == "AIHD") {
                        val targetWidth = widthDots * if (item.fontFamily == "AIHD") 0.70f else 0.88f
                        val measuredWidth = measureText(item.text).coerceAtLeast(1f)
                        textScaleX = minOf(1f, targetWidth / measuredWidth)
                    }
                }
                val lines = item.text.lines()
                val lineHeight = extraPaint.fontMetrics.descent - extraPaint.fontMetrics.ascent
                var baseline = centerY - lineHeight * lines.size / 2f - extraPaint.fontMetrics.ascent
                lines.forEach { line ->
                    canvas.drawText(line, centerX, baseline, extraPaint)
                    baseline += lineHeight
                }
            } else if (item.type == "IMAGE" && !item.imageUri.isNullOrBlank()) {
                try {
                    val source = context.contentResolver.openInputStream(android.net.Uri.parse(item.imageUri))?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                    if (source != null) {
                        val targetSize = 72f * dpi / 160f * item.scale.coerceIn(0.2f, 4f)
                        val fitScale = minOf(targetSize / source.width, targetSize / source.height)
                        val drawWidth = source.width * fitScale
                        val drawHeight = source.height * fitScale
                        val destination = android.graphics.RectF(
                            centerX - drawWidth / 2f, centerY - drawHeight / 2f,
                            centerX + drawWidth / 2f, centerY + drawHeight / 2f
                        )
                        canvas.save()
                        canvas.clipRect(0, 0, widthDots, heightDots)
                        canvas.drawBitmap(source, null, destination, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
                        canvas.restore()
                        source.recycle()
                    }
                } catch (e: Exception) {
                    throw IllegalStateException("Could not open inserted image: ${e.message}")
                }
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
            val widthResult = sdk.setWidth(widthDots)
            if (widthResult != 0) throw IllegalStateException("Printer rejected label width. Code: $widthResult, printer error: ${sdk.getLastError()}")
            val lengthResult = sdk.setLength(heightDots, 0, mediaType, 0)
            if (lengthResult != 0) throw IllegalStateException("Printer rejected label length. Code: $lengthResult, printer error: ${sdk.getLastError()}")
            // BIXOLON drawBitmap arguments are: bitmap, x, y, width, brightness level, dithering.
            // The previous code passed label height as brightness, which prevented bitmap printing.
            val drawResult = sdk.drawBitmap(bitmap, 0, 0, widthDots, 50, label.fontFamily != "AIHD")
            if (drawResult != 0) throw IllegalStateException("Could not prepare label. Code: $drawResult, printer error: ${sdk.getLastError()}")
            if (prefs.getString("cutting_option", "Tear off") == "Cut") {
                sdk.setAutoCutter(true, prefs.getInt("auto_counting", 1).coerceAtLeast(1))
            } else {
                sdk.setAutoCutter(false, 1)
            }
            val printResult = sdk.print(setCount, copies.coerceIn(1, 999))
            if (printResult != 0) throw IllegalStateException("Print command failed. Code: $printResult")
            return "Print command sent for $copies label(s)"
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
    val scope = rememberCoroutineScope()

    fun scan() {
        if (loading) return
        scope.launch {
            loading = true
            error = null
            try {
                val found = withContext(Dispatchers.IO) {
                    withTimeout(15_000L) { BixolonPrinterManager.findPaired(context) }
                }
                devices = found
                if (devices.isEmpty()) error = "No paired Bluetooth devices found. Pair your printer in your phone's Bluetooth settings, then tap Search."
            } catch (e: TimeoutCancellationException) {
                error = "Bluetooth search timed out. Check Bluetooth and tap Search again."
            } catch (e: Exception) {
                error = e.message ?: "Could not find paired devices. Check Bluetooth settings and try again."
            } finally {
                loading = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scan() else error = "Nearby devices permission is required to show paired Bluetooth devices."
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
        shape = RoundedCornerShape(28.dp),
        containerColor = Color(0xFFEAF6FC),
        titleContentColor = Color.White,
        textContentColor = Color(0xFF34445A),
        tonalElevation = 18.dp,
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(48.dp).background(Color(0xFFD5EFFB), RoundedCornerShape(16.dp)),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color(0xFF239ED0), modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(uiText("Bluetooth Connection"), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = Color.Black, fontSize = 19.sp)
                    Text(uiText("Choose your paired label printer"), color = Color(0xFF60758A), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (loading) CircularProgressIndicator(color = Color(0xFF239ED0))
                error?.let {
                    Text(uiText(it), color = Color(0xFFFFB4AB), modifier = Modifier.fillMaxWidth().background(Color(0xFF3A2630), RoundedCornerShape(12.dp)).padding(12.dp))
                }
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(devices) { device ->
                        val name = try { device.name ?: "Unknown printer" } catch (_: SecurityException) { "Printer" }
                        Card(
                            onClick = {
                                if (loading) return@Card
                                scope.launch {
                                    loading = true
                                    error = null
                                    try {
                                        val connected = withContext(Dispatchers.IO) {
                                            withTimeout(15_000L) { BixolonPrinterManager.connect(context, device) }
                                        }
                                        if (connected) {
                                            onConnected(BixolonPrinterManager.connectedName ?: name)
                                        } else {
                                            error = "Could not connect. Turn on the printer and try again."
                                        }
                                    } catch (e: TimeoutCancellationException) {
                                        error = "The printer is not responding. Turn it on and try again."
                                    } catch (e: Exception) {
                                        error = e.message ?: "Could not connect to the printer. Please try again."
                                    } finally {
                                        loading = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(17.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB7DDF0)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color(0xFF239ED0), modifier = Modifier.size(29.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(name, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = Color(0xFF17233D))
                                    Text(device.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF60758A))
                                }
                                Text(uiText("Connect"), color = Color(0xFF239ED0), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { scan() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF239ED0), contentColor = Color.White)
            ) {
                Text(uiText("Search"), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF60758A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB8C9D6))
            ) { Text(uiText("Close"), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
        }
    )
}
