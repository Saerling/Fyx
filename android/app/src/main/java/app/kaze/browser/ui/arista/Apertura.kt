/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.lerp

/** Duración total de la apertura de Arista, en ms. */
const val AperturaAristaMs = 2250

private fun tramo(ms: Float, desde: Float, hasta: Float) = ((ms - desde) / (hasta - desde)).coerceIn(0f, 1f)

/**
 * La apertura de Arista: sobre el fondo de la app se traza el cubo de Fyx (el hexágono, luego las
 * aristas, luego el punto), y el cubo vuela hasta su lugar en la barra mientras el fondo se aparta y la
 * app queda a la vista debajo. Tocar la salta.
 *
 * [destino]: centro del cubo de la barra en px desde la esquina de abajo a la izquierda (x, desde abajo),
 * o null si la barra no tiene el cubo ahí (otro diseño de barra): entonces el cubo se encoge en su sitio.
 * [fijo]: para capturas de prueba, un fotograma quieto (0..1).
 */
@Composable
fun AperturaArista(
    fondo: Color,
    tinta: Color,
    destino: Offset?,
    modifier: Modifier = Modifier,
    fijo: Float? = null,
    alTerminar: () -> Unit,
) {
    val t = remember { Animatable(fijo ?: 0f) }
    val fin by rememberUpdatedState(alTerminar)
    val d = LocalDensity.current
    var salto by remember { mutableStateOf(false) }
    LaunchedEffect(salto) {
        if (fijo != null) return@LaunchedEffect
        // Tocar: directo a cuando el cubo ya vuela y el fondo empieza a apartarse.
        if (salto && t.value < 0.8f) t.snapTo(0.8f)
        t.animateTo(1f, tween(((1f - t.value) * AperturaAristaMs).toInt(), easing = LinearEasing))
        fin()
    }
    Canvas(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { salto = true } }) {
        val ms = t.value * AperturaAristaMs
        // El fondo se aparta al final: la app de debajo ya está en su sitio.
        val velo = 1f - CurvaSalida.transform(tramo(ms, 1900f, 2250f))
        drawRect(fondo.copy(alpha = fondo.alpha * velo))

        val aristas = CurvaDesplazar.transform(tramo(ms, 150f, 1050f))
        val radios = CurvaSalida.transform(tramo(ms, 750f, 1270f))
        val punto = CurvaSalida.transform(tramo(ms, 1150f, 1470f))
        val vuelo = CurvaHoja.transform(tramo(ms, 1450f, 2070f))
        // El punto se va mientras vuela (el cubo de la barra no lo lleva) y el cubo se funde al llegar.
        val alfa = 1f - tramo(ms, 1850f, 2070f)
        if (alfa <= 0.01f) return@Canvas

        val lado = 120f * d.density
        val centro = Offset(size.width / 2f, size.height / 2f)
        val meta = destino?.let { Offset(it.x, size.height - it.y) } ?: centro
        val escalaFinal = if (destino != null) 22f / 120f else 0.6f
        val c = Offset(lerp(centro.x, meta.x, vuelo), lerp(centro.y, meta.y, vuelo))
        val s = lerp(1f, escalaFinal, vuelo)
        withTransform({
            translate(c.x - lado / 2f, c.y - lado / 2f)
            scale(s, s, Offset(lado / 2f, lado / 2f))
        }) {
            // Caja de 120 dp: dibujarCubo lleva el cubo de 24 unidades a ese tamaño.
            dibujarCubo(tinta.copy(alpha = tinta.alpha * alfa), 1.8f * lado / 24f, aristas, radios, punto * (1f - vuelo), caja = Size(lado, lado))
        }
    }
}
