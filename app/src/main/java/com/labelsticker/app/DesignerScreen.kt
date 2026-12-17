package com.labelsticker.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.EncodeHintType

private data class LabelSize(val title: String, val width: Int, val height: Int)

@Composable
fun DesignerScreen(onBack: () -> Unit, initialLabel: SavedLabel? = null) {
    val context = LocalContext.current
    val sizes = listOf(
        LabelSize("30 × 19 mm", 30, 19),
        LabelSize("28 × 38 mm", 28, 38),
        LabelSize("50 × 50 mm", 50, 50),
    )
    var selectedSize by remember(initialLabel) { mutableIntStateOf(initialLabel?.let { sizes.indexOfFirst { s -> s.width == it.width && s.height == it.height }.coerceAtLeast(0) } ?: sizes.indexOfFirst { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19) }.coerceAtLeast(0)) }
    var customSize by remember(initialLabel) { mutableStateOf(if (initialLabel != null) sizes.none { it.width == initialLabel.width && it.height == initialLabel.height } else sizes.none { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19) }) }
    var customWidth by remember(initialLabel) { mutableStateOf(initialLabel?.width?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30).toString()) }
    var customHeight by remember(initialLabel) { mutableStateOf(initialLabel?.height?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19).toString()) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel?.text ?: "My Label") }
    var secondLabelText by remember(initialLabel) { mutableStateOf(initialLabel?.secondText ?: "") }
    var secondFontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondFontSize ?: 22f) }
    var secondBold by remember(initialLabel) { mutableStateOf(initialLabel?.secondBold ?: true) }
    var secondOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondOffsetX ?: 0f) }
    var secondOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondOffsetY ?: 0f) }
    var fontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.fontSize ?: 22f) }
    var bold by remember(initialLabel) { mutableStateOf(initialLabel?.bold ?: true) }
    var imageUri by remember(initialLabel) { mutableStateOf(initialLabel?.imageUri) }
    var imageScale by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageScale ?: 1f) }
    var imageOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetX ?: 0f) }
    var imageOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetY ?: 0f) }
    var textOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.textOffsetX ?: 0f) }
    var textOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.textOffsetY ?: 0f) }
    var fontFamily by remember(initialLabel) { mutableStateOf(initialLabel?.fontFamily ?: "Sans") }
    var codeType by remember(initialLabel) { mutableStateOf(initialLabel?.codeType) }
    var codeValue by remember(initialLabel) { mutableStateOf(initialLabel?.codeValue ?: "") }
    var labelImage by remember(imageUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showPrintPreview by remember { mutableStateOf(false) }
    var quantityText by remember { mutableStateOf("1") }
    var printing by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showTextEditor by remember { mutableStateOf(false) }
    var showImageEditor by remember { mutableStateOf(false) }
    var showSizeEditor by remember { mutableStateOf(false) }
    var showSizeOptions by remember { mutableStateOf(false) }
    var showCodeEditor by remember { mutableStateOf(false) }
    var selectedObject by remember { mutableStateOf("TEXT") }
    val width = if (customSize) customWidth.toIntOrNull() ?: 0 else sizes[selectedSize].width
    val height = if (customSize) customHeight.toIntOrNull() ?: 0 else sizes[selectedSize].height
    val safeRatio = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.05f, 20f) else 1f
    val generatedCodeBitmap = remember(codeType, codeValue) {
        if (codeType.isNullOrBlank() || codeValue.isBlank()) null else try {
            val format = if (codeType == "QR") BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
            val codeWidth = if (format == BarcodeFormat.QR_CODE) 240 else 560
            val codeHeight = if (format == BarcodeFormat.QR_CODE) 240 else 140
            val hints = hashMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1)
            val matrix = MultiFormatWriter().encode(codeValue, format, codeWidth, codeHeight, hints)
            android.graphics.Bitmap.createBitmap(matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888).also { bitmap ->
                for (x in 0 until matrix.width) for (y in 0 until matrix.height) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
        } catch (_: Exception) { null }
    }
    val currentLabel = SavedLabel(initialLabel?.id ?: System.currentTimeMillis(), labelText, width, height, fontSize, bold, 0, imageUri, imageScale, imageOffsetX, imageOffsetY, textOffsetX, textOffsetY, fontFamily, codeType, codeValue.takeIf { codeType != null && it.isNotBlank() }, secondLabelText, secondFontSize, secondBold, secondOffsetX, secondOffsetY)

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            imageUri = uri.toString()
            imageScale = 1f
            imageOffsetX = 0f
            imageOffsetY = 0f
            selectedObject = "IMAGE"
            showImageEditor = true
        }
    }

    LaunchedEffect(imageUri) {
        labelImage = if (imageUri == null) null else try {
            context.contentResolver.openInputStream(android.net.Uri.parse(imageUri))?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null }
    }

    BackHandler(enabled = showPrintPreview) { showPrintPreview = false }

    if (showPrintPreview) {
        AlertDialog(
            onDismissRequest = { if (!printing) showPrintPreview = false },
            title = { Text("پرنٹ سے پہلے جائزہ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth().aspectRatio(safeRatio).background(Color.White, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                                if (labelImage != null) Image(labelImage!!.asImageBitmap(), contentDescription = "لیبل تصویر", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = imageScale; scaleY = imageScale; translationX = imageOffsetX * size.width; translationY = imageOffsetY * size.height })
                                Text(labelText, color = Color(0xFF17233D), fontSize = fontSize.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp).graphicsLayer { translationX = textOffsetX * size.width; translationY = textOffsetY * size.height })
                                if (secondLabelText.isNotBlank()) {
                                    Text(secondLabelText, color = Color(0xFF17233D), fontSize = secondFontSize.sp, fontWeight = if (secondBold) FontWeight.Bold else FontWeight.Normal, fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp).graphicsLayer { translationX = secondOffsetX * size.width; translationY = secondOffsetY * size.height })
                                }
                            }
                        }
                    }
                    Text("سائز: $width × $height ملی میٹر")
                    OutlinedTextField(value = quantityText, onValueChange = { quantityText = it.filter(Char::isDigit).take(4) }, label = { Text("کتنے اسٹیکر پرنٹ کرنے ہیں؟") }, singleLine = true)
                    if (width !in 1..200 || height !in 1..200) Text("سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(enabled = !printing && width in 1..200 && height in 1..200 && (quantityText.toIntOrNull() ?: 0) in 1..999, onClick = {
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
                }) { Text(if (printing) "پرنٹ ہو رہا ہے..." else "پرنٹ کریں") }
            },
            dismissButton = { IconButton(enabled = !printing, onClick = { showPrintPreview = false }) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
        )
    }


    if (showInsertMenu) {
        AlertDialog(
            onDismissRequest = { showInsertMenu = false },
            title = { Text("Insert Object") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Text", "Image", "Barcode", "QR Code", "Sign").forEach { item ->
                        OutlinedButton(
                            onClick = {
                                showInsertMenu = false
                                when (item) {
                                    "Text" -> { selectedObject = if (labelText.isNotBlank()) "TEXT2" else "TEXT"; showTextEditor = true }
                                    "Image" -> { selectedObject = "IMAGE"; galleryLauncher.launch(arrayOf("image/*")) }
                                    "Barcode" -> { codeType = "BARCODE"; selectedObject = "CODE"; showCodeEditor = true }
                                    "QR Code" -> { codeType = "QR"; selectedObject = "CODE"; showCodeEditor = true }
                                    "Sign" -> { labelText = "✓"; selectedObject = "TEXT"; showTextEditor = true }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(item) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showInsertMenu = false }) { Text("Cancel") } }
        )
    }

    if (showTextEditor) {
        AlertDialog(
            onDismissRequest = { showTextEditor = false },
            title = { Text("Text Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val editingSecond = selectedObject == "TEXT2"
                    OutlinedTextField(
                        value = if (editingSecond) secondLabelText else labelText,
                        onValueChange = { if (editingSecond) secondLabelText = it else labelText = it },
                        label = { Text(if (editingSecond) "Second text" else "First text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Size: ${(if (editingSecond) secondFontSize else fontSize).toInt()}")
                    Slider(value = if (editingSecond) secondFontSize else fontSize, onValueChange = { if (editingSecond) secondFontSize = it else fontSize = it }, valueRange = 10f..60f)
                    Text("Move left / right")
                    Slider(value = if (editingSecond) secondOffsetX else textOffsetX, onValueChange = { if (editingSecond) secondOffsetX = it else textOffsetX = it }, valueRange = -1f..1f)
                    Text("Move up / down")
                    Slider(value = if (editingSecond) secondOffsetY else textOffsetY, onValueChange = { if (editingSecond) secondOffsetY = it else textOffsetY = it }, valueRange = -1f..1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Bold", modifier = Modifier.weight(1f))
                        Switch(checked = if (editingSecond) secondBold else bold, onCheckedChange = { if (editingSecond) secondBold = it else bold = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Sans", "Serif", "Mono").forEach { family ->
                            FilterChip(selected = fontFamily == family, onClick = { fontFamily = family }, label = { Text(family) })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTextEditor = false }) { Text("Done") } }
        )
    }

    if (showImageEditor) {
        AlertDialog(
            onDismissRequest = { showImageEditor = false },
            title = { Text("Image Crop & Position") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اپنی مرضی کا حصہ منتخب کریں", fontWeight = FontWeight.SemiBold)
                    if (labelImage != null) {
                        Box(
                            Modifier.fillMaxWidth().height(210.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF1F1F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = labelImage!!.asImageBitmap(),
                                contentDescription = "تصویر کراپ کریں",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().graphicsLayer {
                                    scaleX = imageScale
                                    scaleY = imageScale
                                    translationX = imageOffsetX * size.width
                                    translationY = imageOffsetY * size.height
                                }
                            )
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                drawRect(
                                    color = Color.White,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                    Text("زوم: ${(imageScale * 100).toInt()}%")
                    Slider(value = imageScale, onValueChange = { imageScale = it }, valueRange = 1f..4f)
                    Text("دائیں / بائیں")
                    Slider(value = imageOffsetX, onValueChange = { imageOffsetX = it }, valueRange = -1f..1f)
                    Text("اوپر / نیچے")
                    Slider(value = imageOffsetY, onValueChange = { imageOffsetY = it }, valueRange = -1f..1f)
                    Text("Done دبانے سے منتخب حصہ اسٹیکر پر لگ جائے گا۔")
                    TextButton(onClick = { imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f }) { Text("دوبارہ سیٹ کریں") }
                    TextButton(onClick = { imageUri = null; imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f; showImageEditor = false }) { Text("تصویر ہٹائیں") }
                }
            },
            confirmButton = { TextButton(onClick = { showImageEditor = false }) { Text("Done") } }
        )
    }

    if (showCodeEditor) {
        AlertDialog(
            onDismissRequest = { showCodeEditor = false },
            title = { Text(if (codeType == "QR") "QR Code" else "Barcode") },
            text = {
                OutlinedTextField(value = codeValue, onValueChange = { codeValue = it.take(500) }, label = { Text("Enter any text or number") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { TextButton(onClick = { showCodeEditor = false }) { Text("Done") } }
        )
    }

    if (showSizeOptions) {
        AlertDialog(
            onDismissRequest = { showSizeOptions = false },
            title = { Text("Select Sticker Size") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sizes.forEachIndexed { index, size ->
                        OutlinedButton(
                            onClick = {
                                selectedSize = index
                                customSize = false
                                showSizeOptions = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(size.title) }
                    }
                    OutlinedButton(
                        onClick = {
                            showSizeOptions = false
                            showSizeEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Custom Size") }
                }
            },
            confirmButton = { TextButton(onClick = { showSizeOptions = false }) { Text("Close") } }
        )
    }

    if (showSizeEditor) {
        AlertDialog(
            onDismissRequest = { showSizeEditor = false },
            title = { Text("Custom Label Size (mm)") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customWidth, onValueChange = { customWidth = it.filter(Char::isDigit).take(3) }, label = { Text("Width") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customHeight, onValueChange = { customHeight = it.filter(Char::isDigit).take(3) }, label = { Text("Height") }, modifier = Modifier.weight(1f))
                }
            },
            confirmButton = { TextButton(onClick = { customSize = true; showSizeEditor = false }) { Text("Apply") } }
        )
    }

    Column(
        Modifier.fillMaxSize().background(Color.White),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF5525D5)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text(if (initialLabel == null) "Sticker Maker" else "Edit Sticker", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showInsertMenu = true }) { Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White) }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { showSizeOptions = true }, modifier = Modifier.fillMaxWidth()) {
                Text("سائز: $width × $height mm", fontWeight = FontWeight.Bold)
                Text("  ▾")
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DesignerToolButton("Gallery", Modifier.weight(1f)) { galleryLauncher.launch(arrayOf("image/*")) }
            DesignerToolButton("QR Code", Modifier.weight(1f)) { codeType = "QR"; selectedObject = "CODE"; showCodeEditor = true }
            DesignerToolButton("Barcode", Modifier.weight(1f)) { codeType = "BARCODE"; selectedObject = "CODE"; showCodeEditor = true }
            DesignerToolButton("Text", Modifier.weight(1f)) { selectedObject = if (labelText.isNotBlank()) "TEXT2" else "TEXT"; showTextEditor = true }
            DesignerToolButton("Add +", Modifier.weight(1f)) { showInsertMenu = true }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DesignerToolButton("Crop", Modifier.weight(1f)) {
                if (imageUri != null) { selectedObject = "IMAGE"; showImageEditor = true }
                else galleryLauncher.launch(arrayOf("image/*"))
            }
            DesignerToolButton("Resize", Modifier.weight(1f)) { showSizeOptions = true }
            DesignerToolButton("Move", Modifier.weight(1f)) { selectedObject = if (imageUri != null) "IMAGE" else "TEXT" }
            DesignerToolButton("Delete", Modifier.weight(1f)) {
                if (selectedObject == "IMAGE" && imageUri != null) {
                    imageUri = null; imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f
                } else if (selectedObject == "CODE") {
                    codeType = null; codeValue = ""
                } else if (selectedObject == "TEXT2") {
                    secondLabelText = ""; secondOffsetX = 0f; secondOffsetY = 0f
                } else { labelText = ""; textOffsetX = 0f; textOffsetY = 0f }
            }
            DesignerToolButton("Save", Modifier.weight(1f)) {
                if (width in 1..200 && height in 1..200) {
                    LabelStorage.save(context, currentLabel)
                    Toast.makeText(context, "ڈیزائن محفوظ ہوگیا", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(context, "سائز درست نہیں", Toast.LENGTH_SHORT).show()
            }
        }

        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val ratio = safeRatio
                val stickerWidth = minOf(maxWidth, maxHeight * ratio)
                val stickerHeight = stickerWidth / ratio
                Box(
                    Modifier.width(stickerWidth).height(stickerHeight)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White)
                        .then(Modifier.background(Color.Transparent, RoundedCornerShape(5.dp)))
                        .pointerInput(selectedObject) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                if (selectedObject == "IMAGE" && imageUri != null) {
                                    imageOffsetX = (imageOffsetX + drag.x / size.width).coerceIn(-1f, 1f)
                                    imageOffsetY = (imageOffsetY + drag.y / size.height).coerceIn(-1f, 1f)
                                } else if (selectedObject == "TEXT2") {
                                    secondOffsetX = (secondOffsetX + drag.x / size.width).coerceIn(-1f, 1f)
                                    secondOffsetY = (secondOffsetY + drag.y / size.height).coerceIn(-1f, 1f)
                                } else if (selectedObject == "TEXT") {
                                    textOffsetX = (textOffsetX + drag.x / size.width).coerceIn(-1f, 1f)
                                    textOffsetY = (textOffsetY + drag.y / size.height).coerceIn(-1f, 1f)
                                }
                            }
                        }
                        .pointerInput(selectedObject) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                if (selectedObject == "IMAGE" && imageUri != null) {
                                    imageScale = (imageScale * zoom).coerceIn(1f, 4f)
                                    imageOffsetX = (imageOffsetX + pan.x / size.width).coerceIn(-1f, 1f)
                                    imageOffsetY = (imageOffsetY + pan.y / size.height).coerceIn(-1f, 1f)
                                } else if (selectedObject == "TEXT2") {
                                    secondFontSize = (secondFontSize * zoom).coerceIn(10f, 60f)
                                    secondOffsetX = (secondOffsetX + pan.x / size.width).coerceIn(-1f, 1f)
                                    secondOffsetY = (secondOffsetY + pan.y / size.height).coerceIn(-1f, 1f)
                                } else if (selectedObject == "TEXT") {
                                    fontSize = (fontSize * zoom).coerceIn(10f, 60f)
                                    textOffsetX = (textOffsetX + pan.x / size.width).coerceIn(-1f, 1f)
                                    textOffsetY = (textOffsetY + pan.y / size.height).coerceIn(-1f, 1f)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (labelImage != null) {
                        Image(
                            labelImage!!.asImageBitmap(),
                            contentDescription = "Sticker image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = imageScale; scaleY = imageScale
                                translationX = imageOffsetX * size.width
                                translationY = imageOffsetY * size.height
                            }
                        )
                    }
                    Text(
                        labelText,
                        color = Color(0xFF17233D),
                        fontSize = fontSize.sp,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(6.dp).graphicsLayer {
                            translationX = textOffsetX * size.width
                            translationY = textOffsetY * size.height
                        }
                    )
                    if (secondLabelText.isNotBlank()) {
                        Text(
                            secondLabelText,
                            color = Color(0xFF17233D),
                            fontSize = secondFontSize.sp,
                            fontWeight = if (secondBold) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(6.dp).graphicsLayer {
                                translationX = secondOffsetX * size.width
                                translationY = secondOffsetY * size.height
                            }
                        )
                    }
                    if (generatedCodeBitmap != null) {
                        Image(
                            bitmap = generatedCodeBitmap.asImageBitmap(),
                            contentDescription = if (codeType == "QR") "QR Code" else "Barcode",
                            contentScale = ContentScale.Fit,
                            modifier = if (codeType == "QR") {
                                Modifier.align(Alignment.BottomCenter).padding(6.dp).size(76.dp)
                            } else {
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.88f).height(42.dp).padding(2.dp)
                            }
                        )
                    }
                }
                androidx.compose.foundation.Canvas(
                    Modifier.width(stickerWidth).height(stickerHeight)
                ) {
                    drawRoundRect(
                        color = Color(0xFF292929),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                    )
                }
            }
        }


        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { quantityText = "1"; showPrintPreview = true },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B2BD6))
            ) {
                Icon(Icons.Default.Print, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Print", fontSize = 17.sp)
            }
            OutlinedButton(
                onClick = {
                    if (width !in 1..200 || height !in 1..200) {
                        Toast.makeText(context, "سائز 1 سے 200 ملی میٹر کے درمیان رکھیں", Toast.LENGTH_SHORT).show()
                    } else {
                        LabelStorage.save(context, currentLabel)
                        context.getSharedPreferences("label_sticker_designs", 0).edit()
                            .putString("last_text", labelText).putInt("last_width", width)
                            .putInt("last_height", height).putFloat("last_font_size", fontSize)
                            .putBoolean("last_bold", bold).putInt("last_color", 0).apply()
                        Toast.makeText(context, "ڈیزائن محفوظ ہوگیا", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Save", fontSize = 17.sp)
            }
        }
    }
}


@Composable
private fun DesignerToolButton(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(title, fontSize = 11.sp, maxLines = 1)
    }
}
