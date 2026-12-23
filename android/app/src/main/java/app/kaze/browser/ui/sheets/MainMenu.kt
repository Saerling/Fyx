/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.sheets

import androidx.compose.material.icons.outlined.Search
import app.kaze.browser.ui.comandosFyx
import app.kaze.browser.fx.MenuComandos
import app.kaze.browser.fx.fxOn
import app.kaze.browser.ui.arista.AccionRedonda
import app.kaze.browser.ui.arista.FilaAcciones
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import app.kaze.browser.engine.AppLinks
import app.kaze.browser.engine.PdfDoc
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import app.kaze.browser.engine.Vigilante
import androidx.compose.ui.unit.dp
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.data.Tab
import app.kaze.browser.data.TabKind
import app.kaze.browser.ui.components.IosGroup
import app.kaze.browser.ui.components.IosRow
import app.kaze.browser.ui.components.FaviconTile
import app.kaze.browser.data.Urls
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.SystemRed
import org.mozilla.geckoview.StorageController

/** Lo que el menú principal le pide a la pantalla del navegador. */
class MenuActions(
    val onNewTab: () -> Unit,
    val onNewPrivate: () -> Unit,
    val onMove: () -> Unit,
    val onLibrary: () -> Unit,
    val onRecent: () -> Unit,
    val onClearData: () -> Unit,
    val onDownloads: () -> Unit,
    val onFind: () -> Unit,
    val onShare: () -> Unit,
    val onSavePdf: () -> Unit,
    val onSettings: () -> Unit,
    val onCustomizeHome: () -> Unit,
    val onHelp: () -> Unit,
    val onDefaultBrowser: () -> Unit,
)

/**
 * Menú principal (botón ⋯ de la barra): acciones rápidas arriba y todo lo del menú de Chrome debajo,
 * con la forma de una hoja de Safari.
 */
@Composable
fun MainMenuSheet(tab: Tab, onDismiss: () -> Unit, a: MenuActions) {
    val app = LocalApp.current
    val store = app.store
    val pool = app.pool
    val web = !tab.isStart && !tab.url.startsWith("about:")
    // Un PDF abierto en Fyx tiene una dirección interna que fuera no sirve: se usa la de internet, si la hay.
    val enlace = if (web) tab.enlace else null
    val pagina = web && !tab.isPdf
    fun go(action: () -> Unit) = { onDismiss(); action() }

    val k = LocalKaze.current
    val context = androidx.compose.ui.platform.LocalContext.current
    // ¿La página tiene app propia instalada (YouTube, Maps…)? Se mira fuera del hilo de la pantalla.
    val appNativa by androidx.compose.runtime.produceState<AppLinks.NativeApp?>(null, tab.url, pagina) {
        value = if (!pagina) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            AppLinks.nativeApp(context, tab.url)
        }
    }
    var verQr by remember { mutableStateOf(false) }
    KazeSheet(onDismiss, full = true) {
        // El código QR ocupa la misma hoja: el menú se transforma en el código y "Atrás" vuelve.
        androidx.compose.animation.AnimatedContent(
            verQr,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) +
                    androidx.compose.animation.scaleIn(androidx.compose.animation.core.spring(0.82f, 420f), initialScale = 0.94f)) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
            },
            label = "menuQr",
        ) { qr -> if (qr) CodigoQrPagina(tab, onBack = { verQr = false }) else
        Column(Modifier.verticalScroll(rememberScrollState())) {
            // 1. La página: de qué sitio es y copiar su enlace con un toque (contexto antes que acciones).
            if (web) {
                Row(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(k.cardShape).background(k.card)
                        .clickable(enabled = enlace != null) { enlace?.let { ClipboardBridge.copy?.invoke(it) }; app.ui.show("Enlace copiado"); onDismiss() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FaviconTile(tab.url, 36.dp, 20.dp)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tab.displayTitle, style = KazeType.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = k.ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(Urls.displayHost(tab.url), style = KazeType.footnote, color = k.ink55, maxLines = 1)
                    }
                    if (enlace != null) Icon(Icons.Outlined.ContentCopy, "Copiar enlace", tint = k.accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(10.dp))
            }
            // 2. Acciones de la página (las más usadas, en mosaicos grandes al alcance del pulgar).
            FilaAcciones(Modifier.padding(horizontal = 12.dp)) {
                // Favoritos de la página de inicio (lista propia; las Essentials se eligen en el menú de la pestaña).
                val favUrl = enlace ?: tab.url
                val fav = store.isFavorite(favUrl) || store.isFavorite(tab.url)
                QuickAction(if (fav) Icons.Outlined.Star else Icons.Outlined.StarBorder, "Favorito", enabled = web && !tab.isPrivate, active = fav, modifier = Modifier.weight(1f)) {
                    if (fav) { store.removeFavorite(favUrl); store.removeFavorite(tab.url) } else store.addFavorite(favUrl, tab.displayTitle)
                    app.ui.show(if (fav) "Quitada de Favoritos" else "Añadida a Favoritos")
                }
                QuickAction(Icons.Outlined.Share, "Compartir", enabled = web, modifier = Modifier.weight(1f), onClick = go(a.onShare))
                QuickAction(Icons.Outlined.FindInPage, "Buscar en la página", enabled = pagina, modifier = Modifier.weight(1f), onClick = go(a.onFind))
                QuickAction(Icons.Outlined.DesktopWindows, "Ver como PC", enabled = pagina, active = tab.desktopMode, modifier = Modifier.weight(1f)) {
                    pool.setDesktopMode(tab, !tab.desktopMode)
                }
            }
            Spacer(Modifier.height(8.dp))
            // 3. El navegador: pestañas nuevas y lo que se consulta seguido.
            FilaAcciones(Modifier.padding(horizontal = 12.dp)) {
                QuickAction(Icons.Outlined.Add, "Nueva pestaña", modifier = Modifier.weight(1f), onClick = go(a.onNewTab))
                QuickAction(Icons.Outlined.VisibilityOff, "Privada", modifier = Modifier.weight(1f), onClick = go(a.onNewPrivate))
                QuickAction(Icons.Outlined.History, "Historial", modifier = Modifier.weight(1f), onClick = go(a.onLibrary))
                QuickAction(Icons.Outlined.Download, "Descargas", modifier = Modifier.weight(1f), onClick = go(a.onDownloads))
            }
            Spacer(Modifier.height(14.dp))
            IosGroup {
                if (fxOn("cmd")) { var cmd by remember { mutableStateOf(false) }
                    IosRow("Comandos", Icons.Outlined.Search, onClick = { cmd = true })
                    MenuComandos(cmd, comandosFyx(a), { cmd = false; onDismiss() }, "Buscar una acción…") }
                appNativa?.let { na ->
                    IosRow("Abrir en ${na.label}", Icons.AutoMirrored.Outlined.OpenInNew, onClick = go { AppLinks.launch(context, na) })
                }
                IosRow("Código QR de esta página", Icons.Outlined.QrCode2, enabled = enlace != null) { verQr = true }
                // Como Notify Me de Safari: revisa la página cada 4 horas y avisa si su texto cambió.
                if (pagina && !tab.isPrivate) {
                    var vigilada by remember(tab.url) { mutableStateOf(false) }
                    LaunchedEffect(tab.url) { vigilada = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Vigilante.vigila(context, tab.url) } }
                    IosRow(
                        if (vigilada) "Dejar de avisarme si cambia" else "Avisarme si esta página cambia",
                        if (vigilada) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                    ) {
                        val v = Vigilante
                        if (vigilada) { v.quitar(context, tab.url); vigilada = false; app.ui.show("Ya no te aviso de esta página") }
                        else if (v.agregar(context, tab.url, tab.displayTitle)) { vigilada = true; app.ui.show("Te aviso cuando cambie (la reviso cada 4 horas)") }
                        else app.ui.show("Ya vigilas 20 páginas: quita alguna primero")
                    }
                }
                IosRow("Favoritos y lista de lectura", Icons.AutoMirrored.Outlined.MenuBook, onClick = go(a.onLibrary))
                IosRow("Pestañas cerradas recientemente", Icons.Outlined.Restore, onClick = go(a.onRecent))
                if (store.profileSpaces.size > 1 && !tab.isPrivate) {
                    IosRow("Mover a otro espacio", Icons.AutoMirrored.Outlined.DriveFileMove, onClick = go(a.onMove))
                }
                IosRow("Guardar como PDF", Icons.Outlined.Download, enabled = pagina, onClick = go(a.onSavePdf))
                IosRow("Añadir a la pantalla de inicio", Icons.Outlined.Home, enabled = enlace != null, divider = false) {
                    addToHomeScreen(context, tab, app.favicons); onDismiss()
                }
            }
            Spacer(Modifier.height(14.dp))
            IosGroup {
                IosRow("Ajustes", Icons.Outlined.Settings, onClick = go(a.onSettings))
                IosRow("Personalizar página de inicio", Icons.Outlined.Home, onClick = go(a.onCustomizeHome))
                IosRow("Establecer Fyx como predeterminado", Icons.Outlined.TaskAlt, onClick = go(a.onDefaultBrowser))
                IosRow("Ayuda y comentarios", Icons.AutoMirrored.Outlined.HelpOutline, onClick = go(a.onHelp))
                IosRow("Borrar datos de navegación", Icons.Outlined.DeleteOutline, titleColor = SystemRed, divider = false, onClick = go(a.onClearData))
            }
            Spacer(Modifier.height(24.dp))
        }
        }
    }
}

/**
 * Código QR del enlace de la página, para abrirla en otro teléfono o en el computador con la cámara.
 * Se dibuja en segundo plano (ZXing, el mismo del lector de QR).
 */
@Composable
private fun CodigoQrPagina(tab: Tab, onBack: () -> Unit) {
    val k = LocalKaze.current
    val qr by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, tab.url) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching {
                val m = com.google.zxing.qrcode.QRCodeWriter().encode(tab.enlace ?: tab.url, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, mapOf(com.google.zxing.EncodeHintType.MARGIN to 1))
                val bmp = android.graphics.Bitmap.createBitmap(m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
                for (x in 0 until m.width) for (y in 0 until m.height) bmp.setPixel(x, y, if (m.get(x, y)) 0xFF111114.toInt() else 0xFFFFFFFF.toInt())
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Escanéalo para abrir la página", style = KazeType.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = k.ink)
        Text(Urls.displayHost(tab.url), style = KazeType.footnote, color = k.ink55, modifier = Modifier.padding(top = 2.dp))
        Box(
            Modifier.padding(vertical = 18.dp).size(232.dp).clip(k.cardShape).background(androidx.compose.ui.graphics.Color.White).padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            qr?.let {
                androidx.compose.foundation.Image(
                    it, "Código QR de ${Urls.displayHost(tab.url)}", Modifier.fillMaxSize(),
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
                )
            }
        }
        IosGroup {
            IosRow("Volver al menú", Icons.AutoMirrored.Outlined.ArrowBack, divider = false, onClick = onBack)
        }
        Spacer(Modifier.height(20.dp))
    }
}

/** Acción rápida de Arista: esfera con el ícono y el nombre debajo, cuatro por fila. */
@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier, enabled: Boolean = true, active: Boolean = false, onClick: () -> Unit) {
    AccionRedonda(icon, label, modifier, habilitada = enabled, activa = active, onClick = onClick)
}

/** Borrar datos de navegación: elegir qué y borrarlo. */
@Composable
fun ClearDataSheet(onDismiss: () -> Unit) {
    val app = LocalApp.current
    val k = LocalKaze.current
    var history by remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf(true) }
    var cache by remember { mutableStateOf(true) }
    var closed by remember { mutableStateOf(false) }
    KazeSheet(onDismiss, modo = ModoPanel.HOJA) {
        SheetTitle("Borrar datos de navegación", "Cancelar", onDismiss)
        IosGroup {
            IosRow("Historial", trailing = { KazeSwitch(history) { history = it } }) { history = !history }
            IosRow("Cookies y datos de sitios", trailing = { KazeSwitch(cookies) { cookies = it } }) { cookies = !cookies }
            IosRow("Imágenes y archivos en caché", trailing = { KazeSwitch(cache) { cache = it } }) { cache = !cache }
            IosRow("Cerrar todas las pestañas", trailing = { KazeSwitch(closed) { closed = it } }, divider = false) { closed = !closed }
        }
        Spacer(Modifier.height(14.dp))
        IosGroup {
            IosRow("Borrar", titleColor = SystemRed, divider = false) {
                var flags = 0L
                if (cookies) flags = flags or StorageController.ClearFlags.SITE_DATA or StorageController.ClearFlags.COOKIES
                if (cache) flags = flags or StorageController.ClearFlags.ALL_CACHES
                if (flags != 0L) app.runtime.storageController.clearData(flags)
                if (cache) app.favicons.clear()
                if (history) app.db.clearHistory()
                if (closed) app.store.tabs.toList().filter { it.kind == TabKind.NORMAL }.forEach { app.pool.close(it); app.store.close(it); app.thumbnails.delete(it.id) }
                if (cache) {
                    // Las fotos de las pestañas y las copias temporales de PDF (privadas incluidas) también son caché.
                    app.thumbnails.clear()
                    app.downloads.clearPreviews(keep = app.store.tabs.mapNotNull { PdfDoc.from(it.url)?.uri })
                }
                app.store.recentlyClosed.clear()
                app.ui.show("Datos borrados")
                onDismiss()
            }
        }
        Text(
            "Tus Favoritos, Essentials y la lista de lectura no se borran.",
            style = KazeType.footnote, color = k.ink55, modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
}

/** Pestañas cerradas hace poco: tocar una la abre de nuevo. */
@Composable
fun RecentlyClosedSheet(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val list = app.store.recentlyClosed
    KazeSheet(onDismiss, full = true) {
        SheetTitle("Cerradas recientemente", "OK", onDismiss)
        if (list.isEmpty()) {
            Text("No has cerrado pestañas en esta sesión.", style = KazeType.body, color = k.ink55, modifier = Modifier.padding(32.dp))
        } else {
            IosGroup {
                list.toList().forEachIndexed { i, (url, title) ->
                    IosRow(title, Icons.Outlined.Restore, divider = i < list.lastIndex) {
                        list.removeAt(i); onOpen(url); onDismiss()
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}


/**
 * Añadir a la pantalla de inicio (como instalar una app web): acceso directo con el ícono del sitio
 * que abre la página en Fyx. El ícono se prepara en segundo plano.
 */
fun addToHomeScreen(context: android.content.Context, tab: Tab, favicons: app.kaze.browser.data.Favicons) {
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    val enlace = tab.enlace ?: return
    Thread {
        val fav = Urls.host(enlace)?.let { h -> runCatching { favicons.load(h) }.getOrNull() }
        // Ícono adaptable: fondo blanco y el ícono del sitio en el centro (zona segura de 72/108).
        val size = 216
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).apply {
            drawColor(android.graphics.Color.WHITE)
            if (fav != null) {
                val s = 88; val o = (size - s) / 2
                drawBitmap(fav, null, android.graphics.Rect(o, o, o + s, o + s), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            } else {
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF555555.toInt(); textSize = 90f; textAlign = android.graphics.Paint.Align.CENTER }
                drawText(Urls.displayHost(tab.url).take(1).uppercase(), size / 2f, size / 2f + 32f, p)
            }
        }
        val info = androidx.core.content.pm.ShortcutInfoCompat.Builder(context, "web-" + enlace.hashCode())
            .setShortLabel(tab.displayTitle.ifBlank { Urls.displayHost(tab.url) }.take(24))
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithAdaptiveBitmap(bmp))
            .setIntent(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(enlace)).setClass(context, app.kaze.browser.MainActivity::class.java))
            .build()
        main.post {
            if (!androidx.core.content.pm.ShortcutManagerCompat.requestPinShortcut(context, info, null)) {
                android.widget.Toast.makeText(context, "Tu pantalla de inicio no permite añadir accesos directos", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }.start()
}
