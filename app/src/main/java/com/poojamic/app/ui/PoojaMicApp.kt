@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.poojamic.app.ui

import android.content.Intent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poojamic.app.audio.OutputDevice
import com.poojamic.app.audio.StreamingStatus
import com.poojamic.app.audio.MicServiceState
import com.poojamic.app.data.AppSettings
import android.provider.Settings as AndroidSettings

@Composable
fun PoojaMicApp(
    viewModel: MainViewModel,
    onRequestMicrophone: (() -> Unit) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val state by viewModel.micState.collectAsStateWithLifecycle()
    val selectedOutput by viewModel.selectedOutput.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDevices by rememberSaveable { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showFeedbackWarning by rememberSaveable { mutableStateOf(false) }

    val requestStart = {
        if (selectedOutput?.isExternal == false) {
            showFeedbackWarning = true
        } else {
            onRequestMicrophone { viewModel.startMicrophone() }
        }
    }
    val toggleMic = {
        if (state.isLive || state.isStarting || state.status == StreamingStatus.WAITING_FOR_DEVICE) {
            viewModel.stopMicrophone()
        } else {
            requestStart()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                state = state,
                settings = settings,
                selectedOutput = selectedOutput,
                onSelectOutput = { showDevices = true },
                onShowHelp = { showHelp = true },
                onShowFeedbackWarning = { showFeedbackWarning = true }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                    label = { Text("Mic") },
                    colors = navigationColors()
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.MusicNote, contentDescription = null) },
                    label = { Text("Pooja sounds") },
                    colors = navigationColors()
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Settings") },
                    colors = navigationColors()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    state = state,
                    settings = settings,
                    selectedOutput = selectedOutput,
                    onSelectOutput = { showDevices = true },
                    onToggleMic = toggleMic,
                    onStartMic = requestStart,
                    onStopMic = viewModel::stopMicrophone,
                    onPreset = viewModel::applyPreset,
                    onGainChange = viewModel::setMicrophoneGain,
                    onVolumeChange = viewModel::setOutputVolume,
                    onPlaySound = viewModel::playSound
                )
                1 -> SoundsScreen(
                    activeSoundIds = state.activeSoundIds,
                    soundVolume = settings.soundVolume,
                    onSoundVolumeChange = viewModel::setSoundVolume,
                    onPlaySound = viewModel::playSound,
                    onStopAll = viewModel::stopAllSounds
                )
                2 -> SettingsScreen(
                    settings = settings,
                    onRouteMode = viewModel::setRouteMode,
                    onNoiseSuppression = viewModel::setNoiseSuppression,
                    onEchoCancellation = viewModel::setEchoCancellation,
                    onVoiceClarity = viewModel::setVoiceClarity,
                    onPushToTalk = viewModel::setPushToTalk,
                    onAutoResume = viewModel::setAutoResume,
                    onKeepScreenOn = viewModel::setKeepScreenOn,
                    onAutoStop = viewModel::setAutoStop,
                    onTheme = viewModel::setTheme
                )
            }
        }
    }

    if (showDevices) {
        DevicePickerDialog(
            devices = devices,
            selected = selectedOutput,
            onSelect = viewModel::selectOutput,
            onDismiss = { showDevices = false }
        )
    }
    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
    if (showFeedbackWarning) {
        AlertDialog(
            onDismissRequest = { showFeedbackWarning = false },
            icon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
            title = { Text("Prevent audio feedback") },
            text = {
                Text(
                    "The phone speaker and microphone are very close, which can cause a loud howl. " +
                        "Use headphones or an external speaker when possible. If you continue, keep the " +
                        "volume low and point the speaker away from the phone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showFeedbackWarning = false
                    onRequestMicrophone { viewModel.startMicrophone(allowInternalSpeaker = true) }
                }) {
                    Text("Start at my risk")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackWarning = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TopAppBar(
    state: MicServiceState,
    settings: AppSettings,
    selectedOutput: OutputDevice?,
    onSelectOutput: () -> Unit,
    onShowHelp: () -> Unit,
    onShowFeedbackWarning: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Pooja Mic",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Your voice. Your bhakti.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Live indicator
        if (state.isLive) {
            LiveIndicator()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onShowHelp) {
                Icon(Icons.Rounded.Info, contentDescription = "Setup and latency help")
            }
            // Speaker selector
            IconButton(onClick = onSelectOutput) {
                Icon(Icons.Rounded.Bluetooth, contentDescription = "Select speaker")
            }
        }
    }
}

@Composable
fun LiveIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_alpha"
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .graphicsLayer(alpha = alpha),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.error,
            shape = CircleShape
        ) {}
    }
}

@Composable
fun navigationColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
fun DevicePickerDialog(
    devices: List<OutputDevice>,
    selected: OutputDevice?,
    onSelect: (OutputDevice) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Bluetooth, contentDescription = null) },
        title = { Text("Choose your speaker") },
        text = {
            Column {
                Text(
                    "Pair your Bluetooth speaker in Android first, then select it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(devices, key = { it.id }) { device ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected?.id == device.id,
                                onClick = { onSelect(device) }
                            )
                            Icon(
                                outputIcon(device),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(device.name, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(
                                    device.typeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                context.startActivity(Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS))
            }) {
                Text("Pair speaker")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Text(
                "ॐ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Ready for your pooja") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("1. Pair and connect your speaker in Android Bluetooth settings.")
                Text("2. Choose that speaker in Pooja Mic and allow microphone access.")
                Text("3. Hold the phone 10–20 cm from your mouth and tap the mic. Add bells or drones whenever you like.")
                Text(
                    "About delay",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "No app can remove Bluetooth's own buffering. Clear quality (A2DP) commonly adds " +
                        "100–300 ms. Lower delay (HFP/SCO) can reduce this on compatible speakers but " +
                        "uses call-quality audio. Wired/USB output provides the nearest-to-zero delay."
                )
                Text(
                    "Prevent feedback: place the phone in front of or beside the speaker, not behind it; " +
                        "start with low speaker volume and increase gradually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "All audio is processed on your phone. Pooja Mic has no internet permission, no ads, " +
                        "and does not save recordings.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got it") }
        }
    )
}