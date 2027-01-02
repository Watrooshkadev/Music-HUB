package com.watrooshkadev.musichub

import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.watrooshkadev.musichub.core.player.MusicPlaybackService
import com.watrooshkadev.musichub.core.player.SleepTimer
import kotlinx.coroutines.delay

internal enum class TrackRepeat(val label: String) {
    OFF("Повтор выключен"), ONE("Повтор трека"), ALL("Повтор всей очереди");

    fun next(flow: Boolean): TrackRepeat = when (this) {
        OFF -> ONE
        ONE -> if (flow) OFF else ALL
        ALL -> OFF
    }

    // Media3 only sees the part of the queue that has already been resolved.
    fun offsetIndex(index: Int, size: Int, offset: Int, flow: Boolean): Int? {
        if (index !in 0 until size) return null
        val target = index + offset
        if (target in 0 until size) return target
        return if (this == ALL && !flow) Math.floorMod(target, size) else null
    }
}

@Composable
internal fun RepeatButton(mode: TrackRepeat, flow: Boolean, ink: Color, onChange: (TrackRepeat) -> Unit) {
    val context = LocalContext.current
    PlayerIconButton(size = 48.dp, onClick = {
        val next = mode.next(flow)
        onChange(next)
        Toast.makeText(context, next.label, Toast.LENGTH_SHORT).show()
    }) {
        Icon(if (mode == TrackRepeat.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = mode.label,
            tint = if (mode == TrackRepeat.OFF) ink.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun SleepTimerButton(ink: Color) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    val timer by MusicPlaybackService.sleepTimer.collectAsState()
    val deadline = timer as? SleepTimer.Deadline
    val countdown by produceState("", deadline) {
        if (deadline == null) return@produceState
        while (true) {
            val left = (deadline.remainingMs(SystemClock.elapsedRealtime()) + 999) / 1000
            value = "%d:%02d".format(left / 60, left % 60)
            if (left == 0L) break
            delay(500L)
        }
    }
    val active = timer != SleepTimer.Off
    val tint = if (active) MaterialTheme.colorScheme.primary else ink.copy(alpha = 0.65f)
    val status = when {
        deadline != null -> "Осталось $countdown"
        active -> "До конца трека"
        else -> "Когда поставить музыку на паузу?"
    }
    PlayerIconButton(size = 48.dp, onClick = { show = true }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Bedtime, contentDescription = "Таймер сна. $status", tint = tint)
            if (deadline != null) Text(countdown, style = MaterialTheme.typography.labelSmall,
                color = tint, maxLines = 1)
        }
    }
    if (!show) return
    fun select(option: SleepTimer) {
        if (MusicPlaybackService.setSleepTimer(option)) show = false
        else Toast.makeText(context, "Плеер ещё подключается. Попробуйте снова.", Toast.LENGTH_SHORT).show()
    }
    AlertDialog(
        onDismissRequest = { show = false },
        title = { Text("Таймер сна") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(status, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                listOf(5, 10, 15, 30, 45, 60).chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { minutes ->
                            FilledTonalButton(
                                onClick = { select(SleepTimer.Deadline(SystemClock.elapsedRealtime() + minutes * 60_000L)) },
                                modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)
                            ) { Text("$minutes мин") }
                        }
                    }
                }
                OutlinedButton(onClick = { select(SleepTimer.EndOfTrack) }, modifier = Modifier.fillMaxWidth()) {
                    Text("До конца трека")
                }
                Spacer(Modifier.height(8.dp))
                Text("Если выбрать время, музыка плавно затихнет за последние 10 секунд.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = {
            if (active) TextButton(onClick = { select(SleepTimer.Off) }) { Text("Выключить таймер") }
        },
        confirmButton = { TextButton(onClick = { show = false }) { Text("Закрыть") } }
    )
}
