package com.dskmusic.eliminai.ai

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ModelFile(val name: String, val size: Long, val sha256: String, val url: String)

@Serializable
data class ModelDef(
    val id: String,
    val group: String,
    val tier: String,
    val name: String,
    val license: String,
    val files: List<ModelFile>,
) {
    val totalSize: Long get() = files.sumOf { it.size }
}

@Serializable
private data class CatalogFile(val models: List<ModelDef>)

/** Catálogo de modelos: datos en assets/models.json (añadir o cambiar un modelo no toca la lógica). */
object Catalog {
    const val INPAINT = "inpaint"
    const val BG = "bg"
    const val SAM = "sam"
    const val TEXT = "text"
    const val OBJECTS = "objects"
    val groups = listOf(INPAINT, BG, SAM, TEXT, OBJECTS)

    /** Modelo por defecto de cada función (el más ligero). */
    private val defaults = mapOf(INPAINT to "migan", BG to "u2netp", SAM to "mobilesam", TEXT to "ppocr_det", OBJECTS to "yolox_nano")

    fun load(ctx: Context): List<ModelDef> =
        Json { ignoreUnknownKeys = true }
            .decodeFromString<CatalogFile>(ctx.assets.open("models.json").bufferedReader().use { it.readText() }).models

    fun defaultId(group: String) = defaults[group] ?: ""
}
