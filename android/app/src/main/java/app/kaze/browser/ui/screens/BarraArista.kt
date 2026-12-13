/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kaze.browser.data.Space
import app.kaze.browser.data.Tab
import app.kaze.browser.ui.arista.CuboFyx
import app.kaze.browser.ui.arista.CurvaSalida
import app.kaze.browser.ui.arista.pulsar
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import app.kaze.browser.ui.theme.tinteVisible
import app.kaze.browser.ui.arista.TintePagina
import androidx.compose.ui.graphics.luminance
import app.kaze.browser.ui.arista.brilloDeCarga
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * La barra de Arista: una sola píldora de vidrio que flota sobre la página.
 *
 *   [cubo] [‹] [›] [aA] [ dirección · ↻ ] [⋯] [7]
 *
 * El cubo es el espacio (abre el dock) y se dibuja mientras carga la página. Atrás y adelante solo
 * aparecen cuando sirven. La dirección se toca para escribir, se arrastra a los lados para cambiar de
 * pestaña y hacia arriba para ver todas. Al bajar por la página la barra se vuelve una píldora pequeña
 * con el sitio; tocarla o subir la abre de nuevo.
 */

private val AltoBarra = 52.dp
private val AltoPildora = 34.dp
private val Toque = 44.dp

/** Píldora entera, o el radio elegido en Personalización (con tope en la mitad del alto). */
@Composable
private fun formaBarra(alto: Dp): androidx.compose.ui.graphics.Shape {
    val k = LocalKaze.current
    return if (k.cornerOverride >= 0) k.shapeOf(k.cornerOverride.coerceAtMost((alto.value / 2f).toInt())) else RoundedCornerShape(50)
}

/** Píldora o barra completa, según [collapsed]. Misma firma que la barra compacta a la que reemplaza. */
@Composable
internal fun BarraArista(
    tab: Tab,
    space: Space?,
    tabCount: Int,
    collapsed: Boolean,
    a: ChromeActions,
    modifier: Modifier,
    tabs: List<Tab>,
    onSelectTab: (Tab) -> Unit,
    onCloseTab: (Tab) -> Unit,
) {
    val showStrip = LocalApp.current.settings.tabStripPhone && tabs.size > 1 && !tab.isStart
    var menu by remember { mutableStateOf(false) }
    // Se lee solo al dibujar el cubo (como lambda): la carga no recompone la barra en cada fotograma.
    val carga = animateFloatAsState(if (tab.loading) tab.progress.coerceIn(5, 100) / 100f else 1f, tween(220, easing = CurvaSalida), label = "carga")
    val progress: () -> Float = remember(carga) { { carga.value } }

    // La barra siempre se distingue: Fyx conoce el color de la página y la pone al contrario (oscura sobre páginas
    // claras, clara sobre oscuras) y casi opaca. Sin color conocido (inicio, ajuste apagado) sigue el tema.
    val k0 = LocalKaze.current
    val tinte = TintePagina.color
    // Con vidrio de verdad (desenfoque) la barra sigue el tema: el desenfoque ya la separa de la página.
    val vidrioReal = k0.glassOn && app.kaze.browser.ui.theme.LocalGlassHaze.current != null && app.kaze.browser.ui.theme.vidrioRealDisponible()
    val kBarra = if (tinte == null || vidrioReal) k0 else {
        val oscura = tinte.luminance() > 0.5f
        app.kaze.browser.ui.theme.kazeColors(oscura).copy(accent = k0.accent, glassOn = k0.glassOn, glassClear = 0.02f, cornerOverride = k0.cornerOverride)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalKaze provides kBarra) {
    Column(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(showStrip && !collapsed, enter = StripEnter, exit = StripExit) {
            TabStrip(
                tab, tabs, onSelectTab, onCloseTab,
                Modifier.widthIn(max = 640.dp).padding(bottom = 8.dp).glass(RoundedCornerShape(22.dp), 14f).padding(6.dp),
                minTab = 110.dp, maxTab = 170.dp,
            )
        }
        // La barra y la píldora se cruzan: la que llega crece desde 0,96 y se funde; la que se va se encoge un poco.
        AnimatedContent(
            targetState = collapsed,
            transitionSpec = {
                // Resortes (como el vidrio de iOS): si bajas y subes rápido, la barra cambia de rumbo sin saltos.
                (fadeIn(tween(200, delayMillis = 40)) + scaleIn(spring(0.78f, 420f), initialScale = 0.94f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.96f)) using
                    SizeTransform(clip = false) { _, _ -> spring(dampingRatio = 0.8f, stiffness = 400f) }
            },
            contentAlignment = Alignment.BottomCenter,
            label = "barraArista",
        ) { pequena ->
            if (pequena) PildoraArista(tab, progress, a.onExpand, a.onTabs)
            else FilaArista(tab, space, tabCount, progress, a, onMenuCorto = { menu = true })
        }
    }
    }
    if (menu) CompactMenu(tab, tabCount, a) { menu = false }
}

/**
 * La barra abierta, como el diseño de liquid glass: tres piezas de vidrio sueltas. A la izquierda una gota
 * con Atrás (o el cubo de espacios si no hay a dónde volver), en el centro la píldora con aA, la dirección,
 * recargar y más; a la derecha una gota con las pestañas.
 */
@Composable
private fun FilaArista(tab: Tab, space: Space?, tabCount: Int, progress: () -> Float, a: ChromeActions, onMenuCorto: () -> Unit) {
    val k = LocalKaze.current
    // En pantallas angostas aA sale de la barra (sigue en el menú corto) para que el sitio se lea.
    val angosta = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360
    val aparece = fadeIn(tween(160)) + expandHorizontally(tween(240, easing = CurvaSalida))
    val sale = fadeOut(tween(110)) + shrinkHorizontally(tween(200, easing = CurvaSalida))
    val gota = Modifier.size(AltoBarra).glass(CircleShape, 20f)
    Row(
        Modifier.widthIn(max = 640.dp).fillMaxWidth()
            // Deslizar hacia arriba en cualquier parte de la barra abre la vista de pestañas.
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total < -50) a.onTabs() }) { c, dy -> c.consume(); total += dy }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Gota izquierda: Atrás cuando sirve; si no, el cubo (espacios, y mantener = inicio).
        Box(gota, contentAlignment = Alignment.Center) {
            androidx.compose.animation.Crossfade(tab.canGoBack, label = "gotaIzq") { atras ->
                if (atras) BotonBarra("Atrás (mantén para ver el historial)", onLong = { a.onHistoryMenu(-1) }, onClick = a.onBack, ancho = AltoBarra) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, null, tint = k.ink, modifier = Modifier.size(19.dp).offset(x = 3.dp))
                } else BotonCubo(tab, space, progress, a)
            }
        }
        AnimatedVisibility(tab.canGoForward, enter = aparece, exit = sale) {
            Box(gota, contentAlignment = Alignment.Center) {
                BotonBarra("Adelante (mantén para ver el historial)", onLong = { a.onHistoryMenu(1) }, onClick = a.onForward, ancho = AltoBarra) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, null, tint = k.ink, modifier = Modifier.size(19.dp))
                }
            }
        }
        // La píldora: aA · dirección · recargar · más.
        Row(
            Modifier.weight(1f).height(AltoBarra).glass(formaBarra(AltoBarra), 24f, opacidadMin = 0.94f)
                .brilloDeCarga(tab.loading, k.isDark).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(!tab.isStart && !angosta, enter = aparece, exit = sale) {
                BotonBarra("Opciones de la página", onClick = a.onAa, ancho = Toque) {
                    if (tab.translated) Icon(Icons.Outlined.Translate, null, tint = k.accent, modifier = Modifier.size(19.dp))
                    else Text("aA", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, color = if (tab.readerMode) k.accent else k.ink55)
                    if (tab.readerable && !tab.readerMode) {
                        // Puntito: hay un artículo para leer en modo Lector.
                        Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 6.dp).size(6.dp).clip(CircleShape).background(k.accent))
                    }
                }
            }
            if (tab.isStart) Spacer(Modifier.width(14.dp))
            Direccion(tab, a, Modifier.weight(1f))
            BotonBarra("Más opciones (mantén para el menú corto)", onLong = onMenuCorto, onClick = a.onShare, ancho = 40.dp) {
                Icon(Icons.Outlined.MoreHoriz, null, tint = k.ink, modifier = Modifier.size(21.dp))
            }
        }
        // Gota derecha: las pestañas (el número dentro, como en el diseño).
        Box(gota, contentAlignment = Alignment.Center) {
            BotonBarra(if (tabCount == 1) "1 pestaña" else "$tabCount pestañas", onLong = a.onTabsLong, onClick = a.onTabs, ancho = AltoBarra) {
                Icon(Icons.Outlined.CropSquare, null, tint = k.ink, modifier = Modifier.size(26.dp))
                val texto = if (tabCount > 99) "∞" else tabCount.toString()
                Text(texto, fontSize = if (texto.length > 1) 10.sp else 12.sp, fontWeight = FontWeight.Bold, color = k.ink)
            }
        }
    }
}

/**
 * El cubo de Fyx: abre el dock (espacios y pestañas); mantener lleva a la página de inicio.
 * Mientras carga la página, el hexágono se traza con el progreso sobre un contorno tenue.
 */
@Composable
private fun BotonCubo(tab: Tab, space: Space?, progress: () -> Float, a: ChromeActions) {
    val k = LocalKaze.current
    val tinte = space?.colors?.lastOrNull()?.let { tinteVisible(it) }
    BotonBarra("Espacios y pestañas (mantén para ir al inicio)", onLong = a.onHome, onClick = a.onSpaces, ancho = Toque) {
        // El espacio activo se ve como un halo de su color detrás del cubo.
        if (tinte != null) Box(Modifier.size(34.dp).clip(CircleShape).background(tinte.copy(alpha = if (k.isDark) 0.26f else 0.32f)))
        CuboFyx(
            color = k.ink,
            modifier = Modifier.size(22.dp),
            aristasDe = if (tab.loading) progress else null,
            radios = 1f,
            fondo = if (tab.loading) 0.22f else 0f,
        )
    }
}

/** Botón redondo de la barra: 44 dp de alto, se encoge al pulsar y vibra al mantener. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun BotonBarra(
    descripcion: String,
    onClick: () -> Unit,
    ancho: Dp,
    onLong: (() -> Unit)? = null,
    habilitado: Boolean = true,
    contenido: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(ancho, Toque).pulsar(source, 0.9f).clip(CircleShape)
            .combinedClickable(
                interactionSource = source, indication = null, enabled = habilitado, role = Role.Button,
                // Mantener ya vibra solo (combinedClickable lo hace por defecto).
                onLongClick = onLong,
                onClick = onClick,
            )
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
        content = contenido,
    )
}

/**
 * La dirección: el candado y el sitio en el centro; recargar (o detener) a la derecha.
 * Arrastrar a los lados cambia de pestaña: el sitio sigue al dedo y el de la nueva pestaña entra
 * desde el lado contrario.
 */
@Composable
private fun Direccion(tab: Tab, a: ChromeActions, modifier: Modifier) {
    val k = LocalKaze.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val drag = remember { Animatable(0f) }
    var pendiente by remember { mutableIntStateOf(0) }
    val label = addressLabel(tab)
    // Llegó la pestaña nueva tras deslizar: su sitio entra desde el lado contrario al gesto.
    LaunchedEffect(tab.id) {
        if (pendiente != 0) {
            drag.snapTo(pendiente * 70f)
            pendiente = 0
            drag.animateTo(0f, spring(0.82f, 460f))
        }
    }
    Row(
        modifier.height(Toque).clip(RoundedCornerShape(50)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).height(Toque)
                .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = a.onAddress)
                .semantics { contentDescription = "Buscar o escribir dirección (desliza a los lados para cambiar de pestaña)" }
                .pointerInput(tab.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val d = drag.value
                            if (abs(d) > 70f) {
                                // Adelante (dedo a la izquierda) = siguiente pestaña; su sitio entra por la derecha.
                                val dir = if (d < 0) 1 else -1
                                pendiente = dir
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                a.onSwipeTab(dir)
                                // Si no hay pestaña a ese lado, el sitio vuelve a su lugar.
                                scope.launch { kotlinx.coroutines.delay(320); if (pendiente != 0) { pendiente = 0; drag.animateTo(0f, spring(0.8f, 500f)) } }
                            } else scope.launch { drag.animateTo(0f, spring(0.8f, 500f)) }
                        },
                        onDragCancel = { scope.launch { drag.animateTo(0f, spring(0.8f, 500f)) } },
                    ) { change, dx ->
                        change.consume()
                        scope.launch { drag.snapTo((drag.value + dx * 0.6f).coerceIn(-140f, 140f)) }
                    }
                }
                .offset { IntOffset(drag.value.roundToInt(), 0) }
                .graphicsLayer { alpha = 1f - (abs(drag.value) / 160f).coerceIn(0f, 0.7f) },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                tab.isStart || label.isBlank() -> Text("Buscar o escribir dirección", style = KazeType.body, color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else -> {
                    if (tab.isPrivate) {
                        Text("Privada · ", style = KazeType.body.copy(fontWeight = FontWeight.Medium), color = k.ink55, maxLines = 1)
                    } else if (!tab.url.startsWith("about:")) {
                        Icon(
                            if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.Warning, null,
                            tint = if (tab.isSecure) k.ink55 else Color(0xFFB4632F), modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(label, style = KazeType.body.copy(fontWeight = FontWeight.Medium), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        AnimatedVisibility(!tab.isStart, enter = fadeIn(tween(160)), exit = fadeOut(tween(110))) {
            BotonBarra(if (tab.loading) "Detener" else "Recargar", onClick = { if (tab.loading) a.onStop() else a.onReload() }, ancho = Toque) {
                Icon(if (tab.loading) Icons.Outlined.Close else Icons.Outlined.Refresh, null, tint = k.ink55, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** La barra minimizada: una píldora pequeña con el cubo y el sitio. Toda la franja la abre. */
@Composable
private fun PildoraArista(tab: Tab, progress: () -> Float, onExpand: () -> Unit, onTabs: () -> Unit) {
    val k = LocalKaze.current
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 44.dp)
            .clickable(source, null, role = Role.Button, onClick = onExpand)
            // Como la barra abierta: deslizar hacia arriba abre la vista de pestañas.
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total < -50) onTabs() }) { c, dy -> c.consume(); total += dy }
            }
            .semantics { contentDescription = "Mostrar la barra" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            Modifier.pulsar(source).widthIn(min = 140.dp, max = 260.dp).height(AltoPildora).glass(formaBarra(AltoPildora), 20f, opacidadMin = 0.94f)
                .brilloDeCarga(tab.loading, k.isDark).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CuboFyx(k.ink, Modifier.size(14.dp), grosor = 2.dp, aristasDe = if (tab.loading) progress else null, fondo = if (tab.loading) 0.22f else 0f)
            Spacer(Modifier.width(7.dp))
            Text(
                addressLabel(tab).ifBlank { "Fyx" }, style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
