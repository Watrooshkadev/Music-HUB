package com.watrooshkadev.musichub

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private enum class LauncherIcon(val alias: String, val label: String, val image: Int) {
    Default("LauncherDefault", "Основная", R.mipmap.ic_launcher),
    Pulse("LauncherPulse", "Пульс", R.mipmap.ic_launcher_pulse),
    Mint("LauncherMint", "Мята", R.mipmap.ic_launcher_mint),
    Emerald("LauncherEmerald", "Изумруд", R.mipmap.ic_launcher_emerald),
    Amber("LauncherAmber", "Янтарь", R.mipmap.ic_launcher_amber),
    Azure("LauncherAzure", "Лазурь", R.mipmap.ic_launcher_azure),
    Ruby("LauncherRuby", "Рубин", R.mipmap.ic_launcher_ruby),
    Scarlet("LauncherScarlet", "Дуэт", R.mipmap.ic_launcher_scarlet),
    Lime("LauncherLime", "Лайм", R.mipmap.ic_launcher_lime),
    Gold("LauncherGold", "Золото", R.mipmap.ic_launcher_gold),
    Ocean("LauncherOcean", "Океан", R.mipmap.ic_launcher_ocean),
    Flame("LauncherFlame", "Огонь", R.mipmap.ic_launcher_flame);

    fun component(context: Context) = ComponentName(context, "${context.packageName}.$alias")

    fun enabled(context: Context): Boolean =
        when (context.packageManager.getComponentEnabledSetting(component(context))) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> this == Default
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> false
        }

    fun applyTo(context: Context) {
        val manager = context.packageManager
        // On older devices always enable the new launcher before hiding the previous one.
        val changes = (listOf(this) + entries.filter { it != this }).map { icon ->
            icon.component(context) to if (icon == this) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (Build.VERSION.SDK_INT >= 33) {
            manager.setComponentEnabledSettings(changes.map { (name, state) ->
                PackageManager.ComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            changes.forEach { (name, state) ->
                manager.setComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}

@Composable
internal fun LauncherIconPicker(ink: Color, accent: Color) {
    val context = LocalContext.current
    fun current() = LauncherIcon.entries.firstOrNull { it.enabled(context) } ?: LauncherIcon.Default
    var selected by remember(context) { mutableStateOf(current()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("ИКОНКА ПРИЛОЖЕНИЯ", style = MaterialTheme.typography.labelMedium,
            color = ink, fontWeight = FontWeight.Bold)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LauncherIcon.entries.chunked(3).forEach { icons ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    icons.forEach { icon ->
                        val active = selected == icon
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) accent.copy(alpha = 0.14f) else ink.copy(alpha = 0.08f),
                            border = BorderStroke(if (active) 2.dp else 1.dp,
                                if (active) accent else ink.copy(alpha = 0.15f))
                        ) {
                            Column(
                                Modifier.selectable(active, role = Role.RadioButton) {
                                    if (!active) {
                                        try {
                                            icon.applyTo(context)
                                        } catch (error: RuntimeException) {
                                            Toast.makeText(context, "Не удалось сменить иконку",
                                                Toast.LENGTH_SHORT).show()
                                        }
                                        selected = current()
                                    }
                                }.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AndroidView(factory = { ImageView(it) }, modifier = Modifier.size(56.dp),
                                    update = { it.setImageResource(icon.image) })
                                Text(icon.label, color = if (active) accent else ink,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
        Text("Иконка на главном экране может обновиться с задержкой.",
            color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    }
}
