/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * Al pulsar, el elemento se encoge un poco (0,97 por defecto) y vuelve al soltar.
 * Un toque muy corto también se ve: el encogido dura al menos 80 ms.
 */
@Composable
fun Modifier.pulsar(source: InteractionSource, escala: Float = 0.97f): Modifier {
    val pressed by source.collectIsPressedAsState()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) visible = true else { delay(80); visible = false }
    }
    val s by animateFloatAsState(
        if (visible) escala else 1f,
        if (visible) tween(140, easing = CurvaSalida) else spring(dampingRatio = 0.75f, stiffness = 700f),
        label = "pulsar",
    )
    return this.graphicsLayer { scaleX = s; scaleY = s }
}

/**
 * Esquinas continuas: la curva entra más suave que un arco (como los íconos de apps), sin el quiebre
 * donde termina la recta. [radio] es el radio equivalente al de una esquina redonda normal.
 */
class FormaContinua(private val radio: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = with(density) { radio.toPx() }
        // La esquina continua ocupa más recorrido que el arco equivalente.
        val e = (r * 1.45f).coerceAtMost(min(w, h) / 2f)
        if (e <= 0f) return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        // Los puntos de control quedan más cerca de la esquina que en un círculo (0,5523): curvatura continua.
        val a = e * 0.64f
        val p = Path().apply {
            moveTo(e, 0f)
            lineTo(w - e, 0f)
            cubicTo(w - e + a, 0f, w, e - a, w, e)
            lineTo(w, h - e)
            cubicTo(w, h - e + a, w - e + a, h, w - e, h)
            lineTo(e, h)
            cubicTo(e - a, h, 0f, h - e + a, 0f, h - e)
            lineTo(0f, e)
            cubicTo(0f, e - a, e - a, 0f, e, 0f)
            close()
        }
        return Outline.Generic(p)
    }

    override fun equals(other: Any?): Boolean = other is FormaContinua && other.radio == radio
    override fun hashCode(): Int = radio.hashCode()
}
