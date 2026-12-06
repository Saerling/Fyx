/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale

/*
 * Movimiento de Arista. Tres curvas para toda la app:
 *  - Salida (respuesta): botones, menús y avisos, 140–250 ms.
 *  - Hoja: hojas, vista rápida y la pestaña que crece desde su tarjeta, ~320 ms.
 *  - Desplazar: cambiar de espacio o de pestaña, ~300 ms.
 * Lo que se usa muchas veces al día (atajos de teclado) no se anima.
 */

/** Empieza rápido y frena suave: la interfaz responde al instante. */
val CurvaSalida = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Curva de hoja (la de los cajones de iOS): sube decidida y se asienta sin rebote. */
val CurvaHoja = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/** Para lo que se mueve en pantalla de un lado a otro (espacios, pestañas). */
val CurvaDesplazar = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

/** Velocidades que ofrece Ajustes → Personalización. */
val VelocidadesMovimiento = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f)

object Movimiento {
    /** Apagado: todo salta a su final (Ajustes → Personalización → Animaciones). */
    var enabled by mutableStateOf(true)

    /** Multiplicador sobre la velocidad de animación de Android (1 = la de Android). */
    var speed by mutableFloatStateOf(1f)

    private var escalaSistema by mutableFloatStateOf(1f)

    /** Sin movimiento: interruptor de Fyx apagado o "Quitar animaciones" de Android. */
    val reduced: Boolean get() = !enabled || escalaSistema == 0f

    /**
     * Se pasa al recompositor de la ventana: así cada animación de la app lee la velocidad elegida
     * en cada fotograma, sin tener que tocar cada una.
     */
    val durationScale: MotionDurationScale = object : MotionDurationScale {
        override val scaleFactor: Float
            get() = if (!enabled) 0f else escalaSistema / speed.coerceAtLeast(0.1f)
    }

    /** Lee la escala de animación de Android y la sigue mientras la app esté viva. */
    fun seguirSistema(context: Context): ContentObserver {
        val resolver = context.contentResolver
        fun leer() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        escalaSistema = leer()
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { escalaSistema = leer() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        return observer
    }
}

/** "1×", "0,75×": la velocidad como se lee en pantalla. */
fun velocidadTexto(speed: Float): String {
    val t = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').replace('.', ',')
    return "$t×"
}

/** Una capa que se abre encima (la vista de pestañas): aparece desde 0,96 con opacidad, nunca desde cero. */
fun entrarCapa(): EnterTransition =
    fadeIn(tween(200, easing = CurvaSalida)) + scaleIn(spring(dampingRatio = 0.86f, stiffness = 380f), initialScale = 0.96f)

/** Al cerrarse se va más rápido de lo que llegó. */
fun salirCapa(): ExitTransition =
    fadeOut(tween(150, easing = CurvaSalida)) + scaleOut(tween(200, easing = CurvaSalida), targetScale = 0.97f)
