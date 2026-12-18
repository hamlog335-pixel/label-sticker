package com.labelsticker.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

@Composable
fun AiStickerScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var productName by remember { mutableStateOf("") }
    var mrp by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var selectedSize by remember { mutableStateOf("30 × 19 mm") }
    var customWidth by remember { mutableStateOf("30") }
    var customHeight by remember { mutableStateOf("19") }
    var generatedLabel by remember { mutableStateOf<SavedLabel?>(null) }
    var printing by remember { mutableStateOf(false) }
    var showPrintPreview by remember { mutableStateOf(false) }
    var copyCount by remember { mutableStateOf("1") }
    var printerConnected by remember { mutableStateOf(BixolonPrinterManager.isConnected()) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var sizeMenuExpanded by remember { mutableStateOf(false) }
    val todayDigits = remember { java.text.SimpleDateFormat("ddMMyy", java.util.Locale.US).format(java.util.Date()) }
    val sizes = listOf("30 × 19 mm", "38 × 28 mm", "50 × 50 mm", "Custom")
    val dimensions = selectedDimensions(selectedSize, customWidth, customHeight)
    val stickerBitmap = remember(generatedLabel) { generatedLabel?.let { renderAiStickerImage(it) } }

    if (showPrintPreview) {
        val label = generatedLabel
        if (label != null) {
            Dialog(
                onDismissRequest = { if (!printing) showPrintPreview = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF5FAFC),
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(uiText("Print preview"), fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { if (!printing) showPrintPreview = false }, enabled = !printing) {
                                Icon(Icons.Default.ArrowBack, contentDescription = uiText("Close preview"), tint = Color(0xFF239ED0))
                            }
                        }
                        Text(uiText("This is how your sticker will print"), color = Color.Gray, fontSize = 13.sp)
                        Column(
                            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                stickerBitmap?.let { bitmap ->
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = uiText("Sticker print preview"),
                                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                                            .aspectRatio(label.width.toFloat() / label.height.toFloat()),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(uiText("Sticker size: $selectedSize"), color = Color.Gray)
                        }
                        OutlinedTextField(
                            value = copyCount,
                            onValueChange = { copyCount = it.filter(Char::isDigit).take(3) },
                            label = { Text(uiText("Number of copies")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            Text(
                                uiText(if (printerConnected && BixolonPrinterManager.isConnected()) "Printer connected" else "Printer not connected"),
                                color = if (printerConnected && BixolonPrinterManager.isConnected()) Color(0xFF15803D) else Color(0xFFB45309),
                                fontSize = 12.sp
                            )
                            TextButton(onClick = { showPrinterPicker = true }) {
                                Icon(Icons.Default.Bluetooth, contentDescription = null)
                                Text(uiText("Connect printer"))
                            }
                        }
                        Button(
                            enabled = !printing && (copyCount.toIntOrNull() ?: 0) in 1..999 &&
                                printerConnected && BixolonPrinterManager.isConnected(),
                            onClick = {
                                val count = copyCount.toIntOrNull()?.coerceIn(1, 999) ?: 1
                                printing = true
                                Thread {
                                    try {
                                        val result = BixolonPrinterManager.printLabel(context, label, count)
                                        context.mainExecutor.execute {
                                            printing = false
                                            showPrintPreview = false
                                            Toast.makeText(context, uiText(result), Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        val message = e.message?.takeIf { it.isNotBlank() } ?: "Printing failed"
                                        context.mainExecutor.execute {
                                            printing = false
                                            Toast.makeText(context, uiText(message), Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }.start()
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(uiText(if (printing) "Printing..." else "Print sticker"), fontSize = 17.sp)
                        }
                        TextButton(
                            onClick = { showPrintPreview = false },
                            enabled = !printing,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(uiText("Cancel")) }
                    }
                }
            }
        }
    }

    if (showPrinterPicker) {
        PrinterConnectionDialog(
            onDismiss = { showPrinterPicker = false },
            onConnected = { name ->
                showPrinterPicker = false
                printerConnected = true
                Toast.makeText(context, uiText("Printer connected: $name"), Toast.LENGTH_SHORT).show()
            }
        )
    }


    fun clearForm() {
        productName = ""
        mrp = ""
        cost = ""
        selectedSize = "30 × 19 mm"
        customWidth = "30"
        customHeight = "19"
        generatedLabel = null
    }

    fun generateLabel(): SavedLabel {
        val dateAndCost = "$todayDigits$cost"
        return SavedLabel(
            id = System.currentTimeMillis(),
            text = productName.trim(),
            width = dimensions.first,
            height = dimensions.second,
            fontSize = 19f,
            bold = true,
            colorIndex = 0,
            textOffsetY = -0.38f,
            secondText = "M.R.P $mrp",
            secondFontSize = 16f,
            secondOffsetY = -0.15f,
            barcodeValue = "123456789012",
            barcodeScale = 0.75f,
            barcodeOffsetY = 0.12f,
            extraObjectsJson = DesignObject.encode(
                listOf(DesignObject(type = "TEXT", text = dateAndCost.toList().joinToString(" "), fontSize = 9f, bold = true, fontFamily = "Wide", offsetY = 0.42f))
            )
        )
    }

    Column(Modifier.fillMaxSize().background(Color(0xFFF5FAFC))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = Color(0xFF239ED0)) }
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF239ED0), modifier = Modifier.size(25.dp))
            Spacer(Modifier.width(8.dp))
            Text(uiText("AI Sticker"), fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showPrinterPicker = true }) { Icon(Icons.Default.Bluetooth, contentDescription = uiText("Bluetooth"), tint = Color(0xFF239ED0)) }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(uiText("Product details"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                    OutlinedTextField(value = productName, onValueChange = { productName = it; generatedLabel = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("Product name")) })
                    OutlinedTextField(value = mrp, onValueChange = { mrp = it.filter(Char::isDigit).take(8); generatedLabel = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("M.R.P price")) })
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit).take(8); generatedLabel = null }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("Purchase price")) })
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(uiText("Sticker size"), fontWeight = FontWeight.SemiBold, color = Color(0xFF17233D), fontSize = 13.sp)
                    Text(uiText("Selected: $selectedSize"), color = Color(0xFF239ED0), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Box {
                    OutlinedButton(onClick = { sizeMenuExpanded = true }, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp), shape = RoundedCornerShape(10.dp)) {
                        Text(uiText("Change size"), fontSize = 12.sp)
                        Spacer(Modifier.width(4.dp))
                        Text("•••", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(expanded = sizeMenuExpanded, onDismissRequest = { sizeMenuExpanded = false }) {
                        sizes.forEach { size ->
                            DropdownMenuItem(
                                text = { Text(uiText(size)) },
                                onClick = { selectedSize = size; generatedLabel = null; sizeMenuExpanded = false },
                                trailingIcon = { if (selectedSize == size) Text("✓", color = Color(0xFF239ED0), fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                }
            }

            if (selectedSize == "Custom") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = customWidth, onValueChange = { customWidth = it.filter(Char::isDigit).take(3); generatedLabel = null }, modifier = Modifier.weight(1f), singleLine = true, label = { Text(uiText("Width (mm)")) })
                    OutlinedTextField(value = customHeight, onValueChange = { customHeight = it.filter(Char::isDigit).take(3); generatedLabel = null }, modifier = Modifier.weight(1f), singleLine = true, label = { Text(uiText("Height (mm)")) })
                }
            }

            Button(
                onClick = { generatedLabel = generateLabel() },
                modifier = Modifier.fillMaxWidth(),
                enabled = productName.isNotBlank() && mrp.isNotBlank() && cost.isNotBlank() && dimensions.first in 1..200 && dimensions.second in 1..200,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text(uiText("Generate sticker"))
            }

            generatedLabel?.let { label ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        stickerBitmap?.let { bitmap ->
                            Image(bitmap = bitmap.asImageBitmap(), contentDescription = uiText("Sticker image preview"), modifier = Modifier.fillMaxWidth().aspectRatio(label.width.toFloat() / label.height.toFloat()), contentScale = ContentScale.Fit)
                        }
                        Text(uiText("Preview • $selectedSize"), color = Color.Gray, fontSize = 10.sp)
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val bitmap = stickerBitmap ?: renderAiStickerImage(label)
                                saveAiStickerImage(context, bitmap)
                                LabelStorage.save(context, label)
                                Toast.makeText(context, uiText("Sticker image saved to gallery"), Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, uiText("Image save failed: ${e.message}"), Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.weight(0.85f).height(42.dp),
                        contentPadding = PaddingValues(horizontal = 3.dp, vertical = 3.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = uiText("Save"), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(uiText("Save"), fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { copyCount = "1"; printerConnected = BixolonPrinterManager.isConnected(); showPrintPreview = true },
                        modifier = Modifier.weight(1.5f).height(54.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(uiText("Print"), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { clearForm() },
                        modifier = Modifier.weight(0.85f).height(42.dp),
                        contentPadding = PaddingValues(horizontal = 3.dp, vertical = 3.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = uiText("Clear"), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(uiText("Clear"), fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun renderAiStickerImage(label: SavedLabel): Bitmap {
    val dpi = 406f
    val w = (label.width / 25.4f * dpi).toInt().coerceAtLeast(1)
    val h = (label.height / 25.4f * dpi).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    fun centered(text: String, size: Float, y: Float, bold: Boolean = true) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textAlign = Paint.Align.CENTER
            textSize = size * dpi / 160f
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        while (p.measureText(text) > w * 0.90f && p.textSize > 7f) p.textSize -= 1f
        canvas.drawText(text, w / 2f, y, p)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK; textAlign = Paint.Align.CENTER
        textSize = (label.fontSize * dpi / 160f).coerceIn(12f, h * 0.24f)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    while (titlePaint.measureText(label.text) > w * 0.90f && titlePaint.textSize > 8f) titlePaint.textSize -= 1f
    canvas.drawText(label.text, w / 2f, h * 0.24f - titlePaint.ascent() / 2f, titlePaint)
    val mrpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK; textAlign = Paint.Align.CENTER
        textSize = (label.secondFontSize * dpi / 160f).coerceIn(10f, h * 0.18f)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    while (mrpPaint.measureText(label.secondText.orEmpty()) > w * 0.90f && mrpPaint.textSize > 7f) mrpPaint.textSize -= 1f
    canvas.drawText(label.secondText.orEmpty(), w / 2f, h * 0.42f - mrpPaint.ascent() / 2f, mrpPaint)
    label.barcodeValue?.takeIf { it.isNotBlank() }?.let { value ->
        val bw = (w * 0.82f).toInt().coerceAtLeast(40)
        val bh = (h * 0.32f).toInt().coerceAtLeast(20)
        val matrix = MultiFormatWriter().encode(value, BarcodeFormat.CODE_128, bw, bh, hashMapOf(EncodeHintType.MARGIN to 1))
        val code = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (x in 0 until matrix.width) for (y in 0 until matrix.height) code.setPixel(x, y, if (matrix[x,y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        canvas.drawBitmap(code, (w-code.width)/2f, h*0.46f, null)
        code.recycle()
    }
    val formula = DesignObject.decode(label.extraObjectsJson).firstOrNull { it.type == "TEXT" }?.text.orEmpty()
    if (formula.isNotBlank()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK; textAlign = Paint.Align.CENTER
            textSize = (15f * dpi / 160f).coerceAtLeast(8f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val target = w * 0.54f
        val measured = p.measureText(formula).coerceAtLeast(1f)
        p.textScaleX = target / measured
        p.style = Paint.Style.FILL_AND_STROKE
        p.strokeWidth = 0.65f
        val baseline = h * 0.85f
        canvas.drawText(formula, w / 2f, baseline, p)
    }
    return bitmap
}

private fun saveAiStickerImage(context: android.content.Context, bitmap: Bitmap) {
    val name = "AI_Sticker_${System.currentTimeMillis()}.png"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Sticker Print Pro")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw IllegalStateException("Could not create image file")
    context.contentResolver.openOutputStream(uri)?.use { output ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) throw IllegalStateException("Could not write PNG image")
    } ?: throw IllegalStateException("Could not open image file")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        context.contentResolver.update(uri, done, null, null)
    }
}

private fun selectedDimensions(size: String, customWidth: String, customHeight: String): Pair<Int, Int> =
    when (size) {
        "38 × 28 mm" -> 38 to 28
        "50 × 50 mm" -> 50 to 50
        "Custom" -> (customWidth.toIntOrNull() ?: 0) to (customHeight.toIntOrNull() ?: 0)
        else -> 30 to 19
    }

private fun makeAiBarcodePreview(value: String): Bitmap? {
    return try {
        val hints = hashMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1)
        val matrix = MultiFormatWriter().encode(value, BarcodeFormat.CODE_128, 560, 140, hints)
        Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also { bitmap ->
            for (x in 0 until matrix.width) for (y in 0 until matrix.height) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    } catch (_: Exception) {
        null
    }
}
