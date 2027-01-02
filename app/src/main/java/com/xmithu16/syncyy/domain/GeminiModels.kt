package com.xmithu16.syncyy.domain

/** A Gemini model with a free tier that can listen to audio. */
data class GeminiModel(val id: String, val name: String, val note: String)

object GeminiModels {
    val all = listOf(
        GeminiModel("gemini-3.8-flash", "Gemini 3.8 Flash", "Recommended"),
        GeminiModel("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Newest"),
        GeminiModel("gemini-3.6-flash", "Gemini 3.6 Flash", "Backup"),
        GeminiModel("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Lighter and faster"),
        GeminiModel("gemini-3.1-flash-lite", "Gemini 3.1 Flash-Lite", "Lighter, retiring May 2027"),
        GeminiModel("gemini-3-flash-preview", "Gemini 3 Flash", "Preview")
    )

    val default = all.first()

    /** Falls back to the default when a saved model has since been removed. */
    fun find(id: String) = all.firstOrNull { it.id == id } ?: default
}
