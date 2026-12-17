package com.labelsticker.app

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bixolon.labelprinter.BixolonLabelPrinter

object BixolonPrinterManager {
    @Volatile private var printer: BixolonLabelPrinter? = null
    @Volatile var connectedName: String? = null
        private set

    fun isConnected(): Boolean = try { printer?.isConnected() == true } catch (_: Exception) { false }

    fun findPaired(context: android.content.Context): List<BluetoothDevice> {
        val sdk = printer ?: BixolonLabelPrinter(context.applicationContext).also { printer = it }
        return sdk.findBluetoothPrinters().toList()
    }

    fun connect(context: android.content.Context, device: BluetoothDevice): Boolean {
        val sdk = BixolonLabelPrinter(context.applicationContext)
        val result = sdk.connect(device.address)
        if (sdk.isConnected()) {
            printer?.disconnect()
            printer = sdk
            connectedName = try { device.name ?: device.address } catch (_: SecurityException) { device.address }
            return true
        }
        throw IllegalStateException(result.ifBlank { "پرنٹر سے رابطہ نہیں ہو سکا" })
    }

    fun disconnect() {
        printer?.disconnect()
        printer = null
        connectedName = null
    }
}

@Composable
fun PrinterConnectionDialog(onDismiss: () -> Unit, onConnected: (String) -> Unit) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun scan() {
        loading = true
        error = null
        try {
            devices = BixolonPrinterManager.findPaired(context)
            if (devices.isEmpty()) error = "کوئی جوڑا ہوا پرنٹر نہیں ملا۔ پہلے موبائل کی بلوٹوتھ سیٹنگ میں پرنٹر جوڑیں۔"
        } catch (e: Exception) {
            error = e.message ?: "پرنٹر تلاش نہیں ہو سکا"
        }
        loading = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scan() else error = "بلوٹوتھ کی اجازت ضروری ہے"
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else scan()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بلوٹوتھ پرنٹر") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) CircularProgressIndicator()
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(devices) { device ->
                        val name = try { device.name ?: "نامعلوم پرنٹر" } catch (_: SecurityException) { "پرنٹر" }
                        TextButton(
                            onClick = {
                                try {
                                    if (BixolonPrinterManager.connect(context, device)) {
                                        onConnected(BixolonPrinterManager.connectedName ?: name)
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, e.message ?: "کنکشن ناکام", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(name)
                                Text(device.address, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { scan() }) { Text("دوبارہ تلاش کریں") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بند کریں") } }
    )
}
