
package com.labelsticker.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF1765E8)
private val LightBlue = Color(0xFFEAF2FF)
private val PageColor = Color(0xFFF7F9FD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.WHITE
        window.navigationBarColor = android.graphics.Color.WHITE
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent {
            LabelStickerApp()
        }
    }
}

@Composable
fun LabelStickerApp() {
    val context = LocalContext.current
    var showDesigner by remember { mutableStateOf(false) }
    var showSaved by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var editingLabel by remember { mutableStateOf<SavedLabel?>(null) }
    var showPrinterDialog by remember { mutableStateOf(false) }
    var printerName by remember { mutableStateOf(BixolonPrinterManager.connectedName) }

    BackHandler(enabled = showDesigner || showSaved || showSettings) {
        if (showDesigner) {
            showDesigner = false
            editingLabel = null
        } else if (showSaved) {
            showSaved = false
        } else if (showSettings) {
            showSettings = false
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue,
            background = PageColor,
            surface = Color.White
        )
    ) {
        if (showPrinterDialog) {
            PrinterConnectionDialog(
                onDismiss = { showPrinterDialog = false },
                onConnected = { name ->
                    printerName = name
                    showPrinterDialog = false
                    Toast.makeText(context, "پرنٹر منسلک ہوگیا: $name", Toast.LENGTH_SHORT).show()
                }
            )
        }
        if (showSettings) {
            SettingsScreen(onBack = { showSettings = false })
        } else if (showSaved) {
            SavedDesignsScreen(onBack = { showSaved = false }, onEdit = { label -> editingLabel = label; showSaved = false; showDesigner = true })
        } else if (showDesigner) {
            DesignerScreen(onBack = { showDesigner = false; editingLabel = null }, initialLabel = editingLabel)
        } else {
        Scaffold(
            containerColor = PageColor,
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White
                ) {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Icon(Icons.Default.LocalOffer, null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showDesigner = true },
                        icon = { Icon(Icons.Default.Add, null) },
                        label = { Text("New") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showSaved = true },
                        icon = { Icon(Icons.Default.FolderOpen, null) },
                        label = { Text("Designs") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { showSettings = true },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text("Settings") }
                    )
                }
            }
        ) { innerPadding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // App Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = Blue,
                        modifier = Modifier.size(42.dp)
                    )

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Label Sticker",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF17233D)
                        )
                        Text(
                            "Design • Customize • Print",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    IconButton(onClick = {
                        showSettings = true
                    }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Blue
                        )
                    }
                }

                // Main Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Blue
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Create Your\nLabel Sticker",
                            fontSize = 27.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            "Design your own sticker\nand print it easily.",
                            fontSize = 15.sp,
                            color = Color.White
                        )

                        Button(
                            onClick = { showDesigner = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Blue
                            ),
                            shape = RoundedCornerShape(30.dp)
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("New Label", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickCard(
                        title = "Connect\nPrinter",
                        icon = { Icon(Icons.Default.Bluetooth, null, tint = Blue, modifier = Modifier.size(30.dp)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        showPrinterDialog = true
                    }

                    QuickCard(
                        title = "My\nDesigns",
                        icon = { Icon(Icons.Default.FolderOpen, null, tint = Blue, modifier = Modifier.size(30.dp)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        showSaved = true
                    }

                    QuickCard(
                        title = "Recent\nLabels",
                        icon = { Icon(Icons.Default.History, null, tint = Blue, modifier = Modifier.size(30.dp)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Toast.makeText(context, "Recent Labels coming soon", Toast.LENGTH_SHORT).show()
                    }
                }

                // Printer Status
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = LightBlue
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Print,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(30.dp)
                        )

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Printer Status",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF17233D)
                            )
                            Text(
                                printerName?.let { "منسلک: $it" } ?: "پرنٹر منسلک نہیں",
                                fontSize = 13.sp,
                                color = Color.Gray
                            )
                        }

                        Text(
                            if (printerName != null) "ONLINE" else "OFFLINE",
                            color = if (printerName != null) Color(0xFF15803D) else Color(0xFFB45309),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Recent Labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Recent Labels",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        showSaved = true
                    }) {
                        Text("See All")
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "No labels yet",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Your recent designs will appear here.",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
fun QuickCard(
    title: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp
            )
        }
    }
}


@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("label_sticker_designs", 0) }
    val options = listOf("30 × 19 ملی میٹر" to (30 to 19), "28 × 38 ملی میٹر" to (28 to 38), "50 × 50 ملی میٹر" to (50 to 50))
    var selected by remember {
        mutableIntStateOf(options.indexOfFirst {
            it.second.first == prefs.getInt("default_width", 30) && it.second.second == prefs.getInt("default_height", 19)
        }.coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize().background(PageColor).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("واپس") }
            Text("سیٹنگز", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text("نئے لیبل کا ڈیفالٹ سائز", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text("یہ سائز ہر نئے ڈیزائن میں پہلے سے منتخب ہوگا۔")
        options.forEachIndexed { index, option ->
            Card(onClick = { selected = index }, colors = CardDefaults.cardColors(containerColor = if (selected == index) LightBlue else Color.White)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected == index, onClick = { selected = index })
                    Spacer(Modifier.width(8.dp))
                    Text(option.first, fontWeight = FontWeight.Medium)
                }
            }
        }
        Button(onClick = {
            val size = options[selected].second
            prefs.edit().putInt("default_width", size.first).putInt("default_height", size.second).apply()
            Toast.makeText(context, "ڈیفالٹ سائز محفوظ ہوگیا", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("سیٹنگ محفوظ کریں") }
        Divider()
        Text("پرنٹر", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(BixolonPrinterManager.connectedName?.let { "منسلک پرنٹر: $it" } ?: "ابھی کوئی پرنٹر منسلک نہیں")
        if (BixolonPrinterManager.isConnected()) {
            OutlinedButton(onClick = {
                BixolonPrinterManager.disconnect()
                Toast.makeText(context, "پرنٹر منقطع ہوگیا", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("پرنٹر منقطع کریں") }
        }
        Text("لیبل اسٹیکر ایپ", color = Color.Gray, fontSize = 12.sp)
    }
}
