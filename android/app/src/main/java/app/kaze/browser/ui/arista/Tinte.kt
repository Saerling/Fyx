/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/**
 * El color de la página que se está viendo (theme-color o su cabecera), ya filtrado por el ajuste
 * "Color de la página". Lo pone MainActivity; el vidrio de la barra lo mezcla un poco con el suyo.
 */
object TintePagina {
    var color by mutableStateOf<Color?>(null)
}

/**
 * Brillo de carga: mientras la página carga, una franja de luz recorre la barra de lado a lado
 * (como el destello del vidrio de iOS). Solo anima mientras [cargando]: quieta no gasta nada.
 */
@Composable
fun Modifier.brilloDeCarga(cargando: Boolean, oscuro: Boolean): Modifier {
    if (!cargando || Movimiento.reduced) return this
    val paso by rememberInfiniteTransition(label = "brillo").animateFloat(
        initialValue = -0.4f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "brilloPaso",
    )
    val luz = Color.White.copy(alpha = if (oscuro) 0.16f else 0.55f)
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val x = size.width * paso
            val ancho = size.width * 0.35f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, luz, Color.Transparent),
                    start = Offset(x - ancho, 0f), end = Offset(x + ancho, size.height),
                ),
                blendMode = BlendMode.SrcAtop,
            )
        }
}
