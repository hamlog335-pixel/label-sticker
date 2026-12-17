package com.labelsticker.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class LabelSize(val title: String, val width: Int, val height: Int)

@Composable
fun DesignerScreen(onBack: () -> Unit, initialLabel: SavedLabel? = null) {
    val context = LocalContext.current
    val sizes = listOf(LabelSize("40 × 30 mm", 40, 30), LabelSize("50 × 30 mm", 50, 30), LabelSize("60 × 40 mm", 60, 40))
    var selectedSize by remember(initialLabel) { mutableIntStateOf(initialLabel?.let { sizes.indexOfFirst { s -> s.width == it.width && s.height == it.height }.coerceAtLeast(0) } ?: 0) }
    var labelText by remember(initialLabel) { mutableStateOf(initialLabel?.text ?: "My Label") }
    var fontSize by remember(initialLabel) { mutableFloatStateOf(initialLabel?.fontSize ?: 22f) }
    var bold by remember(initialLabel) { mutableStateOf(initialLabel?.bold ?: true) }
    var selectedColor by remember(initialLabel) { mutableIntStateOf(initialLabel?.colorIndex?.coerceIn(0, 3) ?: 0) }
    val colors = listOf(Color.White, Color(0xFFFFF3CD), Color(0xFFEAF2FF), Color(0xFFE8F5E9))
    val names = listOf("سفید", "کریم", "ہلکا نیلا", "ہلکا سبز")

    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9FD)).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1765E8)) }
            Text(if (initialLabel == null) "نیا لیبل ڈیزائن کریں" else "ڈیزائن میں ترمیم کریں", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
        }
        Text("پیش منظر", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().aspectRatio(sizes[selectedSize].width.toFloat() / sizes[selectedSize].height).background(colors[selectedColor], RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Text(labelText.ifBlank { " " }, color = Color(0xFF17233D), fontSize = fontSize.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
                }
            }
        }
        Text("لیبل کا سائز", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            sizes.forEachIndexed { index, size -> FilterChip(selected = selectedSize == index, onClick = { selectedSize = index }, label = { Text(size.title, fontSize = 11.sp) }) }
        }
        Text("اپنا متن لکھیں", fontWeight = FontWeight.Bold)
        OutlinedTextField(value = labelText, onValueChange = { labelText = it }, modifier = Modifier.fillMaxWidth(), minLines = 2, placeholder = { Text("یہاں اپنا متن لکھیں") })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("متن کا سائز", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${fontSize.toInt()} sp", color = Color(0xFF1765E8), fontWeight = FontWeight.Bold)
        }
        Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 10f..40f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("موٹا متن", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Switch(checked = bold, onCheckedChange = { bold = it })
        }
        Text("پس منظر کا رنگ", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            colors.forEachIndexed { index, color -> FilterChip(selected = selectedColor == index, onClick = { selectedColor = index }, label = { Text(names[index], fontSize = 11.sp) }, leadingIcon = { Box(Modifier.size(13.dp).background(color, RoundedCornerShape(50))) }) }
        }
        Button(onClick = {
            val label = SavedLabel(initialLabel?.id ?: System.currentTimeMillis(), labelText, sizes[selectedSize].width, sizes[selectedSize].height, fontSize, bold, selectedColor)
            Thread {
                try {
                    val result = BixolonPrinterManager.printLabel(context, label)
                    context.mainExecutor.execute { Toast.makeText(context, result, Toast.LENGTH_SHORT).show() }
                } catch (e: Exception) {
                    context.mainExecutor.execute { Toast.makeText(context, e.message ?: "پرنٹنگ ناکام", Toast.LENGTH_LONG).show() }
                }
            }.start()
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Print, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("لیبل پرنٹ کریں", fontWeight = FontWeight.Bold)
        }
        Button(onClick = {
            LabelStorage.save(context, SavedLabel(initialLabel?.id ?: System.currentTimeMillis(), labelText, sizes[selectedSize].width, sizes[selectedSize].height, fontSize, bold, selectedColor))
            context.getSharedPreferences("label_sticker_designs", 0).edit()
                .putString("last_text", labelText)
                .putInt("last_width", sizes[selectedSize].width)
                .putInt("last_height", sizes[selectedSize].height)
                .putFloat("last_font_size", fontSize)
                .putBoolean("last_bold", bold)
                .putInt("last_color", selectedColor).apply()
            Toast.makeText(context, "ڈیزائن محفوظ ہوگیا", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ڈیزائن محفوظ کریں", fontWeight = FontWeight.Bold)
        }
    }
}
