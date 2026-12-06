/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * Tirar hacia abajo para recargar (como Chrome y Safari): con la página arriba del todo, arrastrar hacia
 * abajo saca un círculo de vidrio que gira con el dedo; pasado el umbral vibra una vez y, al soltar, recarga.
 * Solo observa los toques (no los consume): la página sigue recibiéndolos como siempre.
 */

/** Cuánto se ha tirado, en píxeles; vuelve a 0 con un resorte al soltar. */
class EstadoTirar {
    val distancia = Animatable(0f)
}

/** Umbral para recargar. */
private val Umbral = 88.dp

@Composable
fun Modifier.tirarParaRecargar(
    estado: EstadoTirar,
    activo: () -> Boolean,
    puede: () -> Boolean,
    onRecargar: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val activoAhora by rememberUpdatedState(activo)
    val puedeAhora by rememberUpdatedState(puede)
    val recargar by rememberUpdatedState(onRecargar)
    return pointerInput(estado) {
        val slop = viewConfiguration.touchSlop
        val umbral = Umbral.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!activoAhora()) return@awaitEachGesture
            var tirando = false
            var listo = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                // Dos dedos (zoom): no es un tirón.
                if (ev.changes.size > 1) { listo = false; break }
                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (!c.pressed) break
                val dy = c.position.y - down.position.y
                val dx = c.position.x - down.position.x
                if (!tirando) {
                    if (abs(dx) > slop && abs(dx) > abs(dy)) break
                    if (dy < -slop) break
                    if (dy > slop) { if (puedeAhora()) tirando = true else break }
                }
                if (tirando) {
                    // Con resistencia: el círculo baja a la mitad de lo que baja el dedo.
                    val d = ((dy - slop) * 0.5f).coerceIn(0f, umbral * 1.5f)
                    scope.launch { estado.distancia.snapTo(d) }
                    val ahora = d >= umbral
                    if (ahora && !listo) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    listo = ahora
                }
            }
            if (tirando && listo) recargar()
            if (tirando) scope.launch { estado.distancia.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 380f)) }
        }
    }
}

/** El círculo de vidrio que baja con el dedo; invisible mientras no se tira. */
@Composable
fun IndicadorTirar(estado: EstadoTirar, modifier: Modifier = Modifier) {
    val k = LocalKaze.current
    val umbralPx = with(androidx.compose.ui.platform.LocalDensity.current) { Umbral.toPx() }
    Box(
        modifier
            .graphicsLayer {
                val d = estado.distancia.value
                val p = (d / umbralPx).coerceIn(0f, 1f)
                translationY = d - 44.dp.toPx()
                alpha = p
                val s = 0.6f + 0.4f * p + if (d >= umbralPx) 0.08f else 0f
                scaleX = s
                scaleY = s
            }
            .size(40.dp)
            .glass(androidx.compose.foundation.shape.CircleShape, 10f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.Refresh, null, tint = k.ink,
            modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = (estado.distancia.value / umbralPx).coerceIn(0f, 1.5f) * 270f },
        )
    }
}
