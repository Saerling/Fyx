/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.sp
import app.kaze.browser.engine.DownloadItem
import kotlinx.coroutines.delay

/*
 * La isla de Fyx (como la Dynamic Island de iPhone o la Super Island de HyperOS): una píldora negra
 * arriba que se transforma con lo que pasa. Hoy muestra las descargas:
 *  - empieza una: se abre grande con el nombre y la barra de progreso;
 *  - a los 2 s se recoge en una píldora con un anillo y el porcentaje;
 *  - al terminar muestra ✓ (o el error) un momento y se esconde.
 * Tocarla abre Descargas. Se mueve con resortes: cada cambio de tamaño se puede interrumpir.
 */

private enum class EstadoIsla { OCULTA, GRANDE, COMPACTA, LISTA, FALLO }

private val Tinta = Color(0xFF0B0B0D)
private val Verde = Color(0xFF34C759)
private val Rojo = Color(0xFFFF6961)

@Composable
fun IslaDescargas(items: List<DownloadItem>, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val activas = items.filter { it.state == DownloadItem.State.RUNNING }
    val primera = activas.firstOrNull()
    var estado by remember { mutableStateOf(EstadoIsla.OCULTA) }
    var ultima by remember { mutableStateOf<DownloadItem?>(null) }

    LaunchedEffect(primera?.id) {
        if (primera != null) {
            ultima = primera
            estado = EstadoIsla.GRANDE
            delay(2200)
            estado = EstadoIsla.COMPACTA
            // Recogida no estorba: a los 6 s se esconde y vuelve al terminar (✓ o error).
            delay(6000)
            estado = EstadoIsla.OCULTA
        } else {
            val fin = ultima ?: return@LaunchedEffect
            val ok = fin.state == DownloadItem.State.DONE
            estado = if (ok) EstadoIsla.LISTA else EstadoIsla.FALLO
            haptic.performHapticFeedback(if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
            delay(1900)
            estado = EstadoIsla.OCULTA
            ultima = null
        }
    }

    // Progreso de todas las descargas juntas; -1 si no se sabe el tamaño.
    val total = activas.sumOf { it.total.coerceAtLeast(0) }
    val hecho = activas.sumOf { it.done }
    val fraccion = if (total > 0 && activas.all { it.total > 0 }) (hecho.toFloat() / total).coerceIn(0f, 1f) else -1f
    val avance by animateFloatAsState(fraccion.coerceAtLeast(0f), spring(0.9f, 300f), label = "islaAvance")
    val resorte = spring<androidx.compose.ui.unit.IntSize>(dampingRatio = 0.72f, stiffness = 380f)

    AnimatedVisibility(
        estado != EstadoIsla.OCULTA,
        modifier = modifier,
        enter = fadeIn(tween(160)) + scaleIn(spring(0.6f, 420f), initialScale = 0.4f),
        exit = fadeOut(tween(180)) + scaleOut(tween(220, easing = CurvaSalida), targetScale = 0.5f),
    ) {
        val grande = estado == EstadoIsla.GRANDE
        Box(
            Modifier
                .animateContentSize(resorte)
                .clip(RoundedCornerShape(if (grande) 30.dp else 18.dp))
                .background(Tinta)
                .clickable(remember { MutableInteractionSource() }, null, onClick = onTap)
                .semantics { contentDescription = "Descargas" },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                estado,
                transitionSpec = {
                    (fadeIn(tween(200, delayMillis = 90)) + scaleIn(tween(260, easing = CurvaSalida), initialScale = 0.85f)) togetherWith
                        fadeOut(tween(90))
                },
                label = "islaContenido",
            ) { e ->
                when (e) {
                    EstadoIsla.GRANDE -> Row(
                        Modifier.widthIn(min = 260.dp, max = 340.dp).height(60.dp).padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, null, tint = Color(0xFFFFB86B), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                (ultima ?: primera)?.name.orEmpty(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(7.dp))
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.18f))) {
                                Box(Modifier.fillMaxWidth(if (fraccion < 0f) 0.15f else avance).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Verde))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(porcentaje(fraccion), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                    EstadoIsla.COMPACTA -> Row(
                        Modifier.height(32.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Anillo(if (fraccion < 0f) 0.25f else avance)
                        Text(
                            if (activas.size > 1) "${activas.size} · ${porcentaje(fraccion)}" else porcentaje(fraccion),
                            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        )
                    }
                    EstadoIsla.LISTA, EstadoIsla.FALLO -> Row(
                        Modifier.height(34.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        val ok = e == EstadoIsla.LISTA
                        Icon(if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null, tint = if (ok) Verde else Rojo, modifier = Modifier.size(18.dp))
                        Text(if (ok) "Descargado" else "No se pudo descargar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    EstadoIsla.OCULTA -> Box(Modifier.size(1.dp))
                }
            }
        }
    }
}

private fun porcentaje(f: Float): String = if (f < 0f) "…" else "${(f * 100).toInt()} %"

/** Anillo de progreso de 16 dp, como el de la isla de iPhone. */
@Composable
private fun Anillo(f: Float) {
    Canvas(Modifier.size(16.dp)) {
        val grosor = 2.6.dp.toPx()
        val r = (size.minDimension - grosor) / 2f
        val esquina = Offset(center.x - r, center.y - r)
        val area = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, esquina, area, style = Stroke(grosor))
        drawArc(Verde, -90f, 360f * f, false, esquina, area, style = Stroke(grosor, cap = StrokeCap.Round))
    }
}
