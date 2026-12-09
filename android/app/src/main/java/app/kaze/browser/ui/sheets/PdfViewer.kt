/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.sheets

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kaze.browser.engine.PdfDoc
import app.kaze.browser.ui.components.GlassCircle
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * Visor de PDF propio, al estilo de Safari: las páginas como hojas blancas con sombra sobre un fondo suave,
 * barra de vidrio arriba (cerrar, nombre, compartir) y una píldora "2 de 5" que aparece al desplazarse.
 * Pellizcar o tocar dos veces acerca. Usa el PdfRenderer de Android: nada de motor web ni RAM extra;
 * cada página se dibuja solo cuando se ve.
 */
@Composable
fun PdfViewer(doc: PdfDoc, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val k = LocalKaze.current
    BackHandler(onBack = onDismiss)

    // Un solo hilo: PdfRenderer no admite dos páginas abiertas a la vez.
    val hilo = remember(doc) { Executors.newSingleThreadExecutor { r -> Thread(r, "fyx-pdf") }.asCoroutineDispatcher() }
    val pdf by produceState<Result<PdfRenderer>?>(null, doc) {
        value = withContext(hilo) {
            runCatching {
                val fd = context.contentResolver.openFileDescriptor(Uri.parse(doc.uri), "r") ?: error("sin archivo")
                PdfRenderer(fd)
            }
        }
    }
    DisposableEffect(doc) {
        onDispose {
            val r = pdf?.getOrNull()
            hilo.executor.execute { runCatching { r?.close() } }
            hilo.close() // termina después de cerrar el PDF
        }
    }

    val fondo = if (k.isDark) Color(0xFF1C1C1E) else Color(0xFFEDEDF0)
    val list = rememberLazyListState()
    var scale by remember(doc) { mutableFloatStateOf(1f) }
    var offset by remember(doc) { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    val zoom = rememberTransformableState { z, pan, _ ->
        scale = (scale * z).coerceIn(1f, 4f)
        val maxX = area.width * (scale - 1) / 2
        val maxY = area.height * (scale - 1) / 2
        offset = if (scale == 1f) Offset.Zero
        else Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
    }

    Box(Modifier.fillMaxSize().background(fondo)) {
        when (val r = pdf) {
            null -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = k.accent, strokeWidth = 2.5.dp)
            else -> r.fold(
                onSuccess = { renderer ->
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val anchoPx = with(LocalDensity.current) { (maxWidth - 32.dp).toPx() }
                        LazyColumn(
                            state = list,
                            // Con zoom la lista no se desplaza: el dedo mueve la hoja ampliada.
                            userScrollEnabled = scale == 1f,
                            modifier = Modifier.fillMaxSize()
                                .pointerInput(doc) {
                                    detectTapGestures(onDoubleTap = { p ->
                                        if (scale > 1f) { scale = 1f; offset = Offset.Zero }
                                        else { scale = 2.2f; offset = Offset((this.size.width / 2f - p.x) * 1.2f, (this.size.height / 2f - p.y) * 1.2f) }
                                    })
                                }
                                .transformable(zoom, canPan = { scale > 1f })
                                .onSizeChanged { area = it.toSize() }
                                .graphicsLayer {
                                    scaleX = scale; scaleY = scale
                                    translationX = offset.x; translationY = offset.y
                                },
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 88.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            itemsIndexed(List(renderer.pageCount) { it }) { _, i ->
                                Pagina(renderer, i, anchoPx, hilo)
                            }
                        }
                    }
                },
                onFailure = { e ->
                    Column(
                        Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = k.ink35, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.size(12.dp))
                        Text(
                            if (e is SecurityException) "Este PDF tiene contraseña" else "No se pudo abrir este PDF",
                            style = KazeType.headline, color = k.ink, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("Está guardado en Descargas. Puedes abrirlo con otra app.", style = KazeType.footnote, color = k.ink55, textAlign = TextAlign.Center)
                        Spacer(Modifier.size(16.dp))
                        TextPill("Abrir con otra app", k.accent) { abrirFuera(context, doc) }
                    }
                },
            )
        }

        // ── Barra de arriba: cerrar · nombre · compartir ──
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircle(Icons.Outlined.Close, "Cerrar", size = 42.dp, onClick = onDismiss)
            Spacer(Modifier.width(10.dp))
            Column(
                Modifier.weight(1f).glass(RoundedCornerShape(21.dp), 10f).padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(doc.name.removeSuffix(".pdf").removeSuffix(".PDF"), style = KazeType.subhead.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val pages = pdf?.getOrNull()?.pageCount
                Text(
                    if (pages == null) "PDF" else "PDF · $pages ${if (pages == 1) "página" else "páginas"}",
                    style = KazeType.caption, color = k.ink55, maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            GlassCircle(Icons.Outlined.Share, "Compartir", size = 42.dp) { compartir(context, doc) }
        }

        // ── Abajo: píldora de página (aparece al moverse) y "Abrir con…" ──
        val total = pdf?.getOrNull()?.pageCount ?: 0
        val actual by remember { derivedStateOf { (list.firstVisibleItemIndex + if (list.firstVisibleItemScrollOffset > 200) 1 else 0).coerceAtMost((total - 1).coerceAtLeast(0)) + 1 } }
        var visible by remember { mutableStateOf(true) }
        LaunchedEffect(actual, list.isScrollInProgress) {
            visible = true
            if (!list.isScrollInProgress) { delay(1800); visible = false }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(visible && total > 1, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    "$actual de $total",
                    style = KazeType.footnote.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                    color = k.ink,
                    modifier = Modifier.glass(RoundedCornerShape(50), 10f).padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        GlassCircle(
            Icons.AutoMirrored.Outlined.OpenInNew, "Abrir con otra app", size = 42.dp,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 16.dp),
        ) { abrirFuera(context, doc) }
    }
}

/** Una hoja: blanca, con esquinas suaves y sombra; mientras se dibuja, un hueco del mismo tamaño. */
@Composable
private fun Pagina(renderer: PdfRenderer, index: Int, anchoPx: Float, hilo: kotlinx.coroutines.CoroutineDispatcher) {
    val ratio by produceState(0.707f, renderer, index) {
        value = withContext(hilo) { runCatching { renderer.openPage(index).use { it.width.toFloat() / it.height } }.getOrDefault(0.707f) }
    }
    val bmp by produceState<Bitmap?>(null, renderer, index, anchoPx) {
        value = withContext(hilo) {
            runCatching {
                renderer.openPage(index).use { p ->
                    // El doble del ancho de pantalla (con tope): nítido al acercar sin gastar demasiada RAM.
                    val w = (anchoPx * 2f).toInt().coerceIn(600, 2400)
                    val h = (w * p.height.toFloat() / p.width).toInt().coerceAtMost(4000)
                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
                        b.eraseColor(AColor.WHITE)
                        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }.getOrNull()
        }
    }
    DisposableEffect(bmp) { val b = bmp; onDispose { b?.recycle() } }
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(ratio)
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape).background(Color.White),
    ) {
        bmp?.let { Image(it.asImageBitmap(), "Página ${index + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
    }
}

private fun compartir(context: android.content.Context, doc: PdfDoc) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(doc.uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, doc.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun abrirFuera(context: android.content.Context, doc: PdfDoc) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(doc.uri), "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
