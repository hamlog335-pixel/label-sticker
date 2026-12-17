package com.labelsticker.app

import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.Edit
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
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

@Composable
fun AiStickerScreen(onBack: () -> Unit, onEdit: (SavedLabel) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var productName by remember { mutableStateOf("") }
    var mrp by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var selectedSize by remember { mutableStateOf("30 × 19 mm") }
    var customWidth by remember { mutableStateOf("30") }
    var customHeight by remember { mutableStateOf("19") }
    var generatedLabel by remember { mutableStateOf<SavedLabel?>(null) }
    var printing by remember { mutableStateOf(false) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var sizeMenuExpanded by remember { mutableStateOf(false) }
    val todayDigits = remember { java.text.SimpleDateFormat("ddMMyy", java.util.Locale.US).format(java.util.Date()) }
    val sizes = listOf("30 × 19 mm", "38 × 28 mm", "50 × 50 mm", "Custom")
    val dimensions = selectedDimensions(selectedSize, customWidth, customHeight)
    val barcodeBitmap = remember(generatedLabel?.barcodeValue) { generatedLabel?.barcodeValue?.let { makeAiBarcodePreview(it) } }

    if (showPrinterPicker) {
        PrinterConnectionDialog(
            onDismiss = { showPrinterPicker = false },
            onConnected = { name ->
                showPrinterPicker = false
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
            fontSize = 28f,
            bold = true,
            colorIndex = 0,
            textOffsetY = -0.30f,
            secondText = "M.R.P $mrp",
            secondFontSize = 22f,
            secondOffsetY = -0.12f,
            barcodeValue = "123456789012",
            barcodeScale = 1f,
            barcodeOffsetY = 0.12f,
            extraObjectsJson = DesignObject.encode(
                listOf(DesignObject(type = "TEXT", text = dateAndCost.toList().joinToString(" "), fontSize = 15f, bold = true, offsetY = 0.38f))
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
                        Text(label.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.Black, maxLines = 2)
                        Text(label.secondText.orEmpty(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        barcodeBitmap?.let {
                            Image(bitmap = it.asImageBitmap(), contentDescription = uiText("Barcode preview"), modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp), contentScale = ContentScale.FillBounds)
                        }
                        Text(todayDigits.toList().joinToString(" ") + cost.toList().joinToString(" ", prefix = " "), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text(uiText("Preview • $selectedSize"), color = Color.Gray, fontSize = 10.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (printing) return@OutlinedButton
                            printing = true
                            Thread {
                                try {
                                    val result = BixolonPrinterManager.printLabel(context, label, 1)
                                    context.mainExecutor.execute { printing = false; Toast.makeText(context, uiText(result), Toast.LENGTH_LONG).show() }
                                } catch (e: Exception) {
                                    val message = e.message?.takeIf { it.isNotBlank() } ?: "Printing failed"
                                    context.mainExecutor.execute { printing = false; Toast.makeText(context, uiText(message), Toast.LENGTH_LONG).show() }
                                }
                            }.start()
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                        enabled = !printing
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(uiText(if (printing) "Printing" else "Print"), fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { LabelStorage.save(context, label); Toast.makeText(context, uiText("Sticker saved"), Toast.LENGTH_SHORT).show() },
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(uiText("Save"), fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onEdit(label) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(uiText("Editor"), fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { clearForm() },
                        modifier = Modifier.weight(1f).height(46.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(uiText("Clear"), fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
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
