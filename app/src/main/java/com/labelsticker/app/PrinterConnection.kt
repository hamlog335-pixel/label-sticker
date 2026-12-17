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
        label.imageUri?.let { imagePath ->
            try {
                val source = context.contentResolver.openInputStream(android.net.Uri.parse(imagePath))?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
                if (source != null) {
                    val scale = minOf(widthDots.toFloat() / source.width, heightDots.toFloat() / source.height)
                    val drawWidth = source.width * scale
                    val drawHeight = source.height * scale
                    val destination = android.graphics.RectF(
                        (widthDots - drawWidth) / 2f,
                        (heightDots - drawHeight) / 2f,
                        (widthDots + drawWidth) / 2f,
                        (heightDots + drawHeight) / 2f
                    )
                    canvas.drawBitmap(source, null, destination, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
                    source.recycle()
                }
            } catch (e: Exception) {
                throw IllegalStateException("گیلری کی تصویر نہیں کھل سکی: ${e.message}")
            }
        }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(23, 35, 61)
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = (label.fontSize * dpi / 160f).coerceIn(12f, heightDots * 0.65f)
            typeface = if (label.bold) android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD) else android.graphics.Typeface.DEFAULT
        }
        val maxWidth = widthDots * 0.9f
        while (paint.measureText(label.text) > maxWidth && paint.textSize > 8f) paint.textSize -= 1f
        val words = label.text.lines()
        val lineHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent
        val totalHeight = lineHeight * words.size
        var baseline = (heightDots - totalHeight) / 2f - paint.fontMetrics.ascent
        words.forEach { line ->
            canvas.drawText(line, widthDots / 2f, baseline, paint)
            baseline += lineHeight
        }
        try {
            sdk.clearBuffer()
            sdk.setWidth(widthDots)
            sdk.setLength(heightDots, 0, 0, BixolonLabelPrinter.MEDIA_TYPE_GAP)
            val drawResult = sdk.drawBitmap(bitmap, 0, 0, widthDots, heightDots, true)
            if (drawResult != 0) throw IllegalStateException("لیبل تیار نہیں ہو سکا، کوڈ: $drawResult")
            val printResult = sdk.print(1, copies.coerceIn(1, 999))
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
