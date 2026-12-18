package com.labels.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class LabelSize(val title: String, val width: Int, val height: Int)

private val labelSizes = listOf(
    LabelSize("30 × 19", 30, 19),
    LabelSize("38 × 28", 38, 28),
    LabelSize("50 × 50", 50, 50)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LabelsApp() }
    }
}

@Composable
private fun LabelsApp() {
    var selected by remember { mutableStateOf<LabelSize?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF172B4D),
            background = Color(0xFFF5F7FA),
            surface = Color.White
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (selected == null) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(28.dp))
                    Text("Labels", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172B4D))
                    Text("اپنا اسٹیکر سائز منتخب کریں", fontSize = 15.sp, color = Color(0xFF65758B))
                    Spacer(Modifier.height(34.dp))
                    labelSizes.forEach { size ->
                        SizeCard(size) { selected = size }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            } else {
                PreviewScreen(selected!!) { selected = null }
            }
        }
    }
}

@Composable
private fun SizeCard(size: LabelSize, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(112.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(size.title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172B4D))
                Text("اسٹیکر ڈیزائن", fontSize = 14.sp, color = Color(0xFF718096))
            }
            Box(
                Modifier.size(48.dp).background(Color(0xFFEAF0F8), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("›", fontSize = 34.sp, color = Color(0xFF172B4D))
            }
        }
    }
}

@Composable
private fun PreviewScreen(size: LabelSize, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Labels", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172B4D))
        }
        Text("${size.title} mm", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            StickerPreview(size)
        }
        Text("یہ ابتدائی ڈیزائن پریویو ہے۔", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF65758B))
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StickerPreview(size: LabelSize) {
    val ratio = size.width.toFloat() / size.height.toFloat()
    val stickerWidth = if (ratio >= 1f) 300.dp else 230.dp
    val stickerHeight = stickerWidth / ratio
    Column(
        Modifier.width(stickerWidth).heightIn(max = 390.dp).aspectRatio(ratio)
            .background(Color.White, RoundedCornerShape(4.dp))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text("نمونہ اسٹیکر", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Text("مصنوعات کا نام", fontSize = 12.sp, color = Color.Black)
        Text("MRP 320", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Canvas(Modifier.fillMaxWidth().height(if (size.height <= 20) 30.dp else 52.dp)) {
            val bars = listOf(2f,1f,3f,1f,1f,2f,4f,1f,2f,1f,3f,1f,2f,4f,1f,1f,3f,2f,1f,4f,2f,1f,1f,3f,2f,4f,1f,2f,1f,3f,1f,2f)
            var x = 0f
            bars.forEachIndexed { i, unit ->
                val w = unit * 1.8f
                if (i % 2 == 0) drawRect(Color.Black, Offset(x, 0f), androidx.compose.ui.geometry.Size(w, this.size.height))
                x += w + 1.2f
            }
        }
        Text("123456789012", fontSize = 10.sp, color = Color.Black, letterSpacing = 2.sp)
    }
}
