/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.delay

/** Un aviso: texto, acción opcional (como "Deshacer") y cuánto dura en pantalla. */
data class Aviso(
    val id: Long,
    val texto: String,
    val accion: String? = null,
    val alAccion: (() -> Unit)? = null,
    val duracionMs: Long = 2200L,
)

/**
 * Píldora de aviso encima de la barra. Entra y sale por el mismo lado (abajo), así deslizarla hacia
 * abajo para quitarla se siente natural. Un aviso nuevo reemplaza al que se ve.
 * [onDismiss] llega cuando se acaba su tiempo, se desliza hacia abajo o se toca su acción.
 */
@Composable
fun BoxScope.AvisoHost(aviso: Aviso?, onDismiss: (Long) -> Unit, acento: Color, modifier: Modifier = Modifier) {
    val k = LocalKaze.current
    val quitar by rememberUpdatedState(onDismiss)
    // El último aviso sigue dibujándose mientras sale.
    var ultimo by remember { mutableStateOf(aviso) }
    if (aviso != null) ultimo = aviso
    LaunchedEffect(aviso?.id) {
        val a = aviso ?: return@LaunchedEffect
        delay(a.duracionMs)
        quitar(a.id)
    }
    AnimatedVisibility(
        visible = aviso != null,
        modifier = modifier.align(Alignment.BottomCenter),
        enter = fadeIn(tween(200, easing = CurvaSalida)) +
            slideInVertically(tween(260, easing = CurvaSalida)) { it / 2 } +
            scaleIn(tween(260, easing = CurvaSalida), initialScale = 0.95f, transformOrigin = TransformOrigin(0.5f, 1f)),
        exit = fadeOut(tween(140)) + slideOutVertically(tween(180, easing = CurvaSalida)) { it / 2 } +
            scaleOut(tween(180), targetScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 1f)),
    ) {
        val a = ultimo ?: return@AnimatedVisibility
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 460.dp)
                .heightIn(min = 48.dp)
                // Sólida y en contraste: el vidrio no puede desenfocar la página (Gecko pinta en otra superficie)
                // y sobre una web blanca el aviso quedaba como texto suelto encima del contenido.
                .shadow(10.dp, RoundedCornerShape(50), clip = false)
                .clip(RoundedCornerShape(50))
                .background(k.ink.copy(alpha = 0.94f))
                .pointerInput(a.id) {
                    var total = 0f
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total > 24f) quitar(a.id) },
                    ) { c, dy -> c.consume(); total += dy }
                }
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(start = 18.dp, end = if (a.accion != null) 6.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                a.texto, style = KazeType.subhead.copy(fontWeight = FontWeight.Medium), color = k.paper,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(vertical = 12.dp),
            )
            if (a.accion != null && a.alAccion != null) {
                Spacer(Modifier.width(10.dp))
                val source = remember { MutableInteractionSource() }
                Box(
                    Modifier.pulsar(source).clip(RoundedCornerShape(50)).heightIn(min = 44.dp)
                        .clickable(source, indication = null) { a.alAccion(); quitar(a.id) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(a.accion, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = acento)
                }
            }
        }
    }
}
