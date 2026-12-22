/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * El realce de una fila de menú al tocarla (como los menús Expressive de Material 3 que usa Tara):
 * aparece una placa dentro de la fila y sus esquinas se redondean mientras el dedo está encima,
 * de casi rectas a casi píldora, con un resorte; al soltar o al pasar el dedo a otra fila se
 * deshace igual. La fila se hunde un poco. Reemplaza la onda de Android en menús y listas.
 */
@Composable
fun Modifier.realceMorfo(
    fuente: InteractionSource,
    color: Color,
    margen: Dp = 6.dp,
    radioReposo: Dp = 10.dp,
    radioPulsado: Dp = 16.dp,
): Modifier {
    val pulsado by fuente.collectIsPressedAsState()
    val radio by animateDpAsState(if (pulsado) radioPulsado else radioReposo, resorte(0.28f, 0.72f), label = "realceRadio")
    val velo by animateFloatAsState(if (pulsado) 1f else 0f, resorte(if (pulsado) 0.16f else 0.32f, 1f), label = "realceVelo")
    return this
        .graphicsLayer {
            val s = 1f - 0.015f * velo
            scaleX = s
            scaleY = s
        }
        .drawBehind {
            if (velo < 0.01f) return@drawBehind
            val m = margen.toPx()
            val v = 2.dp.toPx()
            drawRoundRect(
                color.copy(alpha = color.alpha * velo),
                topLeft = Offset(m, v),
                size = Size(size.width - 2 * m, size.height - 2 * v),
                cornerRadius = CornerRadius(radio.toPx()),
            )
        }
}
