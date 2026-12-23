/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import app.kaze.browser.ui.arista.BordePagina
import android.os.Handler
import android.os.Looper
import android.util.Log
import app.kaze.browser.data.Db
import app.kaze.browser.data.Settings
import app.kaze.browser.data.Store
import app.kaze.browser.data.Tab
import app.kaze.browser.data.Urls
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.TranslationsController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.ContentDelegate
import org.mozilla.geckoview.GeckoSession.HistoryDelegate
import org.mozilla.geckoview.GeckoSession.NavigationDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.ProgressDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate
import org.mozilla.geckoview.GeckoSession.ScrollDelegate
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse

/**
 * Administra las sesiones de Gecko (una por pestaña *cargada*).
 *
 * Es el corazón del ahorro de RAM:
 *  - Solo hay como mucho `settings.liveTabs` páginas cargadas; las demás se "duermen":
 *    se guarda su estado (historial, scroll, formularios) y se cierra la sesión.
 *  - Una pestaña sin usar más de `settings.sleepAfterMinutes` se duerme sola.
 *  - Si Android avisa de memoria baja, se duermen todas menos la visible.
 *  - Al volver a una pestaña dormida, se restaura desde su estado guardado.
 */
class SessionPool(
    private val runtime: GeckoRuntime,
    private val store: Store,
    private val settings: Settings,
    private val db: Db,
    private val ui: BrowserUi,
    private val downloads: Downloads,
) {
    private val sessions = HashMap<String, GeckoSession>()
    private val main = Handler(Looper.getMainLooper())

    /** Lo pone MainActivity: suelta la sesión del GeckoView antes de cerrarla. */
    var beforeClose: ((GeckoSession) -> Unit)? = null

    /** Abre esquemas que no son web (tel:, mailto:, intent:, market:...) con otras apps (lo pone MainActivity). */
    var externalOpener: ((String) -> AppLinks.Result)? = null

    /**
     * Lo pone MainActivity: abre una página web en su app (YouTube, Instagram, Maps…), como Chrome.
     * Recibe la dirección y si la pestaña es privada; devuelve si la abrió otra app.
     */
    var webAppOpener: ((String, Boolean) -> Boolean)? = null

    /**
     * Si la navegación en curso de cada pestaña empezó con un toque tuyo. Sus redirecciones heredan eso: una
     * página que se redirige sola (o lo escrito en la barra) nunca abre una app.
     */
    private val cadenaConToque = HashMap<String, Boolean>()

    /** Pestañas abiertas por una página (target=_blank, window.open) que aún no mostraron nada → la pestaña que las abrió. */
    private val popups = HashMap<String, String>()

    /**
     * Ventana nueva → pestaña que la abrió, mientras la nueva siga cargada. La que abrió no se duerme mientras
     * la nueva esté a la vista: si se dormía (con 1 página cargada pasaba al instante), la ventana perdía
     * window.opener y los inicios de sesión en ventana (Google, Microsoft, pagos) nunca volvían a la página.
     */
    private val openers = HashMap<String, String>()

    /**
     * Si [tab] la abrió una página y sigue vacía (el enlace era una descarga o abría otra app), se cierra sola
     * y se vuelve a la pestaña de origen, como hace Firefox: no queda una pestaña en blanco.
     */
    private fun closeIfEmptyPopup(tab: Tab) {
        val parentId = popups.remove(tab.id) ?: return
        main.post {
            if (store.tabById(tab.id) == null) return@post
            val wasSelected = store.selectedTabId == tab.id
            close(tab)
            store.close(tab)
            store.recentlyClosed.removeAll { it.first == tab.url }
            if (wasSelected) store.tabById(parentId)?.let(store::select)
        }
    }

    /** La pestaña que se veía antes de la actual (a ella se vuelve si una descarga deja la actual vacía). */
    private var anterior: String? = null

    /**
     * Una descarga que empezó en una pestaña sin página propia (abierta solo para el archivo: en blanco, el inicio
     * o la dirección del propio archivo) no deja esa pestaña vacía: se cierra y se vuelve a la página donde
     * estabas (la que la abrió o la que veías antes); si no hay ninguna, a la página de inicio.
     */
    private fun cerrarSiQuedaVacia(tab: Tab, archivo: String) {
        val vacia = tab.isStart || tab.url == Urls.BLANK || !Urls.isWeb(tab.url) || tab.url == archivo
        if (!vacia || tab.kind != app.kaze.browser.data.TabKind.NORMAL) return
        val volverA = (popups.remove(tab.id) ?: openers[tab.id] ?: anterior)?.takeIf { it != tab.id }
        main.post {
            if (store.tabById(tab.id) == null) return@post
            val estabaEnPantalla = store.selectedTabId == tab.id
            close(tab)
            store.close(tab)
            store.recentlyClosed.removeAll { it.first == tab.url }
            if (!estabaEnPantalla) return@post
            val destino = volverA?.let { store.tabById(it) }?.takeIf { it.isPrivate == tab.isPrivate }
            if (destino != null) store.select(destino)
            else store.newTab(Urls.START, spaceId = tab.spaceId, private = tab.isPrivate)
        }
    }

    /** La pestaña que está en pantalla (activa). */
    var visibleTabId: String? = null
        private set

    private val sweeper = object : Runnable {
        override fun run() {
            sweepIdle()
            main.postDelayed(this, 60_000)
        }
    }

    init {
        main.postDelayed(sweeper, 60_000)
    }

    fun sessionOf(tabId: String): GeckoSession? = sessions[tabId]

    /** Devuelve la sesión de la pestaña, cargándola si estaba dormida. */
    fun ensure(tab: Tab): GeckoSession {
        sessions[tab.id]?.let { return it }
        val s = newSession(tab)
        s.open(runtime)
        val state = tab.sessionState?.let { runCatching { GeckoSession.SessionState.fromString(it) }.getOrNull() }
        when {
            // Se cerró dos veces seguidas: en vez de recargarla en bucle (calienta el teléfono), se avisa y el usuario decide.
            crashLooping.remove(tab.id) -> s.loadUri(
                ErrorPages.dataUri(tab.url, WebRequestError.ERROR_CONTENT_CRASHED, WebRequestError.ERROR_CATEGORY_CONTENT),
            )
            state != null -> s.restoreState(state)
            tab.isStart -> Unit // la página de inicio la dibuja Kaze; el motor espera a que se navegue
            tab.isPdf -> Unit // el visor de PDF lo dibuja Fyx; si se navega desde ahí, el motor toma la pestaña
            else -> s.loadUri(tab.url)
        }
        sessions[tab.id] = s
        tab.isLive = true
        return s
    }

    /** Pone [tab] en primer plano: la activa a ella y pausa la anterior. */
    fun show(tab: Tab): GeckoSession {
        val prev = visibleTabId
        if (prev != null && prev != tab.id) sessions[prev]?.let { it.setActive(false); it.setPriorityHint(GeckoSession.PRIORITY_DEFAULT) }
        // Despierta ahora, a la vista: hasta que pinte, la pantalla muestra su última imagen (no un hueco en blanco).
        if (sessions[tab.id] == null && !tab.isStart && !tab.isPdf) tab.pintada = false
        val s = ensure(tab)
        s.setActive(true)
        // La pestaña en pantalla es la última que Android debe cerrar si falta memoria (como en Firefox).
        s.setPriorityHint(GeckoSession.PRIORITY_HIGH)
        if (prev != null && prev != tab.id) anterior = prev
        visibleTabId = tab.id
        trim()
        return s
    }

    /** Ninguna pestaña visible (por ejemplo, en la pantalla de espacios): todo en pausa. */
    fun hideAll() {
        visibleTabId?.let { sessions[it]?.setActive(false) }
    }

    fun resumeVisible() {
        visibleTabId?.let { sessions[it]?.setActive(true) }
    }

    fun unload(tab: Tab) {
        val s = sessions.remove(tab.id) ?: return
        ports.remove(tab.id)
        playing.remove(tab.id)
        popups.remove(tab.id)
        openers.remove(tab.id)
        // Si estaba en pantalla completa (video), se sale: si no, las barras se quedaban escondidas.
        if (visibleTabId == tab.id) ui.fullscreen = false
        beforeClose?.invoke(s)
        s.setActive(false)
        s.close()
        tab.isLive = false
        tab.loading = false
        tab.progress = 100
        if (visibleTabId == tab.id) visibleTabId = null
    }

    fun close(tab: Tab) {
        unload(tab)
        lastCrash.remove(tab.id)
        crashLooping.remove(tab.id)
        cadenaConToque.remove(tab.id)
    }

    private val lastCrash = HashMap<String, Long>()
    private val crashLooping = HashSet<String>()

    /** Instala un complemento desde su enlace .xpi (lo pone KazeApp). */
    var installAddon: ((String) -> Unit)? = null

    /** Pestañas que están reproduciendo audio o video: siguen sonando al cambiar de pestaña y nunca se duermen. */
    private val playing = HashSet<Any>()

    /** Respeta el máximo de páginas cargadas: duerme las usadas hace más tiempo. */
    fun trim() {
        val max = settings.liveTabs.coerceAtLeast(1)
        val opener = visibleTabId?.let { openers[it] }
        val live = sessions.keys.mapNotNull(store::tabById).filter { it.id != visibleTabId && it.id != opener && it.id !in playing }
            .sortedByDescending { it.lastUsed }
        live.drop(max - 1).forEach {
            Log.d(TAG, "Durmiendo pestaña (límite): ${it.url}")
            unload(it)
        }
    }

    private fun sweepIdle() {
        val minutes = settings.sleepAfterMinutes
        if (minutes <= 0) return
        val limit = System.currentTimeMillis() - minutes * 60_000L
        val opener = visibleTabId?.let { openers[it] }
        sessions.keys.mapNotNull(store::tabById)
            .filter { it.id != visibleTabId && it.id != opener && it.id !in playing && it.lastUsed < limit }
            .forEach {
                Log.d(TAG, "Durmiendo pestaña (inactiva): ${it.url}")
                unload(it)
            }
    }

    /** Llamado cuando Android pide memoria: duerme todo menos lo visible, lo que suena y la página que abrió la visible. */
    fun onLowMemory() {
        val opener = visibleTabId?.let { openers[it] }
        sessions.keys.mapNotNull(store::tabById)
            .filter { it.id != visibleTabId && it.id != opener && it.id !in playing }
            .forEach(::unload)
    }

    /** Cambia entre versión móvil y de escritorio de la página. */
    private fun offHosts() = settings.trackingOff.split(',').filter { it.isNotBlank() }.toSet()

    /** ¿El bloqueo de rastreadores está activo en el sitio de esta pestaña? */
    fun trackingOn(tab: Tab, result: (Boolean) -> Unit) = result(Urls.host(tab.url) !in offHosts())

    /** Apaga (o vuelve a encender) el bloqueo de rastreadores solo en este sitio y recarga. */
    fun setTracking(tab: Tab, on: Boolean) {
        val host = Urls.host(tab.url) ?: return
        settings.trackingOff = (if (on) offHosts() - host else offHosts() + host).joinToString(",")
        sessions[tab.id]?.let { it.settings.useTrackingProtection = on; it.reload() }
    }

    private fun jsOffHosts() = settings.jsOff.split(',').filter { it.isNotBlank() }.toSet()

    /** ¿JavaScript está activo en el sitio de esta pestaña? (el ajuste general manda primero). */
    fun jsOn(tab: Tab): Boolean = jsOn(tab.url)

    /** Lo mismo para una dirección suelta (la vista previa de un enlace). */
    fun jsOn(url: String): Boolean = settings.javascript && Urls.host(url) !in jsOffHosts()

    /** Apaga (o enciende) JavaScript solo en este sitio y recarga, como los ajustes por sitio de Fir. */
    fun setJs(tab: Tab, on: Boolean) {
        val host = Urls.host(tab.url)?.takeIf { it.isNotBlank() } ?: return
        val off = jsOffHosts().toMutableSet()
        if (on) off -= host else off += host
        settings.jsOff = off.joinToString(",")
        sessions[tab.id]?.let { it.settings.allowJavascript = on && settings.javascript; it.reload() }
    }

    /** Borra cookies, almacenamiento y caché de este sitio (y sus ajustes propios), y recarga. */
    fun clearSiteData(tab: Tab) {
        val host = Urls.host(tab.url)?.takeIf { it.isNotBlank() } ?: return
        // Por host exacto: cortar a "dos partes" rompía con dominios como bbc.co.uk (borraba todo co.uk).
        runtime.storageController.clearDataFromHost(host, org.mozilla.geckoview.StorageController.ClearFlags.ALL)
        settings.jsOff = (jsOffHosts() - host).joinToString(",")
        settings.trackingOff = (offHosts() - host).joinToString(",")
        sessions[tab.id]?.reload()
        ui.show("Datos de $host borrados")
    }

    fun setDesktopMode(tab: Tab, desktop: Boolean) {
        tab.desktopMode = desktop
        tab.desktopTouched = true
        sessions[tab.id]?.let { s ->
            s.settings.userAgentMode =
                if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            s.settings.viewportMode =
                if (desktop) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            s.reload()
        }
    }

    // ── Creación de sesiones y delegados ──────────────────────────────

    /**
     * Lo que comparten las pestañas y la vista previa de un enlace: privacidad, bloqueo de rastreadores y
     * JavaScript del sitio, y el contenedor de cookies del espacio.
     */
    fun sessionSettings(url: String, spaceId: String, private: Boolean): GeckoSessionSettings.Builder {
        val space = store.spaceById(spaceId)
        val b = GeckoSessionSettings.Builder()
            .usePrivateMode(private)
            .useTrackingProtection(Urls.host(url) !in offHosts())
            .suspendMediaWhenInactive(false)
            .allowJavascript(jsOn(url))
        space?.contextId(store.profileById(space.profileId))?.let(b::contextId)
        return b
    }

    private fun newSession(tab: Tab): GeckoSession {
        val b = sessionSettings(tab.url, tab.spaceId, tab.isPrivate)
        // En tableta, las páginas se piden en versión de escritorio (se puede cambiar por pestaña).
        // En teléfono, siempre móvil (aunque la pestaña venga de antes con escritorio); solo cambia si el usuario lo elige.
        if (!tab.desktopTouched) tab.desktopMode = ui.tablet && settings.tabletDesktop
        if (tab.desktopMode) {
            b.userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP)
            b.viewportMode(GeckoSessionSettings.VIEWPORT_MODE_DESKTOP)
        }
        return GeckoSession(b.build()).also { attach(tab, it) }
    }

    // ── Extensión interna (modo Lector) ───────────────────────────────

    /** La pone Kaze cuando termina de instalar la extensión interna. */
    var extension: WebExtension? = null
        set(value) {
            field = value
            if (value != null) sessions.forEach { (id, s) -> store.tabById(id)?.let { connectExtension(it, s) } }
        }
    private val ports = HashMap<String, WebExtension.Port>()

    private fun connectExtension(tab: Tab, s: GeckoSession) {
        val ext = extension ?: return
        s.webExtensionController.setMessageDelegate(ext, object : WebExtension.MessageDelegate {
            override fun onConnect(port: WebExtension.Port) {
                ports[tab.id] = port
                port.setDelegate(object : WebExtension.PortDelegate {
                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                        val m = message as? JSONObject ?: return
                        main.post {
                            when (m.optString("type")) {
                                "readerable" -> tab.readerable = m.optBoolean("value")
                                "color" -> tab.pageColor = m.optString("value").takeIf { it.startsWith("#") && it.length == 7 }
                                    ?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() }
                                "reader" -> tab.readerMode = m.optBoolean("active")
                                "error" -> ui.show(m.optString("message"))
                                "text" -> textWaiters.remove(tab.id)?.invoke(m.optString("value"))
                            }
                        }
                    }

                    override fun onDisconnect(port: WebExtension.Port) {
                        if (ports[tab.id] === port) ports.remove(tab.id)
                    }
                })
            }
        }, "kaze")
    }

    private val textWaiters = HashMap<String, (String) -> Unit>()

    /** Pide a la página su texto (artículo o lo visible) para resumirlo; null si la página no responde. */
    fun pageText(tab: Tab, result: (String?) -> Unit) {
        val port = ports[tab.id] ?: return result(null)
        val waiter: (String) -> Unit = { result(it) }
        textWaiters[tab.id] = waiter
        port.postMessage(JSONObject().put("action", "text"))
        // Si la página no contesta en 5 s, se da por perdida; solo este pedido (no uno más nuevo).
        main.postDelayed({ if (textWaiters[tab.id] === waiter) textWaiters.remove(tab.id)?.invoke("") }, 5_000)
    }

    /** Activa o desactiva el modo Lector en la pestaña. */
    fun setReader(tab: Tab, on: Boolean, options: JSONObject? = null) {
        val port = ports[tab.id] ?: run { ui.show("El Lector aún no está listo en esta página"); return }
        options?.let { port.postMessage(JSONObject().put("action", "options").put("options", it)) }
        port.postMessage(JSONObject().put("action", if (on) "reader" else "exitReader"))
        if (!on) tab.readerMode = false
    }

    fun readerOptions(tab: Tab, options: JSONObject) {
        ports[tab.id]?.postMessage(JSONObject().put("action", "options").put("options", options))
    }

    // ── Traducir página ───────────────────────────────────────────────

    /** Idioma del teléfono (destino de las traducciones). */
    val userLang: String get() = java.util.Locale.getDefault().language.ifBlank { "es" }

    fun translate(tab: Tab) {
        val s = sessions[tab.id] ?: return
        val from = tab.pageLang
        if (from.isNullOrBlank()) { ui.show("No se reconoce el idioma de esta página"); return }
        ui.show("Traduciendo… (la primera vez descarga el idioma)")
        val opts = TranslationsController.SessionTranslation.TranslationOptions.Builder().downloadModel(true).build()
        s.sessionTranslation?.translate(from, userLang, opts)
            ?.accept({ main.post { tab.translated = true } }, { main.post { ui.show("No se pudo traducir esta página") } })
    }

    fun showOriginal(tab: Tab) {
        sessions[tab.id]?.sessionTranslation?.restoreOriginalPage()?.accept({ main.post { tab.translated = false } }, { })
    }

    // ── Reporte de privacidad ─────────────────────────────────────────

    private fun countTracker(tab: Tab) {
        tab.trackersBlocked++
        if (settings.trackersSince.isEmpty()) settings.trackersSince = System.currentTimeMillis().toString()
        // Una página puede bloquear cientos seguidos: se cuentan en memoria y se guardan de a grupos (y al salir).
        settings.trackersTotal += 1
        if (!guardadoPendiente) {
            guardadoPendiente = true
            main.postDelayed({ guardadoPendiente = false; settings.saveTrackers() }, 10_000)
        }
    }

    private var guardadoPendiente = false

    private fun attach(tab: Tab, s: GeckoSession) {
        connectExtension(tab, s)
        s.mediaSessionDelegate = object : org.mozilla.geckoview.MediaSession.Delegate {
            override fun onPlay(session: GeckoSession, mediaSession: org.mozilla.geckoview.MediaSession) { main.post { playing += tab.id } }
            override fun onPause(session: GeckoSession, mediaSession: org.mozilla.geckoview.MediaSession) { main.post { playing -= tab.id } }
            override fun onStop(session: GeckoSession, mediaSession: org.mozilla.geckoview.MediaSession) { main.post { playing -= tab.id } }
            override fun onDeactivated(session: GeckoSession, mediaSession: org.mozilla.geckoview.MediaSession) { main.post { playing -= tab.id } }
        }
        s.translationsSessionDelegate = object : TranslationsController.SessionTranslation.Delegate {
            override fun onTranslationStateChange(
                session: GeckoSession,
                state: TranslationsController.SessionTranslation.TranslationState?,
            ) {
                val lang = state?.detectedLanguages?.docLangTag
                main.post { tab.pageLang = lang }
            }
        }
        s.contentBlockingDelegate = object : ContentBlocking.Delegate {
            override fun onContentBlocked(session: GeckoSession, event: ContentBlocking.BlockEvent) {
                if (event.antiTrackingCategory != 0) main.post { countTracker(tab) }
            }
        }
        s.contentDelegate = Content(tab)
        s.progressDelegate = Progress(tab)
        s.navigationDelegate = Navigation(tab)
        s.historyDelegate = History(tab)
        s.permissionDelegate = PagePermissions(ui) { androidPermissions }
        s.promptDelegate = PagePrompts(ui) { sharer }
        s.scrollDelegate = object : ScrollDelegate {
            private var lastY = 0
            private var acc = 0

            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                val dy = scrollY - lastY
                lastY = scrollY
                if (tab.id != visibleTabId) return
                // La barra vuelve a leer los colores de la página que ahora tiene encima.
                BordePagina.solicitar?.invoke()
                if (scrollY <= 0) { acc = 0; ui.scrollDirection = -1; return }
                // Solo cambia tras un desplazamiento claro en la misma dirección: la barra no parpadea.
                acc = if ((acc >= 0) == (dy >= 0)) acc + dy else dy
                if (kotlin.math.abs(acc) > 72) {
                    val d = if (acc > 0) 1 else -1
                    if (ui.scrollDirection != d) ui.scrollDirection = d
                    acc = 0
                }
            }
        }
    }

    private inner class Content(private val tab: Tab) : ContentDelegate {
        override fun onFirstContentfulPaint(session: GeckoSession) { tab.pintada = true }

        override fun onTitleChange(session: GeckoSession, title: String?) {
            store.onTitle(tab, title.orEmpty())
        }

        override fun onCloseRequest(session: GeckoSession) {
            // Ventana de inicio de sesión que se cierra sola al terminar: se vuelve a la pestaña que la abrió
            // (antes se quedaba sin pestaña elegida y aparecía la vista de pestañas).
            val opener = openers[tab.id]
            val wasSelected = store.selectedTabId == tab.id
            unload(tab)
            store.close(tab)
            if (wasSelected) opener?.let(store::tabById)?.let(store::select)
        }

        override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
            if (tab.id == visibleTabId || !fullScreen) ui.fullscreen = fullScreen
        }

        // La página pide que vuelvan las barras (por ejemplo, al enfocar un campo o llegar arriba).
        override fun onShowDynamicToolbar(session: GeckoSession) {
            if (tab.id == visibleTabId) ui.scrollDirection = -1
        }

        override fun onContextMenu(session: GeckoSession, screenX: Int, screenY: Int, element: ContentDelegate.ContextElement) {
            val link = element.linkUri
            // Con la vista previa activada, un enlace (no una imagen) se muestra en vivo con todas sus acciones
            // debajo (abrir, abrir detrás, copiar, compartir…), como Safari.
            if (link != null && settings.glanceOnLongPress && element.type == ContentDelegate.ContextElement.TYPE_NONE && link.startsWith("http")) {
                ui.glance = GlanceRequest(
                    tab, link, title = element.title ?: element.linkText,
                    origen = androidx.compose.ui.geometry.Offset(UltimoToque.x, UltimoToque.y),
                )
            } else if (link != null || element.srcUri != null) ui.contextMenu = ContextMenuRequest(tab, element)
        }

        override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
            downloads.save(response, private = tab.isPrivate, referrer = tab.url.takeIf { it.startsWith("http") })
            cerrarSiQuedaVacia(tab, response.uri)
        }

        override fun onCrash(session: GeckoSession) = recover("se cerró inesperadamente")
        override fun onKill(session: GeckoSession) = recover("se descargó por falta de memoria")

        private fun recover(why: String) {
            Log.w(TAG, "La página ${tab.url} $why")
            val wasVisible = tab.id == visibleTabId
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - (lastCrash[tab.id] ?: -CRASH_LOOP_MS) < CRASH_LOOP_MS) crashLooping += tab.id
            lastCrash[tab.id] = now
            ports.remove(tab.id)
            playing.remove(tab.id)
            if (wasVisible) ui.fullscreen = false
            sessions.remove(tab.id)?.let { s -> beforeClose?.invoke(s); runCatching { s.close() } }
            tab.isLive = false
            tab.loading = false
            tab.progress = 100
            if (wasVisible) {
                visibleTabId = null
                store.select(tab) // la UI vuelve a pedir la sesión y se recarga desde su estado
            }
        }
    }

    private inner class Progress(private val tab: Tab) : ProgressDelegate {
        override fun onPageStart(session: GeckoSession, url: String) {
            tab.loading = true
            tab.progress = 5
            tab.readerable = false
            tab.readerMode = false
            tab.translated = false
            tab.trackersBlocked = 0
        }

        override fun onPageStop(session: GeckoSession, success: Boolean) {
            tab.loading = false
            tab.progress = 100
            // Gecko pasa antes por about:blank: solo cuenta la página de verdad.
            if (success && tab.url.startsWith("http")) TraspasoScroll.aplicar(tab.id, session)
        }

        override fun onProgressChange(session: GeckoSession, progress: Int) {
            tab.progress = progress
        }

        override fun onSecurityChange(session: GeckoSession, info: ProgressDelegate.SecurityInformation) {
            tab.isSecure = info.isSecure || tab.url.startsWith("about:")
        }

        override fun onSessionStateChange(session: GeckoSession, state: GeckoSession.SessionState) {
            store.onSessionState(tab, state.toString())
        }
    }

    private inner class Navigation(private val tab: Tab) : NavigationDelegate {
        override fun onLocationChange(
            session: GeckoSession,
            url: String?,
            perms: MutableList<PermissionDelegate.ContentPermission>,
            hasUserGesture: Boolean,
        ) {
            // La página de error propia nunca reemplaza la dirección real de la pestaña.
            // Gecko avisa "about:blank" al restaurar o crear la sesión antes de la página real: si la pestaña ya
            // tiene una dirección de verdad (y no es una ventana nueva esperando la suya), no se pisa con eso.
            val blancoFantasma = url == Urls.BLANK && tab.url.isNotBlank() && tab.url != Urls.BLANK && tab.id !in popups
            if (url != null && !url.startsWith(ErrorPages.PREFIX) && !blancoFantasma) {
                if (url != Urls.BLANK) popups.remove(tab.id) // ya mostró una página de verdad
                // Otro sitio: el color del anterior ya no sirve (el nuevo llega cuando la página lo diga).
                if (AppLinks.siteOf(Urls.host(url)) != AppLinks.siteOf(Urls.host(tab.url))) tab.pageColor = null
                store.onUrl(tab, url)
                val js = jsOn(tab)
                if (session.settings.allowJavascript != js) session.settings.allowJavascript = js
            }
        }

        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            tab.canGoBack = canGoBack
        }

        override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
            tab.canGoForward = canGoForward
        }

        override fun onLoadRequest(session: GeckoSession, request: NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? {
            val scheme = request.uri.substringBefore(':').lowercase()
            // Complementos: un enlace a un .xpi (como "Añadir a Firefox" en addons.mozilla.org) se instala.
            // Solo desde la tienda oficial de Mozilla y por un toque del usuario: ninguna otra página puede instalar nada.
            if (scheme == "https" && request.uri.substringBefore('?').endsWith(".xpi") &&
                Urls.host(request.uri) in ADDON_HOSTS && (request.hasUserGesture || request.isRedirect)
            ) {
                installAddon?.invoke(request.uri)
                return GeckoResult.fromValue(AllowOrDeny.DENY)
            }
            if (scheme == "http" || scheme == "https") {
                // Lo escrito en la barra, un favorito o una pestaña restaurada se queda en Fyx.
                if (!request.isRedirect) cadenaConToque[tab.id] = request.hasUserGesture && !request.isDirectNavigation
                if (request.isDirectNavigation) return null
                if (debeProbarApp(tab, request) && webAppOpener?.invoke(request.uri, tab.isPrivate) == true) {
                    closeIfEmptyPopup(tab)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }
            // window.open() sin dirección (o con una vacía): la página va a escribir en esa ventana o mandarle
            // un PDF/archivo después (así descarga LATAM la tarjeta de embarque). No es un enlace a otra app.
            if (request.uri.isBlank() || scheme.isBlank() || scheme in WEB_SCHEMES) return null
            // Otra app (teléfono, correo, WhatsApp, tienda…). Solo desde la pestaña que se está viendo:
            // una pestaña en segundo plano no puede lanzar apps por su cuenta.
            if (tab.id != visibleTabId && tab.id !in popups) return GeckoResult.fromValue(AllowOrDeny.DENY)
            when (val r = externalOpener?.invoke(request.uri) ?: AppLinks.Result.None) {
                AppLinks.Result.Opened -> closeIfEmptyPopup(tab)
                // La app no está instalada, pero el enlace trae una dirección web de respaldo: se abre esa.
                is AppLinks.Result.Web ->
                    if (r.url == tab.url) ui.show("Esta página intenta abrirse en otro navegador (como Chrome)")
                    else main.post { sessions[tab.id]?.loadUri(r.url) }
                AppLinks.Result.None -> {
                    Log.w(TAG, "Sin app para ${request.uri.take(200)}")
                    ui.show(if (scheme == "intent") "No tienes instalada la app que abre este enlace" else "No hay una app para abrir este enlace ($scheme:)")
                    closeIfEmptyPopup(tab)
                }
            }
            return GeckoResult.fromValue(AllowOrDeny.DENY)
        }

        /**
         * ¿Este enlace puede saltar a su app? Solo si lo tocaste tú (o es una redirección de ese toque), en la
         * pestaña que estás viendo, y lleva a otro sitio: dentro de youtube.com la web sigue en Fyx.
         */
        private fun debeProbarApp(tab: Tab, r: NavigationDelegate.LoadRequest): Boolean {
            if (tab.id != visibleTabId && tab.id !in popups) return false
            if (cadenaConToque[tab.id] != true) return false
            val origen = r.triggerUri ?: openers[tab.id]?.let { store.tabById(it)?.url } ?: tab.url
            val desde = AppLinks.siteOf(Urls.host(origen))
            val hacia = AppLinks.siteOf(Urls.host(r.uri))
            return hacia.isNotEmpty() && desde != hacia
        }

        // Sin esto la pantalla se queda en blanco cuando una página no carga (sin internet, sitio caído, certificado malo).
        override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? {
            Log.w(TAG, "No cargó ${uri.orEmpty()}: código ${error.code}")
            tab.loading = false
            tab.progress = 100
            return GeckoResult.fromValue(ErrorPages.dataUri(uri ?: tab.url, error))
        }

        // Enlaces con target="_blank" o window.open(): pestaña nueva en el mismo espacio.
        override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession> {
            // Junto a la página que la abrió y en su misma carpeta.
            val child = store.newTab(uri, spaceId = tab.spaceId, private = tab.isPrivate, select = false, after = tab)
            val s = newSession(child)
            sessions[child.id] = s
            child.isLive = true
            popups[child.id] = tab.id
            openers[child.id] = tab.id
            main.post { if (store.tabById(child.id) != null) store.select(child) }
            return GeckoResult.fromValue(s)
        }
    }

    private inner class History(private val tab: Tab) : HistoryDelegate {
        override fun onHistoryStateChange(session: GeckoSession, history: HistoryDelegate.HistoryList) {
            tab.historyItems = history.map { (it.title.orEmpty()) to it.uri }
            tab.historyIndex = history.currentIndex
        }

        override fun onVisited(session: GeckoSession, url: String, lastVisitedURL: String?, flags: Int): GeckoResult<Boolean>? {
            if (tab.isPrivate) return GeckoResult.fromValue(false)
            val skip = HistoryDelegate.VISIT_REDIRECT_SOURCE or HistoryDelegate.VISIT_REDIRECT_SOURCE_PERMANENT or
                HistoryDelegate.VISIT_UNRECOVERABLE_ERROR
            if (flags and HistoryDelegate.VISIT_TOP_LEVEL == 0 || flags and skip != 0) return GeckoResult.fromValue(false)
            if (!url.startsWith("http")) return GeckoResult.fromValue(false)
            db.recordVisit(url, if (tab.url == url) tab.title else "")
            return GeckoResult.fromValue(true)
        }

        override fun getVisited(session: GeckoSession, urls: Array<String>): GeckoResult<BooleanArray> {
            val result = GeckoResult<BooleanArray>()
            db.io.execute { result.complete(runCatching { db.visited(urls) }.getOrElse { BooleanArray(urls.size) }) }
            return result
        }
    }

    /** Lo pone MainActivity: abre el menú de compartir de Android (título, texto, enlace). Devuelve si se pudo abrir. */
    var sharer: ((String?, String?, String?) -> Boolean)? = null

    /** ¿La pestaña visible está reproduciendo audio o video? (para la ventana flotante del video) */
    val visiblePlaying: Boolean get() = visibleTabId?.let { it in playing } ?: false

    /** Lo pone MainActivity: pide permisos de Android (cámara, micrófono, ubicación). */
    var androidPermissions: ((Array<String>, PermissionDelegate.Callback) -> Unit)? = null

    companion object {
        private const val TAG = "FyxSessions"
        private const val CRASH_LOOP_MS = 20_000L
        private val ADDON_HOSTS = setOf("addons.mozilla.org", "addons.cdn.mozilla.net")
        private val WEB_SCHEMES = setOf(
            "http", "https", "about", "data", "blob", "file", "javascript", "moz-extension", "resource", "view-source",
            "ws", "wss", "content", "jar",
        )
    }
}
