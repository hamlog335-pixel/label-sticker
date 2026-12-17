package com.labelsticker.app

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DesignObject(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val text: String = "",
    val imageUri: String? = null,
    val fontSize: Float = 22f,
    val bold: Boolean = true,
    val fontFamily: String = "Sans",
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    companion object {
        fun decode(raw: String?): List<DesignObject> = try {
            val array = JSONArray(raw ?: "[]")
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                DesignObject(
                    id = item.optString("id", UUID.randomUUID().toString()),
                    type = item.optString("type"),
                    text = item.optString("text"),
                    imageUri = item.optString("imageUri").takeIf { it.isNotBlank() && it != "null" },
                    fontSize = item.optDouble("fontSize", 22.0).toFloat(),
                    bold = item.optBoolean("bold", true),
                    fontFamily = item.optString("fontFamily", "Sans"),
                    scale = item.optDouble("scale", 1.0).toFloat(),
                    offsetX = item.optDouble("offsetX", 0.0).toFloat(),
                    offsetY = item.optDouble("offsetY", 0.0).toFloat()
                )
            }
        } catch (_: Exception) { emptyList() }

        fun encode(items: List<DesignObject>): String = JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type)
                    put("text", item.text)
                    put("imageUri", item.imageUri)
                    put("fontSize", item.fontSize.toDouble())
                    put("bold", item.bold)
                    put("fontFamily", item.fontFamily)
                    put("scale", item.scale.toDouble())
                    put("offsetX", item.offsetX.toDouble())
                    put("offsetY", item.offsetY.toDouble())
                })
            }
        }.toString()
    }
}
