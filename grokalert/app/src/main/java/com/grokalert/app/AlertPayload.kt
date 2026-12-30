package com.grokalert.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AlertPayload(
    val title: String,
    val body: String,
    val source: String,
    val timestamp: String,
) {
    companion object {
        const val DEFAULT_TITLE = "URGENT: CHECK YOUR AI AGENT!"
        const val DEFAULT_SOURCE = "GROKALERT"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_SOURCE = "source"
        const val EXTRA_TIMESTAMP = "timestamp"

        fun fromMap(
            data: Map<String, String>,
            nowMillis: Long = System.currentTimeMillis(),
        ): AlertPayload {
            val title = data["title"]?.trim().orEmpty().ifEmpty { DEFAULT_TITLE }
            val body = sequenceOf("body", "message", "summary")
                .mapNotNull { key -> data[key]?.trim()?.takeIf { it.isNotEmpty() } }
                .firstOrNull()
                .orEmpty()
            val source = data["source"]?.trim().orEmpty().ifEmpty { DEFAULT_SOURCE }
            val timestamp = data["timestamp"]?.trim().orEmpty().ifEmpty { formatUtc(nowMillis) }
            return AlertPayload(
                title = title,
                body = body,
                source = source,
                timestamp = timestamp,
            )
        }

        fun formatUtc(nowMillis: Long): String {
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            formatter.timeZone = TimeZone.getTimeZone("UTC")
            return formatter.format(Date(nowMillis))
        }
    }
}
