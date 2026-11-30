package com.dskmusic.eliminai.settings

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf

/** Ajustes de la app (SharedPreferences) con estado de Compose para que la UI reaccione. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("eliminai", Context.MODE_PRIVATE)

    private val _lang = mutableIntStateOf(sp.getInt("lang", 0))             // 0 automático (idioma del sistema), 1 español, 2 inglés
    private val _theme = mutableIntStateOf(sp.getInt("theme", 0))            // 0 auto, 1 claro, 2 oscuro, 3 OLED
    private val _accent = mutableIntStateOf(sp.getInt("accent", 0xFF00B0FF.toInt()))
    private val _tutorial = mutableStateOf(sp.getBoolean("tutorialDone", false))
    private val _wifiOnly = mutableStateOf(sp.getBoolean("wifiOnly", true))
    private val _accel = mutableStateOf(sp.getBoolean("accel", true))
    private val _exportFormat = mutableIntStateOf(sp.getInt("exportFormat", 0))   // 0 PNG, 1 JPEG, 2 WebP
    private val _exportQuality = mutableIntStateOf(sp.getInt("exportQuality", 92))
    private val _brushFollowsZoom = mutableStateOf(sp.getBoolean("brushFollowsZoom", false))
    private val _recents = mutableStateOf(sp.getString("recents", "")!!.split(',').mapNotNull { it.toLongOrNull()?.toInt() })
    // Modelo elegido por función (se recuerda entre sesiones): group → id.
    private val models = mutableStateMapOf<String, String>().apply {
        sp.all.forEach { (k, v) -> if (k.startsWith("model_") && v is String) put(k.removePrefix("model_"), v) }
    }

    var lang: Int get() = _lang.intValue; set(v) { _lang.intValue = v; sp.edit().putInt("lang", v).apply() }
    var theme: Int get() = _theme.intValue; set(v) { _theme.intValue = v; sp.edit().putInt("theme", v).apply() }
    var accent: Int get() = _accent.intValue; set(v) { _accent.intValue = v; sp.edit().putInt("accent", v).apply() }
    var tutorialDone: Boolean get() = _tutorial.value; set(v) { _tutorial.value = v; sp.edit().putBoolean("tutorialDone", v).apply() }
    /** Descargar modelos solo con Wi-Fi (en datos móviles se pregunta antes). */
    var wifiOnly: Boolean get() = _wifiOnly.value; set(v) { _wifiOnly.value = v; sp.edit().putBoolean("wifiOnly", v).apply() }
    /** Usar aceleración (XNNPACK) en la IA; si falla, se cae a CPU sola. */
    var accel: Boolean get() = _accel.value; set(v) { _accel.value = v; sp.edit().putBoolean("accel", v).apply() }
    var exportFormat: Int get() = _exportFormat.intValue; set(v) { _exportFormat.intValue = v; sp.edit().putInt("exportFormat", v).apply() }
    var exportQuality: Int get() = _exportQuality.intValue; set(v) { _exportQuality.intValue = v; sp.edit().putInt("exportQuality", v).apply() }
    /** true: el pincel escala con el zoom (tamaño fijo respecto a la imagen); false: tamaño constante en pantalla. */
    var brushFollowsZoom: Boolean get() = _brushFollowsZoom.value; set(v) { _brushFollowsZoom.value = v; sp.edit().putBoolean("brushFollowsZoom", v).apply() }
    val recents: List<Int> get() = _recents.value

    fun addRecent(c: Int) {
        val l = (listOf(c) + _recents.value.filter { it != c }).take(12)
        _recents.value = l
        sp.edit().putString("recents", l.joinToString(",") { (it.toLong() and 0xFFFFFFFFL).toString() }).apply()
    }

    /** Id del modelo elegido para [group] ("" = el de por defecto). */
    fun model(group: String): String = models[group] ?: ""
    fun setModel(group: String, id: String) { models[group] = id; sp.edit().putString("model_$group", id).apply() }
}
