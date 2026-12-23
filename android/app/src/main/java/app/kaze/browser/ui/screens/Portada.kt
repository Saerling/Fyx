/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.screens

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.kaze.browser.R
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.Serif
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Una pieza del zorro en unidades del signo; [e] es la separación del centro (cortado) o su cierre. */
private fun pieza(lado: Float, e: Float) = listOf(
    Offset(e * lado, -0.2f), Offset(0.34f * lado, -0.36f), Offset(0.9f * lado, -0.96f),
    Offset(0.9f * lado, 0.14f), Offset(e * lado, 0.98f),
)

/**
 * El signo de Fyx: cortado en dos piezas cuando descansa; con [cierre] en 1 se junta y con [ojos] mira.
 * Los ojos son huecos: se ve la luz de detrás.
 */
@Composable
private fun Signo(cierre: () -> Float, ojos: () -> Float, modifier: Modifier) {
    Canvas(modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        val r = size.width / 1.85f
        val c = Offset(size.width / 2f, size.height / 2f - 0.01f * r)
        val e = 0.085f - 0.095f * cierre().coerceIn(0f, 1f)
        for (lado in listOf(-1f, 1f)) {
            val camino = Path()
            pieza(lado, e).forEachIndexed { i, p ->
                val q = c + p * r
                if (i == 0) camino.moveTo(q.x, q.y) else camino.lineTo(q.x, q.y)
            }
            camino.close()
            drawPath(camino, Color.White)
            drawPath(camino, Color.White, style = Stroke(width = 0.05f * r, join = StrokeJoin.Round))
        }
        val a = ojos().coerceIn(0f, 1.2f)
        if (a > 0.03f) {
            val ancho = 0.13f * r
            val alto = 0.34f * r * a
            for (lado in listOf(-1f, 1f)) drawRoundRect(
                Color.Black, topLeft = Offset(c.x + lado * 0.33f * r - ancho / 2f, c.y + 0.06f * r - alto / 2f),
                size = Size(ancho, alto), cornerRadius = CornerRadius(ancho / 2f), blendMode = BlendMode.Clear,
            )
        }
    }
}

/**
 * La portada: al abrir Fyx, la luz con grano, el signo al centro y un dato con su frase. Justo debajo está
 * la página de inicio de siempre: deslizar hacia arriba o tocar abajo la descubre. Nada queda en bucle.
 */
@Composable
fun Portada(abiertas: Int, bloqueados: Int, animar: Boolean, onCerrar: () -> Unit, modifier: Modifier = Modifier) {
    val cierre = remember { Animatable(0f) }
    val ojos = remember { Animatable(0f) }
    val salida = remember { Animatable(0f) }
    var saludo by remember { mutableStateOf(false) }
    var toques by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    // Iconos de la barra de estado claros sobre la luz oscura; al salir, los del tema.
    val view = LocalView.current
    val oscuro = LocalKaze.current.isDark
    DisposableEffect(Unit) {
        val ventana = (view.context as? Activity)?.window
        val barras = ventana?.let { WindowCompat.getInsetsController(it, view) }
        barras?.isAppearanceLightStatusBars = false
        onDispose { barras?.isAppearanceLightStatusBars = !oscuro }
    }

    // Una vez al abrir (y cada vez que se toca): se cierra, abre los ojos y vuelve a descansar.
    LaunchedEffect(toques) {
        if (!animar) return@LaunchedEffect
        if (toques == 0) delay(600)
        cierre.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 300f))
        ojos.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        delay(1600)
        ojos.animateTo(0f, tween(120))
        cierre.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 250f))
    }
    LaunchedEffect(toques) {
        if (toques == 0) return@LaunchedEffect
        saludo = true
        delay(3000)
        saludo = false
    }

    fun descubrir() {
        scope.launch {
            salida.animateTo(1f, tween(if (animar) 280 else 0))
            onCerrar()
        }
    }

    BoxWithConstraints(
        modifier.fillMaxSize()
            .graphicsLayer { translationY = -salida.value * size.height; alpha = 1f - salida.value * 0.5f }
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total < -60) descubrir() }) { c, dy ->
                    c.consume(); total += dy
                }
            }
            .pointerInput(Unit) { detectTapGestures { if (it.y > size.height * 0.7f) descubrir() } }
            .semantics {
                contentDescription = "Portada de Fyx. Desliza hacia arriba para ver la página de inicio"
                onClick("Ver la página de inicio") { descubrir(); true }
            },
    ) {
        Image(painterResource(R.drawable.luz_portada), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // Medidas de la portada: signo del 48 % del ancho centrado al 32 % del alto; cifra al 57 % y frase al 65 %.
        val ancho = min(maxWidth * 0.48f, 240.dp)
        val alto = ancho * (1.99f / 1.85f)
        Signo(
            { cierre.value }, { ojos.value },
            Modifier.offset(x = (maxWidth - ancho) / 2, y = maxHeight * 0.32f - alto / 2)
                .size(ancho, alto)
                .pointerInput(Unit) { detectTapGestures { toques++ } },
        )
        Text(
            abiertas.toString(), style = TextStyle(fontFamily = Serif, fontSize = 96.sp, lineHeight = 96.sp), color = Color.White,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().offset(y = maxHeight * 0.57f - 60.dp),
        )
        Text(
            when {
                saludo -> "$bloqueados rastreadores bloqueados"
                abiertas == 1 -> "pestaña abierta"
                else -> "pestañas abiertas"
            },
            style = TextStyle(fontFamily = Serif, fontSize = 22.sp), color = Color.White, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().offset(y = maxHeight * 0.65f).padding(horizontal = 24.dp),
        )
    }
}
