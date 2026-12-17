package com.labelsticker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SavedDesignsScreen(onBack: () -> Unit, onEdit: (SavedLabel) -> Unit) {
    val context = LocalContext.current
    var labels by remember { mutableStateOf(LabelStorage.all(context)) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF7F9FD)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF239ED0)) }
            Text("Saved Designs", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
        }
        Spacer(Modifier.height(12.dp))
        if (labels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, null, tint = Color(0xFF1765E8), modifier = Modifier.size(48.dp))
                    Text("No saved designs yet", fontWeight = FontWeight.Bold)
                    Text("Create and save a new label", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(labels, key = { it.id }) { label ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { onEdit(label) }) {
                                Text(label.text.ifBlank { "Untitled label" }, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text("${label.width} × ${label.height} mm", color = Color.Gray, fontSize = 12.sp)
                            }
                            IconButton(onClick = { onEdit(label) }) { Icon(Icons.Default.Edit, "Edit", tint = Color(0xFF1765E8)) }
                            IconButton(onClick = { LabelStorage.delete(context, label.id); labels = LabelStorage.all(context) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFB42318))
                            }
                        }
                    }
                }
            }
        }
    }
}
