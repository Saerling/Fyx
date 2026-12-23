/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.sheets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import app.kaze.browser.engine.PdfDoc
import app.kaze.browser.ui.components.GlassCircle
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/** Una coincidencia de la búsqueda: página y rectángulos (en puntos del PDF). */
private class Hallazgo(val page: Int, val rects: List<RectF>)

/** Colores invertidos para leer de noche: el blanco pasa a casi negro y el negro a gris claro. */
private val Noche = ColorFilter.colorMatrix(
    ColorMatrix(floatArrayOf(-0.9f, 0f, 0f, 0f, 235f, 0f, -0.9f, 0f, 0f, 235f, 0f, 0f, -0.9f, 0f, 235f, 0f, 0f, 0f, 1f, 0f)),
)

/**
 * Visor de PDF propio, al estilo de Safari: las páginas como hojas con sombra sobre un fondo suave, barra de
 * vidrio arriba (cerrar, nombre, "Descargar" a la vista, más opciones) y una píldora "2 de 5" abajo.
 * Opciones: buscar texto (Android 15+), ir a una página, miniaturas, modo noche, compartir, imprimir y abrir
 * con otra app. Pellizcar o tocar dos veces acerca. Usa el PdfRenderer de Android: sin motor web, y cada
 * página se dibuja solo cuando se ve.
 */
@Composable
fun PdfViewer(doc: PdfDoc, onChange: (PdfDoc) -> Unit, onDismiss: (() -> Unit)?, bottomInset: Dp = 0.dp) {
    val context = LocalContext.current
    val app = LocalApp.current
    val k = LocalKaze.current
    val scope = rememberCoroutineScope()

    // Un solo hilo: PdfRenderer no admite dos páginas abiertas a la vez.
    val hilo = remember(doc.uri) { Executors.newSingleThreadExecutor { r -> Thread(r, "fyx-pdf") }.asCoroutineDispatcher() }
    val pdf by produceState<Result<PdfRenderer>?>(null, doc.uri) {
        value = withContext(hilo) {
            runCatching {
                val fd = context.contentResolver.openFileDescriptor(Uri.parse(doc.uri), "r") ?: error("sin archivo")
                PdfRenderer(fd)
            }
        }
    }
    DisposableEffect(doc.uri) {
        onDispose {
            val r = pdf?.getOrNull()
            hilo.executor.execute { runCatching { r?.close() } }
            hilo.close() // termina después de cerrar el PDF
        }
    }
    val renderer = pdf?.getOrNull()
    val total = renderer?.pageCount ?: 0

    var night by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var thumbs by remember { mutableStateOf(false) }
    var goTo by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    // Búsqueda
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hallazgos by remember { mutableStateOf<List<Hallazgo>>(emptyList()) }
    var hIdx by remember { mutableIntStateOf(0) }
    var buscando by remember { mutableStateOf(false) }
    val canSearch = Build.VERSION.SDK_INT >= 35

    val list = rememberLazyListState()
    var scale by remember(doc.uri) { mutableFloatStateOf(1f) }
    var offset by remember(doc.uri) { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(Size.Zero) }
    val zoom = rememberTransformableState { z, pan, _ ->
        scale = (scale * z).coerceIn(1f, 4f)
        val maxX = area.width * (scale - 1) / 2
        val maxY = area.height * (scale - 1) / 2
        offset = if (scale == 1f) Offset.Zero
        else Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
    }
    val pagina by remember {
        derivedStateOf {
            (list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > 200) 1 else 0)
                .coerceAtMost((total - 1).coerceAtLeast(0)) + 1
        }
    }

    // Ampliado, las páginas que asoman en la pantalla se dibujan al doble: nítidas, y las demás no gastan esa memoria.
    val ampliadas by remember(doc.uri) {
        derivedStateOf {
            if (scale <= 1f || area.height <= 0f) return@derivedStateOf emptySet<Int>()
            val medio = area.height / 2
            val arriba = medio + (-medio - offset.y) / scale
            val abajo = medio + (medio - offset.y) / scale
            val info = list.layoutInfo
            info.visibleItemsInfo.filter {
                val y = it.offset - info.viewportStartOffset
                y < abajo && y + it.size > arriba
            }.map { it.index }.toSet()
        }
    }

    fun irA(page: Int) {
        scale = 1f; offset = Offset.Zero
        scope.launch { list.animateScrollToItem(page.coerceIn(0, (total - 1).coerceAtLeast(0))) }
    }
    fun cerrarBusqueda() { searching = false; hallazgos = emptyList(); query = "" }
    fun buscar() {
        val r = renderer ?: return
        val q = query.trim()
        if (q.isEmpty()) { hallazgos = emptyList(); return }
        buscando = true
        scope.launch {
            val found = withContext(hilo) { if (Build.VERSION.SDK_INT >= 35) searchAll(r, q) else emptyList() }
            hallazgos = found; hIdx = 0; buscando = false
            found.firstOrNull()?.let { irA(it.page) }
        }
    }

    // En una pestaña, "atrás" solo cierra la búsqueda o quita el zoom; lo demás lo maneja el navegador.
    BackHandler(enabled = searching || scale > 1f || onDismiss != null) {
        when {
            searching -> cerrarBusqueda()
            scale > 1f -> { scale = 1f; offset = Offset.Zero }
            else -> onDismiss?.invoke()
        }
    }

    val fondo = if (k.isDark || night) Color(0xFF1C1C1E) else Color(0xFFEDEDF0)
    Box(Modifier.fillMaxSize().background(fondo)) {
        when (val r = pdf) {
            null -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = k.accent, strokeWidth = 2.5.dp)
            else -> r.fold(
                onSuccess = { rend ->
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val anchoPx = with(LocalDensity.current) { (maxWidth - 32.dp).toPx() }
                        val actual = hallazgos.getOrNull(hIdx)
                        LazyColumn(
                            state = list,
                            // Con zoom la lista no se desplaza: el dedo mueve la hoja ampliada.
                            userScrollEnabled = scale == 1f,
                            modifier = Modifier.fillMaxSize()
                                .pointerInput(doc.uri) {
                                    detectTapGestures(onDoubleTap = { p ->
                                        if (scale > 1f) { scale = 1f; offset = Offset.Zero }
                                        else { scale = 2.2f; offset = Offset((size.width / 2f - p.x) * 1.2f, (size.height / 2f - p.y) * 1.2f) }
                                    })
                                }
                                .transformable(zoom, canPan = { scale > 1f })
                                .onSizeChanged { area = it.toSize() }
                                .graphicsLayer {
                                    scaleX = scale; scaleY = scale
                                    translationX = offset.x; translationY = offset.y
                                },
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 76.dp, bottom = 104.dp + bottomInset),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(rend.pageCount) { i ->
                                Pagina(
                                    rend, i, anchoPx, hilo, night,
                                    marks = hallazgos.filter { it.page == i }.flatMap { it.rects },
                                    current = actual?.takeIf { it.page == i }?.rects.orEmpty(),
                                    accent = k.accent, nitida = i in ampliadas,
                                )
                            }
                        }
                    }
                },
                onFailure = { e ->
                    Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = k.ink35, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.size(12.dp))
                        Text(
                            if (e is SecurityException) "Este PDF tiene contraseña" else "No se pudo abrir este PDF",
                            style = KazeType.headline, color = k.ink, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("Puedes abrirlo con otra app.", style = KazeType.footnote, color = k.ink55, textAlign = TextAlign.Center)
                        Spacer(Modifier.size(16.dp))
                        TextPill("Abrir con otra app", k.accent) { abrirFuera(context, doc) }
                    }
                },
            )
        }

        // ── Barra de arriba ──
        Row(
            Modifier.fillMaxWidth().then(if (onDismiss != null) Modifier.statusBarsPadding() else Modifier).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onDismiss != null || searching) {
                GlassCircle(Icons.Outlined.Close, if (searching) "Cerrar búsqueda" else "Cerrar", size = 42.dp, onClick = { if (searching) cerrarBusqueda() else onDismiss?.invoke() })
                Spacer(Modifier.width(8.dp))
            }
            if (searching) {
                BarraBusqueda(
                    query, { query = it }, onGo = ::buscar,
                    resultado = when {
                        buscando -> "…"
                        hallazgos.isEmpty() -> ""
                        else -> "${hIdx + 1}/${hallazgos.size}"
                    },
                    onPrev = { if (hallazgos.isNotEmpty()) { hIdx = (hIdx - 1 + hallazgos.size) % hallazgos.size; irA(hallazgos[hIdx].page) } },
                    onNext = { if (hallazgos.isNotEmpty()) { hIdx = (hIdx + 1) % hallazgos.size; irA(hallazgos[hIdx].page) } },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(
                    Modifier.weight(1f).glass(RoundedCornerShape(21.dp), 10f).padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        doc.name.removeSuffix(".pdf").removeSuffix(".PDF"),
                        style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = k.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (renderer == null) "PDF" else "PDF · $total ${if (total == 1) "página" else "páginas"}",
                        style = KazeType.caption, color = k.ink55, maxLines = 1,
                    )
                }
                Spacer(Modifier.width(8.dp))
                // Descargar, siempre a la vista; ya guardado, una marca.
                Row(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (doc.saved) k.ink12 else k.accent)
                        .clickable(enabled = !doc.saved && !saving) {
                            saving = true
                            app.downloads.keep(doc) { saving = false; onChange(it) }
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val c = if (doc.saved) k.ink else Color.White
                    if (saving) CircularProgressIndicator(Modifier.size(16.dp), color = c, strokeWidth = 2.dp)
                    else Icon(if (doc.saved) Icons.Outlined.Check else Icons.Outlined.Download, null, tint = c, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (doc.saved) "Guardado" else "Descargar", style = KazeType.footnote.copy(fontWeight = FontWeight.SemiBold), color = c)
                }
                Spacer(Modifier.width(8.dp))
                Box {
                    GlassCircle(Icons.Outlined.MoreHoriz, "Más opciones", size = 42.dp) { menu = true }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        Opcion("Buscar en el PDF", Icons.Outlined.Search, enabled = canSearch && renderer != null) { menu = false; searching = true }
                        Opcion("Ir a la página…", Icons.Outlined.Tag, enabled = total > 1) { menu = false; goTo = true }
                        Opcion("Miniaturas", Icons.Outlined.GridView, enabled = total > 1) { menu = false; thumbs = true }
                        Opcion(if (night) "Colores normales" else "Modo noche", if (night) Icons.Outlined.LightMode else Icons.Outlined.DarkMode) { menu = false; night = !night }
                        Opcion("Compartir", Icons.Outlined.Share) { menu = false; compartir(context, doc) }
                        Opcion("Imprimir", Icons.Outlined.Print, enabled = renderer != null) { menu = false; imprimir(context, doc) }
                        Opcion("Abrir con otra app", Icons.AutoMirrored.Outlined.OpenInNew) { menu = false; abrirFuera(context, doc) }
                    }
                }
            }
        }

        // ── Píldora de página: aparece al moverse; tocarla deja ir a una página ──
        var visible by remember { mutableStateOf(true) }
        LaunchedEffect(pagina, list.isScrollInProgress) {
            visible = true
            if (!list.isScrollInProgress) { delay(2200); visible = false }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp + bottomInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(visible && total > 1, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    "$pagina de $total",
                    style = KazeType.footnote.copy(fontWeight = FontWeight.Medium), color = k.ink,
                    modifier = Modifier.glass(RoundedCornerShape(50), 10f).clip(RoundedCornerShape(50)).clickable { goTo = true }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
        if (total > 1) {
            GlassCircle(
                Icons.Outlined.GridView, "Miniaturas", size = 42.dp,
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 16.dp + bottomInset),
            ) { thumbs = true }
        }
    }

    if (thumbs && renderer != null) {
        KazeSheet({ thumbs = false }) {
            SheetTitle("Páginas", "Listo") { thumbs = false }
            LazyVerticalGrid(
                GridCells.Adaptive(104.dp),
                Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(total) { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { thumbs = false; irA(i) }) {
                        Miniatura(renderer, i, hilo, night, selected = i + 1 == pagina, accent = k.accent)
                        Spacer(Modifier.size(6.dp))
                        Text("${i + 1}", style = KazeType.caption, color = if (i + 1 == pagina) k.accent else k.ink55)
                    }
                }
            }
        }
    }

    if (goTo) {
        var text by remember { mutableStateOf("") }
        val ok = text.toIntOrNull()?.takeIf { it in 1..total }
        AlertDialog(
            onDismissRequest = { goTo = false },
            title = { Text("Ir a la página") },
            text = {
                OutlinedTextField(
                    text, { text = it.filter(Char::isDigit).take(5) }, singleLine = true,
                    placeholder = { Text("1 a $total") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { ok?.let { goTo = false; irA(it - 1) } }),
                )
            },
            confirmButton = { TextButton({ ok?.let { goTo = false; irA(it - 1) } }, enabled = ok != null) { Text("Ir") } },
            dismissButton = { TextButton({ goTo = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Opcion(text: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, leadingIcon = { Icon(icon, null) }, enabled = enabled, onClick = onClick)
}

@Composable
private fun BarraBusqueda(
    query: String, onQuery: (String) -> Unit, onGo: () -> Unit, resultado: String,
    onPrev: () -> Unit, onNext: () -> Unit, modifier: Modifier,
) {
    val k = LocalKaze.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        modifier.glass(RoundedCornerShape(21.dp), 10f).heightIn(min = 42.dp).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = k.ink55, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Buscar en el PDF", style = KazeType.subhead, color = k.ink35)
            BasicTextField(
                query, onQuery, singleLine = true,
                textStyle = KazeType.subhead.copy(color = k.ink),
                cursorBrush = SolidColor(k.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onGo() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (resultado.isNotEmpty()) Text(resultado, style = KazeType.footnote, color = k.ink55, modifier = Modifier.padding(horizontal = 6.dp))
        Icon(Icons.Outlined.KeyboardArrowUp, "Anterior", tint = k.ink, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(50)).clickable(onClick = onPrev).padding(6.dp))
        Icon(Icons.Outlined.KeyboardArrowDown, "Siguiente", tint = k.ink, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(50)).clickable(onClick = onNext).padding(6.dp))
    }
}

/** Busca [q] en todas las páginas. Llamar en el hilo del PDF. */
@RequiresApi(35)
private fun searchAll(r: PdfRenderer, q: String): List<Hallazgo> {
    val out = ArrayList<Hallazgo>()
    for (i in 0 until r.pageCount) {
        runCatching { r.openPage(i).use { p -> p.searchText(q).forEach { m -> out += Hallazgo(i, m.bounds) } } }
    }
    return out
}

/** Una hoja: blanca, con esquinas suaves y sombra; mientras se dibuja, un hueco del mismo tamaño. */
@Composable
private fun Pagina(
    renderer: PdfRenderer, index: Int, anchoPx: Float, hilo: CoroutineDispatcher, night: Boolean,
    marks: List<RectF>, current: List<RectF>, accent: Color, nitida: Boolean,
) {
    // Tamaño de la página en puntos del PDF (para la proporción y para marcar lo encontrado).
    val pts by produceState(Size(595f, 842f), renderer, index) {
        value = withContext(hilo) {
            runCatching { renderer.openPage(index).use { Size(it.width.toFloat(), it.height.toFloat()) } }.getOrDefault(Size(595f, 842f))
        }
    }
    val bmp by produceState<Bitmap?>(null, renderer, index, anchoPx) {
        // Al ancho en que se ve: recorrer un PDF largo gasta la cuarta parte de memoria.
        value = withContext(hilo) { render(renderer, index, anchoPx.toInt().coerceIn(600, 2400)) }
    }
    DisposableEffect(bmp) { val b = bmp; onDispose { b?.recycle() } }
    // Al acercarla, el doble (con tope); la normal se queda debajo mientras llega, o si no cabe en memoria.
    val fina by produceState<Bitmap?>(null, renderer, index, anchoPx, nitida) {
        value = if (nitida) withContext(hilo) { render(renderer, index, (anchoPx * 2f).toInt().coerceIn(600, 2400)) } else null
    }
    DisposableEffect(fina) { val b = fina; onDispose { b?.recycle() } }
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(pts.width / pts.height)
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape).background(if (night) Color(0xFF151517) else Color.White),
    ) {
        (fina ?: bmp)?.let {
            Image(it.asImageBitmap(), "Página ${index + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = if (night) Noche else null)
        }
        if (marks.isNotEmpty()) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.width / pts.width
                marks.forEach { drawRect(Color(0x66FFD60A), Offset(it.left * s, it.top * s), Size(it.width() * s, it.height() * s)) }
                current.forEach { drawRect(accent.copy(alpha = 0.45f), Offset(it.left * s, it.top * s), Size(it.width() * s, it.height() * s)) }
            }
        }
    }
}

@Composable
private fun Miniatura(renderer: PdfRenderer, index: Int, hilo: CoroutineDispatcher, night: Boolean, selected: Boolean, accent: Color) {
    val bmp by produceState<Bitmap?>(null, renderer, index) { value = withContext(hilo) { render(renderer, index, 260) } }
    DisposableEffect(bmp) { val b = bmp; onDispose { b?.recycle() } }
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(bmp?.let { it.width.toFloat() / it.height } ?: 0.707f)
            .shadow(4.dp, shape).clip(shape).background(Color.White)
            .then(if (selected) Modifier.border(2.dp, accent, shape) else Modifier),
    ) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = if (night) Noche else null) }
    }
}

private fun render(renderer: PdfRenderer, index: Int, w: Int): Bitmap? = runCatching {
    renderer.openPage(index).use { p ->
        val h = (w * p.height.toFloat() / p.width).toInt().coerceIn(1, 4000)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
            b.eraseColor(android.graphics.Color.WHITE)
            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
    }
}.getOrNull()

private fun compartir(context: Context, doc: PdfDoc) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(doc.uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, doc.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun abrirFuera(context: Context, doc: PdfDoc) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(doc.uri), "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Imprimir (o "Guardar como PDF") con el servicio de impresión de Android: se le pasa el archivo tal cual. */
private fun imprimir(context: Context, doc: PdfDoc) {
    val pm = context.getSystemService(PrintManager::class.java) ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback, extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            callback.onLayoutFinished(PrintDocumentInfo.Builder(doc.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            runCatching {
                (context.contentResolver.openInputStream(Uri.parse(doc.uri)) ?: error("sin archivo")).use { input ->
                    java.io.FileOutputStream(destination.fileDescriptor).use { input.copyTo(it) }
                }
            }.fold({ callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES)) }, { callback.onWriteFailed(it.message) })
        }
    }
    runCatching { pm.print(doc.name.removeSuffix(".pdf"), adapter, null) }
}
