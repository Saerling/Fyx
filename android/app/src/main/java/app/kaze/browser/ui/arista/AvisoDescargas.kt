/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kaze.browser.engine.DownloadItem
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.SystemRed
import app.kaze.browser.ui.theme.SystemRedDark
import app.kaze.browser.ui.theme.glass
import kotlinx.coroutines.delay

/*
 * El aviso de descargas: una píldora de vidrio mate sobre la barra, que entra y sale por el mismo lado.
 *  - empieza una: muestra el nombre y un anillo con el avance;
 *  - a los 6 s se esconde para no estorbar;
 *  - al terminar vuelve con «Descargado» (o el error) un momento.
 * Tocarla abre Descargas.
 */

private enum class EstadoAviso { BAJANDO, LISTO, FALLO }

@Composable
fun AvisoDescargas(items: List<DownloadItem>, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val k = LocalKaze.current
    val haptic = LocalHapticFeedback.current
    val activas = items.filter { it.state == DownloadItem.State.RUNNING }
    val primera = activas.firstOrNull()
    // Visible va aparte del estado: al salir conserva lo que decía mientras se desvanece.
    var visible by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf(EstadoAviso.BAJANDO) }
    var ultima by remember { mutableStateOf<DownloadItem?>(null) }

    LaunchedEffect(primera?.id) {
        if (primera != null) {
            ultima = primera
            estado = EstadoAviso.BAJANDO
            visible = true
            delay(6000)
            visible = false
        } else {
            val fin = ultima ?: return@LaunchedEffect
            val ok = fin.state == DownloadItem.State.DONE
            estado = if (ok) EstadoAviso.LISTO else EstadoAviso.FALLO
            visible = true
            haptic.performHapticFeedback(if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
            delay(2600)
            visible = false
        }
    }

    // Progreso de todas las descargas juntas; -1 si no se sabe el tamaño.
    val total = activas.sumOf { it.total.coerceAtLeast(0) }
    val hecho = activas.sumOf { it.done }
    val fraccion = if (total > 0 && activas.all { it.total > 0 }) (hecho.toFloat() / total).coerceIn(0f, 1f) else -1f
    val avance by animateFloatAsState(fraccion.coerceAtLeast(0f), spring(0.9f, 300f), label = "avisoAvance")

    AnimatedVisibility(
        visible,
        modifier = modifier,
        enter = fadeIn(tween(160)) + slideInVertically(spring(0.75f, 420f)) { it },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(220, easing = CurvaSalida)) { it },
    ) {
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 340.dp)
                .glass(RoundedCornerShape(50), 14f, opacidadMin = 0.94f)
                .clickable(remember { MutableInteractionSource() }, null, onClick = onTap)
                .semantics { contentDescription = "Descargas" }
                .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 380f))
                .height(44.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (estado) {
                EstadoAviso.LISTO -> Icon(Icons.Outlined.CheckCircle, null, tint = k.accent, modifier = Modifier.size(18.dp))
                EstadoAviso.FALLO -> Icon(Icons.Outlined.ErrorOutline, null, tint = if (k.isDark) SystemRedDark else SystemRed, modifier = Modifier.size(18.dp))
                else -> Anillo(if (fraccion < 0f) 0.25f else avance, k.accent, k.ink.copy(alpha = 0.18f))
            }
            val nombre = (ultima ?: primera)?.name.orEmpty()
            val texto = when (estado) {
                EstadoAviso.LISTO -> "Descargado · Abrir"
                EstadoAviso.FALLO -> "No se pudo descargar"
                else -> if (activas.size > 1) "${activas.size} descargas" else nombre
            }
            Text(
                texto, style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
            )
            if (estado == EstadoAviso.BAJANDO && fraccion >= 0f) {
                Text("${(fraccion * 100).toInt()} %", style = KazeType.footnote, color = k.ink55)
            }
        }
    }
}

/** Anillo de progreso de 16 dp. */
@Composable
private fun Anillo(f: Float, color: Color, fondo: Color) {
    Canvas(Modifier.size(16.dp)) {
        val grosor = 2.6.dp.toPx()
        val r = (size.minDimension - grosor) / 2f
        val esquina = Offset(center.x - r, center.y - r)
        val area = Size(r * 2, r * 2)
        drawArc(fondo, 0f, 360f, false, esquina, area, style = Stroke(grosor))
        drawArc(color, -90f, 360f * f, false, esquina, area, style = Stroke(grosor, cap = StrokeCap.Round))
    }
}
