package com.labelsticker.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ElementType { TEXT, IMAGE, DATE, QR, BARCODE }

data class LabelElement(
    val id: Long = System.nanoTime(),
    val type: ElementType = ElementType.TEXT,
    val content: String = "",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val width: Float = 0.8f,
    val height: Float = 0.25f,
    val rotation: Float = 0f,
    val fontSize: Float = 22f,
    val bold: Boolean = true,
    val color: Int = android.graphics.Color.rgb(23, 35, 61),
    val layer: Int = 0,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropWidth: Float = 1f,
    val cropHeight: Float = 1f
)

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
    val frameStyle: Int = 0,
    val elements: List<LabelElement> = emptyList()
) {
    fun resolvedElements(): List<LabelElement> {
        if (elements.isNotEmpty()) return elements.sortedBy { it.layer }
        val legacy = mutableListOf<LabelElement>()
        imageUri?.let { legacy += LabelElement(type = ElementType.IMAGE, content = it,
            width = 1f, height = 1f, x = 0.5f + imageOffsetX, y = 0.5f + imageOffsetY,
            cropWidth = (1f / imageScale.coerceIn(1f, 3f)), cropHeight = (1f / imageScale.coerceIn(1f, 3f)),
            cropLeft = (0.5f - 0.5f / imageScale.coerceIn(1f, 3f) - imageOffsetX * .5f).coerceIn(0f, 1f - 1f / imageScale.coerceIn(1f, 3f)),
            cropTop = (0.5f - 0.5f / imageScale.coerceIn(1f, 3f) - imageOffsetY * .5f).coerceIn(0f, 1f - 1f / imageScale.coerceIn(1f, 3f))) }
        if (text.isNotBlank()) legacy += LabelElement(type = ElementType.TEXT, content = text,
            fontSize = fontSize, bold = bold, layer = 1)
        return legacy
    }
}

object LabelStorage {
    private const val PREFS = "label_sticker_designs"
    private const val KEY_ITEMS = "saved_items"

    private fun readElement(o: JSONObject) = LabelElement(
        id = o.optLong("id", System.nanoTime()),
        type = runCatching { ElementType.valueOf(o.optString("type", "TEXT")) }.getOrDefault(ElementType.TEXT),
        content = o.optString("content"),
        x = o.optDouble("x", .5).toFloat(), y = o.optDouble("y", .5).toFloat(),
        width = o.optDouble("width", .8).toFloat(), height = o.optDouble("height", .25).toFloat(),
        rotation = o.optDouble("rotation", 0.0).toFloat(),
        fontSize = o.optDouble("fontSize", 22.0).toFloat(), bold = o.optBoolean("bold", true),
        color = o.optInt("color", android.graphics.Color.rgb(23, 35, 61)),
        layer = o.optInt("layer", 0), flipX = o.optBoolean("flipX"), flipY = o.optBoolean("flipY"),
        cropLeft = o.optDouble("cropLeft", 0.0).toFloat(), cropTop = o.optDouble("cropTop", 0.0).toFloat(),
        cropWidth = o.optDouble("cropWidth", 1.0).toFloat(), cropHeight = o.optDouble("cropHeight", 1.0).toFloat()
    )

    private fun writeElement(e: LabelElement) = JSONObject().apply {
        put("id", e.id); put("type", e.type.name); put("content", e.content)
        put("x", e.x.toDouble()); put("y", e.y.toDouble())
        put("width", e.width.toDouble()); put("height", e.height.toDouble())
        put("rotation", e.rotation.toDouble()); put("fontSize", e.fontSize.toDouble())
        put("bold", e.bold); put("color", e.color); put("layer", e.layer)
        put("flipX", e.flipX); put("flipY", e.flipY); put("cropLeft", e.cropLeft.toDouble()); put("cropTop", e.cropTop.toDouble()); put("cropWidth", e.cropWidth.toDouble()); put("cropHeight", e.cropHeight.toDouble())
    }

    private fun readLabel(item: JSONObject) = SavedLabel(
        id = item.optLong("id"), text = item.optString("text"),
        width = item.optInt("width", 38), height = item.optInt("height", 28),
        fontSize = item.optDouble("fontSize", 22.0).toFloat(),
        bold = item.optBoolean("bold", true), colorIndex = item.optInt("colorIndex", 0),
        imageUri = item.optString("imageUri").takeIf { it.isNotBlank() && it != "null" },
        imageScale = item.optDouble("imageScale", 1.0).toFloat(),
        imageOffsetX = item.optDouble("imageOffsetX", 0.0).toFloat(),
        imageOffsetY = item.optDouble("imageOffsetY", 0.0).toFloat(),
        frameStyle = item.optInt("frameStyle", 0),
        elements = item.optJSONArray("elements")?.let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::readElement) }
        } ?: emptyList()
    )

    private fun writeLabel(item: SavedLabel) = JSONObject().apply {
        put("id", item.id); put("text", item.text); put("width", item.width); put("height", item.height)
        put("fontSize", item.fontSize.toDouble()); put("bold", item.bold); put("colorIndex", item.colorIndex)
        put("imageUri", item.imageUri); put("imageScale", item.imageScale.toDouble())
        put("imageOffsetX", item.imageOffsetX.toDouble()); put("imageOffsetY", item.imageOffsetY.toDouble())
        put("frameStyle", item.frameStyle)
        put("elements", JSONArray().apply { item.elements.forEach { put(writeElement(it)) } })
    }

    fun all(context: Context): List<SavedLabel> {
        val raw = context.getSharedPreferences(PREFS, 0).getString(KEY_ITEMS, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::readLabel) }.sortedByDescending { it.id }
        } catch (_: Exception) { emptyList() }
    }

    fun save(context: Context, label: SavedLabel) {
        val items = all(context).filterNot { it.id == label.id }.toMutableList()
        items.add(label)
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(KEY_ITEMS, JSONArray().apply { items.sortedByDescending { it.id }.forEach { put(writeLabel(it)) } }.toString()).apply()
    }

    fun delete(context: Context, id: Long) {
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(KEY_ITEMS, JSONArray().apply { all(context).filterNot { it.id == id }.forEach { put(writeLabel(it)) } }.toString()).apply()
    }
}
