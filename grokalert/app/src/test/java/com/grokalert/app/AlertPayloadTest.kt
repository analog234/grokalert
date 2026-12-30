package com.grokalert.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertPayloadTest {
    @Test
    fun defaultsWhenFieldsMissing() {
        val payload = AlertPayload.fromMap(emptyMap(), nowMillis = 0L)
        assertEquals("URGENT: CHECK YOUR AI AGENT!", payload.title)
        assertEquals("", payload.body)
        assertEquals("GROKALERT", payload.source)
        assertEquals("1970-01-01T00:00:00Z", payload.timestamp)
    }

    @Test
    fun readsTitleBodySourceAndTimestamp() {
        val payload = AlertPayload.fromMap(
            mapOf(
                "title" to "Wake up",
                "body" to "Alarm 1 needs you",
                "source" to "Alarm 1",
                "timestamp" to "2026-12-30T11:00:00Z",
            ),
        )
        assertEquals("Wake up", payload.title)
        assertEquals("Alarm 1 needs you", payload.body)
        assertEquals("Alarm 1", payload.source)
        assertEquals("2026-12-30T11:00:00Z", payload.timestamp)
    }

    @Test
    fun fallsBackToMessageFieldForBody() {
        val payload = AlertPayload.fromMap(mapOf("message" to "Check Grok Bot"))
        assertEquals("Check Grok Bot", payload.body)
        assertEquals("URGENT: CHECK YOUR AI AGENT!", payload.title)
    }
}
