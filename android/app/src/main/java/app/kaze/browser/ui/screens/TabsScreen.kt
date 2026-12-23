/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.screens

import app.kaze.browser.ui.arista.Marca
import app.kaze.browser.ui.arista.Movimiento
import app.kaze.browser.ui.arista.Resortes
import app.kaze.browser.ui.arista.ValorArrastre
import app.kaze.browser.ui.sheets.ClipboardBridge
import app.kaze.browser.ui.theme.SystemRed
import app.kaze.browser.ui.theme.SystemRedDark
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import app.kaze.browser.ui.arista.AccionRedonda
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BookmarkAdd
import app.kaze.browser.fx.*
import androidx.compose.ui.platform.testTag
import app.kaze.browser.data.Topics
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import app.kaze.browser.data.TabKind
import androidx.compose.material.icons.outlined.Check
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.ViewList
import app.kaze.browser.ui.components.FaviconTile
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import app.kaze.browser.ui.arista.pulsar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.selected
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kaze.browser.data.Space
import app.kaze.browser.data.Tab
import app.kaze.browser.data.Urls
import app.kaze.browser.engine.Summarizer
import app.kaze.browser.ui.components.Favicon
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.components.SpaceBackground
import app.kaze.browser.ui.components.FondoDeslizable
import app.kaze.browser.ui.components.ToolbarIcon
import app.kaze.browser.ui.components.tap
import app.kaze.browser.ui.theme.KazeType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.arista.CurvaSalida
import app.kaze.browser.ui.arista.Ficha
import app.kaze.browser.ui.arista.FichaBoton
import app.kaze.browser.ui.arista.FichasFila
import app.kaze.browser.ui.theme.card
import app.kaze.browser.ui.theme.glass
import app.kaze.browser.ui.theme.fondoDelVidrio
import app.kaze.browser.ui.theme.LocalGlassHaze
import app.kaze.browser.ui.theme.vidrioRealDisponible
import app.kaze.browser.ui.theme.liftCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Vista de pestañas de Safari: cuadrícula de tarjetas con la captura de cada página,
 * fijadas arriba, y abajo [+] · grupo de pestañas · Listo.
 */
@Composable
fun TabsScreen(
    onOpen: (Tab) -> Unit,
    onNewTab: () -> Unit,
    onDone: () -> Unit,
    onGroups: () -> Unit,
    onTabMenu: (Tab) -> Unit,
    onClose: (Tab) -> Unit,
    onHistory: () -> Unit = {},
) {
    val app = LocalApp.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // Al abrir la vista, las tarjetas entran escalonadas (35 ms entre cada una); después, sin retrasos al desplazar.
    var opening by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(500); opening = false }
    val k = LocalKaze.current
    val store = app.store
    val space = store.currentSpace ?: store.profileSpaces.first()
    var query by remember { mutableStateOf("") }
    val spaces = store.visibleSpaces
    fun step(delta: Int) {
        val i = spaces.indexOfFirst { it.id == space.id }
        spaces.getOrNull(i + delta)?.let { store.selectSpace(it.id) }
    }
    // Tema elegido en cada espacio (como Safari en iOS 27): cada espacio recuerda el suyo.
    val topicKeys = remember { androidx.compose.runtime.mutableStateMapOf<String, String?>() }
    // Modos de vista: tarjetas (por defecto), compacta (3 columnas) y lista.
    val mode = app.settings.tabsView
    // En tableta caben más columnas.
    val tablet = app.ui.tablet
    // Pantallas anchas (840 dp o más: tableta horizontal, plegable abierto): una columna más para no estirar las tarjetas.
    val wide = tablet && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    val cols = when (mode) {
        "list" -> if (wide) 3 else if (tablet) 2 else 1
        "compact" -> if (wide) 8 else if (tablet) 6 else 3
        else -> if (wide) 5 else if (tablet) 4 else 2
    }

    // ── Arrastrar para ordenar y soltar encima para hacer carpetas ──
    val haptics = LocalHapticFeedback.current
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoverKey by remember { mutableStateOf<String?>(null) }
    var mergeReady by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    // Centro de cada carpeta en la pantalla: la carpeta abierta crece desde ahí y vuelve ahí al cerrarse.
    val folderCenters = remember { HashMap<String, Offset>() }
    var rootSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    LaunchedEffect(hoverKey) {
        mergeReady = false
        if (hoverKey != null && hoverKey != dragId) {
            delay(450)
            mergeReady = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    fun keyAt(grid: LazyGridState, p: Offset): String? = grid.layoutInfo.visibleItemsInfo.firstOrNull { info ->
        p.x >= info.offset.x && p.x <= info.offset.x + info.size.width &&
            p.y >= info.offset.y && p.y <= info.offset.y + info.size.height
    }?.key as? String
    fun dragModifier(t: Tab, grid: LazyGridState): Modifier = Modifier.pointerInput(t.id) {
        detectDragGesturesAfterLongPress(
            onDragStart = { local ->
                val info = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == t.id }
                dragStart = (info?.offset?.let { Offset(it.x.toFloat(), it.y.toFloat()) } ?: Offset.Zero) + local
                dragOffset = Offset.Zero
                dragId = t.id
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDrag = { change, d ->
                change.consume()
                dragOffset += d
                hoverKey = keyAt(grid, dragStart + dragOffset)?.takeIf { it != t.id && (it.startsWith("f:") || store.tabById(it) != null) }
            },
            onDragEnd = {
                val target = hoverKey
                when {
                    // Casi no se movió: es una pulsación larga normal → menú de la pestaña.
                    dragOffset.getDistance() < 24f -> onTabMenu(t)
                    target == null -> Unit
                    target.startsWith("f:") && mergeReady -> store.setFolder(listOf(t), target.removePrefix("f:"))
                    mergeReady -> store.tabById(target)?.let { other ->
                        val name = other.folder.ifEmpty { store.newFolderName(t.spaceId) }
                        store.setFolder(listOf(other, t), name)
                    }
                    target.startsWith("f:") -> store.folderTabs(t.spaceId, target.removePrefix("f:")).firstOrNull()?.let { store.moveBefore(t, it) }
                    else -> store.tabById(target)?.let { store.moveBefore(t, it) }
                }
                dragId = null; hoverKey = null; mergeReady = false; dragOffset = Offset.Zero
            },
            onDragCancel = { dragId = null; hoverKey = null; mergeReady = false; dragOffset = Offset.Zero },
        )
    }
    @Composable
    fun Modifier.dragVisual(key: String): Modifier {
        val target by animateFloatAsState(if (hoverKey == key && mergeReady) 0.9f else 1f, spring(0.85f, 500f), label = "merge")
        return if (dragId == key) this.zIndex(10f).graphicsLayer {
            translationX = dragOffset.x; translationY = dragOffset.y
            scaleX = 1.07f; scaleY = 1.07f; shadowElevation = 28f; alpha = 0.95f
        } else this.graphicsLayer { scaleX = target; scaleY = target }
    }

    /** La cuadrícula de un espacio (todo sale de [sp]: al cambiar de espacio, la que se va sigue mostrando el suyo). */
    @Composable
    fun SpaceGrid(sp: Space) {
        val pinned = store.pinned(sp.id)
        // Essentials (Zen): del perfil, visibles en todos los espacios. En la privada no se muestran.
        val essentials = if (sp.id == Space.PRIVATE_ID) emptyList() else store.essentials()
        val allNormal = store.normal(sp.id)
        // Temas (como Safari en iOS 27): píldoras "Todas" + grupos, temas y sitios detectados.
        // Se recalcula solo cuando cambian las direcciones, títulos o grupos de las pestañas.
        val topicSig = allNormal.joinToString("\u0001") { it.id + it.url + it.title + it.folder }
        val topicFilters = remember(topicSig) { Topics.filters(allNormal) }
        val topicKey = topicKeys[sp.id]
        val topic = topicFilters.firstOrNull { it.key == topicKey }
        val normal = allNormal.let { list ->
            if (topic == null) list else list.filter { it.id in topic.tabIds }
        }.let { list ->
            if (query.isBlank()) list else list.filter { it.title.contains(query, true) || it.url.contains(query, true) }
        }
        val flat = query.isNotBlank() || topic != null
        // Orden automático: una vez por espacio en cada sesión, si hay 8 o más pestañas sueltas se agrupan por
        // tema (Compras, Video, Universidad…). Siempre con Deshacer, que las deja como estaban.
        LaunchedEffect(sp.id) {
            if (!app.settings.autoOrganize || sp.id == Space.PRIVATE_ID || sp.id in OrdenAutomatico.hechos) return@LaunchedEffect
            // Después de la animación de apertura, y sin mover la pestaña activa (su tarjeta es adonde vuelve la página).
            kotlinx.coroutines.delay(700)
            val activa = store.selectedTabId
            val sueltas = store.normal(sp.id).filter { it.folder.isEmpty() && !it.isStart && it.id != activa }
            if (sueltas.size < 8) return@LaunchedEffect
            val grupos = Topics.groupsPorTema(sueltas)
            if (grupos.isEmpty()) return@LaunchedEffect
            OrdenAutomatico.hechos.add(sp.id)
            val grupoDe = HashMap<String, String>()
            grupos.forEach { (nombre, lista) -> store.setFolder(lista, nombre); lista.forEach { grupoDe[it.id] = nombre } }
            val movidas = grupos.values.flatten()
            app.ui.show(
                if (grupos.size == 1) "Agrupé ${movidas.size} pestañas en 1 tema" else "Agrupé ${movidas.size} pestañas en ${grupos.size} temas",
                "Deshacer",
            ) {
                // Solo las que siguen abiertas y en el grupo que se les puso (no revive cerradas ni deshace lo que moviste tú).
                store.setFolder(movidas.filter { t -> store.tabs.any { it.id == t.id } && t.folder == grupoDe[t.id] }, "")
            }
        }
        fun groupByTopic() {
            val groups = Topics.groups(allNormal)
            groups.forEach { (name, list) -> store.setFolder(list, name) }
            if (groups.isNotEmpty()) { topicKeys.remove(sp.id); haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
        }
        // Con IA (la misma clave de Gemini de "Resumir página"): entiende de qué va cada pestaña, no solo su sitio.
        val scopeIa = rememberCoroutineScope()
        var agrupandoIa by remember { mutableStateOf(false) }
        fun groupWithAi() {
            val key = app.settings.geminiKey
            if (key.isBlank()) { app.ui.show("Primero pon tu clave de Gemini en ⋯ → Resumir página"); return }
            // Las privadas nunca salen del teléfono.
            val lista = allNormal.filter { !it.isStart && !it.isPrivate }
            if (lista.size < 3) { app.ui.show("Abre al menos 3 pestañas para agruparlas"); return }
            agrupandoIa = true
            app.ui.show("Agrupando ${lista.size} pestañas…")
            scopeIa.launch {
                val r = runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        Summarizer.agrupar(key, lista.map { it.displayTitle to Urls.displayHost(it.url) })
                    }
                }
                agrupandoIa = false
                r.onSuccess { grupos ->
                    grupos.forEach { (nombre, idx) -> store.setFolder(idx.mapNotNull { lista.getOrNull(it) }, nombre) }
                    if (grupos.isEmpty()) app.ui.show("No encontré temas en común") else {
                        topicKeys.remove(sp.id)
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        app.ui.show(if (grupos.size == 1) "Listo: 1 grupo" else "Listo: ${grupos.size} grupos")
                    }
                }.onFailure { e ->
                    if (e is kotlinx.coroutines.CancellationException) return@onFailure
                    app.ui.show((e as? IllegalStateException)?.message ?: "No se pudo agrupar; prueba otra vez")
                }
            }
        }
        val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        var altoCabecera by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            // Mostrar la pestaña actual sin tener que buscarla (solo si está más abajo de lo visible).
            val i = normal.indexOfFirst { it.id == store.selectedTabId }
            val header = (if (essentials.isNotEmpty()) 1 else 0) + (if (pinned.isNotEmpty()) 1 else 0)
            if (i >= 4) grid.scrollToItem(header + i)
        }
        Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            state = grid,
            // Las tarjetas son el fondo del vidrio: pasan desenfocadas por detrás de la barra de abajo.
            modifier = Modifier.fillMaxSize().fondoDelVidrio(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = with(LocalDensity.current) { altoCabecera.toDp() } + 12.dp, bottom = 170.dp),
            horizontalArrangement = Arrangement.spacedBy(if (mode == "compact") 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (mode == "list") 8.dp else 18.dp),
        ) {
            if (essentials.isNotEmpty() && query.isBlank() && topic == null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "essentials") {
                    Column { PinnedStrip(essentials, store.selectedTabId, onOpen, onTabMenu, essential = true) }
                }
            }
            if (pinned.isNotEmpty() && query.isBlank() && topic == null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "pinned") {
                    Column(Modifier.zIndex(1f)) { PinnedStrip(pinned, store.selectedTabId, onOpen, onTabMenu) }
                }
            }
            // Pestañas sueltas y carpetas (una carpeta ocupa el lugar de su primera pestaña).
            // Con búsqueda o tema activo se ven las pestañas sueltas (también las de dentro de grupos).
            // Mazo (de Fir): las pestañas sueltas superpuestas; con búsqueda o tema se vuelve a la cuadrícula.
            val deck = mode == "deck" && !flat
            if (deck) item(span = { GridItemSpan(maxLineSpan) }, key = "deck") {
                val h = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.62f).dp
                TabDeck(normal, store.selectedTabId, onOpen = onOpen, onClose = onClose, onMenu = onTabMenu, height = h)
            }
            val entries: List<Any> = if (deck) emptyList() else if (flat) normal else {
                val seen = mutableSetOf<String>()
                val base = normal.mapNotNull { t ->
                    when {
                        t.folder.isEmpty() -> t
                        seen.add(t.folder) -> t.folder
                        else -> null
                    }
                }
                // Con muchas pestañas sueltas: primero las carpetas y luego las sueltas por fecha de uso
                // (Hoy, Ayer, Esta semana…), cada sección en el orden de siempre.
                val sueltas = base.filterIsInstance<Tab>()
                if (sueltas.size < SueltasParaFechas) base else {
                    base.filterIsInstance<String>() + sueltas.groupBy { Fechas.seccion(it.lastUsed) }
                        .toSortedMap().flatMap { (sec, lista) -> listOf(Fechas.Encabezado(sec, lista.size)) + lista }
                }
            }
            itemsIndexed(
                entries,
                key = { _, e -> when (e) { is Tab -> e.id; is Fechas.Encabezado -> "s:${e.orden}"; else -> "f:$e" } },
                span = { _, e -> if (e is Fechas.Encabezado) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            ) { index, e ->
                if (e is Fechas.Encabezado) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Bottom) {
                        Text(e.titulo, style = KazeType.headline, color = k.ink)
                        Text("  ${e.n}", style = KazeType.subhead, color = k.ink55)
                    }
                    return@itemsIndexed
                }
                // Al cerrar, abrir o reordenar pestañas, las demás se acomodan con animación.
                val key = if (e is Tab) e.id else "f:$e"
                Box(
                    Modifier.animateItem(fadeInSpec = tween(220), placementSpec = spring(0.85f, 360f, IntOffset.VisibilityThreshold), fadeOutSpec = tween(160))
                        .staggerIn(index, opening)
                        .dragVisual(key),
                ) {
                    if (e is Tab) {
                        val t = e
                        if (mode == "list") TabRow(
                            tab = t, selected = t.id == store.selectedTabId,
                            onOpen = { onOpen(t) }, onMenu = { onTabMenu(t) }, onClose = { onClose(t) }, drag = dragModifier(t, grid),
                        ) else TabCard(
                            compact = mode == "compact",
                            tab = t, selected = t.id == store.selectedTabId,
                            onOpen = { onOpen(t) }, onMenu = { onTabMenu(t) }, onClose = { onClose(t) }, drag = dragModifier(t, grid),
                            highlight = hoverKey == key && mergeReady,
                        )
                    } else {
                        val name = e as String
                        FolderCard(
                            name, store.folderTabs(sp.id, name), list = mode == "list", highlight = hoverKey == key && mergeReady,
                            modifier = Modifier.onGloballyPositioned { folderCenters[name] = it.boundsInRoot().center },
                            spaceId = sp.id, onOpenTab = onOpen, onCloseTab = onClose,
                            onPin = { pinGroup(store, app, sp.id, name) },
                            onUngroup = { store.ungroup(sp.id, name) },
                        ) { openFolder = name }
                    }
                }
            }
            if (normal.isEmpty() && pinned.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    Column(Modifier.fillMaxWidth().padding(top = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (query.isBlank()) "Sin pestañas" else "Sin resultados", style = KazeType.title2, color = k.ink55)
                        Spacer(Modifier.height(6.dp))
                        Text("Toca + para abrir una.", style = KazeType.subhead, color = k.ink55)
                    }
                }
            }
        }
            // Cabecera de vidrio fija (como el diseño): título, buscador y temas; las tarjetas pasan desenfocadas por detrás.
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .onSizeChanged { altoCabecera = it.height }
                    .glass(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp), 16f)
                    .statusBarsPadding().padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text("Pestañas", style = KazeType.title2, color = k.ink, modifier = Modifier.weight(1f))
                    val n = allNormal.count { !it.isStart }
                    Text(if (n == 1) "1 abierta" else "$n abiertas", style = KazeType.footnote, color = k.ink55)
                }
                    Row(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(50)).background(k.ink.copy(alpha = if (k.isDark) 0.10f else 0.06f)).padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = k.ink55, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = KazeType.body.copy(color = k.ink), cursorBrush = SolidColor(k.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner -> if (query.isEmpty()) Text("Buscar pestañas", style = KazeType.body, color = k.ink55); inner() },
                        )
                        // Organizar pestañas (como Safari en iPadOS 27): agrupa en carpetas las del mismo sitio.
                        // ✦ abre un menú: por sitio (lo de antes) o por tema (Compras, Video, Noticias…).
                        var organizeMenu by remember { mutableStateOf(false) }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).clickable { organizeMenu = true }
                                .semantics { contentDescription = "Organizar pestañas" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = k.accent, modifier = Modifier.size(19.dp))
                            androidx.compose.material3.DropdownMenu(organizeMenu, { organizeMenu = false }) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("Crear grupos por tema") },
                                    onClick = { organizeMenu = false; groupByTopic() },
                                )
                                if (sp.id != Space.PRIVATE_ID) androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(if (agrupandoIa) "Agrupando con IA…" else "Agrupar con IA (Gemini)") },
                                    enabled = !agrupandoIa,
                                    onClick = { organizeMenu = false; groupWithAi() },
                                )
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("Agrupar por sitio") },
                                    onClick = {
                                        organizeMenu = false
                                        if (store.organize(sp.id) > 0) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    },
                                )
                            }
                        }
                        // Cambiar la vista: tarjetas → compacta → lista.
                        val (next, icon, label) = when (mode) {
                            "grid" -> Triple("compact", Icons.Outlined.Apps, "Vista compacta")
                            "compact" -> Triple("list", Icons.AutoMirrored.Outlined.ViewList, "Vista de lista")
                            "list" -> Triple("deck", Icons.Outlined.ViewCarousel, "Vista de mazo")
                            else -> Triple("grid", Icons.Outlined.GridView, "Vista de tarjetas")
                        }
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).clickable { app.settings.tabsView = next }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) { Icon(icon, null, tint = k.accent, modifier = Modifier.size(19.dp)) }
                    }
                if (topicFilters.isNotEmpty()) {
                    TopicChips(topicFilters, topicKey, allNormal.count { !it.isStart }, onPick = { topicKeys[sp.id] = it }, onGroup = ::groupByTopic)
                }
            }
        }
    }

    // Deslizar a los lados cambia de espacio, como en Zen. Mientras se desliza, la cuadrícula sigue un poco al
    // dedo (con resistencia) y al soltar vuelve con un resorte: se nota que se puede deslizar, también en el borde.
    var drag by remember { mutableFloatStateOf(0f) }
    var arrastrando by remember { mutableStateOf(false) }
    val marcaEspacio = remember { Marca() }
    // Pellizcar cambia de vista, como en el selector del iPhone: juntar los dedos muestra más pestañas
    // (mazo → tarjetas → compacta) y separarlos las agranda. Las tarjetas siguen a los dedos y vibra al
    // pasar la marca; solo al soltar cambia la vista.
    val pellizco = remember { ValorArrastre(1f) }
    val marcaPellizco = remember { Marca() }
    fun destinoPellizco(zoom: Float): String? = when {
        zoom < 0.84f -> when (mode) { "deck" -> "grid"; "list" -> null; "compact" -> null; else -> "compact" }
        zoom > 1.2f -> when (mode) { "compact" -> "grid"; "deck" -> null; "list" -> null; else -> "deck" }
        else -> null
    }
    val follow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val maxFollow = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned { rootSize = it.size }
            .pointerInput(mode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var zoom = 1f
                    var dosDedos = false
                    do {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.changes.count { it.pressed } >= 2) {
                            dosDedos = true
                            zoom *= ev.calculateZoom()
                            // Sigue a los dedos con resistencia: se ve que algo va a pasar sin deformar la vista.
                            // Dos dedos casi quietos no mueven nada (margen del 3 %).
                            if (kotlin.math.abs(zoom - 1f) > 0.03f) pellizco.fijar(1f + (zoom.coerceIn(0.6f, 1.5f) - 1f) * 0.35f)
                            marcaPellizco.cruzo(destinoPellizco(zoom) != null, haptic)
                            ev.changes.forEach { it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                    if (dosDedos) {
                        destinoPellizco(zoom)?.let { app.settings.tabsView = it }
                        scope.launch { pellizco.animarA(1f, Resortes.asentar()) }
                    }
                    marcaPellizco.reiniciar()
                }
            }
            .pointerInput(spaces.size, space.id) {
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f; arrastrando = true; marcaEspacio.reiniciar() },
                onDragEnd = {
                    arrastrando = false
                    if (drag < -140) step(1) else if (drag > 140) step(-1)
                    drag = 0f
                    scope.launch { follow.animateTo(0f, spring(0.85f, 420f)) }
                },
                onDragCancel = { arrastrando = false; drag = 0f; scope.launch { follow.animateTo(0f, spring(0.85f, 420f)) } },
                onHorizontalDrag = { _, dx ->
                    drag += dx
                    scope.launch { follow.snapTo((drag * 0.25f).coerceIn(-maxFollow, maxFollow)) }
                    // Vibra al pasar la marca: soltar ahí cambia de espacio (solo si hay espacio a ese lado).
                    val i = spaces.indexOfFirst { it.id == space.id }
                    val hay = spaces.getOrNull(if (drag < 0) i + 1 else i - 1) != null
                    marcaEspacio.cruzo(hay && kotlin.math.abs(drag) > 140, haptic)
                },
            )
        },
    ) {
        // La niebla del espacio; al deslizar, pasa a los colores del espacio de al lado al ritmo del dedo.
        fun coloresDe(sp: Space?) = when {
            sp == null -> null
            sp.id == Space.PRIVATE_ID -> listOf(0xFF3A3A55.toInt())
            else -> sp.colors
        }
        val iEsp = spaces.indexOfFirst { it.id == space.id }
        FondoDeslizable(
            coloresDe(space).orEmpty(), coloresDe(spaces.getOrNull(iEsp - 1)), coloresDe(spaces.getOrNull(iEsp + 1)),
            arrastre = { drag }, arrastrando = arrastrando, ancho = rootSize.width, strength = 0.35f,
        )
        // Cambio de espacio: la cuadrícula nueva entra desde el lado hacia el que vas y la anterior sale por el otro
        // (un quinto del ancho, con fundido): se entiende la dirección sin cruzar la pantalla entera.
        androidx.compose.animation.AnimatedContent(
            targetState = space.id,
            transitionSpec = {
                val from = spaces.indexOfFirst { it.id == initialState }
                val to = spaces.indexOfFirst { it.id == targetState }
                val dir = if (to >= from) 1 else -1
                (androidx.compose.animation.slideInHorizontally(spring(0.9f, 380f, IntOffset.VisibilityThreshold)) { w -> dir * w / 5 } + fadeIn(tween(220, delayMillis = 40))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(spring(1f, 500f, IntOffset.VisibilityThreshold)) { w -> -dir * w / 5 } + fadeOut(tween(120)))
            },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                translationX = follow.value
                scaleX = pellizco.valor
                scaleY = pellizco.valor
            },
            label = "espacio",
        ) { sid -> SpaceGrid(store.spaceById(sid) ?: space) }

        // Velo de abajo: las tarjetas se funden antes de llegar a la barra en vez de chocar con ella.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(150.dp)
                // Con vidrio de verdad el velo es leve: las tarjetas deben verse pasar por detrás de la barra.
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, k.paper.copy(alpha = if (k.glassOn && LocalGlassHaze.current != null && vidrioRealDisponible()) 0.4f else 0.94f)))),
        )

        // Selector de espacios (emojis) encima de la barra, como el de Zen. Con muchos espacios se desliza a los
        // lados (con los bordes desvanecidos donde hay más) y siempre se acerca al espacio activo.
        if (spaces.size > 1) {
            SpaceSwitcher(spaces, space.id, onPick = { store.selectSpace(it) }, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp, start = 24.dp, end = 24.dp))
        }

        // Barra inferior: una sola cápsula de vidrio (+ · historial · el espacio resaltado · ✓), como una barra de
        // pestañas de iOS: el espacio activo va en su propia píldora más clara dentro de la cápsula.
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp).widthIn(max = 560.dp).fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            // Diseño liquid glass: tres piezas sueltas (como la barra del navegador).
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxHeight().glass(RoundedCornerShape(50), 18f).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BotonCapsula(Icons.Outlined.Add, "Nueva pestaña", onNewTab)
                BotonCapsula(Icons.Outlined.History, "Historial", onHistory)
            }
            Row(
                Modifier.weight(1f).fillMaxHeight().glass(RoundedCornerShape(50), 18f).clickable(onClick = onGroups)
                    .semantics { contentDescription = "Grupos de pestañas" }.padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // El nombre del espacio cambia con un deslizamiento corto en la misma dirección que la cuadrícula.
                androidx.compose.animation.AnimatedContent(
                    targetState = space,
                    transitionSpec = {
                        (fadeIn(tween(180, delayMillis = 40)) + androidx.compose.animation.slideInVertically(spring(0.9f, 500f, IntOffset.VisibilityThreshold)) { it / 2 }) togetherWith
                            (fadeOut(tween(100)) + androidx.compose.animation.slideOutVertically(spring(1f, 700f, IntOffset.VisibilityThreshold)) { -it / 2 })
                    },
                    contentKey = { it.id },
                    modifier = Modifier.weight(1f, fill = false),
                    label = "nombreEspacio",
                ) { sp ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sp.emoji + "  ", fontSize = 15.sp)
                        Text(
                            if (sp.id == Space.PRIVATE_ID) "Privada" else sp.name,
                            style = KazeType.headline, color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text("  ${store.pinned(sp.id).size + store.normal(sp.id).size}", style = KazeType.subhead, color = k.ink55, maxLines = 1)
                    }
                }
                Icon(Icons.Outlined.KeyboardArrowDown, null, tint = k.ink55, modifier = Modifier.size(18.dp))
            }
            Box(
                Modifier.fillMaxHeight().glass(RoundedCornerShape(50), 18f).padding(6.dp).clip(RoundedCornerShape(50)).background(k.ink)
                    .clickable(onClick = onDone).semantics { contentDescription = "Listo" }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Listo", style = KazeType.headline, color = k.paper) }
        }

        // Carpeta abierta: el velo se funde y la carpeta crece desde su tarjeta (y vuelve a ella al cerrarse).
        AnimatedVisibility(
            visible = openFolder != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(220, delayMillis = 40)),
        ) {
            var shown by remember { mutableStateOf(openFolder.orEmpty()) }
            LaunchedEffect(openFolder) { openFolder?.let { shown = it } }
            val p by transition.animateFloat(
                transitionSpec = {
                    if (targetState == androidx.compose.animation.EnterExitState.Visible) spring(0.86f, 380f, visibilityThreshold = 0.001f)
                    else tween(220, easing = CurvaSalida)
                },
                label = "carpeta",
            ) { if (it == androidx.compose.animation.EnterExitState.Visible) 1f else 0f }
            val center = Offset(rootSize.width / 2f, rootSize.height / 2f)
            val from = folderCenters[shown] ?: center
            FolderView(
                name = shown,
                tabs = store.folderTabs(space.id, shown),
                selectedId = store.selectedTabId,
                onOpen = { openFolder = null; onOpen(it) },
                onClose = onClose,
                onRename = { new -> store.renameFolder(space.id, shown, new); val n = new.trim().ifEmpty { shown }; folderCenters[shown]?.let { folderCenters[n] = it }; shown = n; openFolder = shown },
                onUngroup = { store.ungroup(space.id, shown); openFolder = null },
                onPin = { openFolder = null; pinGroup(store, app, space.id, shown) },
                onDismiss = { openFolder = null },
                spaceId = space.id,
                onTabMenu = onTabMenu,
                panel = Modifier.graphicsLayer {
                    val q = p.coerceIn(0f, 1.2f)
                    val s = 0.3f + 0.7f * q
                    scaleX = s; scaleY = s
                    translationX = (from.x - center.x) * (1f - q)
                    translationY = (from.y - center.y) * (1f - q)
                    alpha = (q * 2.5f).coerceIn(0f, 1f)
                },
            )
        }
    }
}

/** Fija todas las pestañas de un grupo de normales (quedan como grupo de fijadas, la carpeta de Zen). */
private fun pinGroup(store: app.kaze.browser.data.Store, app: app.kaze.browser.Kaze, spaceId: String, name: String) {
    if (store.pinGroup(spaceId, name).isNotEmpty()) app.ui.show("Grupo «$name» fijado")
}

private fun unpinGroup(store: app.kaze.browser.data.Store, app: app.kaze.browser.Kaze, spaceId: String, name: String) {
    if (store.unpinGroup(spaceId, name).isNotEmpty()) app.ui.show("Grupo «$name» desfijado")
}

/**
 * Menú de un grupo (mantener la etiqueta o la carpeta): fijar o desfijar el grupo entero, desagrupar y,
 * en la fila de pestañas, plegarlo o desplegarlo. Fijar conserva el grupo, así Zen lo ve como carpeta.
 */
@Composable
internal fun GroupMenu(
    expanded: Boolean, pinned: Boolean, onDismiss: () -> Unit, onPinToggle: () -> Unit, onUngroup: () -> Unit,
    foldLabel: String? = null, onFold: () -> Unit = {},
    title: String? = null,
    onNewTab: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onCopyLinks: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onBookmarkAll: (() -> Unit)? = null,
    onCloseAll: (() -> Unit)? = null,
) {
    val k = LocalKaze.current
    @Composable
    fun item(texto: String, icono: androidx.compose.ui.graphics.vector.ImageVector, color: Color = k.ink, accion: () -> Unit) =
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(texto, color = color) }, onClick = { onDismiss(); accion() },
            leadingIcon = { Icon(icono, null, tint = if (color == k.ink) k.ink70 else color) },
        )
    androidx.compose.material3.DropdownMenu(
        expanded, onDismiss,
        shape = RoundedCornerShape(20.dp), containerColor = k.paper,
    ) {
        if (title != null) Text(
            title, style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 240.dp),
        )
        if (foldLabel != null) item(foldLabel, Icons.Outlined.KeyboardArrowDown, accion = onFold)
        onNewTab?.let { item("Nueva pestaña en el grupo", Icons.Outlined.Add, accion = it) }
        onRename?.let { item("Renombrar", Icons.Outlined.DriveFileRenameOutline, accion = it) }
        if (onCopyLinks != null || onShare != null || onBookmarkAll != null) androidx.compose.material3.HorizontalDivider(color = k.separator)
        onCopyLinks?.let { item("Copiar enlaces", Icons.Outlined.ContentCopy, accion = it) }
        onShare?.let { item("Compartir grupo", Icons.Outlined.Share, accion = it) }
        onBookmarkAll?.let { item("Guardar todas en marcadores", Icons.Outlined.BookmarkAdd, accion = it) }
        androidx.compose.material3.HorizontalDivider(color = k.separator)
        item(if (pinned) "Desfijar grupo" else "Fijar grupo", Icons.Outlined.PushPin, accion = onPinToggle)
        item("Desagrupar", Icons.Outlined.FolderOff, accion = onUngroup)
        onCloseAll?.let {
            androidx.compose.material3.HorizontalDivider(color = k.separator)
            item("Cerrar todas las pestañas", Icons.Outlined.Close, if (k.isDark) SystemRedDark else SystemRed, it)
        }
    }
}

/**
 * Selector de espacios: emojis en una cápsula de vidrio. Si no caben, se desliza a los lados; los bordes se
 * desvanecen solo donde hay más espacios y, al cambiar de espacio, la fila se desplaza hasta dejarlo centrado.
 */
@Composable
private fun SpaceSwitcher(spaces: List<Space>, currentId: String, onPick: (String) -> Unit, modifier: Modifier) {
    val k = LocalKaze.current
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val active = spaces.indexOfFirst { it.id == currentId }
    LaunchedEffect(active, spaces.size) {
        if (active < 0) return@LaunchedEffect
        val vp = state.layoutInfo.viewportSize.width
        val item = with(density) { 38.dp.roundToPx() }
        state.animateScrollToItem(active, -(vp / 2 - item / 2).coerceAtLeast(0))
    }
    Box(modifier.glass(RoundedCornerShape(50))) {
        androidx.compose.foundation.lazy.LazyRow(
            state = state,
            modifier = Modifier
                .fadingEdges(state)
                .testTag("espacios"),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(spaces.size, key = { spaces[it].id }) { i ->
                val s = spaces[i]
                val on = s.id == currentId
                val bg by androidx.compose.animation.animateColorAsState(if (on) k.ink.copy(alpha = if (k.isDark) 0.16f else 0.08f) else Color.Transparent, spring(stiffness = 500f), label = "espacioFondo")
                val a by animateFloatAsState(if (on) 1f else 0.45f, spring(stiffness = 500f), label = "espacioAlfa")
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(bg).clickable { onPick(s.id) }
                        .semantics { contentDescription = s.name; selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.emoji, fontSize = 18.sp, modifier = Modifier.graphicsLayer { alpha = a })
                }
            }
        }
    }
}

/**
 * Fila de píldoras de temas: "Todas" + grupos, temas y sitios. La elegida se rellena con el
 * color de acento; la cuadrícula de abajo se filtra y las tarjetas se acomodan con resorte.
 */
@Composable
private fun TopicChips(
    filters: List<Topics.Filter>,
    selected: String?,
    total: Int,
    onPick: (String?) -> Unit,
    onGroup: () -> Unit,
) {
    val k = LocalKaze.current
    // Fichas de Arista: la elegida se rellena con la tinta.
    val fichas = listOf(Ficha<String?>(null, "Todas", total)) +
        filters.map { f ->
            // Las carpetas llevan su cuadrito de color (como en su tarjeta); los temas, su emoji.
            if (f.key.startsWith("g:")) Ficha<String?>(f.key, f.label, f.tabIds.size, descripcion = "Grupo ${f.label}", carpeta = folderColor(f.label))
            else Ficha<String?>(f.key, "${f.emoji} ${f.label}", f.tabIds.size, descripcion = "Tema ${f.label}")
        }
    FichasFila(
        fichas = fichas,
        actual = selected,
        alElegir = { key -> onPick(if (key != null && key == selected) null else key) },
        modifier = Modifier.testTag("temas"),
    ) {
        item(key = "group") {
            FichaBoton("✦ Crear grupos por tema", elegida = false, rol = androidx.compose.ui.semantics.Role.Button, onClick = onGroup)
        }
    }
}

/** Fijadas del grupo: mosaicos pequeños arriba, como las pestañas fijadas de Safari. */
@Composable
private fun PinnedStrip(tabs: List<Tab>, selectedId: String?, onOpen: (Tab) -> Unit, onMenu: (Tab) -> Unit, essential: Boolean = false) {
    val k = LocalKaze.current
    Text(
        if (essential) "Essentials" else "Fijadas", style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink55,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
    if (!essential) {
        PinnedGroups(tabs, selectedId, onOpen, onMenu)
        return
    }
    // Columnas según el ancho (4 en teléfono, más en tableta): los íconos no quedan perdidos en columnas enormes.
    androidx.compose.foundation.layout.BoxWithConstraints {
    val cols = maxOf(4, ((maxWidth + 8.dp) / 76.dp).toInt())
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tabs.chunked(cols).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    Box(
                        Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(14.dp))
                            .tap({ onOpen(t) }, { onMenu(t) }).semantics { contentDescription = t.displayTitle },
                        contentAlignment = Alignment.Center,
                    ) {
                        FaviconTile(t.pinnedUrl ?: t.url, 52.dp, 28.dp, selected = t.id == selectedId)
                        if (!essential) {
                            Icon(
                                Icons.Outlined.PushPin, null, tint = k.ink35,
                                modifier = Modifier.align(Alignment.Center).offset(24.dp, (-24).dp).size(11.dp),
                            )
                        }
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    }
}

/**
 * Fijadas del espacio: píldoras con ícono y nombre (como la lista de Zen). Las que están en un grupo van
 * dentro de su tarjeta de color, que se pliega o despliega al tocar la etiqueta (son las carpetas de Zen).
 *
 * Mantener y arrastrar una fijada: encima de otra fijada (un momento, hasta que vibra) crea un grupo con las
 * dos o la mete en el grupo de la otra; encima de un grupo la añade; fuera de los grupos la saca del suyo.
 * Mantener sin mover abre su menú. Funciona igual en las tres vistas (tarjetas, compacta y lista).
 */
@Composable
private fun PinnedGroups(tabs: List<Tab>, selectedId: String?, onOpen: (Tab) -> Unit, onMenu: (Tab) -> Unit) {
    val k = LocalKaze.current
    val store = LocalApp.current.store
    val haptics = LocalHapticFeedback.current
    val loose = tabs.filter { it.folder.isEmpty() }
    val groups = tabs.filter { it.folder.isNotEmpty() }.groupBy { it.folder }
    val open = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }

    // Arrastre: dónde está cada píldora y cada grupo en la pantalla, y qué hay bajo el dedo.
    val bounds = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hover by remember { mutableStateOf<String?>(null) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(hover) {
        ready = false
        val h = hover ?: return@LaunchedEffect
        // Sobre un grupo se suelta al instante; sobre otra fijada hay que esperar un momento (como las carpetas de iOS).
        if (!h.startsWith("t:")) { ready = true; return@LaunchedEffect }
        delay(450)
        ready = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    fun targetAt(p: Offset, self: Tab): String? {
        val hit = bounds.entries.filter { it.value.contains(p) }.map { it.key }
        return hit.firstOrNull { it.startsWith("t:") && it != "t:${self.id}" }
            ?: hit.firstOrNull { it.startsWith("g:") && it != "g:${self.folder}" }
            ?: hit.firstOrNull { it == "loose" && self.folder.isNotEmpty() }
    }
    fun reset() { dragId = null; hover = null; ready = false; dragOffset = Offset.Zero }
    fun drop(t: Tab) {
        val target = hover
        when {
            dragOffset.getDistance() < 24f -> onMenu(t)
            target == null -> Unit
            target == "loose" -> store.setFolder(listOf(t), "")
            target.startsWith("g:") -> store.setFolder(listOf(t), target.removePrefix("g:"))
            else -> store.tabById(target.removePrefix("t:"))?.let { other ->
                if (ready) {
                    store.setFolder(listOf(other, t), other.folder.ifEmpty { store.newFolderName(other.spaceId, TabKind.PINNED) })
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                } else {
                    // Soltar sin esperar: se pone en su lugar (y en su grupo, si la otra está en uno).
                    if (t.folder != other.folder) store.setFolder(listOf(t), other.folder)
                    store.moveBefore(t, other)
                }
            }
        }
        reset()
    }

    androidx.compose.foundation.layout.BoxWithConstraints {
        val cols = maxOf(2, ((maxWidth + 8.dp) / 220.dp).toInt())

        @Composable
        fun Chip(t: Tab, modifier: Modifier) {
            val key = "t:${t.id}"
            // Una píldora que sale de pantalla (grupo plegado, pestaña cerrada) deja de ser destino.
            androidx.compose.runtime.DisposableEffect(key) { onDispose { bounds.remove(key) } }
            val dragging = dragId == t.id
            val merge = hover == key && ready
            val scale by animateFloatAsState(if (merge) 0.92f else 1f, spring(0.55f, 500f), label = "fijada")
            val bg = when {
                merge -> k.accent.copy(alpha = 0.26f)
                t.id == selectedId -> k.accent.copy(alpha = 0.18f)
                else -> k.card
            }
            Row(
                modifier.height(44.dp)
                    .onGloballyPositioned { bounds[key] = it.boundsInRoot() }
                    .then(
                        if (dragging) Modifier.zIndex(10f).graphicsLayer {
                            // Sigue al dedo aunque el resto se acomode mientras tanto (sin saltos).
                            val now = bounds[key]?.topLeft ?: (dragStart - grab)
                            val at = dragStart + dragOffset - grab - now
                            translationX = at.x; translationY = at.y
                            scaleX = 1.06f; scaleY = 1.06f; shadowElevation = 22f; alpha = 0.96f
                            shape = RoundedCornerShape(50); clip = true
                        } else Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                    )
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .then(if (merge) Modifier.border(1.5.dp, k.accent, RoundedCornerShape(50)) else Modifier)
                    .clickable { onOpen(t) }
                    .pointerInput(t.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { local ->
                                grab = local
                                dragStart = (bounds[key]?.topLeft ?: Offset.Zero) + local
                                dragOffset = Offset.Zero
                                dragId = t.id
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, d ->
                                change.consume()
                                dragOffset += d
                                hover = targetAt(dragStart + dragOffset, t)
                            },
                            onDragEnd = { drop(t) },
                            onDragCancel = { reset() },
                        )
                    }
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = t.displayTitle },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Favicon(t.pinnedUrl ?: t.url, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(t.displayTitle, style = KazeType.subhead, color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        }

        @Composable
        fun Chips(list: List<Tab>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.chunked(cols).forEach { row ->
                Row(
                    Modifier.zIndex(if (row.any { it.id == dragId }) 1f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { t -> androidx.compose.runtime.key(t.id) { Chip(t, Modifier.weight(1f)) } }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Column {
            // Zona de las sueltas: soltar aquí una fijada de un grupo la saca del grupo.
            val looseTarget = hover == "loose"
            val fromGroup = tabs.firstOrNull { it.id == dragId }?.folder?.isNotEmpty() == true
            val looseBg by androidx.compose.animation.animateColorAsState(
                if (looseTarget) k.accent.copy(alpha = 0.12f) else Color.Transparent, spring(stiffness = 500f), label = "sueltas",
            )
            Box(
                Modifier.fillMaxWidth().zIndex(if (loose.any { it.id == dragId }) 1f else 0f)
                    .onGloballyPositioned { bounds["loose"] = it.boundsInRoot() }
                    .clip(RoundedCornerShape(22.dp))
                    .background(looseBg),
            ) {
                if (loose.isNotEmpty()) Chips(loose)
                // Sin sueltas, al arrastrar desde un grupo aparece (con un resorte) un sitio para sacarla.
                androidx.compose.animation.AnimatedVisibility(
                    visible = loose.isEmpty() && fromGroup,
                    enter = androidx.compose.animation.expandVertically(spring(0.85f, 500f)) + fadeIn(tween(160)),
                    exit = androidx.compose.animation.shrinkVertically(spring(0.85f, 500f)) + fadeOut(tween(120)),
                ) {
                    Box(
                        Modifier.padding(bottom = 8.dp).fillMaxWidth().height(44.dp).border(1.dp, k.ink.copy(alpha = 0.18f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("Suelta aquí para sacarla del grupo", style = KazeType.footnote, color = k.ink55) }
                }
            }
            groups.entries.forEachIndexed { gi, (name, list) ->
                androidx.compose.runtime.key("g:$name") {
                    val c = folderColor(name)
                    val gk = "g:$name"
                    androidx.compose.runtime.DisposableEffect(gk) { onDispose { bounds.remove(gk) } }
                    val target = hover == gk || list.any { hover == "t:${it.id}" && ready }
                    val expanded = open[name] ?: (list.any { it.id == selectedId })
                    val tint by androidx.compose.animation.animateColorAsState(
                        c.copy(alpha = if (target) 0.26f else if (k.isDark) 0.14f else 0.10f), spring(stiffness = 500f), label = "grupo",
                    )
                    Column(
                        Modifier.padding(top = if (gi == 0 && loose.isEmpty()) 0.dp else 8.dp)
                            .fillMaxWidth().zIndex(if (list.any { it.id == dragId }) 1f else 0f)
                            .onGloballyPositioned { bounds[gk] = it.boundsInRoot() }
                            .clip(RoundedCornerShape(18.dp)).background(tint)
                            .then(if (target) Modifier.border(1.5.dp, c, RoundedCornerShape(18.dp)) else Modifier)
                            .animateContentSize(spring(0.85f, 500f)).padding(6.dp),
                    ) {
                        // Tocar pliega o despliega; mantener abre el menú del grupo (Desfijar grupo, Desagrupar).
                        var menu by remember { mutableStateOf(false) }
                        val app = LocalApp.current
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).tap({ open[name] = !expanded }, { menu = true })
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .semantics { contentDescription = "Grupo $name, ${list.size} pestañas (mantén para ver opciones)" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GroupMenu(
                                menu, pinned = true, onDismiss = { menu = false },
                                onPinToggle = { unpinGroup(store, app, list.first().spaceId, name) },
                                onUngroup = { store.ungroup(list.first().spaceId, name, TabKind.PINNED) },
                            )
                            Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(c), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Folder, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(name, style = KazeType.body.copy(fontWeight = FontWeight.SemiBold), color = k.ink, maxLines = 1, modifier = Modifier.weight(1f))
                            // Vista previa: los íconos del grupo cuando está plegado.
                            if (!expanded) list.take(4).forEach { Favicon(it.pinnedUrl ?: it.url, 16.dp, Modifier.padding(start = 4.dp)) }
                            Text("  ${list.size}", style = KazeType.footnote, color = k.ink55)
                            val turn by animateFloatAsState(if (expanded) 180f else 0f, spring(0.85f, 400f), label = "flecha")
                            Icon(
                                Icons.Outlined.KeyboardArrowDown, null, tint = k.ink55,
                                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = turn },
                            )
                        }
                        if (expanded) { Spacer(Modifier.height(4.dp)); Chips(list) }
                    }
                }
            }
        }
    }
    // Lo que ya no se ve (cerradas, grupos plegados o que desaparecieron) no puede ser destino.
    val alive = (loose + groups.filter { (name, list) -> open[name] ?: list.any { it.id == selectedId } }.values.flatten())
        .map { "t:${it.id}" }.toSet() + groups.keys.map { "g:$it" } + "loose"
    androidx.compose.runtime.SideEffect { bounds.keys.filter { it !in alive }.forEach { bounds.remove(it) } }
}

@Composable
internal fun TabCard(
    compact: Boolean = false, tab: Tab, selected: Boolean, onOpen: () -> Unit, onMenu: () -> Unit, onClose: () -> Unit,
    drag: Modifier = Modifier, highlight: Boolean = false,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val scope = rememberCoroutineScope()
    val dx = remember { Animatable(0f) }
    // Al cerrar con ✕ la tarjeta se encoge un poco y se funde (rápido, acelera al salir) antes de irse.
    val gone = remember { Animatable(0f) }
    val close: () -> Unit = {
        scope.launch { gone.animateTo(1f, tween(170, easing = androidx.compose.animation.core.FastOutLinearInEasing)); onClose() }
    }
    var thumb by remember(tab.id) { mutableStateOf<Bitmap?>(app.thumbnails.cached(tab.id)) }
    val version = app.thumbnails.version.intValue
    LaunchedEffect(tab.id, version) {
        thumb = withContext(Dispatchers.IO) { app.thumbnails.load(tab.id) }
    }

    Column(
        Modifier
            .zoomSource(tab.id)
            .fx("tilt") { inclinar(8f) }.fx("magiccard") { foco() }.fx("glare") { destello() }
            .offset { IntOffset(dx.value.roundToInt(), 0) }
            .graphicsLayer {
                alpha = (1f - (abs(dx.value) / 600f).coerceIn(0f, 0.7f)) * (1f - gone.value)
                val s = 1f - 0.08f * gone.value
                scaleX = s; scaleY = s
            }
            // Deslizar a un lado cierra la pestaña: basta con pasar 160 px o lanzarla rápido; la tarjeta sigue con
            // la velocidad del dedo (resorte con velocidad inicial) y, si no llega, vuelve a su sitio igual.
            .pointerInput(tab.id) {
                val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking(); total = 0f },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().x
                        val fling = abs(v) > 1400f && (v > 0) == (dx.value > 0)
                        if (abs(dx.value) > 160 || fling) {
                            val dir = if ((if (fling) v else dx.value) > 0) 1f else -1f
                            scope.launch { dx.animateTo(dir * 1100f, spring(1f, 320f), initialVelocity = v); onClose() }
                        } else scope.launch { dx.animateTo(0f, spring(0.8f, 500f), initialVelocity = v) }
                    },
                    onDragCancel = { scope.launch { dx.animateTo(0f, spring(0.8f, 500f)) } },
                ) { change, d ->
                    change.consume()
                    total += d
                    tracker.addPosition(change.uptimeMillis, Offset(total, 0f))
                    scope.launch { dx.snapTo(dx.value + d) }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                // En tableta la pantalla es apaisada: la vista previa también (se ve completa y nítida).
                .aspectRatio(if (LocalApp.current.ui.tablet) 1.3f else if (compact) 0.68f else 0.74f)
                .card(k.cardShape)
                .then(if (selected) Modifier.border(3.dp, k.accent, k.cardShape) else Modifier.border(0.5.dp, k.rim, k.cardShape))
                .then(if (highlight) Modifier.border(3.dp, k.accent, k.cardShape) else Modifier)
                .then(drag)
                .tap(onOpen),
        ) {
            val b = thumb
            when {
                b != null && !tab.isStart -> Image(
                    b.asImageBitmap(), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize().clip(k.cardShape),
                )
                else -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (tab.isStart) {
                        // Solo el ícono: el título "Página de inicio" ya va debajo de la tarjeta.
                        Icon(Icons.Outlined.Home, null, tint = k.accent, modifier = Modifier.size(34.dp))
                    } else {
                        FaviconTile(tab.url, 56.dp, 32.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(Urls.displayHost(tab.url), style = KazeType.footnote, color = k.ink55, maxLines = 1)
                    }
                }
            }
            // Título en una etiqueta de vidrio sobre la miniatura (como el diseño).
            Row(
                Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)).background(k.card).padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!tab.isStart) {
                    Favicon(tab.url, 14.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    tab.displayTitle, style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp).size(26.dp).clip(CircleShape).background(k.card).clickable(onClick = close)
                    .semantics { contentDescription = "Cerrar pestaña" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.Close, null, tint = k.ink70, modifier = Modifier.size(15.dp)) }
        }
    }
}

/** Fila de la vista de lista: ícono, título, sitio y cerrar. */
@Composable
private fun TabRow(tab: Tab, selected: Boolean, onOpen: () -> Unit, onMenu: () -> Unit, onClose: () -> Unit, drag: Modifier = Modifier) {
    val k = LocalKaze.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).card(RoundedCornerShape(16.dp))
            .then(if (selected) Modifier.border(2.dp, k.accent, RoundedCornerShape(16.dp)) else Modifier)
            .then(drag).tap(onOpen).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tab.isStart) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Home, null, tint = k.accent, modifier = Modifier.size(24.dp))
            }
        } else FaviconTile(tab.url, 38.dp, 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tab.displayTitle, style = KazeType.body.copy(fontWeight = FontWeight.Medium), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!tab.isStart) Text(Urls.displayHost(tab.url), style = KazeType.footnote, color = k.ink55, maxLines = 1)
        }
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onClose).semantics { contentDescription = "Cerrar pestaña" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Close, null, tint = k.ink55, modifier = Modifier.size(17.dp)) }
    }
}

/**
 * Menú completo de una carpeta: nueva pestaña dentro, renombrar, copiar o compartir sus enlaces, guardarlas en
 * marcadores, fijar el grupo, desagrupar y cerrar todas. Lo usan la tarjeta de la carpeta y la carpeta abierta.
 */
@Composable
private fun FolderMenu(
    expanded: Boolean, onDismiss: () -> Unit, spaceId: String, name: String, tabs: List<Tab>,
    onOpenTab: (Tab) -> Unit, onCloseTab: (Tab) -> Unit, onPin: () -> Unit, onUngroup: () -> Unit,
    onRename: (() -> Unit)? = null,
) {
    val app = LocalApp.current
    val store = app.store
    val context = androidx.compose.ui.platform.LocalContext.current
    val links = tabs.filter { !it.isStart && it.url.startsWith("http") }
    fun texto() = links.joinToString("\n") { "${it.displayTitle}\n${it.url}" }
    GroupMenu(
        expanded, pinned = false, onDismiss = onDismiss, onPinToggle = onPin, onUngroup = onUngroup,
        title = "$name · ${tabs.size} ${if (tabs.size == 1) "pestaña" else "pestañas"}",
        onNewTab = {
            val t = store.newTab(Urls.START, spaceId = spaceId, after = tabs.lastOrNull())
            store.setFolder(listOf(t), name)
            onOpenTab(t)
        },
        onRename = onRename,
        onCopyLinks = if (links.isEmpty()) null else ({
            ClipboardBridge.copy?.invoke(links.joinToString("\n") { it.url })
            app.ui.show("${links.size} enlaces copiados")
        }),
        onShare = if (links.isEmpty()) null else ({
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_SUBJECT, name).putExtra(android.content.Intent.EXTRA_TEXT, texto())
            runCatching { context.startActivity(android.content.Intent.createChooser(send, "Compartir «$name»")) }
        }),
        onBookmarkAll = if (links.isEmpty()) null else ({
            links.forEach { app.db.addBookmark(it.url, it.displayTitle) }
            app.ui.show("${links.size} pestañas guardadas en marcadores")
        }),
        onCloseAll = {
            val n = tabs.size
            tabs.toList().forEach(onCloseTab)
            app.ui.show("Grupo «$name» cerrado ($n)")
        },
    )
}

/**
 * Carpeta en la vista de pestañas: sus pestañas apiladas como tarjetas (la de delante con su miniatura y las de
 * atrás asomando arriba), sobre un fondo suave del color del grupo, y debajo el nombre como el de una pestaña.
 */
@Composable
private fun FolderCard(
    name: String, tabs: List<Tab>, list: Boolean, highlight: Boolean, modifier: Modifier = Modifier,
    spaceId: String = "", onOpenTab: (Tab) -> Unit = {}, onCloseTab: (Tab) -> Unit = {},
    onPin: () -> Unit = {}, onUngroup: () -> Unit = {}, onOpen: () -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val color = folderColor(name)
    // Mantener la carpeta abre su menú.
    var menu by remember { mutableStateOf(false) }
    val menuView: @Composable () -> Unit = {
        FolderMenu(menu, { menu = false }, spaceId, name, tabs, onOpenTab, onCloseTab, onPin, onUngroup)
    }
    if (list) {
        Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).card(RoundedCornerShape(16.dp))
                .then(if (highlight) Modifier.border(2.dp, k.accent, RoundedCornerShape(16.dp)) else Modifier)
                .tap(onOpen, { menu = true }).padding(horizontal = 10.dp, vertical = 10.dp)
                .semantics { contentDescription = "Grupo $name, ${tabs.size} pestañas (mantén para ver opciones)" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Folder, null, tint = color, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = KazeType.body.copy(fontWeight = FontWeight.SemiBold), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tabs.take(3).joinToString(" · ") { Urls.displayHost(it.url).ifBlank { it.displayTitle } }, style = KazeType.footnote, color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(RoundedCornerShape(50)).background(k.ink12).padding(horizontal = 9.dp, vertical = 3.dp)) {
                Text("${tabs.size}", style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink70)
            }
            menuView()
        }
        return
    }
    val shown = tabs.take(3)
    val capa = 9.dp
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(if (app.ui.tablet) 1.3f else 0.74f).clip(k.cardShape)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(color.copy(alpha = if (k.isDark) 0.30f else 0.22f), color.copy(alpha = if (k.isDark) 0.12f else 0.08f))))
                .border(if (highlight) 3.dp else 0.5.dp, if (highlight) k.accent else color.copy(alpha = 0.30f), k.cardShape)
                .tap(onOpen, { menu = true })
                .padding(start = 9.dp, end = 9.dp, bottom = 9.dp, top = 8.dp + capa * (shown.size - 1).coerceAtLeast(0))
                .semantics { contentDescription = "Grupo $name, ${tabs.size} pestañas (mantén para ver opciones)" },
        ) {
            menuView()
            // De atrás hacia delante: cada capa de atrás es un poco más chica, sube y se oscurece apenas.
            shown.indices.reversed().forEach { d ->
                val t = shown[d]
                // Como las tarjetas sueltas: de memoria si está, y si no (tras reiniciar la app) del disco.
                var thumb by remember(t.id) { mutableStateOf<Bitmap?>(app.thumbnails.cached(t.id)) }
                val version = app.thumbnails.version.intValue
                LaunchedEffect(t.id, version) { thumb = withContext(Dispatchers.IO) { app.thumbnails.load(t.id) } }
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            val s = 1f - 0.07f * d
                            scaleX = s; scaleY = s
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                            translationY = -capa.toPx() * d
                        }
                        .shadow(if (d == 0) 6.dp else 2.dp, RoundedCornerShape(14.dp), clip = false)
                        .clip(RoundedCornerShape(14.dp)).background(k.card)
                        .border(0.5.dp, k.rim, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val foto = thumb
                    if (foto != null && !t.isStart) Image(foto.asImageBitmap(), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
                    else if (t.isStart) Icon(Icons.Outlined.Home, null, tint = k.ink35, modifier = Modifier.size(26.dp))
                    else FaviconTile(t.url, 44.dp, 26.dp)
                    if (d > 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.05f * d)))
                }
            }
            // Cuántas más hay detrás de las que se ven.
            if (tabs.size > shown.size) Box(
                Modifier.align(Alignment.BottomEnd).padding(7.dp).clip(RoundedCornerShape(50)).background(k.paper.copy(alpha = 0.9f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) { Text("+${tabs.size - shown.size}", style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink70) }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(color), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Folder, null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(name, style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Text("  ${tabs.size}", style = KazeType.footnote, color = k.ink55)
        }
    }
}

/** Color estable para cada carpeta, a partir de su nombre. */
internal fun folderColor(name: String): Color {
    val palette = listOf(0xFF7C6CF6, 0xFF3BA7F5, 0xFF2DB89A, 0xFFF0A23B, 0xFFE8618C, 0xFF9B7CF6, 0xFF5AC8FA)
    return Color(palette[(name.hashCode() and 0x7fffffff) % palette.size])
}

/** Carpeta abierta: cabecera con nombre editable y opciones, acciones rápidas y sus pestañas. */
@Composable
private fun FolderView(
    name: String, tabs: List<Tab>, selectedId: String?, onOpen: (Tab) -> Unit, onClose: (Tab) -> Unit,
    onRename: (String) -> Unit, onUngroup: () -> Unit, onDismiss: () -> Unit, onPin: () -> Unit = {}, panel: Modifier = Modifier,
    spaceId: String = "", onTabMenu: (Tab) -> Unit = {},
) {
    val k = LocalKaze.current
    val color = folderColor(name)
    var text by remember(name) { mutableStateOf(name) }
    var menu by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    fun salir() { if (text != name) onRename(text); onDismiss() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { salir() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth().heightIn(max = 680.dp)
                .then(panel)
                .glass(RoundedCornerShape(28.dp), 24f, opacidadMin = 0.9f) // vidrio: la rejilla se ve desenfocada detrás
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Folder, null, tint = color, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    BasicTextField(
                        value = text, onValueChange = { text = it.take(40) }, singleLine = true,
                        textStyle = KazeType.title2.copy(color = k.ink), cursorBrush = SolidColor(k.accent),
                        keyboardActions = KeyboardActions(onDone = { onRename(text) }),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                    Text("${tabs.size} ${if (tabs.size == 1) "pestaña" else "pestañas"}", style = KazeType.footnote, color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(k.ink12).clickable { menu = true }.semantics { contentDescription = "Opciones del grupo" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.MoreHoriz, null, tint = k.ink, modifier = Modifier.size(20.dp))
                    FolderMenu(menu, { menu = false }, spaceId, name, tabs, onOpen, onClose, onPin, onUngroup, onRename = { focus.requestFocus() })
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(k.ink12).clickable { salir() }.semantics { contentDescription = "Cerrar carpeta" },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Close, null, tint = k.ink, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(14.dp))
            // Acciones rápidas del grupo.
            val app = LocalApp.current
            // Alto intrínseco: AccionRedonda llena el alto de su fila; sin esto se comía la carpeta y la rejilla quedaba vacía.
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccionRedonda(Icons.Outlined.Add, "Nueva", Modifier.weight(1f)) {
                    val t = app.store.newTab(Urls.START, spaceId = spaceId, after = tabs.lastOrNull())
                    app.store.setFolder(listOf(t), name)
                    onOpen(t)
                }
                AccionRedonda(Icons.Outlined.PushPin, "Fijar", Modifier.weight(1f)) { onPin() }
                AccionRedonda(Icons.Outlined.FolderOff, "Desagrupar", Modifier.weight(1f)) { onUngroup() }
                AccionRedonda(Icons.Outlined.Close, "Cerrar todas", Modifier.weight(1f), peligro = true) {
                    tabs.toList().forEach(onClose); onDismiss()
                }
            }
            Spacer(Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
            ) {
                itemsIndexed(tabs, key = { _, t -> t.id }) { i, t ->
                    Box(Modifier.animateItem(fadeInSpec = tween(200), placementSpec = spring(0.85f, 380f, IntOffset.VisibilityThreshold), fadeOutSpec = tween(150)).staggerIn(i, true)) {
                        TabCard(tab = t, selected = t.id == selectedId, onOpen = { onOpen(t) }, onMenu = { onTabMenu(t) }, onClose = { onClose(t) })
                    }
                }
            }
        }
    }
}


/**
 * Entrada escalonada: sube 16 dp y aparece con una curva que frena al final (ease-out fuerte).
 * Solo mientras la vista se está abriendo; las tarjetas que aparecen al desplazar no esperan.
 * Con "Quitar animaciones" de Android la duración es 0 y se muestran al instante.
 */
@Composable
private fun Modifier.staggerIn(index: Int, active: Boolean): Modifier {
    val p = remember { androidx.compose.animation.core.Animatable(if (active) 0f else 1f) }
    LaunchedEffect(Unit) {
        // Sin animaciones (Fyx o Android) no se espera la ráfaga: aparecen al instante.
        if (Movimiento.reduced) { p.snapTo(1f); return@LaunchedEffect }
        if (p.value < 1f) {
            // Arista: escalonado corto (35 ms entre tarjetas), sube 12 dp con la curva de salida.
            kotlinx.coroutines.delay(35L * index.coerceIn(0, 8))
            p.animateTo(1f, tween(300, easing = CurvaSalida))
        }
    }
    return graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 12.dp.toPx()
    }
}

/**
 * Desvanece los bordes de una fila deslizable solo donde hay más contenido (como la fila de temas de Safari).
 * Se dibuja con una máscara en una capa propia: no cambia el diseño ni recalcula nada al desplazarse.
 */
internal fun Modifier.fadingEdges(state: androidx.compose.foundation.lazy.LazyListState, edge: androidx.compose.ui.unit.Dp = 28.dp): Modifier =
    this.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val w = (edge.toPx() / size.width).coerceAtMost(0.4f)
            val l = if (state.canScrollBackward) w else 0f
            val r = if (state.canScrollForward) w else 0f
            if (l == 0f && r == 0f) return@drawWithContent
            drawRect(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0f to (if (l > 0f) Color.Transparent else Color.Black), l to Color.Black,
                    (1f - r) to Color.Black, 1f to (if (r > 0f) Color.Transparent else Color.Black),
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }


/** Botón redondo dentro de la cápsula de abajo; [relleno] = la acción principal (✓), en tinta y no en color. */
@Composable
private fun BotonCapsula(icono: androidx.compose.ui.graphics.vector.ImageVector, descripcion: String, onClick: () -> Unit, relleno: Boolean = false) {
    val k = LocalKaze.current
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.size(40.dp).pulsar(source, 0.88f).clip(CircleShape).then(if (relleno) Modifier.background(k.ink) else Modifier)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) { Icon(icono, null, tint = if (relleno) k.paper else k.ink, modifier = Modifier.size(if (relleno) 24.dp else 22.dp)) }
}


/** Espacios ya ordenados solos en esta sesión: tras un Deshacer no se vuelven a agrupar hasta reabrir Fyx. */
private object OrdenAutomatico {
    val hechos = HashSet<String>()
}


/** Desde cuántas pestañas sueltas se separan por fecha de uso. */
private const val SueltasParaFechas = 24

/** Secciones por fecha de último uso, de la más reciente a la más vieja. */
private object Fechas {
    data class Encabezado(val orden: Int, val n: Int) {
        val titulo get() = NOMBRES[orden]
    }

    private val NOMBRES = listOf("Hoy", "Ayer", "Esta semana", "Este mes", "Más antiguas")

    /** 0 = hoy … 4 = hace más de un mes (por días de calendario, no por horas). */
    fun seccion(cuando: Long): Int {
        val c = java.util.Calendar.getInstance()
        c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0)
        val hoy = c.timeInMillis
        val dia = 24L * 60 * 60 * 1000
        return when {
            cuando >= hoy -> 0
            cuando >= hoy - dia -> 1
            cuando >= hoy - 6 * dia -> 2
            cuando >= hoy - 30 * dia -> 3
            else -> 4
        }
    }
}
