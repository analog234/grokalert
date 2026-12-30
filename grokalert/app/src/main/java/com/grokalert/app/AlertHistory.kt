package com.grokalert.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AlertHistoryEntry(
    val title: String,
    val body: String,
    val source: String,
    val timestamp: String,
    val receivedAtMillis: Long,
)

object AlertHistory {
    private const val PREFS = "grokalert_prefs"
    private const val KEY_HISTORY = "alert_history"
    private const val MAX_ENTRIES = 30

    fun add(context: Context, payload: AlertPayload, receivedAtMillis: Long = System.currentTimeMillis()) {
        val current = load(context).toMutableList()
        current.add(
            0,
            AlertHistoryEntry(
                title = payload.title,
                body = payload.body,
                source = payload.source,
                timestamp = payload.timestamp,
                receivedAtMillis = receivedAtMillis,
            ),
        )
        val trimmed = current.take(MAX_ENTRIES)
        val array = JSONArray()
        trimmed.forEach { entry ->
            array.put(
                JSONObject()
                    .put("title", entry.title)
                    .put("body", entry.body)
                    .put("source", entry.source)
                    .put("timestamp", entry.timestamp)
                    .put("receivedAtMillis", entry.receivedAtMillis),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, array.toString())
            .apply()
    }

    fun load(context: Context): List<AlertHistoryEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, "[]")
            .orEmpty()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        AlertHistoryEntry(
                            title = obj.optString("title", AlertPayload.DEFAULT_TITLE),
                            body = obj.optString("body", ""),
                            source = obj.optString("source", AlertPayload.DEFAULT_SOURCE),
                            timestamp = obj.optString("timestamp", ""),
                            receivedAtMillis = obj.optLong("receivedAtMillis", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
