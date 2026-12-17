package com.labelsticker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val DefaultBlue = Color(0xFF239ED0)
private val DefaultPaleBlue = Color(0xFFE8F7FC)

@Composable
fun DefaultStickersScreen(onBack: () -> Unit, onChoose: (SavedLabel) -> Unit) {
    val templates = listOf(
        SavedLabel(0L, uiText("PRICE"), 30, 19, 22f, true, 0),
        SavedLabel(0L, uiText("SALE"), 30, 19, 24f, true, 1),
        SavedLabel(0L, uiText("THANK YOU"), 40, 30, 22f, true, 2),
        SavedLabel(0L, uiText("FRAGILE"), 50, 30, 24f, true, 1),
        SavedLabel(0L, uiText("Handle with care"), 50, 30, 18f, true, 0)
    )
    Column(Modifier.fillMaxSize().background(Color(0xFFF5FAFC)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = DefaultBlue) }
            Text(uiText("Default Stickers"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
        }
        LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(templates) { template ->
                Card(onClick = { onChoose(template.copy(id = System.currentTimeMillis())) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1.45f).background(DefaultPaleBlue, RoundedCornerShape(12.dp)).padding(9.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth(0.88f).fillMaxHeight(0.72f).background(Color.White, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                                Text(template.text, color = Color(0xFF17233D), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Text(template.text, color = Color(0xFF17233D), fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                        Text(uiText("${template.width} × ${template.height} mm"), color = DefaultBlue, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
