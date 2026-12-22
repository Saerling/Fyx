/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/*
 * Vibraciones con significado. Pasan por la vista (no por el vibrador), así que respetan el ajuste
 * "Respuesta táctil" del teléfono y su intensidad, y llegan en el mismo fotograma que el gesto.
 *  - umbral: el gesto acaba de pasar el punto de no retorno (soltar ahora cierra, cambia de vista…).
 *    Si el dedo vuelve atrás y lo cruza otra vez, vuelve a sonar: se siente dónde está la marca.
 *  - paso: algo pasa por delante al arrastrar (cada tarjeta del mazo).
 *  - eleccion: se eligió una opción (un espacio, un modo).
 */

fun HapticFeedback.umbral() = performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
fun HapticFeedback.paso() = performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
fun HapticFeedback.eleccion() = performHapticFeedback(HapticFeedbackType.SegmentTick)

/** Recuerda de qué lado de una marca está el gesto y vibra solo al cruzarla (en cualquier sentido). */
class Marca {
    private var pasada = false

    /** [dentro]: el gesto ya pasó la marca. Devuelve true justo al cruzarla. */
    fun cruzo(dentro: Boolean, tacto: HapticFeedback): Boolean {
        if (dentro == pasada) return false
        pasada = dentro
        tacto.umbral()
        return true
    }

    fun reiniciar() { pasada = false }
}
