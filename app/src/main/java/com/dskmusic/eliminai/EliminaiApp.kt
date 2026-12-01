package com.dskmusic.eliminai

import android.app.Application
import com.dskmusic.eliminai.ai.Catalog
import com.dskmusic.eliminai.models.ModelManager
import com.dskmusic.eliminai.settings.Prefs

class EliminaiApp : Application() {
    companion object {
        lateinit var prefs: Prefs
        lateinit var models: ModelManager
        /** La actividad está en pantalla (para avisar solo si el usuario está en otra app). */
        @Volatile var visible = false
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        models = ModelManager(this, Catalog.load(this), prefs)
    }

    /** Libera los modelos cargados si el sistema necesita memoria. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // ponytail: si hay una inferencia en curso no se cierra la sesión (crash nativo al volver de otra app).
        if (level >= TRIM_MEMORY_RUNNING_LOW && !com.dskmusic.eliminai.ai.Ort.busy) com.dskmusic.eliminai.ai.Ort.releaseAll()
    }
}
