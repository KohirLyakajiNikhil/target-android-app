@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.poojamic.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.poojamic.app.data.AppSettings
import com.poojamic.app.data.AudioRouteMode
import com.poojamic.app.data.ThemePreference

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onRouteMode: (AudioRouteMode) -> Unit,
    onNoiseSuppression: (Boolean) -> Unit,
    onEchoCancellation: (Boolean) -> Unit,
    onVoiceClarity: (Boolean) -> Unit,
    onPushToTalk: (Boolean) -> Unit,
    onAutoResume: (Boolean) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onAutoStop: (Int) -> Unit,
    onTheme: (ThemePreference) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionTitle("Audio route")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RouteModeCard(
                    title = "Clear quality",
                    subtitle = "A2DP media • best fidelity • works with most Bluetooth speakers",
                    selected = settings.routeMode == AudioRouteMode.CLEAR_QUALITY,
                    lowDelay = false,
                    onClick = { onRouteMode(AudioRouteMode.CLEAR_QUALITY) }
                )
                RouteModeCard(
                    title = "Low delay",
                    subtitle = "HFP/SCO or wired • speech quality • compatible devices only",
                    selected = settings.routeMode == AudioRouteMode.LOW_LATENCY,
                    lowDelay = true,
                    onClick = { onRouteMode(AudioRouteMode.LOW_LATENCY) }
                )
            }
        }
        item {
            FilledCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "Bluetooth cannot be truly zero-latency. A2DP commonly adds 100–300 ms; " +
                            "HFP/SCO is usually faster but sounds like a phone call. For negligible " +
                            "delay, use wired or USB output.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            SectionTitle("Voice processing")
            Spacer(Modifier.height(10.dp))
            FilledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                    SettingSwitchRow(
                        "Noise suppression",
                        "Reduces steady room noise when supported by your phone",
                        settings.noiseSuppression,
                        onNoiseSuppression
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        "Echo cancellation",
                        "Uses the device's acoustic echo canceller to reduce feedback",
                        settings.echoCancellation,
                        onEchoCancellation
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        "Voice clarity",
                        "A gentle high-pass filter for handling noise and low rumble",
                        settings.voiceClarity,
                        onVoiceClarity
                    )
                }
            }
        }
        item {
            SectionTitle("Session")
            Spacer(Modifier.height(10.dp))
            FilledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Text("Auto-stop timer", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Automatically end the live microphone after the selected time",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(0, 15, 30, 60)) { minutes ->
                            FilterChip(
                                selected = settings.autoStopMinutes == minutes,
                                onClick = { onAutoStop(minutes) },
                                label = { Text(if (minutes == 0) "Off" else "$minutes min") }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        "Push-to-talk",
                        "Hold the main mic button only while you speak or chant",
                        settings.pushToTalk,
                        onPushToTalk
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        "Resume after reconnect",
                        "Safely pause on disconnect and resume the same external speaker",
                        settings.autoResume,
                        onAutoResume
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        "Keep screen awake",
                        "Keep controls visible while the microphone is live",
                        settings.keepScreenOn,
                        onKeepScreenOn
                    )
                }
            }
        }
        item {
            SectionTitle("Appearance")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ThemePreference.entries) { theme ->
                    FilterChip(
                        selected = settings.theme == theme,
                        onClick = { onTheme(theme) },
                        label = {
                            Text(
                                when (theme) {
                                    ThemePreference.SYSTEM -> "System"
                                    ThemePreference.LIGHT -> "Day pooja"
                                    ThemePreference.DARK -> "Night aarti"
                                }
                            )
                        }
                    )
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.size(10.dp))
                        Text("Private by design", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No internet permission • No ads • No analytics • No account\n" +
                            "Microphone samples are streamed in memory and never saved.\n" +
                            "Pooja Mic 1.0 • Made for home pooja, aarti and bhajan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun RouteModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    lowDelay: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            else MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 2.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (lowDelay) Icons.Rounded.Bolt else Icons.Rounded.HighQuality,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.size(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}