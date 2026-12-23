/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.flow.first
import androidx.compose.ui.unit.dp
import app.kaze.browser.ui.theme.LocalKaze

/**
 * El color que la barra toma de la página que tiene encima.
 *
 * No es el theme-color que declara el sitio: son los píxeles que de verdad se ven en la franja de
 * la página justo encima de la barra (una foto, un video, un banner), leídos de la pantalla y
 * promediados en [Columnas] columnas de izquierda a derecha. El vidrio de la barra se inclina unos
 * pocos por ciento hacia esos colores y su canto de arriba los lleva más fuertes, así que la barra
 * parece hecha de la misma luz que la página.
 *
 * Se lee solo cuando algo cambia (desplazar, cargar, cambiar de pestaña) y como mucho cuatro veces
 * por segundo (con el vidrio real, una por segundo al desplazar y otra al parar); la copia es diminuta.
 */
object BordePagina {
    const val Columnas = 12

    /** Los colores leídos (sin suavizar: la barra los suaviza al dibujar). */
    var colores by mutableStateOf(List(Columnas) { Color.Transparent })
        private set

    /** Hay lectura válida y la barra debe usarla. */
    var activo by mutableStateOf(false)
        private set

    /** Dónde está la barra en la ventana (px): la franja que se lee es la de encima. */
    var barraArriba by mutableFloatStateOf(-1f)

    /** Dónde está la página leída en la ventana (px): las columnas se reparten sobre ella. */
    var paginaIzq = 0f
    var paginaAncho = 0f

    /**
     * Los colores que la barra dibuja: se acercan a cada lectura en ~120 ms en vez de saltar.
     * Se leen solo al dibujar: el suavizado repinta la barra sin recomponerla.
     */
    val mostrados = Array(Columnas) { mutableStateOf(Color.Transparent) }
    val fuerza = mutableFloatStateOf(0f)

    private fun convergido(): Boolean {
        val f = if (activo) 1f else 0f
        if (kotlin.math.abs(fuerza.floatValue - f) > 0.004f) return false
        if (!activo) return true
        for (i in 0 until Columnas) {
            val a = mostrados[i].value; val b = colores[i]
            if (kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue) + kotlin.math.abs(a.alpha - b.alpha) > 0.006f) return false
        }
        return true
    }

    /** Corre mientras viva la ventana: solo pide fotogramas cuando hay una lectura nueva que alcanzar. */
    suspend fun suavizar() {
        while (true) {
            androidx.compose.runtime.snapshotFlow { colores to activo }.first { !convergido() }
            var antes = androidx.compose.runtime.withFrameMillis { it }
            while (!convergido()) {
                androidx.compose.runtime.withFrameMillis { t ->
                    val k = 1f - kotlin.math.exp(-(t - antes).coerceAtLeast(1L) / 120f)
                    antes = t
                    val f = if (activo) 1f else 0f
                    fuerza.floatValue += (f - fuerza.floatValue) * k
                    // Apagada, los colores se quedan donde estaban mientras la fuerza baja.
                    if (activo) for (i in 0 until Columnas) {
                        val actual = mostrados[i].value
                        mostrados[i].value = if (actual == Color.Transparent) colores[i] else lerp(actual, colores[i], k)
                    }
                    if (Movimiento.reduced) {
                        fuerza.floatValue = f
                        if (activo) for (i in 0 until Columnas) mostrados[i].value = colores[i]
                    }
                }
            }
        }
    }

    /** Lo pone MainActivity: pide una lectura (puede ignorarse si llegó otra hace poco). */
    var solicitar: (() -> Unit)? = null

    fun poner(nuevos: List<Color>) {
        colores = nuevos
        activo = true
    }

    fun apagar() { activo = false }
}

/** Lee la franja de la página encima de la barra y la deja en [BordePagina]. */
class MuestreoBorde(private val pagina: View) {
    private val principal = Handler(Looper.getMainLooper())
    private val ancho = BordePagina.Columnas * 4
    private val alto = 6
    private var bmp: Bitmap? = null
    private var ocupado = false
    private var pendiente = false
    private var ultima = 0L
    var encendido = true

    private val alAsentarse = Runnable { pedir() }

    /**
     * La página se desplazó. Con SurfaceView la lectura la hace la GPU aparte y se pide como siempre. Con TextureView
     * frena la pantalla mientras copia: mientras te desplazas se lee como mucho una vez por segundo, y otra al parar.
     */
    fun alDesplazar() {
        if (!encendido) return
        if (superficie(pagina) !is TextureView) { pedir(); return }
        principal.removeCallbacks(alAsentarse)
        principal.postDelayed(alAsentarse, Asentada)
        if (SystemClock.uptimeMillis() - ultima >= IntervaloDesplazando) pedir()
    }

    /** Pide una lectura. Seguro de llamar muchas veces: se agrupan (máx. ~4 por segundo). */
    fun pedir() {
        if (!encendido) return
        val ahora = SystemClock.uptimeMillis()
        val espera = Intervalo - (ahora - ultima)
        if (ocupado || espera > 0) {
            if (!pendiente) {
                pendiente = true
                principal.postDelayed({ pendiente = false; pedir() }, espera.coerceAtLeast(60L))
            }
            return
        }
        if (pagina.visibility != View.VISIBLE || pagina.width == 0 || pagina.height == 0) return
        val sup = superficie(pagina) ?: return
        // Una superficie aún sin medir: nada que leer (y coerceIn fallaría con menos de 2 px).
        if (sup.width < 2 || sup.height < 2) return
        val franja = franjaEn(sup) ?: return
        ultima = ahora
        val destino = bmp ?: Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888).also { bmp = it }
        when (sup) {
            is SurfaceView -> {
                if (!sup.holder.surface.isValid) return
                ocupado = true
                runCatching {
                    PixelCopy.request(sup, franja, destino, { r ->
                        ocupado = false
                        // La barra pudo apagarse mientras se copiaba (inicio, lector): esa lectura ya no sirve.
                        if (r == PixelCopy.SUCCESS && encendido) promediar(destino)
                    }, principal)
                }.onFailure { ocupado = false }
            }
            is TextureView -> {
                // TextureView solo da la imagen entera: se pide pequeña y se toma la franja de abajo.
                if (!sup.isAvailable) return
                val todo = runCatching { sup.getBitmap(ancho, 64) }.getOrNull() ?: return
                val y0 = (franja.top * 64f / sup.height).toInt().coerceIn(0, 63)
                val y1 = (franja.bottom * 64f / sup.height).toInt().coerceIn(y0 + 1, 64)
                val trozo = Bitmap.createBitmap(todo, 0, y0, ancho, y1 - y0)
                if (encendido) promediar(trozo)
                if (trozo !== todo) trozo.recycle()
                todo.recycle()
            }
        }
    }

    fun soltar() {
        encendido = false
        principal.removeCallbacksAndMessages(null)
        BordePagina.apagar()
    }

    /** La franja (en px de la superficie) desde un poco encima de la barra hasta su borde de abajo. */
    private fun franjaEn(sup: View): Rect? {
        val pos = IntArray(2)
        sup.getLocationInWindow(pos)
        BordePagina.paginaIzq = pos[0].toFloat()
        BordePagina.paginaAncho = sup.width.toFloat()
        val d = sup.resources.displayMetrics.density
        val arriba = BordePagina.barraArriba
        // Sin barra medida (pantalla completa, teclado) se lee el borde de abajo de la página.
        val fondo = if (arriba > 0f) (arriba - pos[1]).toInt() else sup.height
        val top = (fondo - (36 * d).toInt()).coerceIn(0, sup.height - 2)
        val bottom = (fondo + (20 * d).toInt()).coerceIn(top + 2, sup.height)
        if (bottom - top < 2) return null
        return Rect(0, top, sup.width, bottom)
    }

    private fun promediar(b: Bitmap) {
        val w = b.width
        val h = b.height
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, 0, 0, w, h)
        val porColumna = w / BordePagina.Columnas
        val salida = List(BordePagina.Columnas) { c ->
            var r = 0L; var g = 0L; var bl = 0L; var n = 0
            for (y in 0 until h) for (x in c * porColumna until (c + 1) * porColumna) {
                val p = px[y * w + x]
                r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; bl += p and 0xFF; n++
            }
            if (n == 0) Color.Transparent else Color((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
        }
        BordePagina.poner(salida)
    }

    companion object {
        private const val Intervalo = 240L
        /** Con TextureView, entre lecturas mientras la página se desplaza. */
        private const val IntervaloDesplazando = 1_000L
        /** Sin moverse este rato, la página ya paró. */
        private const val Asentada = 160L

        /** La vista donde Gecko dibuja (una SurfaceView o TextureView dentro de GeckoView). */
        fun superficie(v: View): View? {
            if (v is SurfaceView || v is TextureView) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) superficie(v.getChildAt(i))?.let { return it }
            return null
        }
    }
}

/**
 * Tiñe una pieza de la barra con los colores de la página que tiene encima. Va después de
 * `glass(...)` (que ya recorta la forma): pinta sobre el relleno y bajo el contenido. Todo se lee
 * al dibujar, así una lectura nueva o su suavizado repintan la pieza sin recomponer la barra.
 */
@Composable
fun Modifier.brilloPagina(): Modifier {
    val k = LocalKaze.current
    val vista = LocalView.current
    val pos = remember { FloatArray(2) }
    val mezcla = if (k.isDark) 0.16f else 0.11f
    return this
        .onGloballyPositioned { c ->
            val b = c.boundsInWindow()
            pos[0] = b.left
            pos[1] = b.width
        }
        .drawBehind {
            val f = BordePagina.fuerza.floatValue
            if (f < 0.01f) return@drawBehind
            val izq = BordePagina.paginaIzq
            val total = BordePagina.paginaAncho.takeIf { it > 0f } ?: vista.width.toFloat().takeIf { it > 0f } ?: return@drawBehind
            // Cinco paradas del color que está justo encima de cada punto de esta pieza.
            val paradas = (0..4).map { j ->
                val x = (pos[0] + pos[1] * j / 4f - izq) / total * BordePagina.Columnas - 0.5f
                val i0 = x.toInt().coerceIn(0, BordePagina.Columnas - 1)
                val i1 = (i0 + 1).coerceAtMost(BordePagina.Columnas - 1)
                lerp(BordePagina.mostrados[i0].value, BordePagina.mostrados[i1].value, (x - i0).coerceIn(0f, 1f))
            }
            drawRect(Brush.horizontalGradient(paradas.map { it.copy(alpha = it.alpha * mezcla * f) }))
        }
}
