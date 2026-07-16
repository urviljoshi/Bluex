package com.bluex.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bluex.ui.theme.Dim
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink
import com.bluex.ui.theme.Surface

@Composable
fun SettingsScreen(
    isScanning: Boolean,
    scanProgressCount: Int?,
    lastScanCount: Int?,
    songCount: Int,
    albumCount: Int,
    artistCount: Int,
    folderCount: Int,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onReduceMotion: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 46.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Dim)
            }
        }
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        SettingsSection("Library") {
            Text(
                text = "${countLabel(songCount, "song")} indexed",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "${countLabel(albumCount, "album")} - ${countLabel(artistCount, "artist")} - ${countLabel(folderCount, "folder")}",
                color = Dim,
                style = MaterialTheme.typography.bodyMedium,
            )
            lastScanCount?.let { count ->
                Text(
                    text = "Last scan found ${countLabel(count, "song")}.",
                    color = Dim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (isScanning) {
                Text(
                    text = "${countLabel(scanProgressCount ?: 0, "song")} found so far.",
                    color = Gold,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = onRescan,
                enabled = !isScanning,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text(if (isScanning) "Scanning" else "Rescan", fontWeight = FontWeight.Bold)
            }
        }
        SettingsSection("Playback") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reduce motion",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "Stops turntable motion. Android animation scale is still respected.",
                        color = Dim,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = reduceMotion,
                    onCheckedChange = onReduceMotion,
                )
            }
        }
        SettingsSection("About") {
            Text("Bluex", style = MaterialTheme.typography.titleMedium)
            Text("Local music player", color = Dim)
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .background(Surface, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = Gold)
        content()
    }
}
