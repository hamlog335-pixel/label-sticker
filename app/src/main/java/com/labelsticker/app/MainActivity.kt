package com.labelsticker.app

import android.os.Bundle
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

private val Blue = Color(0xFF239ED0)
private val LightBlue = Color(0xFFEAF6FC)
private val PageColor = Color(0xFFF7F9FD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.WHITE
        window.navigationBarColor = android.graphics.Color.WHITE
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent { LabelStickerApp() }
    }
}

@Composable
fun LabelStickerApp() {
    val context = LocalContext.current
    var showDesigner by remember { mutableStateOf(false) }
    var showSaved by remember { mutableStateOf(false) }
    var showRecent by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showDefaults by remember { mutableStateOf(false) }
    var editingLabel by remember { mutableStateOf<SavedLabel?>(null) }
    var showPrinterDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var printerName by remember { mutableStateOf(BixolonPrinterManager.connectedName) }

    LaunchedEffect(Unit) {
        AppLanguage.isUrdu = context.getSharedPreferences("label_sticker_designs", 0).getBoolean("app_urdu", false)
        Thread {
            try { BixolonPrinterManager.reconnectSaved(context) } catch (_: Exception) { }
            val name = BixolonPrinterManager.connectedName
            context.mainExecutor.execute { printerName = name }
        }.start()
    }

    BackHandler(enabled = true) {
        if (showDesigner) {
            showDesigner = false
            editingLabel = null
        } else if (showSaved) {
            showSaved = false
        } else if (showRecent) {
            showRecent = false
        } else if (showSettings) {
            showSettings = false
        } else if (showDefaults) {
            showDefaults = false
        } else if (showExitConfirm) {
            showExitConfirm = false
        } else {
            showExitConfirm = true
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (AppLanguage.isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = Blue, background = PageColor, surface = Color.White)
    ) {
        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = Color.White,
                title = { Text(uiText("Exit app?"), color = Color(0xFF17233D), fontWeight = FontWeight.Bold) },
                text = { Text(uiText("Do you want to exit the app?"), color = Color(0xFF60758A)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirm = false
                            (context as? Activity)?.finish()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = Color.White)
                    ) { Text(uiText("Exit"), fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showExitConfirm = false },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF60758A)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB8C9D6))
                    ) { Text(uiText("Cancel"), fontWeight = FontWeight.SemiBold) }
                }
            )
        }
        if (showPrinterDialog) {
            PrinterConnectionDialog(
                onDismiss = { showPrinterDialog = false },
                onConnected = { name ->
                    printerName = name
                    showPrinterDialog = false
                    Toast.makeText(context, uiText("Printer connected: $name"), Toast.LENGTH_SHORT).show()
                }
            )
        }
        if (showDefaults) {
            DefaultStickersScreen(onBack = { showDefaults = false }, onChoose = { label -> editingLabel = label; showDefaults = false; showDesigner = true })
        } else if (showSettings) {
            SettingsScreen(
                onBack = { showSettings = false },
                onBluetoothClick = { showPrinterDialog = true }
            )
        } else if (showRecent) {
            RecentLabelsScreen(onBack = { showRecent = false }, onEdit = { label -> editingLabel = label; showRecent = false; showDesigner = true })
        } else if (showSaved) {
            SavedDesignsScreen(onBack = { showSaved = false }, onEdit = { label -> editingLabel = label; showSaved = false; showDesigner = true })
        } else if (showDesigner) {
            DesignerScreen(onBack = { showDesigner = false; editingLabel = null }, initialLabel = editingLabel)
        } else {
            Scaffold(
                containerColor = PageColor,
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = LightBlue,
                            unselectedIconColor = Color(0xFF7A8794),
                            unselectedTextColor = Color(0xFF7A8794)
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = {},
                            icon = { Icon(Icons.Default.Home, contentDescription = uiText("Home"), modifier = Modifier.size(22.dp)) },
                            label = { Text(uiText("Home"), fontWeight = FontWeight.SemiBold) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { showSettings = true },
                            icon = { Icon(Icons.Default.Settings, contentDescription = uiText("Settings"), modifier = Modifier.size(22.dp)) },
                            label = { Text(uiText("Settings"), fontWeight = FontWeight.SemiBold) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = true,
                            onClick = { showDesigner = true },
                            icon = { Icon(Icons.Default.Add, contentDescription = uiText("Plus"), modifier = Modifier.size(32.dp)) },
                            label = { Text(uiText("Plus"), fontWeight = FontWeight.Bold) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { showSaved = true },
                            icon = { Icon(Icons.Default.FolderOpen, contentDescription = uiText("Design"), modifier = Modifier.size(22.dp)) },
                            label = { Text(uiText("Design"), fontWeight = FontWeight.SemiBold) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = {
                                try {
                                    context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                                } catch (_: Exception) {
                                    Toast.makeText(context, uiText("Could not open Bluetooth settings"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            icon = {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = LightBlue
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Bluetooth, contentDescription = uiText("Bluetooth"), tint = Blue, modifier = Modifier.size(21.dp))
                                    }
                                }
                            },
                            label = { Text(uiText("Bluetooth"), fontWeight = FontWeight.SemiBold) },
                            colors = navColors
                        )
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalOffer, null, tint = Blue, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(uiText("Label Sticker"), fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                            Text(uiText("Design • Customize • Print"), fontSize = 12.sp, color = Color.Gray)
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Default.Settings, contentDescription = uiText("Settings"), tint = Blue)
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Blue)
                    ) {
                        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(uiText("Create Your\nLabel Sticker"), fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(uiText("Design your own sticker\nand print it easily."), fontSize = 15.sp, color = Color.White)
                            Button(
                                onClick = { showDesigner = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Blue),
                                shape = RoundedCornerShape(30.dp)
                            ) {
                                Icon(Icons.Default.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text(uiText("New Label"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickCard(
                            title = uiText("My Stickers"),
                            icon = { Icon(Icons.Default.FolderOpen, null, tint = Blue, modifier = Modifier.size(30.dp)) },
                            modifier = Modifier.weight(1f)
                        ) { showSaved = true }

                        QuickCard(
                            title = uiText("Recent Labels"),
                            icon = { Icon(Icons.Default.History, null, tint = Blue, modifier = Modifier.size(30.dp)) },
                            modifier = Modifier.weight(1f)
                        ) { showRecent = true }
                        QuickCard(
                            title = uiText("Default Stickers"),
                            icon = { Icon(Icons.Default.LocalOffer, null, tint = Blue, modifier = Modifier.size(26.dp)) },
                            modifier = Modifier.weight(1f)
                        ) { showDefaults = true }
                    }

                    Card(
                        onClick = { showPrinterDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LightBlue)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Print, null, tint = Blue, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(uiText("Printer Status"), fontWeight = FontWeight.Bold, color = Color(0xFF17233D))
                                Text(
                                    printerName?.let { uiText("Connected: $it") } ?: uiText("Printer not connected"),
                                    fontSize = 13.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                if (printerName != null) uiText("ONLINE") else uiText("OFFLINE"),
                                color = if (printerName != null) Color(0xFF15803D) else Color(0xFFB45309),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(8.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp)
        }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onBluetoothClick: () -> Unit) {
    val context = LocalContext.current
    fun openSocialLink(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, uiText("Could not open link"), Toast.LENGTH_SHORT).show()
        }
    }
    val prefs = remember { context.getSharedPreferences("label_sticker_designs", 0) }
    var width by remember { mutableStateOf(prefs.getInt("default_width", 30).toString()) }
    var height by remember { mutableStateOf(prefs.getInt("default_height", 19).toString()) }
    var direction by remember { mutableStateOf(prefs.getString("print_direction", "Top to bottom") ?: "Top to bottom") }
    var copies by remember { mutableStateOf(prefs.getInt("print_copies", 1).toString()) }
    var sets by remember { mutableStateOf(prefs.getInt("print_sets", 1).toString()) }
    var speed by remember { mutableStateOf(prefs.getString("print_speed", "4.0") ?: "4.0") }
    var density by remember { mutableStateOf(prefs.getInt("print_density", 14).toString()) }
    var sensor by remember { mutableStateOf(prefs.getString("sensor_type", "Direct Thermal") ?: "Direct Thermal") }
    var media by remember { mutableStateOf(prefs.getString("media_type", "GAP") ?: "GAP") }
    var margin by remember { mutableStateOf(prefs.getString("print_margin", "0:0") ?: "0:0") }
    var printerOffset by remember { mutableStateOf(prefs.getString("printer_offset", "1") ?: "1") }
    var tearOffset by remember { mutableStateOf(prefs.getString("tear_offset", "1") ?: "1") }
    var autoCounting by remember { mutableStateOf(prefs.getInt("auto_counting", 1).toString()) }
    var cutting by remember { mutableStateOf(prefs.getString("cutting_option", "Tear off") ?: "Tear off") }
    var keepConnection by remember { mutableStateOf(prefs.getString("connection_option", "Enable keep connection") ?: "Enable keep connection") }
    var saved by remember { mutableStateOf(false) }

    fun persist() {
        prefs.edit()
            .putInt("default_width", width.toIntOrNull() ?: 30)
            .putInt("default_height", height.toIntOrNull() ?: 19)
            .putString("print_direction", direction)
            .putInt("print_copies", copies.toIntOrNull() ?: 1)
            .putInt("print_sets", sets.toIntOrNull() ?: 1)
            .putString("print_speed", speed)
            .putInt("print_density", density.toIntOrNull() ?: 14)
            .putString("sensor_type", sensor)
            .putString("media_type", media)
            .putString("print_margin", margin)
            .putString("printer_offset", printerOffset)
            .putString("tear_offset", tearOffset)
            .putInt("auto_counting", autoCounting.toIntOrNull() ?: 1)
            .putString("cutting_option", cutting)
            .putString("connection_option", keepConnection)
            .apply()
        saved = true
    }

    Column(Modifier.fillMaxSize().background(PageColor)) {
        Row(
            Modifier.fillMaxWidth().background(PageColor).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = uiText("Back"), tint = Blue) }
            Text(uiText("Printer settings"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        SettingsSectionTitle(uiText("Language"))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = AppLanguage.isUrdu, onClick = {
                    AppLanguage.isUrdu = true
                    prefs.edit().putBoolean("app_urdu", true).apply()
                }, label = { Text("اردو") })
                FilterChip(selected = !AppLanguage.isUrdu, onClick = {
                    AppLanguage.isUrdu = false
                    prefs.edit().putBoolean("app_urdu", false).apply()
                }, label = { Text("English") })
            }
        }
        SettingsSectionTitle(uiText("Bluetooth"))
        Card(onClick = onBluetoothClick, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Blue, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(uiText("Bluetooth printer"), fontWeight = FontWeight.Bold)
                    Text(uiText(BixolonPrinterManager.connectedName?.let { "Connected: $it" } ?: "Printer is not connected."), color = Color.Gray, fontSize = 13.sp)
                }
                Text(uiText("Open"), color = Blue)
            }
        }

        SettingsSectionTitle(uiText("Label settings"))
        SettingsValueRow(uiText("size width (mm)"), width, { width = it.filter(Char::isDigit).take(3) }, "30")
        SettingsValueRow(uiText("size height (mm)"), height, { height = it.filter(Char::isDigit).take(3) }, "19")
        SettingsChoiceRow(uiText("direction"), direction, listOf("Top to bottom", "Bottom to top", "Left to right", "Right to left")) { direction = it }

        SettingsSectionTitle(uiText("Print options"))
        SettingsValueRow(uiText("copies"), copies, { copies = it.filter(Char::isDigit).take(3) }, "1")
        SettingsValueRow(uiText("sets"), sets, { sets = it.filter(Char::isDigit).take(3) }, "1")
        SettingsChoiceRow(uiText("speed (ips)"), speed, listOf("2.5", "3.0", "4.0", "5.0", "6.0")) { speed = it }
        SettingsValueRow(uiText("printing density"), density, { density = it.filter(Char::isDigit).take(2) }, "14")

        SettingsSectionTitle(uiText("Advanced printing options"))
        SettingsChoiceRow(uiText("Sensor Type"), sensor, listOf("Direct Thermal", "Thermal Transfer")) { sensor = it }
        SettingsChoiceRow(uiText("Media Type"), media, listOf("GAP", "Black Mark", "Continuous")) { media = it }
        SettingsValueRow(uiText("Margin (left:right)"), margin, { margin = it.filter { ch -> ch.isDigit() || ch == ':' }.take(9) }, "0:0")
        SettingsValueRow(uiText("Printer offset"), printerOffset, { printerOffset = it.filter { ch -> ch.isDigit() || ch == '-' }.take(5) }, "1")
        SettingsValueRow(uiText("Tear-off/cutter offset"), tearOffset, { tearOffset = it.filter { ch -> ch.isDigit() || ch == '-' }.take(5) }, "1")
        SettingsValueRow(uiText("Auto Counting"), autoCounting, { autoCounting = it.filter(Char::isDigit).take(3) }, "1")
        SettingsChoiceRow(uiText("cutting option"), cutting, listOf("Tear off", "Cut", "None")) { cutting = it }
        SettingsChoiceRow(uiText("Connection option"), keepConnection, listOf("Enable keep connection", "Disable keep connection")) { keepConnection = it }

        Button(onClick = {
            val valid = (width.toIntOrNull() ?: 0) in 1..200 &&
                (height.toIntOrNull() ?: 0) in 1..200 &&
                (copies.toIntOrNull() ?: 0) in 1..999 &&
                (sets.toIntOrNull() ?: 0) in 1..999 &&
                (density.toIntOrNull() ?: 0) in 1..20 &&
                (autoCounting.toIntOrNull() ?: 0) in 0..999 &&
                (margin.count { it == ':' } == 1)
            if (valid) {
                persist()
                Toast.makeText(context, uiText("Printer settings saved"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, uiText("Please check the entered values"), Toast.LENGTH_SHORT).show()
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(uiText("Save settings")) }
        if (saved) Text(uiText("Settings saved on this device"), color = Color(0xFF15803D), fontSize = 12.sp)
            SettingsSectionTitle(uiText("About"))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(uiText("Developed by Ameer Bin Meer"), color = Color(0xFF17233D), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Divider(color = Color(0xFFE0E0E0))
                    Text("Ameer Bin Meer", modifier = Modifier.fillMaxWidth(), color = Color(0xFF17233D), fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SocialMediaButton("WhatsApp", Color(0xFF25D366), onClick = { openSocialLink("https://wa.me/923355855554") }) {
                            Icon(Icons.Default.Chat, contentDescription = "WhatsApp", tint = Color.White, modifier = Modifier.size(25.dp))
                        }
                    }
                    Divider(color = Color(0xFFE0E0E0))
                    val appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
                    Text(uiText("App Version: $appVersion"), color = Color(0xFF555555), fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SocialMediaButton(
    label: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        IconButton(onClick = onClick, modifier = Modifier.size(46.dp)) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = backgroundColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    iconContent()
                }
            }
        }
        Text(uiText(label), color = Color(0xFF555555), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF555555)), shape = RoundedCornerShape(2.dp)) {
        Text(title, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsValueRow(title: String, value: String, onValueChange: (String) -> Unit, placeholder: String) {
    Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(uiText(title), modifier = Modifier.weight(1f), color = Color(0xFF555555), fontSize = 15.sp)
        OutlinedTextField(value = value, onValueChange = onValueChange, modifier = Modifier.width(132.dp), singleLine = true, placeholder = { Text(uiText(placeholder)) })
    }
}

@Composable
private fun SettingsChoiceRow(title: String, value: String, options: List<String>, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 14.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(uiText(title), modifier = Modifier.weight(1f), color = Color(0xFF555555), fontSize = 15.sp)
            TextButton(onClick = { expanded = true }) { Text(uiText(value), color = Color(0xFF555555)) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(uiText(option)) }, onClick = { onSelected(option); expanded = false })
                }
            }
        }
        Divider(color = Color(0xFFE0E0E0))
    }
}
