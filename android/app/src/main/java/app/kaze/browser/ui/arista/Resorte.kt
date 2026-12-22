/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.PI

/*
 * Resortes con las dos palabras de iOS: cuánto tarda en responder (segundos) y cuánto frena
 * (1 = sin rebote). Compose pide rigidez, así que se convierte: rigidez = (2π / respuesta)².
 * Todo lo que el dedo toca o suelta en Fyx se mueve así: si el dedo vuelve a mitad de camino,
 * el resorte cambia de rumbo con la velocidad que llevaba, sin saltos ni duraciones fijas.
 */

fun rigidezDe(respuesta: Float): Float = ((2.0 * PI / respuesta.coerceAtLeast(0.05f)) * (2.0 * PI / respuesta.coerceAtLeast(0.05f))).toFloat()

fun <T> resorte(respuesta: Float, frenado: Float = 0.86f, umbral: T? = null): SpringSpec<T> =
    spring(dampingRatio = frenado, stiffness = rigidezDe(respuesta), visibilityThreshold = umbral)

/** Los resortes de Fyx, para que todo responda igual. */
object Resortes {
    /** Pulsar, botones y menús pequeños: rápido y firme. */
    fun <T> toque(): SpringSpec<T> = resorte(0.25f, 0.78f)
    /** Seleccionar algo (un espacio, una pestaña del mazo). */
    fun <T> elegir(): SpringSpec<T> = resorte(0.30f, 0.86f)
    /** Hojas y tarjetas que vuelven a su sitio. */
    fun <T> asentar(): SpringSpec<T> = resorte(0.35f, 0.82f)
    /** Algo que se va de la pantalla (una tarjeta lanzada): para a 1 px, no espera a quedar quieto del todo. */
    fun lanzar(): SpringSpec<Float> = resorte(0.24f, 1f, umbral = 1f)
}

/**
 * Un número que mueve el dedo directamente.
 *
 * El arrastre lo escribe en el mismo evento que trajo el movimiento ([fijar]): el siguiente
 * fotograma ya se dibuja donde está el dedo, sin pasar por una corrutina (con `Animatable`, cada
 * `snapTo` había que lanzarlo y dos lanzamientos podían llegar en desorden: la tarjeta daba un
 * saltito hacia atrás en un fotograma cargado).
 *
 * Al soltar, [animarA] lo lleva con un resorte; si el dedo vuelve a bajar, [fijar] se lo quita a
 * la animación en curso (que deja de escribir sola, sin tener que cancelarla).
 *
 * Leer [valor] en un `graphicsLayer` o al dibujar: el arrastre repinta sin recomponer.
 */
@Stable
class ValorArrastre(inicial: Float = 0f) {
    private val estado = mutableFloatStateOf(inicial)
    private var turno = 0

    val valor: Float get() = estado.floatValue

    /** La posición del dedo, aplicada ya. Le quita el valor a cualquier animación en marcha. */
    fun fijar(v: Float) {
        turno++
        estado.floatValue = v
    }

    /**
     * Lleva el valor a [destino] desde donde está, con la velocidad que traía el dedo. Devuelve false
     * si el dedo lo tomó a mitad de camino: lo que iba después (cerrar la pestaña…) no debe pasar.
     */
    suspend fun animarA(destino: Float, spec: AnimationSpec<Float> = Resortes.asentar(), velocidad: Float = 0f): Boolean {
        val mio = ++turno
        if (Movimiento.reduced) { estado.floatValue = destino; return true }
        animate(estado.floatValue, destino, velocidad, spec) { v, _ ->
            if (mio == turno) estado.floatValue = v
        }
        return mio == turno
    }
}
