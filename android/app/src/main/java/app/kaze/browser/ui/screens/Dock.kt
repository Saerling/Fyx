/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.kaze.browser.data.Space
import app.kaze.browser.data.Tab
import app.kaze.browser.data.Urls
import app.kaze.browser.ui.arista.AccionRedonda
import app.kaze.browser.ui.arista.CuboFyx
import app.kaze.browser.ui.arista.CurvaHoja
import app.kaze.browser.ui.arista.CurvaSalida
import app.kaze.browser.ui.arista.FilaAcciones
import app.kaze.browser.ui.arista.Movimiento
import app.kaze.browser.ui.arista.pulsar
import app.kaze.browser.ui.components.Favicon
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import app.kaze.browser.ui.theme.tinteVisible
import kotlinx.coroutines.delay

/*
 * El dock de Arista: lo que abre el cubo de la barra. Crece desde el cubo (abajo a la izquierda).
 *
 *   [ ● Trabajo | ● Personal | ● Lectura | + ]   espacios (mantener = editar)
 *   (◎) (◎) (◎) (◎) (◎)                          pestañas del espacio, la activa con un punto
 *   Título de la pestaña             [Ver todas]
 *   [Nueva] [Inicio] [Limpiar] [Compacto]
 */

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun DockArista(
    essentials: List<Tab>,
    spaces: List<Space>,
    currentSpaceId: String,
    tabCount: (Space) -> Int,
    tabs: List<Tab>,
    currentTab: Tab?,
    onEssential: (Tab) -> Unit,
    onTab: (Tab) -> Unit,
    onSpace: (Space) -> Unit,
    onNewSpace: () -> Unit,
    onEditSpace: (Space) -> Unit,
    onNewTab: () -> Unit,
    onHome: (() -> Unit)?,
    onAllTabs: (() -> Unit)?,
    onClearSpace: () -> Unit,
    onCompact: () -> Unit,
    onDismiss: () -> Unit,
) {
    val k = LocalKaze.current
    // Entra creciendo desde el cubo con la curva de hoja; se va con el fundido de quien lo muestra (más rápido).
    val entrada = remember { Animatable(if (Movimiento.reduced) 1f else 0f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, tween(340, easing = CurvaHoja)) }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF111419).copy(alpha = 0.28f))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Cerrar el dock", onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 76.dp).widthIn(max = 560.dp).fillMaxWidth()
                .graphicsLayer {
                    val v = entrada.value
                    scaleX = lerp(0.55f, 1f, v); scaleY = lerp(0.55f, 1f, v)
                    alpha = (v * 1.6f).coerceAtMost(1f)
                    transformOrigin = TransformOrigin(0.07f, 1f)
                }
                .glass(RoundedCornerShape(30.dp), 20f)
                // Un toque en un hueco del dock no lo cierra.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
        ) {
            // 1. Espacios: fichas sobre un riel; la activa es de papel con una sombra corta.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(k.lift).horizontalScroll(rememberScrollState()).padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                spaces.forEach { sp ->
                    val elegido = sp.id == currentSpaceId
                    val color = sp.colors.lastOrNull()?.let { tinteVisible(it) } ?: k.accent
                    Row(
                        Modifier.height(44.dp)
                            .then(if (elegido) Modifier.shadow(1.dp, RoundedCornerShape(50)).background(k.card, RoundedCornerShape(50)) else Modifier)
                            .clip(RoundedCornerShape(50))
                            .combinedClickable(
                                role = Role.Tab, onLongClickLabel = "Editar el espacio",
                                onLongClick = { onEditSpace(sp) }, onClick = { onSpace(sp) },
                            )
                            .semantics { selected = elegido; contentDescription = tabCount(sp).let { n -> "${sp.name}, ${if (n == 1) "1 pestaña" else "$n pestañas"}" } }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            sp.name, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold),
                            color = if (elegido) k.ink else k.ink55, maxLines = 1,
                        )
                    }
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onNewSpace)
                        .semantics { contentDescription = "Nuevo espacio" },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Add, null, tint = k.ink55, modifier = Modifier.size(20.dp)) }
            }

            // 2. Essentials (si hay) y las pestañas del espacio, como esferas.
            if (essentials.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("Essentials", style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink55, modifier = Modifier.padding(start = 4.dp))
                Spacer(Modifier.height(8.dp))
                FilaEsferas(essentials, activa = currentTab?.id, onClick = onEssential)
            }
            Spacer(Modifier.height(14.dp))
            if (tabs.isEmpty()) {
                Text(
                    "No hay pestañas en este espacio", style = KazeType.subhead, color = k.ink55,
                    modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 4.dp, top = 18.dp),
                )
            } else {
                FilaEsferas(tabs, activa = currentTab?.id, onClick = onTab)
            }

            // 3. La pestaña actual y "Ver todas".
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val t = currentTab
                    Text(
                        when { t == null -> "Sin pestaña"; t.isStart -> "Página de inicio"; else -> t.displayTitle },
                        style = KazeType.body.copy(fontWeight = FontWeight.SemiBold), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    val n = tabs.size
                    val sitio = t?.takeIf { !it.isStart }?.let { Urls.displayHost(it.url) }
                    Text(
                        listOfNotNull(sitio, if (n == 1) "1 pestaña" else "$n pestañas").joinToString(", "),
                        style = KazeType.footnote, color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onAllTabs != null) {
                    val source = remember { MutableInteractionSource() }
                    Box(
                        Modifier.padding(start = 10.dp).height(44.dp).pulsar(source).clip(RoundedCornerShape(50)).background(k.ink)
                            .clickable(source, null, role = Role.Button, onClick = onAllTabs).padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Ver todas", style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = k.card) }
                }
            }

            // 4. Acciones del espacio.
            Spacer(Modifier.height(12.dp))
            FilaAcciones {
                AccionRedonda(Icons.Outlined.Add, "Nueva", Modifier.weight(1f), onClick = onNewTab)
                if (onHome != null) AccionRedonda(Icons.Outlined.Home, "Inicio", Modifier.weight(1f), habilitada = currentTab?.isStart != true, onClick = onHome)
                AccionRedonda(Icons.Outlined.CleaningServices, "Limpiar", Modifier.weight(1f), peligro = true, onClick = onClearSpace)
                AccionRedonda(Icons.Outlined.Fullscreen, "Compacto", Modifier.weight(1f), onClick = onCompact)
            }
        }
    }
}

/** Fila de esferas de pestañas: aparecen una tras otra (30 ms entre cada una) y la activa lleva un punto debajo. */
@Composable
private fun FilaEsferas(tabs: List<Tab>, activa: String?, onClick: (Tab) -> Unit) {
    val k = LocalKaze.current
    // Perezosa: con muchas pestañas solo se componen las que se ven. Abre con la activa a la vista.
    val inicio = remember { (tabs.indexOfFirst { it.id == activa } - 2).coerceAtLeast(0) }
    val estado = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = inicio)
    androidx.compose.foundation.lazy.LazyRow(
        Modifier.fillMaxWidth(),
        state = estado,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(tabs, key = { _, t -> t.id }) { i, t ->
            // Solo las primeras entran escalonadas; las que llegan al desplazar ya están.
            val orden = i - inicio
            val v = remember(t.id) { Animatable(if (Movimiento.reduced || orden !in 0..8) 1f else 0f) }
            LaunchedEffect(t.id) {
                if (v.value < 1f) {
                    delay(30L * orden.coerceIn(0, 8))
                    v.animateTo(1f, tween(280, easing = CurvaSalida))
                }
            }
            val esActiva = t.id == activa
            val punto by animateFloatAsState(if (esActiva) 1f else 0f, tween(160), label = "punto")
            val source = remember { MutableInteractionSource() }
            Column(
                Modifier.graphicsLayer {
                    alpha = v.value
                    translationY = (1f - v.value) * 10.dp.toPx()
                    val s = lerp(0.9f, 1f, v.value); scaleX = s; scaleY = s
                }.pulsar(source, 0.94f)
                    .clickable(source, null, role = Role.Button) { onClick(t) }
                    .semantics { selected = esActiva; contentDescription = if (t.isStart) "Página de inicio" else t.displayTitle },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(48.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(if (k.isDark) Color(0xFFF2F4F7) else k.card),
                    contentAlignment = Alignment.Center,
                ) {
                    if (t.isStart) CuboFyx(Color(0xFF1E232C), Modifier.size(22.dp))
                    else Favicon(t.pinnedUrl ?: t.url, 22.dp)
                }
                Spacer(Modifier.height(5.dp))
                Box(Modifier.size(5.dp).graphicsLayer { alpha = punto }.clip(CircleShape).background(k.ink))
            }
        }
    }
}
