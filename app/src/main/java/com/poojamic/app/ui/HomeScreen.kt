@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.poojamic.app.ui

import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poojamic.app.audio.MicServiceState
import com.poojamic.app.audio.OutputDevice
import com.poojamic.app.audio.PoojaSound
import com.poojamic.app.audio.StreamingStatus
import com.poojamic.app.data.AppSettings
import com.poojamic.app.data.PoojaPreset
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.IconButton

@Composable
fun HomeScreen(
    state: MicServiceState,
    settings: AppSettings,
    selectedOutput: OutputDevice?,
    onSelectOutput: () -> Unit,
    onToggleMic: () -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onPreset: (PoojaPreset) -> Unit,
    onGainChange: (Float, Boolean) -> Unit,
    onVolumeChange: (Float, Boolean) -> Unit,
    onPlaySound: (PoojaSound) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SpeakerCard(selectedOutput, state.outputName, state.isLive || state.isStarting, onSelectOutput)
        }
        item {
            PresetChips(settings = settings, onPreset = onPreset)
        }
        item {
            MicHero(
                state = state,
                pushToTalk = settings.pushToTalk,
                onToggleMic = onToggleMic,
                onStartMic = onStartMic,
                onStopMic = onStopMic
            )
        }
        item {
            LevelMeter(state)
        }
        item {
            StatusCard(state = state)
        }
        item {
            QuickSoundsRow(
                activeSoundIds = state.activeSoundIds,
                onPlaySound = onPlaySound
            )
        }
        item {
            AudioControlsCard(
                settings = settings,
                onGainChange = onGainChange,
                onVolumeChange = onVolumeChange
            )
        }
        item {
            TipCard(selectedOutput = selectedOutput)
        }
    }
}

@Composable
fun SpeakerCard(
    selected: OutputDevice?,
    liveOutputName: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    outputIcon(selected),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "OUTPUT SPEAKER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.2.sp
                )
                Text(
                    if (isActive && liveOutputName.isNotBlank()) liveOutputName
                    else selected?.name ?: "Connect a speaker",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    selected?.typeLabel ?: "Open Bluetooth settings to pair",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onClick) {
                Text("Change")
                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
            }
        }
    }
}

@Composable
fun PresetChips(
    settings: AppSettings,
    onPreset: (PoojaPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Pooja Presets",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PoojaPreset.entries) { preset ->
                FilterChip(
                    selected = settings.preset == preset,
                    onClick = { onPreset(preset) },
                    label = { Text(preset.displayName) }
                )
            }
        }
    }
}

@Composable
fun MicHero(
    state: MicServiceState,
    pushToTalk: Boolean,
    onToggleMic: () -> Unit,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit
) {
    val active = state.isLive || state.isStarting
    val infinite = rememberInfiniteTransition(label = "mic_halo")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_800),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_phase"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val latestState by rememberUpdatedState(state)
    val latestToggle by rememberUpdatedState(onToggleMic)
    val latestStart by rememberUpdatedState(onStartMic)
    val latestStop by rememberUpdatedState(onStopMic)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.32f
            val halo = if (active) phase else 0f
            drawCircle(
                color = primary.copy(alpha = if (active) 0.20f * (1f - halo) else 0.09f),
                radius = radius * (1.05f + halo * 0.28f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = secondary.copy(alpha = 0.13f),
                radius = radius * 1.15f,
                style = Stroke(width = 1.dp.toPx())
            )
            repeat(24) { index ->
                val angle = Math.toRadians(index * 15.0)
                val inner = radius * 1.25f
                val outer = inner + if (index % 3 == 0) 10.dp.toPx() else 5.dp.toPx()
                drawLine(
                    color = secondary.copy(alpha = if (active) 0.34f else 0.15f),
                    start = Offset(
                        center.x + cos(angle).toFloat() * inner,
                        center.y + sin(angle).toFloat() * inner
                    ),
                    end = Offset(
                        center.x + cos(angle).toFloat() * outer,
                        center.y + sin(angle).toFloat() * outer
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Surface(
            shape = CircleShape,
            color = if (state.isLive) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            }
        ) {
            Text(
                text = when {
                    state.isLive -> "●  LIVE"
                    state.isStarting -> "OPENING"
                    state.status == StreamingStatus.WAITING_FOR_DEVICE -> "WAITING"
                    state.status == StreamingStatus.ERROR -> "TAP TO RETRY"
                    else -> "READY"
                },
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (state.isLive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
        }
    }
    }

    if (state.isStarting) {
        CircularProgressIndicator(
            modifier = Modifier.size(142.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.secondary
        )
    }
    Box(
        modifier = Modifier
            .size(122.dp)
            .shadow(if (active) 24.dp else 12.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(secondary, primary)))
            .pointerInput(pushToTalk) {
                detectTapGestures(
                    onTap = { if (!pushToTalk) latestToggle() },
                    onPress = {
                        if (pushToTalk) {
                            if (!latestState.isLive && !latestState.isStarting) latestStart()
                            try {
                                tryAwaitRelease()
                            } finally {
                                latestStop()
                            }
                        }
                    }
                )
            }
            .semantics {
                contentDescription = when {
                    pushToTalk -> "Hold to use microphone"
                    active -> "Stop microphone"
                    else -> "Start microphone"
                }
            },
            contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                if (active) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (pushToTalk) "HOLD" else if (active) "STOP" else "START",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
fun LevelMeter(state: MicServiceState) {
    val level by animateFloatAsState(
        targetValue = if (state.isLive) state.level else 0f,
        animationSpec = tween(90),
        label = "mic_level"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            repeat(29) { index ->
                val wave = ((sin(index * 1.73) + 1.0) / 2.0).toFloat()
                val strength = if (state.isLive) {
                    (0.10f + level * (0.50f + wave * 0.95f)).coerceIn(0.08f, 1.0f)
                } else {
                    0.07f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((5f + 39f * strength).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f + strength * 0.25f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.60f + strength * 0.40f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun StatusCard(state: MicServiceState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (state.status == StreamingStatus.ERROR)
                MaterialTheme.colorScheme.errorContainer
            else
                MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.status == StreamingStatus.ERROR)
                    MaterialTheme.colorScheme.onErrorContainer
                else
                    MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (state.isLive) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(formatDuration(state.elapsedSeconds))
                        state.remainingSeconds?.let {
                            append("  •  ")
                            append(formatDuration(it.coerceAtLeast(0L)))
                            append(" left")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun QuickSoundsRow(
    activeSoundIds: Set<String>,
    onPlaySound: (PoojaSound) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Pooja Sounds",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(PoojaSound.TEMPLE_BELL, PoojaSound.MANJIRA, PoojaSound.AARTI_BELLS).forEach { sound ->
                QuickSoundCard(
                    sound = sound,
                    active = activeSoundIds.contains(sound.id),
                    onClick = { onPlaySound(sound) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun QuickSoundCard(
    sound: PoojaSound,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (active) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        border = if (active) BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary
        ) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (active) 2.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                soundIcon(sound),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                sound.devotionalName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                sound.title,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AudioControlsCard(
    settings: AppSettings,
    onGainChange: (Float, Boolean) -> Unit,
    onVolumeChange: (Float, Boolean) -> Unit
) {
    FilledCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LevelSlider(
                title = "Microphone gain",
                value = settings.microphoneGain,
                valueLabel = "${(settings.microphoneGain * 100).toInt()}%",
                valueRange = 0f..2f,
                onValueChange = { onGainChange(it, false) },
                onValueChangeFinished = { onGainChange(settings.microphoneGain, true) }
            )
            LevelSlider(
                title = "Speaker volume",
                value = settings.outputVolume,
                valueLabel = "${(settings.outputVolume * 100).toInt()}%",
                valueRange = 0f..1f,
                onValueChange = { onVolumeChange(it, false) },
                onValueChangeFinished = { onVolumeChange(settings.outputVolume, true) }
            )
        }
    }
}

@Composable
fun TipCard(selectedOutput: OutputDevice?) {
    val tip = when {
        selectedOutput?.isExternal == false ->
            "Feedback guard: keep the phone away from its own speaker and begin at low volume."
        selectedOutput?.isBluetooth == true ->
            "Bluetooth adds some delay. For the lowest delay, try Lower delay mode or a wired speaker."
        else ->
            "Wired output is ideal for live chanting. Place the speaker facing away from your phone."
    }
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}