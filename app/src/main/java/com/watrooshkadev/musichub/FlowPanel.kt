package com.watrooshkadev.musichub

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
internal fun FlowPanel(active: FlowOptions?, loading: Boolean, artist: String,
                       start: (FlowOptions) -> Unit, stop: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hub_flow", 0) }
    var mode by remember { mutableStateOf(FlowMode.entries.firstOrNull { it.name == prefs.getString("mode", "") } ?: FlowMode.PERSONAL) }
    var percent by remember { mutableIntStateOf(prefs.getInt("percent", 40)) }
    var blocked by remember { mutableStateOf(prefs.getStringSet("blocked", emptySet()).orEmpty().toSet()) }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp).clip(RoundedCornerShape(24.dp))
        .background(flowGradient)
        .padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HUB Flow", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Свернуть" else "Настроить", color = Color.White) }
        }
        FlowWave()
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowMode.entries.forEach { option ->
                FilterChip(mode == option, onClick = {
                    mode = option
                    prefs.edit().putString("mode", mode.name).apply()
                }, label = { Text(option.label) }, colors = FilterChipDefaults.filterChipColors(
                    labelColor = Color.White, selectedContainerColor = Color.White, selectedLabelColor = Color(0xff382371)))
            }
        }
        if (expanded) {
            if (mode == FlowMode.PERSONAL) {
                Text("Новая музыка · $percent%", color = Color.White)
                Slider(percent.toFloat(), { percent = it.roundToInt() }, valueRange = 0f..100f, steps = 9,
                    onValueChangeFinished = { prefs.edit().putInt("percent", percent).apply() })
            }
            if (artist.isNotBlank() && artist !in blocked) TextButton(onClick = {
                blocked = blocked + artist
                prefs.edit().putStringSet("blocked", blocked).apply()
            }) { Text("Исключить · $artist", color = Color.White) }
            blocked.forEach { name ->
                TextButton(onClick = {
                    blocked = blocked - name
                    prefs.edit().putStringSet("blocked", blocked).apply()
                }) { Text("Вернуть · $name", color = Color.White) }
            }
            Text("Изменения применятся при следующем запуске волны.", color = Color.White,
                style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { start(FlowOptions(mode, percent, blocked)) }, enabled = !loading,
                modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color.White,
                    contentColor = Color(0xff382371))) {
                Text(if (loading) "Подбираем музыку…" else if (active == null) "Запустить волну" else "Обновить волну")
            }
            if (active != null || loading) TextButton(onClick = stop) {
                Text(if (loading) "Отмена" else "Выйти", color = Color.White)
            }
        }
        if (active != null) Text("Волна · ${active.mode.label}", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

private val flowGradient = Brush.linearGradient(listOf(Color(0xff202054), Color(0xff6327ab), Color(0xff135474)))

@Composable
private fun FlowWave() {
    val wave = rememberInfiniteTransition(label = "flow")
    val phase by wave.animateFloat(0f, 2f * PI.toFloat(),
        infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "wave")
    Canvas(Modifier.fillMaxWidth().height(46.dp)) {
        for (i in 0..59) {
            val x = size.width * (i + 0.5f) / 60
            val h = size.height * (0.05f + 0.39f * abs(sin(i * 0.18f + phase) * cos(i * 0.09f - phase)))
            drawLine(Color(0xffb5faff), Offset(x, center.y - h), Offset(x, center.y + h),
                size.width / 105, StrokeCap.Round)
        }
    }
}

@Composable
internal fun FlowNowPlaying(options: FlowOptions, title: String, artist: String,
                            waiting: Boolean, dismiss: () -> Unit, leave: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(flowGradient).verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("HUB Flow", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(options.mode.label, color = Color(0xffb5faff), style = MaterialTheme.typography.labelLarge)
            FlowWave()
            if (title.isNotBlank()) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (artist.isNotBlank()) Text(artist, color = Color.White.copy(alpha = 0.85f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            Text("Очередь формируется по мере прослушивания. HUB Flow подбирает следующие треки с учётом ваших предпочтений и пропусков.",
                color = Color.White, style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (waiting) Text("Подбираем следующий трек…", color = Color(0xffb5faff))
            Button(onClick = dismiss, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xff382371))) {
                Text("К плееру")
            }
            TextButton(onClick = leave) { Text("Выйти из волны", color = Color.White) }
        }
    }
}

@Composable
internal fun FlowBadge(open: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(flowGradient).clickable(onClick = open)
        .padding(horizontal = 10.dp, vertical = 12.dp)) {
        Text("HUB Flow", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}
