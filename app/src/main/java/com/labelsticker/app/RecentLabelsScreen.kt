package com.labelsticker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val RecentBlue = Color(0xFF239ED0)
private val RecentPaleBlue = Color(0xFFE8F7FC)

@Composable
fun RecentLabelsScreen(onBack: () -> Unit, onEdit: (SavedLabel) -> Unit) {
    val context = LocalContext.current
    val recent = remember { LabelStorage.all(context).take(20) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF5FAFC)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = RecentBlue) }
            Text(uiText("Recent Labels"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
        }
        if (recent.isEmpty()) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = RecentPaleBlue)) {
                Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, contentDescription = null, tint = RecentBlue, modifier = Modifier.size(38.dp))
                    Text(uiText("No saved labels yet"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recent) { label ->
                    Card(onClick = { onEdit(label) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1.45f).background(RecentPaleBlue, RoundedCornerShape(12.dp)).padding(9.dp), contentAlignment = Alignment.Center) {
                                Text(label.text.ifBlank { uiText("Untitled label") }, color = Color(0xFF17233D), fontWeight = if (label.bold) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 3, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(label.text.ifBlank { "Untitled label" }, color = Color(0xFF17233D), fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                            Text(uiText("${label.width} × ${label.height} mm"), color = RecentBlue, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
