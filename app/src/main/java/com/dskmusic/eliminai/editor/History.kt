package com.dskmusic.eliminai.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Un cambio deshacible: solo el rectángulo modificado (antes y después), no la imagen entera. */
class Patch(val rect: Rect, val before: Bitmap, val after: Bitmap) {
    val bytes: Long get() = before.allocationByteCount.toLong() + after.allocationByteCount
    var id = 0
}

/** Historial por deltas con presupuesto de memoria: al pasarse se olvidan los cambios más antiguos. */
class History(private val budget: Long = 256L shl 20) {
    private val undoList = ArrayList<Patch>()
    private val redoList = ArrayList<Patch>()
    private var counter = 0
    private var savedId = 0
    private val srcPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }

    /** Cambia con cada operación (para que la UI reaccione). */
    var version by mutableIntStateOf(0)
        private set

    val canUndo get() = version >= 0 && undoList.isNotEmpty()
    val canRedo get() = version >= 0 && redoList.isNotEmpty()
    private val currentId get() = undoList.lastOrNull()?.id ?: 0
    val dirty get() = version >= 0 && currentId != savedId

    fun markSaved() { savedId = currentId; version++ }

    fun clear() { undoList.clear(); redoList.clear(); counter = 0; savedId = 0; version++ }

    /** Aplica [p] sobre [work] y lo registra. */
    fun apply(work: Bitmap, p: Patch) {
        draw(work, p.rect, p.after)
        p.id = ++counter
        undoList += p; redoList.clear()
        var total = undoList.sumOf { it.bytes }
        while (total > budget && undoList.size > 1) { total -= undoList.removeAt(0).bytes }
        version++
    }

    fun undo(work: Bitmap) {
        val p = undoList.removeLastOrNull() ?: return
        draw(work, p.rect, p.before); redoList += p; version++
    }

    fun redo(work: Bitmap) {
        val p = redoList.removeLastOrNull() ?: return
        draw(work, p.rect, p.after); undoList += p; version++
    }

    private fun draw(work: Bitmap, r: Rect, src: Bitmap) {
        Canvas(work).drawBitmap(src, r.left.toFloat(), r.top.toFloat(), srcPaint)
    }
}
