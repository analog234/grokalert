package com.grokalert.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grokalert.app.AlertHistoryEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PermissionItem(
    val id: String,
    val title: String,
    val detail: String,
    val granted: Boolean,
    val actionLabel: String,
)

@Composable
fun MainScreen(
    token: String,
    tokenStatus: String,
    history: List<AlertHistoryEntry>,
    permissions: List<PermissionItem>,
    testScheduled: Boolean,
    onCopyToken: () -> Unit,
    onRefreshToken: () -> Unit,
    onTestAlarm: () -> Unit,
    onPermissionAction: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = "GROKALERT",
            color = Color(0xFFFF1744),
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
        )
        Text(
            text = "Urgent push alarm for AI agents",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
        Spacer(modifier = Modifier.height(20.dp))

        SectionCard(title = "FCM Registration Token") {
            Text(
                text = tokenStatus,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = token.ifBlank { "Token will appear after Firebase is configured and the app can reach FCM." },
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCopyToken, enabled = token.isNotBlank()) {
                    Text("Copy Token")
                }
                OutlinedButton(onClick = onRefreshToken) {
                    Text("Refresh")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionCard(title = "Permission checklist") {
            permissions.forEach { item ->
                PermissionRow(item = item, onAction = { onPermissionAction(item.id) })
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionCard(title = "Test the siren") {
            Text(
                text = "Starts the real AlarmService and AlarmActivity after 5 seconds so you can lock the phone and confirm the alarm still rings.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onTestAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
            ) {
                Text(
                    text = if (testScheduled) "Test Alarm scheduled" else "Test Alarm (5s)",
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SectionCard(title = "Recent alerts") {
            if (history.isEmpty()) {
                Text(
                    text = "No alerts yet. Incoming FCM pushes and test alarms will show up here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            } else {
                history.forEach { entry ->
                    HistoryRow(entry)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(item: PermissionItem, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (item.granted) "Granted" else item.detail,
                color = if (item.granted) Color(0xFF69F0AE) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (!item.granted) {
            OutlinedButton(onClick = onAction) {
                Text(item.actionLabel)
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: AlertHistoryEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(text = entry.title, color = Color.White, fontWeight = FontWeight.Bold)
        if (entry.body.isNotBlank()) {
            Text(text = entry.body, color = Color(0xFFFFCDD2), fontSize = 13.sp)
        }
        Text(
            text = "${entry.source}  |  ${entry.timestamp.ifBlank { formatLocal(entry.receivedAtMillis) }}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
    }
}

private fun formatLocal(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))
}
