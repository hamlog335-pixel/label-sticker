package com.labelsticker.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedLabel(
    val id: Long,
    val text: String,
    val width: Int,
    val height: Int,
    val fontSize: Float,
    val bold: Boolean,
    val colorIndex: Int,
    val imageUri: String? = null,
    val imageScale: Float = 1f,
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    val fontFamily: String = "Sans",
    val codeType: String? = null,
    val codeValue: String? = null,
    val secondText: String? = null,
    val secondFontSize: Float = 22f,
    val secondBold: Boolean = true,
    val secondOffsetX: Float = 0f,
    val secondOffsetY: Float = 0f,
    val qrValue: String? = null,
    val qrScale: Float = 1f,
    val qrOffsetX: Float = 0f,
    val qrOffsetY: Float = 0f,
    val barcodeValue: String? = null,
    val barcodeScale: Float = 1f,
    val barcodeOffsetX: Float = 0f,
    val barcodeOffsetY: Float = 0f,
    val frameStyle: Int = 0,
    val extraObjectsJson: String = "[]"
)

object LabelStorage {
    private const val PREFS = "label_sticker_designs"
    private const val KEY_ITEMS = "saved_items"

    fun all(context: Context): List<SavedLabel> {
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY_ITEMS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                SavedLabel(
                    id = item.optLong("id"),
                    text = item.optString("text"),
                    width = item.optInt("width", 40),
                    height = item.optInt("height", 30),
                    fontSize = item.optDouble("fontSize", 22.0).toFloat(),
                    bold = item.optBoolean("bold", true),
                    colorIndex = item.optInt("colorIndex", 0),
                    imageUri = item.optString("imageUri").takeIf { it.isNotBlank() && it != "null" },
                    imageScale = item.optDouble("imageScale", 1.0).toFloat(),
                    imageOffsetX = item.optDouble("imageOffsetX", 0.0).toFloat(),
                    imageOffsetY = item.optDouble("imageOffsetY", 0.0).toFloat(),
                    textOffsetX = item.optDouble("textOffsetX", 0.0).toFloat(),
                    textOffsetY = item.optDouble("textOffsetY", 0.0).toFloat(),
                    fontFamily = item.optString("fontFamily", "Sans"),
                    codeType = item.optString("codeType").takeIf { it.isNotBlank() && it != "null" },
                    codeValue = item.optString("codeValue").takeIf { it.isNotBlank() && it != "null" },
                    secondText = item.optString("secondText").takeIf { it.isNotBlank() && it != "null" },
                    secondFontSize = item.optDouble("secondFontSize", 22.0).toFloat(),
                    secondBold = item.optBoolean("secondBold", true),
                    secondOffsetX = item.optDouble("secondOffsetX", 0.0).toFloat(),
                    secondOffsetY = item.optDouble("secondOffsetY", 0.0).toFloat(),
                    qrValue = item.optString("qrValue").takeIf { it.isNotBlank() && it != "null" },
                    qrScale = item.optDouble("qrScale", 1.0).toFloat(),
                    qrOffsetX = item.optDouble("qrOffsetX", 0.0).toFloat(),
                    qrOffsetY = item.optDouble("qrOffsetY", 0.0).toFloat(),
                    barcodeValue = item.optString("barcodeValue").takeIf { it.isNotBlank() && it != "null" },
                    barcodeScale = item.optDouble("barcodeScale", 1.0).toFloat(),
                    barcodeOffsetX = item.optDouble("barcodeOffsetX", 0.0).toFloat(),
                    barcodeOffsetY = item.optDouble("barcodeOffsetY", 0.0).toFloat(),
                    frameStyle = item.optInt("frameStyle", 0),
                    extraObjectsJson = item.optString("extraObjectsJson", "[]")
                )
            }.sortedByDescending { it.id }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, label: SavedLabel) {
        val items = all(context).filterNot { it.id == label.id }.toMutableList()
        items.add(label)
        val array = JSONArray()
        items.sortedByDescending { it.id }.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("width", item.width)
                put("height", item.height)
                put("fontSize", item.fontSize.toDouble())
                put("bold", item.bold)
                put("colorIndex", item.colorIndex)
                put("imageUri", item.imageUri)
                put("imageScale", item.imageScale.toDouble())
                put("imageOffsetX", item.imageOffsetX.toDouble())
                put("imageOffsetY", item.imageOffsetY.toDouble())
                put("textOffsetX", item.textOffsetX.toDouble())
                put("textOffsetY", item.textOffsetY.toDouble())
                put("fontFamily", item.fontFamily)
                put("codeType", item.codeType)
                put("codeValue", item.codeValue)
                put("secondText", item.secondText)
                put("secondFontSize", item.secondFontSize.toDouble())
                put("secondBold", item.secondBold)
                put("secondOffsetX", item.secondOffsetX.toDouble())
                put("secondOffsetY", item.secondOffsetY.toDouble())
                put("qrValue", item.qrValue)
                put("qrScale", item.qrScale.toDouble())
                put("qrOffsetX", item.qrOffsetX.toDouble())
                put("qrOffsetY", item.qrOffsetY.toDouble())
                put("barcodeValue", item.barcodeValue)
                put("barcodeScale", item.barcodeScale.toDouble())
                put("barcodeOffsetX", item.barcodeOffsetX.toDouble())
                put("barcodeOffsetY", item.barcodeOffsetY.toDouble())
                put("frameStyle", item.frameStyle)
                put("extraObjectsJson", item.extraObjectsJson)
            })
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    fun delete(context: Context, id: Long) {
        val array = JSONArray()
        all(context).filterNot { it.id == id }.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("width", item.width)
                put("height", item.height)
                put("fontSize", item.fontSize.toDouble())
                put("bold", item.bold)
                put("colorIndex", item.colorIndex)
                put("imageUri", item.imageUri)
                put("imageScale", item.imageScale.toDouble())
                put("imageOffsetX", item.imageOffsetX.toDouble())
                put("imageOffsetY", item.imageOffsetY.toDouble())
                put("textOffsetX", item.textOffsetX.toDouble())
                put("textOffsetY", item.textOffsetY.toDouble())
                put("fontFamily", item.fontFamily)
                put("codeType", item.codeType)
                put("codeValue", item.codeValue)
                put("secondText", item.secondText)
                put("secondFontSize", item.secondFontSize.toDouble())
                put("secondBold", item.secondBold)
                put("secondOffsetX", item.secondOffsetX.toDouble())
                put("secondOffsetY", item.secondOffsetY.toDouble())
                put("qrValue", item.qrValue)
                put("qrScale", item.qrScale.toDouble())
                put("qrOffsetX", item.qrOffsetX.toDouble())
                put("qrOffsetY", item.qrOffsetY.toDouble())
                put("barcodeValue", item.barcodeValue)
                put("barcodeScale", item.barcodeScale.toDouble())
                put("barcodeOffsetX", item.barcodeOffsetX.toDouble())
                put("barcodeOffsetY", item.barcodeOffsetY.toDouble())
                put("frameStyle", item.frameStyle)
            })
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_ITEMS, array.toString()).apply()
    }
}
