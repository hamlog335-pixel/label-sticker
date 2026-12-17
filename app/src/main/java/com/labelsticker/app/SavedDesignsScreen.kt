package com.labelsticker.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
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

private val StickersBlue = Color(0xFF239ED0)
private val StickersPaleBlue = Color(0xFFE8F7FC)

@Composable
fun SavedDesignsScreen(onBack: () -> Unit, onEdit: (SavedLabel) -> Unit) {
    val context = LocalContext.current
    var labels by remember { mutableStateOf(LabelStorage.all(context)) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFFF5FAFC)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = StickersBlue)
            }
            Text(
                "My Stickers",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF17233D)
            )
        }

        if (labels.isEmpty()) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = StickersPaleBlue)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = StickersBlue, modifier = Modifier.size(38.dp))
                    Text(uiText("No saved stickers yet"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                    Text(uiText("Create and save a new sticker"), color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(labels, key = { it.id }) { label ->
                    Card(
                        onClick = { onEdit(label) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1.45f)
                                    .background(StickersPaleBlue, RoundedCornerShape(12.dp))
                                    .padding(9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(0.88f).fillMaxHeight(0.72f)
                                        .background(Color.White, RoundedCornerShape(5.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label.text.ifBlank { uiText("Untitled label") },
                                        color = Color(0xFF17233D),
                                        fontWeight = if (label.bold) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                            Text(
                                label.text.ifBlank { "Untitled label" },
                                color = Color(0xFF17233D),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${label.width} × ${label.height} mm",
                                    color = StickersBlue,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onEdit(label) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                        Text(uiText("Edit"), color = StickersBlue, fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            LabelStorage.delete(context, label.id)
                                            labels = LabelStorage.all(context)
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = uiText("Delete"), tint = Color(0xFFB42318), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
