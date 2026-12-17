package com.labelsticker.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DefaultStickersScreen(onBack: () -> Unit, onChoose: (SavedLabel) -> Unit) {
    val templates = listOf(
        SavedLabel(0L, "PRICE", 30, 19, 22f, true, 0),
        SavedLabel(0L, "SALE", 30, 19, 24f, true, 1),
        SavedLabel(0L, "THANK YOU", 40, 30, 22f, true, 2),
        SavedLabel(0L, "FRAGILE", 50, 30, 24f, true, 1),
        SavedLabel(0L, "باریک بینی سے سنبھالیں", 50, 30, 18f, true, 0)
    )
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Default Stickers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(templates) { template ->
                Card(onClick = { onChoose(template.copy(id = System.currentTimeMillis())) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color(0xFF1765E8))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(template.text, fontWeight = FontWeight.Bold)
                            Text("${template.width} × ${template.height} mm", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("استعمال کریں", color = Color(0xFF1765E8))
                    }
                }
            }
        }
    }
}
