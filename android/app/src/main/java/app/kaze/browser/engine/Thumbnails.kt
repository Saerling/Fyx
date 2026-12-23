/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import java.io.File
import java.util.concurrent.Executors

/**
 * Miniaturas de las pestañas para la vista en cuadrícula (como Safari).
 * En disco van a 720 px de ancho (JPEG); en memoria, solo unas pocas y a 16 bits por píxel (la mitad).
 * Las de pestañas privadas nunca tocan el disco: viven solo en memoria.
 */
class Thumbnails(context: Context) {
    private val dir = File(context.cacheDir, "thumbs").apply { mkdirs() }
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "kaze-thumbs").apply { priority = Thread.MIN_PRIORITY } }
    private val memory = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** Miniaturas de pestañas privadas (su única copia). */
    private val privadas = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** Sube cada vez que se guarda una miniatura, para que la cuadrícula se redibuje. */
    val version = mutableIntStateOf(0)

    fun save(tabId: String, full: Bitmap, private: Boolean = false) {
        io.execute {
            runCatching {
                val w = 720
                val h = (full.height * w / full.width.coerceAtLeast(1)).coerceAtMost(w * 2)
                val small = Bitmap.createScaledBitmap(full, w, h.coerceAtLeast(1), true)
                if (small !== full) full.recycle()
                if (!private) File(dir, "$tabId.jpg").outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 86, it) }
                val ligera = small.copy(Bitmap.Config.RGB_565, false)?.also { small.recycle() } ?: small
                (if (private) privadas else memory).put(tabId, ligera)
                version.intValue++
            }
        }
    }

    fun cached(tabId: String): Bitmap? = memory.get(tabId) ?: privadas.get(tabId)

    /** Bloqueante (llamar en segundo plano). */
    fun load(tabId: String): Bitmap? {
        cached(tabId)?.let { return it }
        val f = File(dir, "$tabId.jpg")
        if (!f.exists()) return null
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })?.also { memory.put(tabId, it) }
    }

    fun delete(tabId: String) {
        memory.remove(tabId)
        privadas.remove(tabId)
        io.execute {
            // Otra vez aquí: podía haber una foto de esta pestaña en cola.
            memory.remove(tabId)
            privadas.remove(tabId)
            File(dir, "$tabId.jpg").delete()
        }
    }

    /** Suelta las que se pueden releer del disco (la app dejó de verse). */
    fun releaseMemory() = memory.evictAll()

    /** Borra del disco las de pestañas que ya no existen. */
    fun removeOrphans(tabIds: Set<String>) = io.execute {
        dir.listFiles()?.forEach { if (it.nameWithoutExtension !in tabIds) it.delete() }
    }

    /** Borra todas, en disco y en memoria. */
    fun clear() = io.execute {
        memory.evictAll()
        privadas.evictAll()
        dir.listFiles()?.forEach { it.delete() }
        version.intValue++
    }
}
