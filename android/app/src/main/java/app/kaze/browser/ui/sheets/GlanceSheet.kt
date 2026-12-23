/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.sheets

import app.kaze.browser.engine.TraspasoScroll
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.kaze.browser.data.Urls
import app.kaze.browser.engine.GlanceRequest
import app.kaze.browser.ui.arista.AccionRedonda
import app.kaze.browser.ui.arista.HojaArista
import app.kaze.browser.ui.components.Favicon
import app.kaze.browser.ui.components.GlassCircle
import app.kaze.browser.ui.components.IosGroup
import app.kaze.browser.ui.components.IosRow
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

/**
 * Vista previa de un enlace (al mantenerlo presionado, como Safari). Dos tamaños:
 *  - compacta: la página en vivo arriba y debajo todas las acciones del enlace (abrir, segundo plano,
 *    copiar, compartir, privada, lista de lectura, descargar);
 *  - completa: la página casi a pantalla completa, con atrás, adelante, recargar y las acciones a mano.
 * La página se desplaza con el dedo: la hoja solo se arrastra desde su cabecera. La sesión de Gecko vive
 * solo mientras la hoja está abierta, así que no deja RAM ocupada al cerrarse.
 */
@Composable
fun GlanceSheet(
    req: GlanceRequest,
    onDismiss: () -> Unit,
    /** Abrir como pestaña: (dirección, al frente). */
    onOpen: (String, Boolean) -> Unit,
    onOpenPrivate: (String) -> Unit,
    onShare: (String) -> Unit,
    onDownload: (String) -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    var url by remember(req) { mutableStateOf(req.url) }
    var title by remember(req) { mutableStateOf(req.title.orEmpty()) }
    var progress by remember(req) { mutableIntStateOf(0) }
    var canBack by remember(req) { mutableStateOf(false) }
    var canForward by remember(req) { mutableStateOf(false) }
    var expandida by remember(req) { mutableStateOf(req.expanded) }
    // Hasta el primer pintado la superficie de Gecko es un hueco transparente: se veía la página de atrás.
    var pintada by remember(req) { mutableStateOf(false) }
    val session = remember(req) {
        // Como una pestaña: mismo contenedor de cookies que la de origen (se ve la sesión iniciada), y el bloqueo de
        // rastreadores y JavaScript que ese sitio tenga elegidos.
        val b = app.pool.sessionSettings(req.url, req.from.spaceId, req.from.isPrivate)
        GeckoSession(b.build()).apply {
            navigationDelegate = object : GeckoSession.NavigationDelegate {
                override fun onLocationChange(
                    session: GeckoSession, u: String?,
                    perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>, hasUserGesture: Boolean,
                ) {
                    if (u == null || u == Urls.BLANK) return // la sesión nueva pasa por about:blank: no mostrarlo
                    url = u
                    val js = app.pool.jsOn(u)
                    if (session.settings.allowJavascript != js) session.settings.allowJavascript = js
                }
                override fun onCanGoBack(session: GeckoSession, v: Boolean) { canBack = v }
                override fun onCanGoForward(session: GeckoSession, v: Boolean) { canForward = v }
            }
            contentDelegate = object : GeckoSession.ContentDelegate {
                override fun onTitleChange(session: GeckoSession, t: String?) { if (!t.isNullOrBlank() && t != Urls.BLANK) title = t }
                override fun onFirstContentfulPaint(session: GeckoSession) { pintada = true }
            }
            // Lo que vas bajando se anota: al abrir el enlace, la pestaña sigue en el mismo punto.
            scrollDelegate = object : GeckoSession.ScrollDelegate {
                override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) { TraspasoScroll.desdeVista = scrollY }
            }
            progressDelegate = object : GeckoSession.ProgressDelegate {
                override fun onProgressChange(session: GeckoSession, p: Int) { progress = p }
            }
            TraspasoScroll.desdeVista = 0
            open(app.runtime)
            loadUri(req.url)
        }
    }
    DisposableEffect(session) { onDispose { session.close() } }

    val pantalla = LocalConfiguration.current.screenHeightDp
    val alto by animateDpAsState(
        (pantalla * if (expandida) 0.74f else 0.42f).dp, tween(320), label = "altoVistaPrevia",
    )
    fun hecho(accion: () -> Unit) { accion(); onDismiss() }

    HojaArista(
        onDismiss = onDismiss,
        fondo = k.paper,
        tinta = k.ink,
        // Si nace de un enlace es una tarjeta: redonda en las cuatro esquinas.
        forma = k.cornerOr(28).let { r ->
            if (req.origen != null) RoundedCornerShape(r.dp) else RoundedCornerShape(topStart = r.dp, topEnd = r.dp)
        },
        origen = req.origen,
        barrasClaras = !k.isDark,
        titulo = "Vista previa",
        soloAsa = true,
        asa = {
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 6.dp).size(36.dp, 5.dp).clip(CircleShape).background(k.ink.copy(alpha = 0.18f)))
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(k.ink12), contentAlignment = Alignment.Center) { Favicon(url, 20.dp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.ifBlank { Urls.displayHost(url) }, style = KazeType.headline, color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Urls.displayHost(url), style = KazeType.footnote, color = k.ink55, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GlassCircle(
                        if (expandida) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                        if (expandida) "Reducir" else "Ampliar", size = 40.dp,
                    ) { expandida = !expandida }
                    Spacer(Modifier.width(8.dp))
                    GlassCircle(Icons.Outlined.Close, "Cerrar", size = 40.dp) { onDismiss() }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(alto).clip(RoundedCornerShape(20.dp)).background(k.card)) {
                AndroidView(
                    factory = { GeckoView(it).apply { setSession(session) } },
                    onRelease = { it.releaseSession() },
                    modifier = Modifier.fillMaxWidth().height(alto),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = !pintada, enter = androidx.compose.animation.fadeIn(tween(0)), exit = androidx.compose.animation.fadeOut(tween(180)),
                ) {
                    Box(Modifier.fillMaxWidth().height(alto).background(k.card), contentAlignment = Alignment.Center) { Favicon(url, 36.dp) }
                }
                if (progress in 1..99) LinearProgressIndicator(
                    progress = { progress / 100f }, color = k.accent, trackColor = k.ink12,
                    modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (expandida) {
                // Barra de la vista completa: navegar dentro de la previa y lo más usado.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassCircle(Icons.AutoMirrored.Outlined.ArrowBack, "Atrás", size = 40.dp, enabled = canBack) { session.goBack() }
                    GlassCircle(Icons.AutoMirrored.Outlined.ArrowForward, "Adelante", size = 40.dp, enabled = canForward) { session.goForward() }
                    GlassCircle(Icons.Outlined.Refresh, "Recargar", size = 40.dp) { session.reload() }
                    GlassCircle(Icons.Outlined.ContentCopy, "Copiar enlace", size = 40.dp) { ClipboardBridge.copy?.invoke(url); app.ui.show("Enlace copiado") }
                    GlassCircle(Icons.Outlined.Share, "Compartir", size = 40.dp) { onShare(url) }
                    GlassCircle(Icons.Outlined.Add, "Abrir en segundo plano", size = 40.dp) { hecho { onOpen(url, false) } }
                    GlassCircle(Icons.AutoMirrored.Outlined.OpenInNew, "Abrir en pestaña", size = 40.dp) { hecho { onOpen(url, true) } }
                }
            } else {
                // Alto intrínseco: sin él las acciones llenaban toda la hoja y escondían privada, lectura y descargar.
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccionRedonda(Icons.AutoMirrored.Outlined.OpenInNew, "Abrir", Modifier.weight(1f)) { hecho { onOpen(url, true) } }
                    AccionRedonda(Icons.Outlined.Add, "Abrir detrás", Modifier.weight(1f)) { hecho { onOpen(url, false) } }
                    AccionRedonda(Icons.Outlined.ContentCopy, "Copiar", Modifier.weight(1f)) { hecho { ClipboardBridge.copy?.invoke(url); app.ui.show("Enlace copiado") } }
                    AccionRedonda(Icons.Outlined.Share, "Compartir", Modifier.weight(1f)) { hecho { onShare(url) } }
                }
                Spacer(Modifier.height(10.dp))
                IosGroup {
                    IosRow("Abrir en pestaña privada", Icons.Outlined.VisibilityOff) { hecho { onOpenPrivate(url) } }
                    IosRow("Añadir a la lista de lectura", Icons.AutoMirrored.Outlined.MenuBook) {
                        hecho { app.db.addToReadingList(url, title); app.ui.show("Añadido a la lista de lectura") }
                    }
                    IosRow("Descargar enlace", Icons.Outlined.Download, divider = false) { hecho { onDownload(url) } }
                }
            }
        }
    }
}
