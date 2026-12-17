package com.labelsticker.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun RecentLabelsScreen(onBack: () -> Unit, onEdit: (SavedLabel) -> Unit) {
    val context = LocalContext.current
    val recent = remember { LabelStorage.all(context).take(20) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Recent Labels", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (recent.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF1765E8), modifier = Modifier.size(36.dp))
                    Text("ابھی کوئی محفوظ لیبل موجود نہیں", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recent) { label ->
                    Card(onClick = { onEdit(label) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF1765E8))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label.text.ifBlank { "Untitled label" }, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("${label.width} × ${label.height} mm", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Edit", color = Color(0xFF1765E8))
                        }
                    }
                }
            }
        }
    }
}
