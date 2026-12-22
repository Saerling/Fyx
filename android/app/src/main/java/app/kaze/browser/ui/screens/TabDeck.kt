package app.kaze.browser.ui.screens

import app.kaze.browser.ui.arista.Marca
import app.kaze.browser.ui.arista.Resortes
import app.kaze.browser.ui.arista.ValorArrastre
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.kaze.browser.data.Tab
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Color
import Marca
import Resortes
import ValorArrastre
import app.kaze.browser.ui.arista.paso
import app.kaze.browser.ui.arista.resorte

/**
 * Mazo de pestañas, con la geometría del selector de apps del iPhone (de Fir y Tara, reescrito):
 * la tarjeta al frente queda un poco a la derecha del centro; las de después van encima y se alejan
 * rápido hacia la derecha; las de antes se esconden detrás, más pequeñas y en sombra. Toda la
 * posición sale de un solo número ([pos]) que el dedo escribe directamente.
 *
 * Arriba cierra, abajo o un toque abre. Todo se puede cancelar: mientras el dedo está puesto nada se
 * cierra ni se abre (vibra al pasar la marca); solo al soltar pasado el punto de no retorno. Al tocar
 * una tarjeta, el mazo se aparta a los lados mientras la página crece desde ella.
 */
@Composable
internal fun TabDeck(
    tabs: List<Tab>, selectedId: String?, onOpen: (Tab) -> Unit, onClose: (Tab) -> Unit, onMenu: (Tab) -> Unit,
    height: Dp,
) {
    if (tabs.isEmpty()) return
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val start = tabs.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 } ?: tabs.lastIndex
    // Índice (fraccionario) de la tarjeta al frente.
    val pos = remember { ValorArrastre(start.toFloat()) }
    // 0 → 1 al abrir una tarjeta: las demás se apartan.
    val apartar = remember { ValorArrastre(0f) }
    var abriendo by remember { mutableStateOf<String?>(null) }
    val frenteEntero by remember { derivedStateOf { pos.valor.roundToInt() } }
    LaunchedEffect(tabs.size) {
        if (pos.valor > tabs.lastIndex) pos.animarA(tabs.lastIndex.toFloat(), Resortes.elegir())
    }
    fun abrir(t: Tab) {
        abriendo = t.id
        scope.launch { apartar.animarA(1f, resorte(0.32f, 0.9f)) }
        onOpen(t)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val cardW = maxWidth * 0.72f
        val cardH = height * 0.86f
        val stepPx = with(LocalDensity.current) { (cardW * 0.62f).toPx() }
        val anchoPx = with(LocalDensity.current) { maxWidth.toPx() }
        Box(
            Modifier.fillMaxSize().pointerInput(tabs.size) {
                val tracker = VelocityTracker()
                var ultimo = pos.valor.roundToInt()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking(); ultimo = pos.valor.roundToInt() },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().x / stepPx
                        val target = (pos.valor - v * 0.25f).roundToInt().coerceIn(0, tabs.lastIndex)
                        scope.launch { pos.animarA(target.toFloat(), Resortes.elegir(), -v) }
                    },
                    onDragCancel = { scope.launch { pos.animarA(pos.valor.roundToInt().toFloat().coerceIn(0f, tabs.lastIndex.toFloat()), Resortes.elegir()) } },
                ) { change, dx ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    // Resiste al pasar de la primera o la última tarjeta (como goma).
                    val over = pos.valor < 0f || pos.valor > tabs.lastIndex
                    pos.fijar(pos.valor - dx / stepPx * (if (over) 0.35f else 1f))
                    // Un toque suave cada vez que una tarjeta pasa al frente.
                    val ahora = pos.valor.roundToInt().coerceIn(0, tabs.lastIndex)
                    if (ahora != ultimo) { ultimo = ahora; haptic.paso() }
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            tabs.forEachIndexed { i, tab ->
                // Visible solo cerca del frente: las lejanas no se dibujan (ahorra trabajo con muchas pestañas).
                // Se mira la tarjeta entera al frente (no la fracción): deslizar no recompone el mazo en cada fotograma.
                val relAprox = i - frenteEntero
                if (relAprox < -5 || relAprox > 3) return@forEachIndexed
                DeckCard(
                    tab = tab, rel = { i - pos.valor }, stepPx = stepPx, anchoPx = anchoPx, width = cardW, height = cardH,
                    apartar = { if (abriendo == tab.id) 0f else apartar.valor * (if (i - pos.valor < 0f) -1f else 1f) },
                    onOpen = { abrir(tab) }, onMenu = { onMenu(tab) },
                    onClose = { onClose(tab) },
                    modifier = Modifier.zIndex(i.toFloat()),
                )
            }
        }
    }
}

/** Dónde va una tarjeta según su distancia al frente ([rel]): x, escala y sombra. */
private fun geometria(rel: Float, stepPx: Float): Triple<Float, Float, Float> {
    // El frente, un poco a la derecha del centro (como el iPhone), para que asome la de detrás.
    val frente = stepPx * 0.10f
    return if (rel >= 0f) {
        // Las de después: encima y se van rápido (cada paso un poco más largo que el anterior).
        Triple(frente + rel * stepPx * (1f + 0.35f * rel), 1f, 0f)
    } else {
        // Las de antes: detrás, juntas, más pequeñas y en sombra (con un borde mínimo siempre a la vista).
        val d = -rel
        Triple(frente - stepPx * 0.30f * d / (1f + 0.25f * d), 1f - 0.05f * d.coerceAtMost(4f), (0.16f * d).coerceAtMost(0.42f))
    }
}

@Composable
private fun DeckCard(
    tab: Tab, rel: () -> Float, stepPx: Float, anchoPx: Float, width: Dp, height: Dp, apartar: () -> Float,
    onOpen: () -> Unit, onMenu: () -> Unit, onClose: () -> Unit, modifier: Modifier,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val dy = remember(tab.id) { ValorArrastre(0f) }
    val marca = remember(tab.id) { Marca() }
    var thumb by remember(tab.id) { mutableStateOf<Bitmap?>(app.thumbnails.cached(tab.id)) }
    val version = app.thumbnails.version.intValue
    LaunchedEffect(tab.id, version) { thumb = withContext(Dispatchers.IO) { app.thumbnails.load(tab.id) } }
    val density = LocalDensity.current
    val closeAt = with(density) { 160.dp.toPx() }
    val openAt = with(density) { 110.dp.toPx() }

    Column(
        modifier
            .graphicsLayer {
                val r = rel()
                val (x, scale, _) = geometria(r, stepPx)
                val lift = (-dy.valor / closeAt).coerceIn(0f, 1f)
                // Al abrir otra tarjeta, esta se va hacia su lado.
                translationX = x + apartar() * anchoPx * 0.9f
                translationY = dy.valor
                scaleX = scale * (1f - lift * 0.08f)
                scaleY = scale * (1f - lift * 0.08f)
                alpha = 1f - lift * 0.6f
            }
            .width(width)
            .pointerInput(tab.id) {
                val tracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { tracker.resetTracking(); marca.reiniciar() },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().y
                        when {
                            // Arriba con fuerza o pasada la marca: se va y se cierra (solo al soltar).
                            dy.valor < -closeAt || v < -2200f -> scope.launch {
                                // Si el dedo la vuelve a tomar en el aire, no se cierra.
                                if (dy.animarA(-closeAt * 3f, Resortes.lanzar(), v)) { onClose(); dy.fijar(0f) }
                            }
                            // Abajo: abre la pestaña (como tirar de la tarjeta en Fir).
                            dy.valor > openAt || v > 2200f -> scope.launch { onOpen(); dy.animarA(0f, Resortes.asentar()) }
                            // Si no, vuelve exactamente a su sitio: el gesto quedó cancelado.
                            else -> scope.launch { dy.animarA(0f, Resortes.asentar(), v) }
                        }
                    },
                    onDragCancel = { scope.launch { dy.animarA(0f, Resortes.asentar()) } },
                ) { change, d ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    // Hacia abajo resiste (abrir pide menos recorrido y no debe salirse del mazo).
                    val step = if (dy.valor + d > 0f) d * 0.45f else d
                    dy.fijar(dy.valor + step)
                    // Vibra al pasar la marca de cerrar o de abrir (y otra vez si el dedo vuelve).
                    marca.cruzo(dy.valor < -closeAt || dy.valor > openAt, haptic)
                }
            }
            .pointerInput(tab.id) { detectTapGestures(onTap = { onOpen() }, onLongPress = { onMenu() }) },
    ) {
        Text(
            tab.displayTitle, style = KazeType.footnote, color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp).graphicsLayer {
                val lift = (-dy.valor / closeAt).coerceIn(0f, 1f)
                alpha = (1f - abs(rel()).coerceAtMost(1f)) * (1f - lift * 2f).coerceAtLeast(0f)
            },
        )
        Box(
            Modifier.fillMaxWidth().height(height - 28.dp).zoomSource(tab.id)
                .shadow(14.dp, RoundedCornerShape(22.dp), clip = false)
                .clip(RoundedCornerShape(22.dp)).background(k.card),
        ) {
            thumb?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) }
            // Sombra de profundidad: las de detrás se ven más lejos.
            Box(Modifier.matchParentSize().graphicsLayer { alpha = geometria(rel(), stepPx).third }.background(Color.Black))
        }
    }
}
