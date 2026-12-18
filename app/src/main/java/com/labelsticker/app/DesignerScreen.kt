package com.labelsticker.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.EncodeHintType

// Version 79: tighter action controls, zoomed canvas, dotted boundary and selected-object z-order.
private data class LabelSize(val title: String, val width: Int, val height: Int)

@Composable
fun DesignerScreen(onBack: () -> Unit, initialLabel: SavedLabel? = null) {
    val context = LocalContext.current
    val sizes = listOf(
        LabelSize("30 × 19 mm", 30, 19),
        LabelSize("38 × 28 mm", 38, 28),
        LabelSize("50 × 50 mm", 50, 50),
    )
    var selectedSize by remember(initialLabel) { mutableIntStateOf(initialLabel?.let { sizes.indexOfFirst { s -> s.width == it.width && s.height == it.height }.coerceAtLeast(0) } ?: sizes.indexOfFirst { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19) }.coerceAtLeast(0)) }
    var customSize by remember(initialLabel) { mutableStateOf(if (initialLabel != null) sizes.none { it.width == initialLabel.width && it.height == initialLabel.height } else sizes.none { it.width == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30) && it.height == context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19) }) }
    var customWidth by remember(initialLabel) { mutableStateOf(initialLabel?.width?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_width", 30).toString()) }
    var customHeight by remember(initialLabel) { mutableStateOf(initialLabel?.height?.toString() ?: context.getSharedPreferences("label_sticker_designs", 0).getInt("default_height", 19).toString()) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel?.text ?: "") }
    var secondLabelText by remember(initialLabel) { mutableStateOf(initialLabel?.secondText ?: "") }
    var secondFontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondFontSize ?: 14f) }
    var secondBold by remember(initialLabel) { mutableStateOf(initialLabel?.secondBold ?: true) }
    var secondOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondOffsetX ?: 0f) }
    var secondOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.secondOffsetY ?: -0.18f) }
    var fontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.fontSize ?: 16f) }
    var bold by remember(initialLabel) { mutableStateOf(initialLabel?.bold ?: true) }
    var imageUri by remember(initialLabel) { mutableStateOf(initialLabel?.imageUri) }
    var imageScale by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageScale ?: 1f) }
    var imageOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetX ?: 0f) }
    var imageOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.imageOffsetY ?: 0f) }
    var textOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.textOffsetX ?: 0f) }
    var textOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.textOffsetY ?: -0.40f) }
    var fontFamily by remember(initialLabel) { mutableStateOf(initialLabel?.fontFamily ?: "Sans") }
    var codeType by remember { mutableStateOf("QR") }
    var codeValue by remember { mutableStateOf("") }
    var qrValue by remember(initialLabel) { mutableStateOf(initialLabel?.qrValue ?: initialLabel?.codeValue?.takeIf { initialLabel.codeType == "QR" } ?: "") }
    var barcodeValue by remember(initialLabel) { mutableStateOf(initialLabel?.barcodeValue ?: initialLabel?.codeValue?.takeIf { initialLabel.codeType == "BARCODE" } ?: "") }
    var qrScale by remember(initialLabel) { mutableFloatStateOf(initialLabel?.qrScale ?: 0.55f) }
    var qrOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.qrOffsetX ?: 0f) }
    var qrOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.qrOffsetY ?: 0.06f) }
    var barcodeScale by remember(initialLabel) { mutableFloatStateOf(initialLabel?.barcodeScale ?: 0.75f) }
    var barcodeOffsetX by remember(initialLabel) { mutableFloatStateOf(initialLabel?.barcodeOffsetX ?: 0f) }
    var barcodeOffsetY by remember(initialLabel) { mutableFloatStateOf(initialLabel?.barcodeOffsetY ?: 0.38f) }
    var labelImage by remember(imageUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showPrintPreview by remember { mutableStateOf(false) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var quantityText by remember { mutableStateOf("1") }
    var printing by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showTextEditor by remember { mutableStateOf(false) }
    var showImageEditor by remember { mutableStateOf(false) }
    var showSizeEditor by remember { mutableStateOf(false) }
    var showSizeOptions by remember { mutableStateOf(false) }
    var showCodeEditor by remember { mutableStateOf(false) }
    var showFrameMenu by remember { mutableStateOf(false) }
    var frameStyle by remember(initialLabel) { mutableIntStateOf(initialLabel?.frameStyle ?: 0) }
    var selectedObject by remember { mutableStateOf("TEXT") }
    var extraObjects by remember(initialLabel) { mutableStateOf(DesignObject.decode(initialLabel?.extraObjectsJson)) }
    var selectedExtraId by remember { mutableStateOf<String?>(null) }
    var selectedBounds by remember { mutableStateOf<Rect?>(null) }
    fun selectElement(type: String, extraId: String? = null) {
        selectedObject = type
        selectedExtraId = extraId
        selectedBounds = null
    }
    var overflowKeys by remember { mutableStateOf(setOf<String>()) }
    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPanX by remember { mutableFloatStateOf(0f) }
    var canvasPanY by remember { mutableFloatStateOf(0f) }
    val updateOverflow: (String, Boolean) -> Unit = { key, outside -> overflowKeys = if (outside) overflowKeys + key else overflowKeys - key }
    var addingExtraImage by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val width = if (customSize) customWidth.toIntOrNull() ?: 0 else sizes[selectedSize].width
    val height = if (customSize) customHeight.toIntOrNull() ?: 0 else sizes[selectedSize].height
    val safeRatio = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.05f, 20f) else 1f
    fun makeCodeBitmap(value: String, qr: Boolean): android.graphics.Bitmap? {
        if (value.isBlank()) return null
        return try {
            val format = if (qr) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128
            val codeWidth = if (qr) 240 else 560
            val codeHeight = if (qr) 240 else 140
            val hints = hashMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 1)
            val matrix = MultiFormatWriter().encode(value, format, codeWidth, codeHeight, hints)
            android.graphics.Bitmap.createBitmap(matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888).also { bitmap ->
                for (x in 0 until matrix.width) for (y in 0 until matrix.height) bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        } catch (_: Exception) { null }
    }
    val qrBitmap = remember(qrValue) { makeCodeBitmap(qrValue, true) }
    val barcodeBitmap = remember(barcodeValue) { makeCodeBitmap(barcodeValue, false) }
    fun currentSelectedScale(): Float = when (selectedObject) { "IMAGE" -> imageScale; "TEXT" -> fontSize; "TEXT2" -> secondFontSize; "QR" -> qrScale; "BARCODE" -> barcodeScale; "EXTRA_IMAGE" -> extraObjects.firstOrNull { it.id == selectedExtraId }?.scale ?: 1f; "EXTRA_TEXT" -> extraObjects.firstOrNull { it.id == selectedExtraId }?.fontSize ?: 22f; else -> 1f }
    fun applySelectedScale(value: Float) { when (selectedObject) { "IMAGE" -> imageScale = value.coerceIn(0.25f, 8f); "TEXT" -> fontSize = value.coerceIn(6f, 200f); "TEXT2" -> secondFontSize = value.coerceIn(6f, 200f); "QR" -> qrScale = value.coerceIn(0.1f, 8f); "BARCODE" -> barcodeScale = value.coerceIn(0.1f, 8f); "EXTRA_IMAGE" -> extraObjects = extraObjects.map { if (it.id == selectedExtraId) it.copy(scale = value.coerceIn(0.1f, 8f)) else it }; "EXTRA_TEXT" -> extraObjects = extraObjects.map { if (it.id == selectedExtraId) it.copy(fontSize = value.coerceIn(6f, 200f)) else it } } }
    fun moveSelected(dx: Float, dy: Float) {
        when (selectedObject) {
            "EXTRA_TEXT", "EXTRA_IMAGE" -> extraObjects = extraObjects.map { if (it.id == selectedExtraId) it.copy(offsetX = (it.offsetX + dx), offsetY = (it.offsetY + dy).coerceIn(-1f, 1f)) else it }
            "IMAGE" -> { imageOffsetX = (imageOffsetX + dx).coerceIn(-1f, 1f); imageOffsetY = (imageOffsetY + dy).coerceIn(-1f, 1f) }
            "TEXT" -> { textOffsetX = (textOffsetX + dx).coerceIn(-1f, 1f); textOffsetY = (textOffsetY + dy).coerceIn(-1f, 1f) }
            "TEXT2" -> { secondOffsetX = (secondOffsetX + dx).coerceIn(-1f, 1f); secondOffsetY = (secondOffsetY + dy).coerceIn(-1f, 1f) }
            "QR" -> { qrOffsetX = (qrOffsetX + dx).coerceIn(-1f, 1f); qrOffsetY = (qrOffsetY + dy).coerceIn(-1f, 1f) }
            "BARCODE" -> { barcodeOffsetX = (barcodeOffsetX + dx).coerceIn(-1f, 1f); barcodeOffsetY = (barcodeOffsetY + dy).coerceIn(-1f, 1f) }
        }
    }
    val currentLabel = SavedLabel(initialLabel?.id ?: System.currentTimeMillis(), labelText, width, height, fontSize, bold, 0, imageUri, imageScale, imageOffsetX, imageOffsetY, textOffsetX, textOffsetY, fontFamily, null, null, secondLabelText, secondFontSize, secondBold, secondOffsetX, secondOffsetY, qrValue.takeIf { it.isNotBlank() }, qrScale, qrOffsetX, qrOffsetY, barcodeValue.takeIf { it.isNotBlank() }, barcodeScale, barcodeOffsetX, barcodeOffsetY, frameStyle, DesignObject.encode(extraObjects))

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            if (addingExtraImage) { val item = DesignObject(type = "IMAGE", imageUri = uri.toString()); extraObjects = extraObjects + item; selectedExtraId = item.id; selectedObject = "EXTRA_IMAGE"; addingExtraImage = false } else { imageUri = uri.toString(); imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f; selectedObject = "IMAGE"; showImageEditor = true }
        }
    }

    LaunchedEffect(imageUri) {
        labelImage = if (imageUri == null) null else try {
            context.contentResolver.openInputStream(android.net.Uri.parse(imageUri))?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null }
    }

    BackHandler(enabled = showPrintPreview) { showPrintPreview = false }

    if (showPrinterPicker) {
        PrinterConnectionDialog(
            onDismiss = { showPrinterPicker = false },
            onConnected = { name ->
                showPrinterPicker = false
                Toast.makeText(context, uiText("Printer connected: $name"), Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPrintPreview) {
        AlertDialog(
            onDismissRequest = { if (!printing) showPrintPreview = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFFEAF6FC),
            titleContentColor = Color(0xFF17233D),
            textContentColor = Color(0xFF34445A),
            tonalElevation = 18.dp,
            title = { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(uiText("Print Preview"), modifier = Modifier.weight(1f), color = Color(0xFF17233D), fontWeight = FontWeight.Bold); Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFDDF1FA)).clickable { showPrinterPicker = true }, contentAlignment = Alignment.Center) { Icon(Icons.Default.Bluetooth, contentDescription = uiText("Bluetooth"), tint = Color(0xFF239ED0), modifier = Modifier.size(22.dp)) } } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                val previewDpPerMm = 160f / 25.4f
                                val previewHeight = minOf(maxHeight, (height * previewDpPerMm).dp)
                                val previewWidth = minOf(maxWidth, previewHeight * safeRatio, (width * previewDpPerMm).dp)
                                Box(Modifier.width(previewWidth).height(previewWidth / safeRatio).clip(RoundedCornerShape(6.dp)).background(Color.White).then(if (frameStyle > 0) Modifier.border(if (frameStyle == 3) 3.dp else 1.dp, Color.Black, RoundedCornerShape(4.dp)) else Modifier), contentAlignment = Alignment.Center) {

                                if (labelImage != null) Image(labelImage!!.asImageBitmap(), contentDescription = uiText("Label image"), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { selectElement("IMAGE") }) }.pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("IMAGE") }) { change, drag -> change.consume(); imageOffsetX = (imageOffsetX + drag.x / size.width).coerceIn(-1f, 1f); imageOffsetY = (imageOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }.then(if (selectedObject == "IMAGE") Modifier.selectionOutline() else Modifier).graphicsLayer { scaleX = imageScale; scaleY = imageScale; translationX = imageOffsetX * size.width; translationY = imageOffsetY * size.height })
                                Text(labelText, color = Color(0xFF17233D), fontSize = fontSize.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp).pointerInput(Unit) { detectTapGestures(onTap = { selectElement("TEXT") }, onDoubleTap = { selectElement("TEXT"); showTextEditor = true }) }.pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("TEXT") }) { change, drag -> change.consume(); textOffsetX = (textOffsetX + drag.x / size.width).coerceIn(-1f, 1f); textOffsetY = (textOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }.then(if (selectedObject == "TEXT") Modifier.selectionOutline() else Modifier).graphicsLayer { translationX = textOffsetX * size.width; translationY = textOffsetY * size.height })
                                if (secondLabelText.isNotBlank()) {
                                    Text(secondLabelText, color = Color(0xFF17233D), fontSize = secondFontSize.sp, fontWeight = if (secondBold) FontWeight.Bold else FontWeight.Normal, fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }, textAlign = TextAlign.Center, modifier = Modifier.padding(6.dp).pointerInput(Unit) { detectTapGestures(onTap = { selectElement("TEXT2") }, onDoubleTap = { selectElement("TEXT2"); showTextEditor = true }) }.pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("TEXT2") }) { change, drag -> change.consume(); secondOffsetX = (secondOffsetX + drag.x / size.width).coerceIn(-1f, 1f); secondOffsetY = (secondOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }.then(if (selectedObject == "TEXT2") Modifier.selectionOutline() else Modifier).graphicsLayer { translationX = secondOffsetX * size.width; translationY = secondOffsetY * size.height })
                                }
                                if (qrBitmap != null) Image(qrBitmap!!.asImageBitmap(), contentDescription = uiText("QR Code"), contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.Center).offset(x = previewWidth * qrOffsetX, y = (previewWidth / safeRatio) * qrOffsetY).size(previewWidth * 0.42f * qrScale))
                                if (barcodeBitmap != null) Image(barcodeBitmap!!.asImageBitmap(), contentDescription = uiText("Barcode"), contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.Center).offset(x = previewWidth * barcodeOffsetX, y = (previewWidth / safeRatio) * barcodeOffsetY).width(previewWidth * 0.88f * barcodeScale).height((previewWidth / safeRatio) * 0.32f * barcodeScale))
                                extraObjects.forEach { obj ->
                                    if (obj.type == "TEXT") {
                                        Text(obj.text, color = Color(0xFF17233D), fontSize = obj.fontSize.sp, fontWeight = if (obj.bold) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.pointerInput(obj.id) { detectTapGestures(onTap = { selectElement("EXTRA_TEXT", obj.id) }, onDoubleTap = { selectElement("EXTRA_TEXT", obj.id); showTextEditor = true }) }
                                                .pointerInput(obj.id) { detectDragGestures(onDragStart = { selectElement("EXTRA_TEXT", obj.id) }) { change, drag -> change.consume(); extraObjects = extraObjects.map { if (it.id == obj.id) it.copy(offsetX = (it.offsetX + drag.x / size.width).coerceIn(-1f, 1f), offsetY = (it.offsetY + drag.y / size.height).coerceIn(-1f, 1f)) else it } } }
                                                .then(if (selectedObject == "EXTRA_TEXT" && selectedExtraId == obj.id) Modifier.selectionOutline() else Modifier)
                                                .zIndex(if (selectedObject == "EXTRA_TEXT" && selectedExtraId == obj.id) 10f else 0f)
                                                .graphicsLayer { translationX = obj.offsetX * size.width; translationY = obj.offsetY * size.height }
                                                .trackOverflow("PREVIEW_EXTRA_TEXT_" + obj.id, updateOverflow))
                                    } else if (obj.type == "IMAGE" && obj.imageUri != null) {
                                        val previewExtraBitmap = remember(obj.imageUri) { try { context.contentResolver.openInputStream(android.net.Uri.parse(obj.imageUri))?.use { BitmapFactory.decodeStream(it) } } catch (_: Exception) { null } }
                                        if (previewExtraBitmap != null) Image(previewExtraBitmap.asImageBitmap(), contentDescription = uiText("Extra sticker image"), contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(72.dp * obj.scale)
                                                .pointerInput(obj.id) { detectTapGestures(onTap = { selectElement("EXTRA_IMAGE", obj.id) }) }
                                                .pointerInput(obj.id) { detectDragGestures(onDragStart = { selectElement("EXTRA_IMAGE", obj.id) }) { change, drag -> change.consume(); extraObjects = extraObjects.map { if (it.id == obj.id) it.copy(offsetX = (it.offsetX + drag.x / size.width).coerceIn(-1f, 1f), offsetY = (it.offsetY + drag.y / size.height).coerceIn(-1f, 1f)) else it } } }
                                                .then(if (selectedObject == "EXTRA_IMAGE" && selectedExtraId == obj.id) Modifier.selectionOutline() else Modifier)
                                                .zIndex(if (selectedObject == "EXTRA_IMAGE" && selectedExtraId == obj.id) 10f else 0f)
                                                .graphicsLayer { translationX = obj.offsetX * size.width; translationY = obj.offsetY * size.height }
                                                .trackOverflow("PREVIEW_EXTRA_IMAGE_" + obj.id, updateOverflow))
                                    }
                                }
                                                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawRoundRect(color = if (overflowKeys.isEmpty()) Color(0xFFB58A62) else Color.Red, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())) }
                                if (overflowKeys.isNotEmpty()) Text(uiText("OBJECT OUTSIDE LABEL"), color = Color.Red, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).background(Color.White.copy(alpha = 0.85f)))
                            }
                            }
                        }
                    }
                    Text(uiText("Size: $width × $height mm"), color = Color(0xFF34445A), fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = quantityText, onValueChange = { quantityText = it.filter(Char::isDigit).take(4) }, label = { Text(uiText("Number of labels"), color = Color(0xFF60758A)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF17233D), unfocusedTextColor = Color(0xFF17233D), focusedBorderColor = Color(0xFF239ED0), unfocusedBorderColor = Color(0xFFB7DDF0), cursorColor = Color(0xFF239ED0)))
                    if (width !in 1..200 || height !in 1..200) Text(uiText("Size must be between 1 and 200 mm"), color = Color(0xFFFFB4AB))
                }
            },
            confirmButton = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(enabled = !printing && width in 1..200 && height in 1..200 && (quantityText.toIntOrNull() ?: 0) in 1..999, onClick = {
                    printing = true
                    val copies = quantityText.toInt()
                    Thread {
                        try {
                            val result = BixolonPrinterManager.printLabel(context, currentLabel, copies)
                            context.mainExecutor.execute { printing = false; showPrintPreview = false; Toast.makeText(context, uiText(result), Toast.LENGTH_LONG).show() }
                        } catch (e: Exception) {
                            val detail = e.message.orEmpty()
                            val message = if (e is SecurityException || detail.contains("bluetooth", ignoreCase = true) || detail.contains("printer", ignoreCase = true)) {
                                "Bluetooth printer not found. Please check your printer and try again."
                            } else detail.ifBlank { "Printing failed" }
                            context.mainExecutor.execute { printing = false; Toast.makeText(context, uiText(message), Toast.LENGTH_LONG).show() }
                        }
                    }.start()
                }, modifier = Modifier.fillMaxWidth(0.88f).height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF239ED0)), shape = RoundedCornerShape(16.dp)) { Text(uiText(if (printing) "Printing..." else "Print"), fontSize = 19.sp, fontWeight = FontWeight.Bold) }
                }
            }
        )
    }


    if (showInsertMenu) {
        AlertDialog(
            onDismissRequest = { showInsertMenu = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFFEAF6FC),
            titleContentColor = Color(0xFF17233D),
            textContentColor = Color(0xFF34445A),
            tonalElevation = 16.dp,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFD5EFFB)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = Color(0xFF239ED0), modifier = Modifier.size(30.dp))
                    }
                    Column {
                        Text(uiText("More Tools"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D), fontSize = 20.sp)
                        Text(uiText("Choose what to add to your label"), fontSize = 12.sp, color = Color(0xFF60758A))
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf("Text", "Image", "Barcode", "QR Code", "Date", "Save").forEach { item ->
                        Card(
                            onClick = {
                                showInsertMenu = false
                                when (item) {
                                    "Text" -> { val nextTextIndex = extraObjects.count { it.type == "TEXT" }; val item = DesignObject(type = "TEXT", fontSize = 14f, offsetY = (0.62f - nextTextIndex * 0.14f).coerceAtLeast(-0.55f)); extraObjects = extraObjects + item; selectedExtraId = item.id; selectedObject = "EXTRA_TEXT"; showTextEditor = true }
                                    "Image" -> { addingExtraImage = true; galleryLauncher.launch(arrayOf("image/*")) }
                                    "Barcode" -> { codeType = "BARCODE"; codeValue = barcodeValue; selectedObject = "BARCODE"; showCodeEditor = true }
                                    "QR Code" -> { codeType = "QR"; codeValue = qrValue; selectedObject = "QR"; showCodeEditor = true }
                                    "Date" -> {
                                        val dateDigits = java.text.SimpleDateFormat("ddMMyy", java.util.Locale.getDefault()).format(java.util.Date())
                                        val dateText = dateDigits.toCharArray().joinToString(" ")
                                        val item = DesignObject(type = "TEXT", text = dateText)
                                        extraObjects = extraObjects + item
                                        selectedExtraId = item.id
                                        selectedObject = "EXTRA_TEXT"
                                    }
                                    "Save" -> {
                                        if (width !in 1..200 || height !in 1..200) {
                                            Toast.makeText(context, uiText("Size must be between 1 and 200 mm"), Toast.LENGTH_SHORT).show()
                                        } else {
                                            LabelStorage.save(context, currentLabel.copy(extraObjectsJson = DesignObject.encode(extraObjects)))
                                            context.getSharedPreferences("label_sticker_designs", 0).edit()
                                                .putString("last_text", labelText).putInt("last_width", width)
                                                .putInt("last_height", height).putFloat("last_font_size", fontSize)
                                                .putBoolean("last_bold", bold).putInt("last_color", 0).apply()
                                            Toast.makeText(context, uiText("Design saved to Save Folder"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB7DDF0)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(when (item) { "Image" -> Icons.Default.Image; "Barcode" -> Icons.Default.Print; "QR Code" -> Icons.Default.QrCode2; "Text" -> Icons.Default.TextFields; "Date" -> Icons.Default.CalendarMonth; "Save" -> Icons.Default.Save; else -> Icons.Default.Add }, contentDescription = null, tint = Color(0xFF239ED0), modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(14.dp))
                                Text(uiText(item), fontWeight = FontWeight.SemiBold, color = Color(0xFF17233D), modifier = Modifier.weight(1f), fontSize = 15.sp)
                                Text(uiText("›"), color = Color(0xFF63D4FF), fontSize = 26.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(
                    onClick = { showInsertMenu = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF239ED0)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF239ED0)),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(uiText("Close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(onDismissRequest = { showClearConfirm = false }, title = { Text(uiText("Clear all objects?")) },
            text = { Text(uiText("This will remove all text, images, QR codes and barcodes from this design.")) },
            confirmButton = { TextButton(onClick = { labelText = ""; secondLabelText = ""; imageUri = null; qrValue = ""; barcodeValue = ""; extraObjects = emptyList(); selectedExtraId = null; selectedObject = "TEXT"; showClearConfirm = false }) { Text(uiText("Clear all")) } },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text(uiText("Cancel")) } })
    }

    if (showTextEditor) {
        AlertDialog(
            onDismissRequest = { showTextEditor = false },
            title = { Text(uiText("Text Settings")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val editingSecond = selectedObject == "TEXT2"
                    val editingExtra = extraObjects.firstOrNull { it.id == selectedExtraId }
                    OutlinedTextField(
                        value = editingExtra?.text ?: if (editingSecond) secondLabelText else labelText,
                        onValueChange = { v -> if (editingExtra != null) extraObjects = extraObjects.map { if (it.id == editingExtra.id) it.copy(text = v) else it } else if (editingSecond) secondLabelText = v else labelText = v },
                        label = { Text(uiText(if (editingExtra != null) "Text" else if (editingSecond) "Second text" else "First text")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(uiText("Size: ${(if (editingSecond) secondFontSize else fontSize).toInt()}"))
                    Slider(value = if (editingSecond) secondFontSize else fontSize, onValueChange = { if (editingSecond) secondFontSize = it else fontSize = it }, valueRange = 10f..60f)
                    Text(uiText("Move left / right"))
                    Slider(value = if (editingSecond) secondOffsetX else textOffsetX, onValueChange = { if (editingSecond) secondOffsetX = it else textOffsetX = it }, valueRange = -1f..1f)
                    Text(uiText("Move up / down"))
                    Slider(value = if (editingSecond) secondOffsetY else textOffsetY, onValueChange = { if (editingSecond) secondOffsetY = it else textOffsetY = it }, valueRange = -1f..1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(uiText("Bold"), modifier = Modifier.weight(1f))
                        Switch(checked = if (editingSecond) secondBold else bold, onCheckedChange = { if (editingSecond) secondBold = it else bold = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Sans", "Serif", "Mono").forEach { family ->
                            FilterChip(selected = fontFamily == family, onClick = { fontFamily = family }, label = { Text(uiText(family)) })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTextEditor = false }) { Text(uiText("Done")) } }
        )
    }

    if (showImageEditor) {
        AlertDialog(
            onDismissRequest = { showImageEditor = false },
            title = { Text(uiText("Image Crop & Position")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(uiText("Choose the image area"), fontWeight = FontWeight.SemiBold)
                    if (labelImage != null) {
                        Box(
                            Modifier.fillMaxWidth().height(210.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF1F1F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = labelImage!!.asImageBitmap(),
                                contentDescription = uiText("Crop image"),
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
                    Text(uiText("Zoom: ${(imageScale * 100).toInt()}%"))
                    Slider(value = imageScale, onValueChange = { imageScale = it }, valueRange = 1f..4f)
                    Text(uiText("Left / Right"))
                    Slider(value = imageOffsetX, onValueChange = { imageOffsetX = it }, valueRange = -1f..1f)
                    Text(uiText("Up / Down"))
                    Slider(value = imageOffsetY, onValueChange = { imageOffsetY = it }, valueRange = -1f..1f)
                    Text(uiText("Tap Done to apply the selected area."))
                    TextButton(onClick = { imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f }) { Text(uiText("Reset")) }
                    TextButton(onClick = { imageUri = null; imageScale = 1f; imageOffsetX = 0f; imageOffsetY = 0f; showImageEditor = false }) { Text(uiText("Remove image")) }
                }
            },
            confirmButton = { TextButton(onClick = { showImageEditor = false }) { Text(uiText("Done")) } }
        )
    }

    if (showFrameMenu) {
        AlertDialog(
            onDismissRequest = { showFrameMenu = false },
            title = { Text(uiText("Choose Frame")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("No Frame", "Simple", "Double Line", "Bold", "Dashed", "Dotted", "Corner Style").forEachIndexed { index, name ->
                        OutlinedButton(onClick = { frameStyle = index; showFrameMenu = false }, modifier = Modifier.fillMaxWidth()) { Text(uiText(name)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFrameMenu = false }) { Text(uiText("Close")) } }
        )
    }

    if (showCodeEditor) {
        AlertDialog(
            onDismissRequest = { showCodeEditor = false },
            title = { Text(uiText(if (codeType == "QR") "QR Code" else "Barcode")) },
            text = {
                OutlinedTextField(value = codeValue, onValueChange = { codeValue = it.take(500) }, label = { Text(uiText("Enter any text or number")) }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = { TextButton(onClick = { if (codeType == "QR") qrValue = codeValue else barcodeValue = codeValue; showCodeEditor = false }) { Text(uiText("Done")) } }
        )
    }

    if (showSizeOptions) {
        AlertDialog(
            onDismissRequest = { showSizeOptions = false },
            title = { Text(uiText("Select Sticker Size")) },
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
                    ) { Text(uiText("Custom Size")) }
                }
            },
            confirmButton = { TextButton(onClick = { showSizeOptions = false }) { Text(uiText("Close")) } }
        )
    }

    if (showSizeEditor) {
        AlertDialog(
            onDismissRequest = { showSizeEditor = false },
            title = { Text(uiText("Custom Label Size (mm)")) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customWidth, onValueChange = { customWidth = it.filter(Char::isDigit).take(3) }, label = { Text(uiText("Width")) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customHeight, onValueChange = { customHeight = it.filter(Char::isDigit).take(3) }, label = { Text(uiText("Height")) }, modifier = Modifier.weight(1f))
                }
            },
            confirmButton = { TextButton(onClick = { customSize = true; showSizeEditor = false }) { Text(uiText("Apply")) } }
        )
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFEAF6FC)),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF0757B8)).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = Color.White) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(uiText("Sticker Editor"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(uiText("Bixolon Style  •  $width × $height mm"), fontSize = 11.sp, color = Color(0xFFD8EAFE))
            }
            IconButton(onClick = { quantityText = "1"; showPrintPreview = true }) { Icon(Icons.Default.Print, contentDescription = uiText("Preview and print"), tint = Color.White) }
            IconButton(onClick = { showPrinterPicker = true }) { Icon(Icons.Default.Bluetooth, contentDescription = uiText("Bluetooth"), tint = Color.White) }
            IconButton(onClick = { showSizeOptions = true }) { Icon(Icons.Default.Settings, contentDescription = uiText("Label settings"), tint = Color.White) }
        }

        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(
            Modifier.weight(1f).fillMaxHeight()
                .clip(RoundedCornerShape(10.dp)).background(Color(0xFFF2F4F7)),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        // One-finger drags belong to sticker objects/resize handles.
                        // Only a pinch gesture may zoom and pan the whole canvas.
                        if (kotlin.math.abs(zoomChange - 1f) > 0.001f) {
                            canvasZoom = (canvasZoom * zoomChange).coerceIn(0.75f, 3.5f)
                            canvasPanX += pan.x
                            canvasPanY += pan.y
                        }
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                val ratio = safeRatio
                // Keep editor and preview at the same enlarged on-screen scale.
                val dpPerMm = 160f / 25.4f
                val stickerWidth = minOf(maxWidth, maxHeight * ratio, (width * dpPerMm).dp)
                val stickerHeight = stickerWidth / ratio
                Box(
                    Modifier.width(stickerWidth).height(stickerHeight)
                        .graphicsLayer {
                            scaleX = canvasZoom
                            scaleY = canvasZoom
                            translationX = canvasPanX
                            translationY = canvasPanY
                        }
                        .background(Color.White)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val up = waitForUpOrCancellation()
                                if (up != null) {
                                    selectedObject = ""
                                    selectedExtraId = null
                                    selectedBounds = null
                                }
                            }
                        }
                        .pointerInput(selectedObject, selectedExtraId, selectedBounds) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val bounds = selectedBounds
                                val handlePoints = bounds?.let {
                                    listOf(Offset(it.left, it.top), Offset(it.right, it.top), Offset(it.left, it.bottom), Offset(it.right, it.bottom))
                                }
                                val hitRadius = 36.dp.toPx()
                                val corner = handlePoints?.indices?.minByOrNull { index ->
                                    (handlePoints[index] - down.position).getDistance()
                                }?.takeIf { (handlePoints[it] - down.position).getDistance() <= hitRadius } ?: -1
                                if (corner >= 0 && bounds != null) {
                                    val initialScale = currentSelectedScale()
                                    val oppositeCorners = listOf(
                                        Offset(bounds.right, bounds.bottom),
                                        Offset(bounds.left, bounds.bottom),
                                        Offset(bounds.right, bounds.top),
                                        Offset(bounds.left, bounds.top)
                                    )
                                    val fixedAnchor = oppositeCorners[corner]
                                    val startDistance = (down.position - fixedAnchor).getDistance().coerceAtLeast(1f)
                                    down.consume()
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        val currentDistance = (change.position - fixedAnchor).getDistance()
                                        val factor = (currentDistance / startDistance).coerceIn(0.1f, 8f)
                                        applySelectedScale(initialScale * factor)
                                        change.consume()
                                    }
                                }
                            }
                        }
                        ,
                    contentAlignment = Alignment.Center
                ) {

                    if (labelImage != null) {
                        Image(
                            labelImage!!.asImageBitmap(),
                            contentDescription = uiText("Sticker image"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                                .pointerInput(Unit) { detectTapGestures(onTap = { selectElement("IMAGE") }) }
                                .pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("IMAGE") }) { change, drag -> change.consume(); imageOffsetX = (imageOffsetX + drag.x / size.width).coerceIn(-1f, 1f); imageOffsetY = (imageOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }
                                .then(if (selectedObject == "IMAGE") Modifier.selectionOutline() else Modifier)
                                .zIndex(if (selectedObject == "IMAGE") 10f else 0f)
                                .graphicsLayer {
                                scaleX = imageScale; scaleY = imageScale
                                translationX = imageOffsetX * size.width
                                translationY = imageOffsetY * size.height
                            }.then(if (selectedObject == "IMAGE") Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("IMAGE", updateOverflow)
                        )
                    }
                    Text(
                        labelText,
                        color = Color(0xFF17233D),
                        fontSize = fontSize.sp,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(6.dp)
                            .pointerInput(Unit) { detectTapGestures(onTap = { selectElement("TEXT") }, onDoubleTap = { selectElement("TEXT"); showTextEditor = true }) }
                            .pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("TEXT") }) { change, drag -> change.consume(); textOffsetX = (textOffsetX + drag.x / size.width).coerceIn(-1f, 1f); textOffsetY = (textOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }
                            .then(if (selectedObject == "TEXT") Modifier.selectionOutline() else Modifier)
                            .zIndex(if (selectedObject == "TEXT") 10f else 0f)
                            .graphicsLayer {
                            translationX = textOffsetX * size.width
                            translationY = textOffsetY * size.height
                        }.then(if (selectedObject == "TEXT") Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("TEXT", updateOverflow)
                    )
                    extraObjects.forEach { obj ->
                        if (obj.type == "TEXT") {
                            Text(obj.text, color = Color(0xFF17233D), fontSize = obj.fontSize.sp, fontWeight = if (obj.bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.pointerInput(obj.id) { detectTapGestures(onTap = { selectElement("EXTRA_TEXT", obj.id) }, onDoubleTap = { selectElement("EXTRA_TEXT", obj.id); showTextEditor = true }) }.pointerInput(obj.id) { detectDragGestures(onDragStart = { selectElement("EXTRA_TEXT", obj.id) }) { change, drag -> change.consume(); extraObjects = extraObjects.map { if (it.id == obj.id) it.copy(offsetX = (it.offsetX + drag.x / size.width).coerceIn(-1f, 1f), offsetY = (it.offsetY + drag.y / size.height).coerceIn(-1f, 1f)) else it } } }.then(if (selectedObject == "EXTRA_TEXT" && selectedExtraId == obj.id) Modifier.selectionOutline() else Modifier).zIndex(if ((selectedObject == "EXTRA_TEXT" || selectedObject == "EXTRA_IMAGE") && selectedExtraId == obj.id) 10f else 0f).graphicsLayer { translationX = obj.offsetX * size.width; translationY = obj.offsetY * size.height }.then(if (selectedObject == "EXTRA_TEXT" && selectedExtraId == obj.id) Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("EXTRA_TEXT_${obj.id}", updateOverflow))
                        } else if (obj.type == "IMAGE" && obj.imageUri != null) {
                            val extraBitmap = remember(obj.imageUri) { try { context.contentResolver.openInputStream(android.net.Uri.parse(obj.imageUri))?.use { BitmapFactory.decodeStream(it) } } catch (_: Exception) { null } }
                            if (extraBitmap != null) Image(extraBitmap.asImageBitmap(), contentDescription = uiText("Extra sticker image"), contentScale = ContentScale.Fit, modifier = Modifier.size(72.dp * obj.scale).pointerInput(obj.id) { detectTapGestures(onTap = { selectElement("EXTRA_IMAGE", obj.id) }) }.pointerInput(obj.id) { detectDragGestures(onDragStart = { selectElement("EXTRA_IMAGE", obj.id) }) { change, drag -> change.consume(); extraObjects = extraObjects.map { if (it.id == obj.id) it.copy(offsetX = (it.offsetX + drag.x / size.width).coerceIn(-1f, 1f), offsetY = (it.offsetY + drag.y / size.height).coerceIn(-1f, 1f)) else it } } }.then(if (selectedObject == "EXTRA_IMAGE" && selectedExtraId == obj.id) Modifier.selectionOutline() else Modifier).zIndex(if (selectedObject == "EXTRA_IMAGE" && selectedExtraId == obj.id) 10f else 0f).graphicsLayer { scaleX = 1f; scaleY = 1f; translationX = obj.offsetX * size.width; translationY = obj.offsetY * size.height }.then(if (selectedObject == "EXTRA_IMAGE" && selectedExtraId == obj.id) Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("EXTRA_IMAGE_${obj.id}", updateOverflow))
                        }
                    }
                    if (secondLabelText.isNotBlank()) {
                        Text(
                            secondLabelText,
                            color = Color(0xFF17233D),
                            fontSize = secondFontSize.sp,
                            fontWeight = if (secondBold) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = when (fontFamily) { "Serif" -> FontFamily.Serif; "Mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(6.dp)
                                .pointerInput(Unit) { detectTapGestures(onTap = { selectElement("TEXT2") }, onDoubleTap = { selectElement("TEXT2"); showTextEditor = true }) }
                                .pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("TEXT2") }) { change, drag -> change.consume(); secondOffsetX = (secondOffsetX + drag.x / size.width).coerceIn(-1f, 1f); secondOffsetY = (secondOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }
                                .then(if (selectedObject == "TEXT2") Modifier.selectionOutline() else Modifier)
                                .zIndex(if (selectedObject == "TEXT2") 10f else 0f)
                                .graphicsLayer {
                                translationX = secondOffsetX * size.width
                                translationY = secondOffsetY * size.height
                            }.then(if (selectedObject == "TEXT2") Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("TEXT2", updateOverflow)
                        )
                    }
                    if (qrBitmap != null) Image(qrBitmap!!.asImageBitmap(), contentDescription = uiText("QR Code"), contentScale = ContentScale.Fit,
                        modifier = Modifier.align(Alignment.Center).offset(x = stickerWidth * qrOffsetX, y = stickerHeight * qrOffsetY).size(stickerWidth * 0.42f * qrScale).pointerInput(Unit) { detectTapGestures(onTap = { selectElement("QR") }) }.pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("QR") }) { change, drag -> change.consume(); qrOffsetX = (qrOffsetX + drag.x / size.width).coerceIn(-1f, 1f); qrOffsetY = (qrOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }.then(if (selectedObject == "QR") Modifier.selectionOutline() else Modifier).zIndex(if (selectedObject == "QR") 10f else 0f).then(if (selectedObject == "QR") Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("QR", updateOverflow))
                    if (barcodeBitmap != null) Image(barcodeBitmap!!.asImageBitmap(), contentDescription = uiText("Barcode"), contentScale = ContentScale.Fit,
                        modifier = Modifier.align(Alignment.Center).offset(x = stickerWidth * barcodeOffsetX, y = stickerHeight * barcodeOffsetY).width(stickerWidth * 0.88f * barcodeScale).height(stickerHeight * 0.32f * barcodeScale).pointerInput(Unit) { detectTapGestures(onTap = { selectElement("BARCODE") }) }.pointerInput(Unit) { detectDragGestures(onDragStart = { selectElement("BARCODE") }) { change, drag -> change.consume(); barcodeOffsetX = (barcodeOffsetX + drag.x / size.width).coerceIn(-1f, 1f); barcodeOffsetY = (barcodeOffsetY + drag.y / size.height).coerceIn(-1f, 1f) } }.then(if (selectedObject == "BARCODE") Modifier.selectionOutline() else Modifier).zIndex(if (selectedObject == "BARCODE") 10f else 0f).then(if (selectedObject == "BARCODE") Modifier.onGloballyPositioned { selectedBounds = it.boundsInParent() } else Modifier).trackOverflow("BARCODE", updateOverflow))
                    if (labelText.isBlank() && secondLabelText.isBlank() && imageUri == null && qrValue.isBlank() && barcodeValue.isBlank() && extraObjects.isEmpty()) {
                        Column(
                            Modifier.align(Alignment.Center).clip(RoundedCornerShape(14.dp)).clickable { showInsertMenu = true }.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF3B3B3B), modifier = Modifier.size(42.dp))
                            Text(uiText("Add text or image here"), color = Color(0xFF333333), fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
                    androidx.compose.foundation.Canvas(
                    Modifier.width(stickerWidth).height(stickerHeight)
                ) {
                    drawRoundRect(
                        color = if (overflowKeys.isEmpty()) Color(0xFFB58A62) else Color.Red,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                    )
                }
                if (overflowKeys.isNotEmpty()) Text(uiText("OBJECT OUTSIDE LABEL"), color = Color.Red, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).background(Color.White.copy(alpha = 0.85f)))

            }
        }

        Column(
            Modifier.width(112.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                .background(Color.White).padding(6.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(uiText("OBJECT"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1672D4)).padding(vertical = 8.dp), textAlign = TextAlign.Center)
            OutlinedButton(onClick = {
                val item = DesignObject(type = "TEXT")
                extraObjects = extraObjects + item; selectedExtraId = item.id; selectedObject = "EXTRA_TEXT"; showTextEditor = true
            }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.TextFields, null); Text(uiText("Text"), fontSize = 10.sp) }
            }
            OutlinedButton(onClick = { addingExtraImage = true; galleryLauncher.launch(arrayOf("image/*")) },
                modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Image, null); Text(uiText("Image"), fontSize = 10.sp) }
            }
            OutlinedButton(onClick = { codeType = "QR"; codeValue = qrValue; selectedObject = "QR"; showCodeEditor = true },
                modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.QrCode2, null); Text(uiText("QR Code"), fontSize = 10.sp) }
            }
            OutlinedButton(onClick = { codeType = "BARCODE"; codeValue = barcodeValue; selectedObject = "BARCODE"; showCodeEditor = true },
                modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Print, null); Text(uiText("Barcode"), fontSize = 10.sp) }
            }
            Text(uiText("BORDER"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1672D4)).padding(vertical = 8.dp), textAlign = TextAlign.Center)
            OutlinedButton(onClick = { frameStyle = 0 }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Text(uiText("None"), fontSize = 10.sp)
            }
            OutlinedButton(onClick = { showFrameMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Text(uiText("Frame"), fontSize = 10.sp)
            }
            Text(uiText("LABEL SIZE"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1672D4)).padding(vertical = 8.dp), textAlign = TextAlign.Center)
            OutlinedButton(onClick = { showSizeOptions = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Text(uiText("$width × $height mm"), fontSize = 10.sp, maxLines = 1)
            }
            OutlinedButton(onClick = { showInsertMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(2.dp)) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)); Text(uiText("More"), fontSize = 10.sp)
            }
        }
        }

        if (selectedObject in listOf("TEXT", "TEXT2", "IMAGE", "QR", "BARCODE", "EXTRA_TEXT", "EXTRA_IMAGE")) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(uiText("Size"), modifier = Modifier.width(42.dp), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    val selectedExtra = extraObjects.firstOrNull { it.id == selectedExtraId }
                    val scaleValue = when (selectedObject) { "EXTRA_IMAGE" -> selectedExtra?.scale ?: 1f; "EXTRA_TEXT" -> (selectedExtra?.fontSize ?: 22f) / 22f; "IMAGE" -> imageScale; "TEXT2" -> secondFontSize / 22f; "TEXT" -> fontSize / 22f; "QR" -> qrScale; else -> barcodeScale }
                    Slider(value = scaleValue, onValueChange = { v -> when (selectedObject) {
                        "EXTRA_IMAGE" -> extraObjects = extraObjects.map { if (it.id == selectedExtraId) it.copy(scale = v.coerceIn(0.2f, 4f)) else it }
                        "EXTRA_TEXT" -> extraObjects = extraObjects.map { if (it.id == selectedExtraId) it.copy(fontSize = (v * 22f).coerceIn(10f, 60f)) else it }
                        "IMAGE" -> imageScale = v.coerceIn(1f, 4f)
                        "TEXT2" -> secondFontSize = (v * 22f).coerceIn(10f, 60f)
                        "TEXT" -> fontSize = (v * 22f).coerceIn(10f, 60f)
                        "QR" -> qrScale = v.coerceIn(0.3f, 4f)
                        "BARCODE" -> barcodeScale = v.coerceIn(0.3f, 4f)
                    } }, valueRange = if (selectedObject == "IMAGE") 1f..4f else if (selectedObject == "EXTRA_IMAGE") 0.2f..4f else if (selectedObject.startsWith("TEXT")) 0.45f..2.7f else 0.3f..4f, modifier = Modifier.weight(1f))
                    Text(uiText("${(scaleValue * 100).toInt()}%"), fontSize = 11.sp, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        DesignerActionButton("Left", Icons.Default.ArrowBack, Modifier.weight(1f)) { moveSelected(-0.04f, 0f) }
                        DesignerActionButton("Right", Icons.Default.ArrowForward, Modifier.weight(1f)) { moveSelected(0.04f, 0f) }
                        DesignerActionButton("Up", Icons.Default.ArrowUpward, Modifier.weight(1f)) { moveSelected(0f, -0.04f) }
                        DesignerActionButton("Down", Icons.Default.ArrowDownward, Modifier.weight(1f)) { moveSelected(0f, 0.04f) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        DesignerActionButton("Copy", Icons.Default.ContentCopy, Modifier.weight(1f)) {
                            val item = extraObjects.firstOrNull { it.id == selectedExtraId }
                            if (item != null) {
                                val copy = item.copy(id = java.util.UUID.randomUUID().toString(), offsetX = (item.offsetX + 0.05f).coerceIn(-1f, 1f), offsetY = (item.offsetY + 0.05f).coerceIn(-1f, 1f))
                                extraObjects = extraObjects + copy; selectedExtraId = copy.id
                            } else when (selectedObject) {
                                "TEXT" -> { val copy = DesignObject(type = "TEXT", text = labelText, fontSize = fontSize, bold = bold, offsetX = (textOffsetX + 0.05f).coerceIn(-1f, 1f), offsetY = (textOffsetY + 0.05f).coerceIn(-1f, 1f)); extraObjects = extraObjects + copy; selectedExtraId = copy.id; selectedObject = "EXTRA_TEXT" }
                                "TEXT2" -> { val copy = DesignObject(type = "TEXT", text = secondLabelText, fontSize = secondFontSize, bold = secondBold, offsetX = (secondOffsetX + 0.05f).coerceIn(-1f, 1f), offsetY = (secondOffsetY + 0.05f).coerceIn(-1f, 1f)); extraObjects = extraObjects + copy; selectedExtraId = copy.id; selectedObject = "EXTRA_TEXT" }
                            }
                        }
                        DesignerActionButton("Clear", Icons.Default.ClearAll, Modifier.weight(1f)) { showClearConfirm = true }
                        DesignerActionButton("Edit", Icons.Default.Edit, Modifier.weight(1f)) {
                            if (selectedObject == "EXTRA_TEXT" || selectedObject == "TEXT" || selectedObject == "TEXT2") showTextEditor = true
                            else if (selectedObject == "EXTRA_IMAGE" || selectedObject == "IMAGE") showImageEditor = true
                            else if (selectedObject == "QR" || selectedObject == "BARCODE") { codeType = selectedObject; codeValue = if (selectedObject == "QR") qrValue else barcodeValue; showCodeEditor = true }
                        }
                        DesignerActionButton("Delete", Icons.Default.Delete, Modifier.weight(1f)) {
                            val id = selectedExtraId
                            if (id != null) { extraObjects = extraObjects.filterNot { it.id == id }; selectedExtraId = null; selectedObject = "TEXT" }
                            else when (selectedObject) { "TEXT" -> labelText = ""; "TEXT2" -> secondLabelText = ""; "IMAGE" -> { imageUri = null; imageScale = 1f }; "QR" -> qrValue = ""; "BARCODE" -> barcodeValue = "" }
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { quantityText = "1"; showPrintPreview = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF239ED0))
            ) {
                Icon(Icons.Default.Print, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text(uiText("Print"), fontSize = 17.sp)
            }
            OutlinedButton(
                onClick = {
                    if (width !in 1..200 || height !in 1..200) {
                        Toast.makeText(context, uiText("Size must be between 1 and 200 mm"), Toast.LENGTH_SHORT).show()
                    } else {
                        LabelStorage.save(context, currentLabel.copy(extraObjectsJson = DesignObject.encode(extraObjects)))
                        context.getSharedPreferences("label_sticker_designs", 0).edit()
                            .putString("last_text", labelText).putInt("last_width", width)
                            .putInt("last_height", height).putFloat("last_font_size", fontSize)
                            .putBoolean("last_bold", bold).putInt("last_color", 0).apply()
                        Toast.makeText(context, uiText("Design saved"), Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text(uiText("Save"), fontSize = 17.sp)
            }
        }
    }
}



private fun Modifier.selectionOutline(): Modifier = this.then(
    Modifier.drawBehind {
        val strokeWidth = 1.dp.toPx()
        val inset = strokeWidth / 2f
        val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
            floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f
        )
        drawRoundRect(
            color = Color(0xFF1765E8),
            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth, pathEffect = dash)
        )
        val handleRadius = 5.dp.toPx()
        val points = listOf(
            androidx.compose.ui.geometry.Offset(inset, inset),
            androidx.compose.ui.geometry.Offset(size.width - inset, inset),
            androidx.compose.ui.geometry.Offset(inset, size.height - inset),
            androidx.compose.ui.geometry.Offset(size.width - inset, size.height - inset)
        )
        points.forEach { point ->
            drawCircle(Color.White, handleRadius, point)
            drawCircle(Color(0xFF1765E8), handleRadius, point, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
    }
)

private fun Modifier.trackOverflow(key: String, update: (String, Boolean) -> Unit): Modifier =
    this.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInParent()
        val parent = coordinates.parentLayoutCoordinates?.size
        if (parent != null) {
            val outside = bounds.left < -1f || bounds.top < -1f ||
                bounds.right > parent.width + 1f || bounds.bottom > parent.height + 1f
            update(key, outside)
        }
    }

@Composable
private fun DesignerActionButton(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4B3324)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE3D4C5))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = uiText(title), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(uiText(title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun DesignerToolButton(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4B3324)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE3D4C5))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = title, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(2.dp))
            Text(uiText(title), fontSize = 9.sp, maxLines = 1)
        }
    }
}
