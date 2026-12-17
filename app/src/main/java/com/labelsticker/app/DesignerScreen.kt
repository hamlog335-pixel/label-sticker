package com.labelsticker.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class LabelSize(val title: String, val width: Int, val height: Int)

@Composable
fun DesignerScreen(onBack: () -> Unit, initialLabel: SavedLabel? = null) {
    val context = LocalContext.current
    val sizes = listOf(
        LabelSize("38 × 28 mm", 38, 28),
        LabelSize("30 × 19 mm", 30, 19),
        LabelSize("28 × 38 mm", 28, 38),
        LabelSize("50 × 50 mm", 50, 50),
        LabelSize("40 × 30 mm", 40, 30),
        LabelSize("50 × 30 mm", 50, 30),
        LabelSize("60 × 40 mm", 60, 40)
    )
    var selectedSize by remember(initialLabel) { mutableIntStateOf(initialLabel?.let { sizes.indexOfFirst { s -> s.width == it.width && s.height == it.height }.coerceAtLeast(0) } ?: sizes.indexOfFirst { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 38) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 28) }.coerceAtLeast(0)) }
    var customSize by remember(initialLabel) { mutableStateOf(if (initialLabel != null) sizes.none { it.width == initialLabel.width && it.height == initialLabel.height } else sizes.none { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 38) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 28) }) }
    var customWidth by remember(initialLabel) { mutableStateOf(initialLabel?.width?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 38).toString()) }
    var customHeight by remember(initialLabel) { mutableStateOf(initialLabel?.height?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 28).toString()) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel?.text ?: "My Label") }
    var fontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.fontSize ?: 22f) }
    var bold by remember(initialLabel) { mutableStateOf(initialLabel?.bold ?: true) }
    var selectedColor by remember(initialLabel) { mutableIntStateOf(initialLabel?.colorIndex?.coerceIn(0, 3) ?: 0) }
    var imageUri by remember(initialLabel) { mutableStateOf(initialLabel?.imageUri) }
    var imageScale by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageScale ?: 1f) }
    var imageOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetX ?: 0f) }
    var imageOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetY ?: 0f) }
    var labelImage by remember(imageUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showPrintPreview by remember { mutableStateOf(false) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var quantityText by remember { mutableStateOf("1") }
    var printing by remember { mutableStateOf(false) }
    var frameStyle by remember(initialLabel) { mutableIntStateOf(initialLabel?.frameStyle ?: 0) }
    var elements by remember(initialLabel) { mutableStateOf(initialLabel?.resolvedElements() ?: listOf(LabelElement(type = ElementType.TEXT, content = initialLabel?.text ?: "My Label"))) }
    var selectedElementId by remember { mutableStateOf(elements.firstOrNull()?.id) }
    val selectedElement = elements.firstOrNull { it.id == selectedElementId }
    fun updateSelected(transform: (LabelElement) -> LabelElement) {
        elements = elements.map { if (it.id == selectedElementId) transform(it) else it }
    }
    val colors = listOf(Color.White, Color(0xFFFFF3CD), Color(0xFFEAF2FF), Color(0xFFE8F5E9))
    val names = listOf("سفید", "کریم", "ہلکا نیلا", "ہلکا سبز")
    val width = if (customSize) customWidth.toIntOrNull() ?: 0 else sizes[selectedSize].width
    val height = if (customSize) customHeight.toIntOrNull() ?: 0 else sizes[selectedSize].height
    val safeRatio = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.05f, 20f) else 1f
    val currentLabel = SavedLabel(initialLabel?.id ?: System.currentTimeMillis(), labelText, width, height, fontSize, bold, selectedColor, imageUri, imageScale, imageOffsetX, imageOffsetY, frameStyle, elements)

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            imageUri = uri.toString()
            val item = LabelElement(type = ElementType.IMAGE, content = uri.toString(), layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
            elements = elements + item
            selectedElementId = item.id
        }
    }

    LaunchedEffect(imageUri) {
        labelImage = if (imageUri == null) null else try {
            context.contentResolver.openInputStream(android.net.Uri.parse(imageUri))?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null }
    }

    BackHandler(enabled = showPrintPreview) { showPrintPreview = false }

    if (showPrinterPicker) {
        PrinterConnectionDialog(onDismiss = { showPrinterPicker = false }, onConnected = { showPrinterPicker = false; Toast.makeText(context, "پرنٹر منسلک ہوگیا: $it", Toast.LENGTH_SHORT).show() })
    }

    if (showPrintPreview) {
        AlertDialog(
            onDismissRequest = { if (!printing) showPrintPreview = false },
            title = { Row(verticalAlignment = Alignment.CenterVertically) { Text("پرنٹ سے پہلے جائزہ", modifier = Modifier.weight(1f)); IconButton(onClick = { showPrinterPicker = true }) { Icon(Icons.Default.Bluetooth, contentDescription = "Bluetooth") } } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth().aspectRatio(safeRatio).background(colors[selectedColor], RoundedCornerShape(6.dp)).then(if (frameStyle == 0) Modifier else Modifier.border(if (frameStyle == 2) 3.dp else 1.dp, Color(0xFF17233D), RoundedCornerShape(if (frameStyle == 5) 0.dp else 6.dp))), contentAlignment = Alignment.Center) {
                                LabelElementsPreview(elements, null, onSelect = {}, onMove = { _, _, _ -> })
                            }
                        }
                    }
                    Text("سائز: $width × $height ملی میٹر")
                    OutlinedTextField(value = quantityText, onValueChange = { quantityText = it.filter(Char::isDigit).take(4) }, label = { Text("کتنے اسٹیکر پرنٹ کرنے ہیں؟") }, singleLine = true)
                    if (width !in 1..200 || height !in 1..200) Text("سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(enabled = !printing && width in 1..200 && height in 1..200 && (quantityText.toIntOrNull() ?: 0) in 1..999, onClick = {
                    if (!BixolonPrinterManager.isConnected()) {
                        showPrinterPicker = true
                    } else {
                    printing = true
                    val copies = quantityText.toInt()
                    Thread {
                        try {
                            val result = BixolonPrinterManager.printLabel(context, currentLabel, copies)
                            context.mainExecutor.execute { printing = false; showPrintPreview = false; Toast.makeText(context, result, Toast.LENGTH_LONG).show() }
                        } catch (e: Exception) {
                            context.mainExecutor.execute { printing = false; Toast.makeText(context, e.message ?: "پرنٹنگ ناکام", Toast.LENGTH_LONG).show() }
                        }
                    }.start()
                    }
                }) { Text(if (printing) "پرنٹ ہو رہا ہے..." else "پرنٹ کریں") }
                }
            },
            dismissButton = {}
        )
    }

    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9FD)).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1765E8)) }
            Text(if (initialLabel == null) "نیا لیبل ڈیزائن کریں" else "ڈیزائن میں ترمیم کریں", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
        }
        Text("پیش منظر", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().aspectRatio(safeRatio).clip(RoundedCornerShape(8.dp)).background(colors[selectedColor], RoundedCornerShape(8.dp)).then(if (frameStyle == 0) Modifier else Modifier.border(if (frameStyle == 2) 3.dp else 1.dp, Color(0xFF17233D), RoundedCornerShape(if (frameStyle == 5) 0.dp else 8.dp))), contentAlignment = Alignment.Center) {
                    LabelElementsPreview(elements, selectedElementId, onSelect = { selectedElementId = it }, onMove = { id, dx, dy ->
                        elements = elements.map { if (it.id == id) it.copy(x = (it.x + dx).coerceIn(0f, 1f), y = (it.y + dy).coerceIn(0f, 1f)) else it }
                    })
                }
            }
        }
        Text("لیبل کا سائز", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            sizes.take(3).forEachIndexed { index, size -> FilterChip(selected = !customSize && selectedSize == index, onClick = { selectedSize = index; customSize = false }, label = { Text(size.title, fontSize = 10.sp) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            sizes.drop(3).forEachIndexed { index, size -> FilterChip(selected = !customSize && selectedSize == index + 3, onClick = { selectedSize = index + 3; customSize = false }, label = { Text(size.title, fontSize = 10.sp) }) }
            FilterChip(selected = customSize, onClick = { customSize = true }, label = { Text("اپنا سائز") })
        }
        if (customSize) {
            Text("اپنی مرضی کا سائز (ملی میٹر)", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = customWidth, onValueChange = { customWidth = it.filter(Char::isDigit).take(3) }, label = { Text("چوڑائی") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = customHeight, onValueChange = { customHeight = it.filter(Char::isDigit).take(3) }, label = { Text("اونچائی") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            if ((customWidth.isNotEmpty() && customWidth.toIntOrNull() !in 1..200) || (customHeight.isNotEmpty() && customHeight.toIntOrNull() !in 1..200)) {
                Text("سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", color = MaterialTheme.colorScheme.error)
            }
        }
        OutlinedButton(onClick = { galleryLauncher.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (imageUri == null) "گیلری سے تصویر شامل کریں" else "تصویر تبدیل کریں")
        }
        if (imageUri != null) {
            Text("تصویر کی ایڈیٹنگ", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Zoom", modifier = Modifier.weight(1f)); Text("${(imageScale * 100).toInt()}%") }
            Slider(value = imageScale, onValueChange = { imageScale = it }, valueRange = 1f..3f)
            Text("تصویر دائیں بائیں")
            Slider(value = imageOffsetX, onValueChange = { imageOffsetX = it }, valueRange = -1f..1f)
            Text("تصویر اوپر نیچے")
            Slider(value = imageOffsetY, onValueChange = { imageOffsetY = it }, valueRange = -1f..1f)
            TextButton(onClick = { imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f }) { Text("تصویر کی جگہ بحال کریں") }
            TextButton(onClick = { imageUri = null; imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f }) { Text("تصویر ہٹا دیں") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("اپنا متن لکھیں", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
            TextButton(onClick = {
                val date = java.text.SimpleDateFormat("dd MM yy", java.util.Locale.getDefault()).format(java.util.Date())
                val item = LabelElement(type = ElementType.DATE, content = date, layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
                elements = elements + item
                selectedElementId = item.id
            }) { Icon(Icons.Default.Add, contentDescription = null); Text("تاریخ") }
        }
        OutlinedTextField(value = selectedElement?.takeIf { it.type != ElementType.IMAGE }?.content ?: labelText, onValueChange = { value ->
            val target = selectedElement?.takeIf { it.type != ElementType.IMAGE } ?: elements.firstOrNull { it.type == ElementType.TEXT }
            if (target != null) {
                elements = elements.map { if (it.id == target.id) it.copy(content = value) else it }
                if (target.type == ElementType.TEXT) labelText = value
            } else {
                labelText = value
                val item = LabelElement(type = ElementType.TEXT, content = value, layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
                elements = elements + item
                selectedElementId = item.id
            }
        }, modifier = Modifier.fillMaxWidth(), minLines = 2, placeholder = { Text("یہاں متن یا کوڈ لکھیں") })
        Text("اشیاء", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = {
                val item = LabelElement(type = ElementType.QR, content = "https://", width = .45f, height = .7f, layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
                elements = elements + item; selectedElementId = item.id
            }, modifier = Modifier.weight(1f)) { Text("QR شامل کریں") }
            OutlinedButton(onClick = {
                val item = LabelElement(type = ElementType.BARCODE, content = "123456789", width = .8f, height = .35f, layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
                elements = elements + item; selectedElementId = item.id
            }, modifier = Modifier.weight(1f)) { Text("بارکوڈ شامل کریں") }
        }
        elements.sortedByDescending { it.layer }.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = selectedElementId == item.id, onClick = { selectedElementId = item.id }, label = { Text(when(item.type) { ElementType.DATE -> "تاریخ: ${item.content}"; ElementType.IMAGE -> "تصویر"; ElementType.QR -> "QR"; ElementType.BARCODE -> "بارکوڈ"; else -> item.content.take(18) }) })
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    val copy = item.copy(id = System.nanoTime(), x = (item.x + .04f).coerceAtMost(.95f), y = (item.y + .04f).coerceAtMost(.95f), layer = (elements.maxOfOrNull { it.layer } ?: 0) + 1)
                    elements = elements + copy; selectedElementId = copy.id
                }) { Text("نقل") }
                TextButton(onClick = {
                    elements = elements.filterNot { it.id == item.id }
                    if (item.type == ElementType.TEXT && elements.none { it.type == ElementType.TEXT }) labelText = ""
                    if (item.type == ElementType.IMAGE && elements.none { it.type == ElementType.IMAGE }) imageUri = null
                    if (selectedElementId == item.id) selectedElementId = elements.firstOrNull()?.id
                }) { Text("حذف") }
            }
        }
        if (selectedElement != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("اوپر", "نیچے", "بائیں", "دائیں").forEachIndexed { i, title ->
                    OutlinedButton(onClick = { updateSelected { e -> when(i) { 0 -> e.copy(y=(e.y-.03f).coerceAtLeast(0f)); 1 -> e.copy(y=(e.y+.03f).coerceAtMost(1f)); 2 -> e.copy(x=(e.x-.03f).coerceAtLeast(0f)); else -> e.copy(x=(e.x+.03f).coerceAtMost(1f)) } } }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(2.dp)) { Text(title, fontSize = 10.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { updateSelected { it.copy(rotation = it.rotation - 15f) } }, modifier = Modifier.weight(1f)) { Text("گھمائیں") }
                OutlinedButton(onClick = { updateSelected { it.copy(flipX = !it.flipX) } }, modifier = Modifier.weight(1f)) { Text("افقی آئینہ") }
                OutlinedButton(onClick = { updateSelected { it.copy(flipY = !it.flipY) } }, modifier = Modifier.weight(1f)) { Text("عمودی آئینہ") }
            }
            Text("چوڑائی")
            Slider(value = selectedElement.width.coerceIn(.05f, 1f), onValueChange = { v -> updateSelected { it.copy(width = v) } }, valueRange = .05f..1f)
            Text("اونچائی")
            Slider(value = selectedElement.height.coerceIn(.05f, 1f), onValueChange = { v -> updateSelected { it.copy(height = v) } }, valueRange = .05f..1f)
            if (selectedElement.type == ElementType.IMAGE) {
                Text("تصویر کا کراپ — بائیں")
                Slider(value = selectedElement.cropLeft, onValueChange = { v -> updateSelected { it.copy(cropLeft = v.coerceAtMost(1f - it.cropWidth)) } }, valueRange = 0f..0.8f)
                Text("تصویر کا کراپ — اوپر")
                Slider(value = selectedElement.cropTop, onValueChange = { v -> updateSelected { it.copy(cropTop = v.coerceAtMost(1f - it.cropHeight)) } }, valueRange = 0f..0.8f)
                Text("کراپ کی چوڑائی")
                Slider(value = selectedElement.cropWidth.coerceIn(.2f, 1f - selectedElement.cropLeft), onValueChange = { v -> updateSelected { it.copy(cropWidth = v) } }, valueRange = .2f..(1f - selectedElement.cropLeft).coerceAtLeast(.2f))
                Text("کراپ کی اونچائی")
                Slider(value = selectedElement.cropHeight.coerceIn(.2f, 1f - selectedElement.cropTop), onValueChange = { v -> updateSelected { it.copy(cropHeight = v) } }, valueRange = .2f..(1f - selectedElement.cropTop).coerceAtLeast(.2f))
                TextButton(onClick = { updateSelected { it.copy(cropLeft = 0f, cropTop = 0f, cropWidth = 1f, cropHeight = 1f) } }) { Text("پوری تصویر استعمال کریں") }
            }
            OutlinedButton(onClick = {
                val ordered = elements.sortedBy { it.layer }
                val index = ordered.indexOfFirst { it.id == selectedElementId }
                if (index >= 0 && index < ordered.lastIndex) {
                    val current = ordered[index]
                    val next = ordered[index + 1]
                    elements = elements.map { when (it.id) {
                        current.id -> it.copy(layer = next.layer)
                        next.id -> it.copy(layer = current.layer)
                        else -> it
                    } }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("منتخب چیز کو ایک درجہ آگے لائیں") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("متن کا سائز", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${fontSize.toInt()} sp", color = Color(0xFF1765E8), fontWeight = FontWeight.Bold)
        }
        Slider(value = selectedElement?.fontSize ?: fontSize, onValueChange = { value ->
            fontSize = value
            selectedElement?.let { target -> updateSelected { it.copy(fontSize = value) } }
        }, valueRange = 10f..40f)
        Row(verticalAlignment = Alignment.CenterVertically) { Text("موٹا متن", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium); Switch(checked = selectedElement?.bold ?: bold, onCheckedChange = { value ->
                bold = value
                selectedElement?.let { updateSelected { it.copy(bold = value) } }
            }) }
        Text("فریم ڈیزائن", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("بغیر فریم", "سادہ", "موٹا", "ڈبل", "نقطے", "کونے").forEachIndexed { index, title -> FilterChip(selected = frameStyle == index, onClick = { frameStyle = index }, label = { Text(title, fontSize = 10.sp) }) }
        }
        Text("پس منظر کا رنگ", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            colors.forEachIndexed { index, color -> FilterChip(selected = selectedColor == index, onClick = { selectedColor = index }, label = { Text(names[index], fontSize = 11.sp) }, leadingIcon = { Box(Modifier.size(13.dp).background(color, RoundedCornerShape(50))) }) }
        }
        Button(onClick = {
            if (width !in 1..200 || height !in 1..200) Toast.makeText(context, "سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", Toast.LENGTH_SHORT).show()
            else { quantityText = "1"; showPrintPreview = true }
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Print, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("پیش منظر دیکھیں اور پرنٹ کریں", fontWeight = FontWeight.Bold)
        }
        Button(onClick = {
            if (width !in 1..200 || height !in 1..200) Toast.makeText(context, "سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", Toast.LENGTH_SHORT).show()
            else {
                LabelStorage.save(context, currentLabel)
                context.getSharedPreferences("label_sticker_designs", 0).edit().putString("last_text", labelText).putInt("last_width", width).putInt("last_height", height).putFloat("last_font_size", fontSize).putBoolean("last_bold", bold).putInt("last_color", selectedColor).apply()
                Toast.makeText(context, "ڈیزائن محفوظ ہوگیا", Toast.LENGTH_SHORT).show()
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Check, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("ڈیزائن محفوظ کریں", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LabelElementsPreview(elements: List<LabelElement>, selectedId: Long?, onSelect: (Long) -> Unit, onMove: (Long, Float, Float) -> Unit) {
    val context = LocalContext.current
    val imageBitmaps = remember(elements.filter { it.type == ElementType.IMAGE }.map { it.content }) {
        elements.filter { it.type == ElementType.IMAGE }.mapNotNull { element ->
            runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(element.content))?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()?.let { element.content to it }
        }.toMap()
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        elements.sortedBy { it.layer }.forEach { element ->
            val itemModifier = Modifier
                .align(Alignment.Center)
                .offset(x = maxWidth * (element.x - .5f), y = maxHeight * (element.y - .5f))
                .width(maxWidth * element.width.coerceIn(.05f, 1f))
                .height(maxHeight * element.height.coerceIn(.05f, 1f))
                .then(if (selectedId == element.id) Modifier.border(1.dp, Color(0xFF1765E8)) else Modifier)
                .clickable { onSelect(element.id) }
                .pointerInput(element.id, element.x, element.y) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) onMove(element.id, dragAmount.x / size.width, dragAmount.y / size.height)
                    }
                }
                .graphicsLayer {
                    rotationZ = element.rotation
                    scaleX = if (element.flipX) -1f else 1f
                    scaleY = if (element.flipY) -1f else 1f
                }
            when (element.type) {
                ElementType.IMAGE -> imageBitmaps[element.content]?.let { bitmap ->
                    val cropped = remember(bitmap, element.cropLeft, element.cropTop, element.cropWidth, element.cropHeight) {
                        val left = (bitmap.width * element.cropLeft).toInt().coerceIn(0, bitmap.width - 1)
                        val top = (bitmap.height * element.cropTop).toInt().coerceIn(0, bitmap.height - 1)
                        val w = (bitmap.width * element.cropWidth).toInt().coerceIn(1, bitmap.width - left)
                        val h = (bitmap.height * element.cropHeight).toInt().coerceIn(1, bitmap.height - top)
                        android.graphics.Bitmap.createBitmap(bitmap, left, top, w, h)
                    }
                    Image(cropped.asImageBitmap(), null, modifier = itemModifier, contentScale = ContentScale.Fit)
                }
                ElementType.TEXT, ElementType.DATE -> Text(element.content, color = Color(element.color),
                    fontSize = element.fontSize.sp, fontWeight = if (element.bold) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center, modifier = itemModifier)
                ElementType.QR, ElementType.BARCODE -> {
                    val codeBitmap = remember(element.id, element.content, element.type) {
                        val format = if (element.type == ElementType.QR) com.google.zxing.BarcodeFormat.QR_CODE else com.google.zxing.BarcodeFormat.CODE_128
                        runCatching {
                            val matrix = com.google.zxing.MultiFormatWriter().encode(element.content, format, 240, 120)
                            android.graphics.Bitmap.createBitmap(matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888).also { bmp ->
                                for (x in 0 until matrix.width) for (y in 0 until matrix.height) bmp.setPixel(x, y, if (matrix.get(x,y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                            }
                        }.getOrNull()
                    }
                    if (codeBitmap != null) Image(codeBitmap.asImageBitmap(), null, modifier = itemModifier, contentScale = ContentScale.FillBounds)
                }
            }
        }
    }
}

