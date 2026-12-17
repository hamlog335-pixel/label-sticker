package com.labelsticker.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class AiLabelSize(val title: String, val width: Int, val height: Int)

@Composable
fun AiStickerScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var productName by remember { mutableStateOf("") }
    var mrp by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var selectedSize by remember { mutableStateOf("30 × 19 mm") }
    var customWidth by remember { mutableStateOf("30") }
    var customHeight by remember { mutableStateOf("19") }
    var printing by remember { mutableStateOf(false) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    val todayDigits = remember { java.text.SimpleDateFormat("ddMMyy", java.util.Locale.US).format(java.util.Date()) }
    val sizes = listOf("30 × 19 mm", "38 × 28 mm", "50 × 50 mm", "Custom")

    if (showPrinterPicker) {
        PrinterConnectionDialog(
            onDismiss = { showPrinterPicker = false },
            onConnected = { name ->
                showPrinterPicker = false
                Toast.makeText(context, uiText("Printer connected: $name"), Toast.LENGTH_SHORT).show()
            }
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

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(uiText("Product details"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                    OutlinedTextField(value = productName, onValueChange = { productName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("Product name")) })
                    OutlinedTextField(value = mrp, onValueChange = { mrp = it.filter(Char::isDigit).take(8) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("M.R.P price")) })
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit).take(8) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(uiText("Purchase price")) })
                }
            }

            Text(uiText("Select sticker size"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sizes.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { size ->
                            FilterChip(
                                selected = selectedSize == size,
                                onClick = { selectedSize = size },
                                label = { Text(size) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (selectedSize == "Custom") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = customWidth, onValueChange = { customWidth = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), singleLine = true, label = { Text(uiText("Width (mm)")) })
                    OutlinedTextField(value = customHeight, onValueChange = { customHeight = it.filter(Char::isDigit).take(3) }, modifier = Modifier.weight(1f), singleLine = true, label = { Text(uiText("Height (mm)")) })
                }
            }


                    onClick = {
                        val dims = selectedDimensions(selectedSize, customWidth, customHeight)
                        val dateAndCost = (todayDigits + cost.padStart(3, '0')).toList().joinToString(" ")
                        val label = SavedLabel(
                            id = System.currentTimeMillis(),
                            text = productName.trim(),
                            width = dims.first,
                            height = dims.second,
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
                            extraObjectsJson = DesignObject.encode(listOf(DesignObject(type = "TEXT", text = dateAndCost, fontSize = 15f, bold = true, offsetY = 0.38f)))
                        )
                        printing = true
                        Thread {
                            try {
                                val result = BixolonPrinterManager.printLabel(context, label, 1)
                                context.mainExecutor.execute {
                                    printing = false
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
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !printing && productName.isNotBlank() && mrp.isNotBlank() && cost.isNotBlank() &&
                        (selectedSize != "Custom" || (customWidth.toIntOrNull() ?: 0) in 1..200 && (customHeight.toIntOrNull() ?: 0) in 1..200)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(uiText(if (printing) "Printing..." else "Print directly"))
                }
            }
        }
    }
}

private fun selectedDimensions(size: String, customWidth: String, customHeight: String): Pair<Int, Int> =
    when (size) {
        "38 × 28 mm" -> 38 to 28
        "50 × 50 mm" -> 50 to 50
        "Custom" -> (customWidth.toIntOrNull() ?: 30) to (customHeight.toIntOrNull() ?: 19)
        else -> 30 to 19
    }
