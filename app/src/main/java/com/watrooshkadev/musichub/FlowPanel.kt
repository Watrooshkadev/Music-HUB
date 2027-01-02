package com.watrooshkadev.musichub

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.*

private fun FlowOptions.summary() = buildList {
    add(label)
    if (mode == FlowMode.PERSONAL && seed == null) add("Новая музыка $percent%")
    if (usesSearch) {
        if (language.isNotBlank()) add(language)
        addAll(genres.sorted())
    }
}.joinToString(" · ")

@Composable
internal fun FlowPanel(active: FlowOptions?, loading: Boolean, playerBusy: Boolean, artist: String,
                       start: (FlowOptions) -> Unit, stop: () -> Unit) {
    val context = LocalContext.current
    var draft by remember(active) { mutableStateOf(active ?: context.flowPreferences()) }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp).clip(RoundedCornerShape(24.dp))
        .background(flowGradient)
        .then(if (LocalHubAppearance.current == HubAppearance.FLOW)
            Modifier.border(1.dp, FlowAqua.copy(alpha = 0.32f), RoundedCornerShape(24.dp)) else Modifier)
        .padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HUB Flow", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.headlineSmall)
            TextButton(enabled = !loading, onClick = { expanded = !expanded }) { Text(if (expanded) "Свернуть" else "Настроить", color = Color.White) }
        }
        FlowWave()
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = FlowAqua)
        else FlowSettings(draft, artist, expanded) { draft = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { start(draft) }, enabled = !loading && !playerBusy,
                modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color.White,
                    contentColor = Color(0xff382371))) {
                Text(when {
                    loading -> "Подбираем музыку…"
                    playerBusy -> "Загружаем трек…"
                    active == null -> "Запустить волну"
                    else -> "Применить и слушать"
                })
            }
            if (!playerBusy && (active != null || loading)) TextButton(onClick = stop) {
                Text(if (loading) "Отмена" else "Выйти", color = Color.White)
            }
        }
        if (active != null) Text("Волна · ${active.summary()}", color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun FlowNowPlaying(options: FlowOptions, title: String, artist: String,
                            waiting: Boolean, busy: Boolean, dismiss: () -> Unit, leave: () -> Unit,
                            feedback: (Boolean) -> Unit, apply: (FlowOptions) -> Unit,
                            seed: (Boolean) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(options) { mutableStateOf(options) }
    androidx.compose.ui.window.Dialog(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(flowGradient).verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("HUB Flow", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(options.summary(), color = FlowAqua, style = MaterialTheme.typography.labelLarge)
            FlowWave()
            if (title.isNotBlank()) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (artist.isNotBlank()) Text(artist, color = Color.White.copy(alpha = 0.85f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            if (busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = FlowAqua)
                Text("Подбираем музыку…", color = Color.White)
            } else if (editing) {
                FlowSettings(draft, artist, true) { draft = it }
                Button(onClick = { apply(draft) }) { Text("Применить без паузы") }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { feedback(true) }, modifier = Modifier.weight(1f)) { Text("Больше похожего", color = FlowAqua) }
                    TextButton(onClick = { feedback(false) }, modifier = Modifier.weight(1f)) { Text("Не нравится", color = Color.White) }
                }
                FlowSeedButtons(seed)
                if (waiting) Text("Подбираем следующий трек…", color = FlowAqua)
            }
            if (!busy) TextButton(onClick = { editing = !editing; draft = options }) {
                Text(if (editing) "Отмена" else "Настроить волну", color = Color.White)
            }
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

@Composable
private fun ChoiceRow(labels: List<String>, selected: (String) -> Boolean, choose: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach { label ->
            FilterChip(selected(label), onClick = { choose(label) }, label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(labelColor = Color.White,
                    selectedContainerColor = Color.White, selectedLabelColor = FlowInk))
        }
    }
}

@Composable
private fun FlowSettings(value: FlowOptions, artist: String, expanded: Boolean, change: (FlowOptions) -> Unit) {
    ChoiceRow(FlowMode.entries.map { it.label }, { value.seed == null && value.mode.label == it }) { label ->
        change(value.copy(mode = FlowMode.entries.first { it.label == label }, seed = null))
    }
    if (!expanded) return
    if (value.mode == FlowMode.PERSONAL && value.seed == null) {
        Text("Новая музыка · ${value.percent}%", color = Color.White)
        Slider(value.percent.toFloat(), { change(value.copy(percent = it.roundToInt())) }, valueRange = 0f..100f, steps = 9)
    }
    if (value.usesSearch) {
        Text("Язык и жанры", color = FlowAqua)
        Text("Язык оцениваем по названию, жанр — по результатам поиска. Последние $FLOW_GAP треков не повторяем.",
            color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
        ChoiceRow(listOf("Любой", "Русский", "Английский", "Испанский", "Корейский"),
            { it == value.language.ifEmpty { "Любой" } }) {
            change(value.copy(language = if (it == "Любой") "" else it))
        }
        ChoiceRow(listOf("Поп", "Рок", "Хип-хоп", "Электроника", "Инди", "Джаз", "Метал", "R&B"),
            { it in value.genres }) {
            change(value.copy(genres = if (it in value.genres) value.genres - it else value.genres + it))
        }
    }
    if (artist.isNotBlank() && artist !in value.blocked) TextButton(onClick = {
        change(value.copy(blocked = value.blocked + artist))
    }) { Text("Исключить · $artist", color = Color.White) }
    value.blocked.forEach { name ->
        TextButton(onClick = { change(value.copy(blocked = value.blocked - name)) }) {
            Text("Вернуть · $name", color = Color.White)
        }
    }
    if (value.hidden.isNotEmpty()) TextButton(onClick = { change(value.copy(hidden = emptySet())) }) {
        Text("Вернуть скрытые треки", color = Color.White)
    }
    if (value.preferred.isNotEmpty()) TextButton(onClick = { change(value.copy(preferred = emptySet(), likedTrack = null)) }) {
        Text("Сбросить «Больше похожего»", color = Color.White)
    }
}

@Composable
internal fun FlowSeedButtons(seed: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = { seed(true) }) { Text("Волна по треку", color = FlowAqua) }
        TextButton(onClick = { seed(false) }) { Text("Волна по исполнителю", color = FlowAqua) }
    }
}

@Composable
internal fun StartFlowButton(seed: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    FlowBadge { open = true }
    if (open) androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
        Column(Modifier.clip(RoundedCornerShape(24.dp)).background(flowGradient).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("HUB Flow", color = Color.White, style = MaterialTheme.typography.headlineSmall)
            FlowWave()
            FlowSeedButtons { open = false; seed(it) }
            TextButton(onClick = { open = false }) { Text("Отмена", color = Color.White) }
        }
    }
}
