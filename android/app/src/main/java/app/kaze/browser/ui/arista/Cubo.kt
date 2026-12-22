/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

/*
 * El cubo de Fyx (cubo de Metatrón simplificado): un hexágono y tres aristas desde el centro.
 * Se dibuja en una caja de 24 × 24 unidades, como el ícono de la app.
 */

private val Hexagono = listOf(
    Offset(12f, 3f), Offset(19.794f, 7.5f), Offset(19.794f, 16.5f),
    Offset(12f, 21f), Offset(4.206f, 16.5f), Offset(4.206f, 7.5f),
)
private val Centro = Offset(12f, 12f)
private val Radios = listOf(Offset(12f, 3f), Offset(19.794f, 16.5f), Offset(4.206f, 16.5f))

/**
 * Dibuja el cubo. [aristas] (0–1) traza el hexágono desde arriba en el sentido del reloj; [radios]
 * (0–1) traza las tres aristas interiores desde el centro; [punto] (0–1) hace crecer el punto central.
 * [fondo]: el hexágono completo, tenue, debajo de lo trazado (para la carga de una página).
 */
@Composable
fun CuboFyx(
    color: Color,
    modifier: Modifier = Modifier,
    grosor: Dp = 1.8.dp,
    aristas: Float = 1f,
    radios: Float = 1f,
    punto: Float = 0f,
    fondo: Float = 0f,
    /** Si se da, se lee al dibujar en vez de [aristas]: la carga anima el cubo sin recomponer a quien lo usa. */
    aristasDe: (() -> Float)? = null,
) {
    Canvas(modifier) { dibujarCubo(color, grosor.toPx() * size.minDimension / 24.dp.toPx(), aristasDe?.invoke() ?: aristas, radios, punto, fondo) }
}

/**
 * Lo mismo que [CuboFyx] para usar dentro de otro Canvas (sin Canvas propio). [trazo] va en px de la caja final;
 * [caja] es el tamaño de la caja donde va el cubo, desde el origen actual (por defecto, todo el lienzo).
 */
fun DrawScope.dibujarCubo(color: Color, trazo: Float, aristas: Float, radios: Float, punto: Float, fondo: Float = 0f, caja: Size = size) {
    val k = caja.minDimension / 24f
    val dx = (caja.width - 24f * k) / 2f
    val dy = (caja.height - 24f * k) / 2f
    fun p(o: Offset) = Offset(dx + o.x * k, dy + o.y * k)

    if (fondo > 0f) {
        for (i in 0 until 6) drawLine(color.copy(alpha = color.alpha * fondo), p(Hexagono[i]), p(Hexagono[(i + 1) % 6]), trazo, StrokeCap.Round)
    }
    val a = aristas.coerceIn(0f, 1f) * 6f
    val llenas = floor(a).toInt()
    for (i in 0 until llenas.coerceAtMost(6)) {
        drawLine(color, p(Hexagono[i]), p(Hexagono[(i + 1) % 6]), trazo, StrokeCap.Round)
    }
    if (llenas < 6) {
        val t = a - llenas
        if (t > 0f) {
            val desde = Hexagono[llenas]
            val hasta = Hexagono[(llenas + 1) % 6]
            drawLine(color, p(desde), p(desde + (hasta - desde) * t), trazo, StrokeCap.Round)
        }
    }
    val r = radios.coerceIn(0f, 1f)
    if (r > 0f) Radios.forEach { fin -> drawLine(color, p(Centro), p(Centro + (fin - Centro) * r), trazo, StrokeCap.Round) }
    val q = punto.coerceIn(0f, 1f)
    if (q > 0f) drawCircle(color, radius = 1.3f * k * q, center = p(Centro))
}
