/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser

import app.kaze.browser.engine.TraspasoScroll
import app.kaze.browser.ui.arista.BordePagina
import app.kaze.browser.ui.arista.MuestreoBorde
import app.kaze.browser.ui.screens.CardZoomOverlay
import app.kaze.browser.ui.screens.CardZoom
import app.kaze.browser.ui.sheets.SummarySheet
import app.kaze.browser.ui.sheets.LockScreen
import app.kaze.browser.ui.sheets.GlanceSheet
import app.kaze.browser.ui.sheets.PdfViewer
import app.kaze.browser.engine.PdfDoc
import app.kaze.browser.engine.GlanceRequest
import app.kaze.browser.engine.UltimoToque
import app.kaze.browser.engine.AppLock
import app.kaze.browser.ui.FxCapasFyx
import app.kaze.browser.fx.Fx
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.SideEffect
import app.kaze.browser.ui.screens.HistoryPopup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import app.kaze.browser.ui.sheets.RecentlyClosedSheet
import app.kaze.browser.ui.sheets.ClearDataSheet
import app.kaze.browser.ui.sheets.DownloadsSheet
import app.kaze.browser.zsync.ZenSync
import app.kaze.browser.ui.sheets.MenuActions
import app.kaze.browser.ui.sheets.MainMenuSheet
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import app.kaze.browser.ui.screens.ZenPanel
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import app.kaze.browser.ui.arista.TintePagina
import app.kaze.browser.ui.arista.AvisoDescargas
import app.kaze.browser.ui.arista.IndicadorTirar
import app.kaze.browser.ui.arista.EstadoTirar
import app.kaze.browser.engine.GeckoTirar
import app.kaze.browser.ui.arista.tirarParaRecargar
import app.kaze.browser.ui.arista.CurvaSalida as CurvaSalidaArista
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.kaze.browser.ui.theme.fondoDelVidrio
import app.kaze.browser.ui.theme.LocalGlassHaze
import app.kaze.browser.ui.theme.vidrioRealDisponible
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.kaze.browser.data.Settings
import app.kaze.browser.data.Space
import app.kaze.browser.data.Tab
import app.kaze.browser.data.TabKind
import app.kaze.browser.data.Urls
import app.kaze.browser.engine.WebNotifications
import app.kaze.browser.engine.Engine
import app.kaze.browser.engine.AndroidPermissions
import app.kaze.browser.engine.AppLinks
import app.kaze.browser.engine.FilePicker
import app.kaze.browser.engine.PendingPrompt
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.screens.ChromeActions
import app.kaze.browser.ui.screens.FindBar
import app.kaze.browser.ui.screens.Portada
import app.kaze.browser.ui.screens.SafariBottomBar
import app.kaze.browser.ui.screens.SafariTopAddress
import app.kaze.browser.ui.screens.StartPage
import app.kaze.browser.ui.screens.TabsScreen
import app.kaze.browser.ui.sheets.GroupsSheet
import app.kaze.browser.ui.sheets.LibrarySheet
import app.kaze.browser.ui.sheets.PrivacyReportSheet
import app.kaze.browser.ui.sheets.ShareSheet
import app.kaze.browser.ui.sheets.TabsQuickSheet
import app.kaze.browser.ui.screens.SearchScreen
import app.kaze.browser.ui.sheets.ClipboardBridge
import app.kaze.browser.ui.sheets.ContextMenuSheet
import app.kaze.browser.ui.sheets.CrashSheet
import app.kaze.browser.ui.sheets.MoveToSpaceSheet
import app.kaze.browser.ui.sheets.PageMenuSheet
import app.kaze.browser.ui.sheets.PermissionHost
import app.kaze.browser.ui.sheets.PromptHost
import app.kaze.browser.ui.sheets.SettingsSheet
import app.kaze.browser.ui.sheets.SpaceEditorSheet
import app.kaze.browser.ui.sheets.TabMenuSheet
import app.kaze.browser.ui.sheets.UpdateSheet
import app.kaze.browser.ui.theme.KazeTheme
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import app.kaze.browser.ui.arista.Aviso
import app.kaze.browser.ui.arista.AvisoHost
import app.kaze.browser.ui.arista.Movimiento
import app.kaze.browser.ui.arista.entrarCapa
import app.kaze.browser.ui.arista.salirCapa
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate

/** Qué pidió abrir la pantalla de búsqueda. */
private sealed interface SearchTarget {
    val initial: String
    data class NewTab(val spaceId: String, val private: Boolean, override val initial: String = "") : SearchTarget
    data class Navigate(val tab: Tab, override val initial: String) : SearchTarget
}

class MainActivity : ComponentActivity() {

    private lateinit var app: Kaze
    private lateinit var geckoView: GeckoView
    /** Lee los colores de la página encima de la barra (ver BordePagina). */
    private lateinit var borde: MuestreoBorde

    /** Estado de navegación de la UI (sobrevive mientras viva la actividad). */
    private var showTabs by mutableStateOf(false)

    /** Atajos de teclado (los pone la interfaz, que tiene acceso a pestañas y barra). */
    private var keyHandler: ((android.view.KeyEvent) -> Boolean)? = null

    // Antes de que la tecla llegue a la página: con el foco en la web, el motor se quedaba con Ctrl+T, Ctrl+L, etc.
    // Activity.dispatchKeyEvent es API pública; lint lo marca solo porque androidx.core lo sobrescribe con @RestrictTo.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val shortcut = event.isCtrlPressed || event.isAltPressed ||
            event.keyCode == android.view.KeyEvent.KEYCODE_F5 || event.keyCode == android.view.KeyEvent.KEYCODE_FORWARD
        if (shortcut && event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0 && keyHandler?.invoke(event) == true) {
            consumedKey = event.keyCode
            return true
        }
        // La tecla que se usó como atajo tampoco llega a la página al soltarla.
        if (event.action == android.view.KeyEvent.ACTION_UP && event.keyCode == consumedKey) { consumedKey = -1; return true }
        return super.dispatchKeyEvent(event)
    }
    private var consumedKey = -1

    private val filePicker = FilePicker(this)
    private val androidPermissions = AndroidPermissions(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        abrirSinSalto()
        Fx.init(this)
        enableEdgeToEdge()
        // Si se cerró por un error, mostrarlo ANTES de arrancar el motor (por si el fallo está ahí).
        val crash = if (savedInstanceState == null) CrashLog.take(this) else null
        if (crash != null) showCrash(crash) else startBrowser(savedInstanceState)
    }

    /** Apertura sin salto: el icono que Android muestra al arrancar crece y se funde, y Fyx queda a la vista. */
    private fun abrirSinSalto() {
        if (android.os.Build.VERSION.SDK_INT < 31) return
        splashScreen.setOnExitAnimationListener { vista ->
            if (!Settings(this).animationsOn) {
                vista.remove()
            } else {
                vista.iconView?.animate()?.scaleX(1.6f)?.scaleY(1.6f)?.setDuration(280)?.start()
                vista.animate().alpha(0f).setDuration(280).withEndAction { vista.remove() }.start()
            }
        }
    }

    private fun showCrash(text: String) {
        setContent {
            KazeTheme(Engine.isDarkTheme(this, Settings(this))) {
                Box(Modifier.fillMaxSize().background(LocalKaze.current.paper)) {
                    CrashSheet(
                        text = text,
                        onCopy = {
                            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Fyx", text))
                        },
                        onShare = { share(text, "Error de Fyx") },
                        onDismiss = { startBrowser(null) },
                    )
                }
            }
        }
    }

    private var aperturaAlAbrir = false

    /** Atajo del ícono de Fyx que llegó (mantener el ícono en la pantalla de inicio): "nueva", "privada" o "qr". */
    private var atajo by mutableStateOf<String?>(null)

    /** Mantener el ícono de Fyx: Nueva pestaña, Pestaña privada y Escanear QR (como Chrome y Firefox). */
    private fun publicarAtajos() {
        fun uno(id: String, etiqueta: String, icono: Int) = androidx.core.content.pm.ShortcutInfoCompat.Builder(this, id)
            .setShortLabel(etiqueta)
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithResource(this, icono))
            .setIntent(Intent(ACCION_ATAJO).setClass(this, MainActivity::class.java).putExtra(EXTRA_ATAJO, id))
            .build()
        runCatching {
            androidx.core.content.pm.ShortcutManagerCompat.setDynamicShortcuts(
                this,
                listOf(
                    uno("nueva", "Nueva pestaña", R.drawable.ic_atajo_nueva),
                    uno("privada", "Pestaña privada", R.drawable.ic_atajo_privada),
                    uno("qr", "Escanear código QR", R.drawable.ic_atajo_qr),
                ),
            )
        }
    }

    private fun startBrowser(savedInstanceState: Bundle?) {
        if (::app.isInitialized) return
        aperturaAlAbrir = savedInstanceState == null && intent?.action == Intent.ACTION_MAIN
        // Ajustes → Al abrir Fyx: lo que se ve al entrar desde el ícono (nunca cuando llega un enlace).
        if (aperturaAlAbrir) atajo = when (Kaze.get(this).settings.alAbrir) { "inicio" -> "inicio"; "buscar" -> "nueva"; "pestanas" -> "pestanas"; else -> null }
        app = Kaze.get(this)
        geckoView = GeckoTirar(this).apply {
            visibility = View.INVISIBLE
            // Liquid glass: con TextureView la página se pinta dentro de la ventana y el vidrio la puede desenfocar
            // (con SurfaceView es un hueco aparte que nadie puede leer). Sin vidrio se queda la superficie, que gasta menos.
            if (app.settings.glassOn && vidrioRealDisponible()) setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
            // El primer toque en la página quita la imagen que la cubría mientras despertaba.
            alTocar = { Kaze.get(this@MainActivity).store.selectedTab?.pintada = true }
        }

        borde = MuestreoBorde(geckoView)
        BordePagina.solicitar = { borde.alDesplazar() }
        // Se conecta cuando el motor exista: aquí no se fuerza su arranque (ver más abajo).
        app.alCrearPool = { pool ->
            pool.beforeClose = { s -> if (geckoView.session === s) geckoView.releaseSession() }
            pool.externalOpener = { uri -> AppLinks.open(this, uri) }
            // Enlaces con app propia (YouTube, Instagram, Maps…): directo a la app como en Chrome, o un aviso para abrirla.
            // En una pestaña privada nunca salta sola: se ofrece, porque la app vería qué abriste.
            pool.webAppOpener = { url, private ->
                when (if (private && app.settings.openLinksInApps == "always") "ask" else app.settings.openLinksInApps) {
                    "never" -> false
                    "ask" -> {
                        // La consulta a Android va fuera del hilo de la pantalla: la página carga sin esperar.
                        Thread {
                            AppLinks.nativeApp(this, url)?.let { na ->
                                runOnUiThread { app.ui.show("Esta página se puede abrir en ${na.label}", "Abrir") { AppLinks.launch(this, na) } }
                            }
                        }.start()
                        false
                    }
                    else -> AppLinks.openNative(this, url)
                }
            }
            pool.sharer = { title, text, uri ->
                val body = listOfNotNull(text?.takeIf { it.isNotBlank() }, uri?.takeIf { it.isNotBlank() }).joinToString("\n")
                if (body.isBlank()) false else { share(body, title?.takeIf { it.isNotBlank() }); true }
            }
            pool.androidPermissions = androidPermissions::request
        }
        current = this
        ClipboardBridge.copy = { text ->
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Fyx", text))
            app.ui.show("Copiado")
        }

        if (savedInstanceState == null) handleIntent(intent)
        // Si lo primero que se verá es una página, el motor arranca ya. Si es el inicio, un PDF o las pestañas (los dibuja
        // Fyx), arranca justo después de la apertura (ver Root), o antes si algo lo pide: la primera pantalla sale antes.
        val primera = app.store.selectedTab ?: if (atajo == "inicio" || atajo == "pestanas") null else ultimaPestana()
        if (primera != null && !primera.isStart && !primera.isPdf) app.arrancarMotor()
        publicarAtajos()

        // La escala de movimiento de Arista va al recompositor de la ventana: el interruptor y la velocidad de
        // Personalización llegan a todas las animaciones (y sigue "Quitar animaciones" de Android).
        val motionObserver = Movimiento.seguirSistema(this)
        lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onDestroy(owner: androidx.lifecycle.LifecycleOwner) { contentResolver.unregisterContentObserver(motionObserver) }
        })
        val motionRecomposer = window.decorView.createLifecycleAwareWindowRecomposer(Movimiento.durationScale, lifecycle)
        // Bloqueo con huella (de Fir): al abrir en frío arranca bloqueado, y la miniatura de Recientes no muestra páginas.
        if (savedInstanceState == null && app.settings.appLock && AppLock.available(this)) AppLock.locked = true
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!app.settings.appLock)
        setContent(parent = motionRecomposer) {
            val dark = Engine.isDarkTheme(this, app.settings)
            val s = app.settings
            SideEffect {
                Movimiento.enabled = s.animationsOn
                Movimiento.speed = s.animationSpeed / 100f
            }
            KazeTheme(
                dark, s.uiStyle, s.accent, s.glassTransparency,
                cornerRadius = s.cornerRadius, smoothCorners = s.smoothCorners, glassOn = s.glassOn,
            ) {
                // Liquid glass: un solo estado de desenfoque para toda la ventana (ver Modifier.glass / fondoDelVidrio).
                val haze = dev.chrisbanes.haze.rememberHazeState()
                CompositionLocalProvider(LocalApp provides app, LocalGlassHaze provides haze) {
                    androidx.compose.foundation.layout.Box {
                        Root(); FxCapasFyx(dark)
                        if (AppLock.locked) LockScreen()
                    }
                }
            }
        }
    }

    /** La última pestaña usada del espacio actual (la que se retoma al abrir). */
    private fun ultimaPestana(): Tab? = app.store.let { st ->
        st.tabs.filter { it.spaceId == st.currentSpaceId && !it.isPrivate }.maxByOrNull { it.lastUsed }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Si llega mientras se ve el aviso del último cierre, se guarda: al arrancar el navegador se abre.
        if (::app.isInitialized) handleIntent(intent) else setIntent(intent)
    }

    /** Se anota dónde cae el dedo: la vista previa de un enlace nace de ahí. */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) UltimoToque.x = ev.rawX.also { UltimoToque.y = ev.rawY }
        return super.dispatchTouchEvent(ev)
    }

    override fun onStart() {
        super.onStart()
        // Si Fyx se abrió desde un enlace de otra app, su tarea podía heredar «no mostrar en recientes» de la
        // actividad puente y desaparecer de las apps abiertas al salir. La tarea de Fyx siempre se muestra.
        runCatching {
            (getSystemService(android.app.ActivityManager::class.java))?.appTasks?.forEach { t ->
                if (t.taskInfo?.baseActivity?.className != CustomTabActivity::class.java.name) t.setExcludeFromRecents(false)
            }
        }
        // Con el inicio o un PDF a la vista, la página que hay detrás sigue en pausa.
        if (::app.isInitialized && app.engineStarted && !showTabs && app.store.selectedTab?.let { !it.isStart && !it.isPdf } == true) {
            app.pool.resumeVisible()
        }
        // Al volver al primer plano se traen los cambios del escritorio (la primera vez la lanza el arranque).
        if (::app.isInitialized && startedOnce) app.tabSync.onForeground()
        startedOnce = true
    }
    private var startedOnce = false

    // Al salir de la app con un video en pantalla completa sonando, sigue en una ventana flotante.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!::app.isInitialized || !app.engineStarted || !app.ui.fullscreen || !app.pool.visiblePlaying) return
        runCatching {
            enterPictureInPictureMode(
                android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9)).build(),
            )
        }
    }

    override fun onStop() {
        super.onStop()
        if (!::app.isInitialized) return
        if (app.settings.appLock && !isChangingConfigurations && !isInPictureInPictureMode &&
            AppLock.available(this)
        ) AppLock.locked = true
        if (app.engineStarted) app.pool.hideAll()
        app.settings.saveTrackers()
        app.store.flush()
    }

    override fun onDestroy() {
        if (!::app.isInitialized) return super.onDestroy()
        if (geckoView.session != null) geckoView.releaseSession()
        if (::borde.isInitialized) borde.soltar()
        // Solo si esta sigue siendo la actividad en uso (al recrearse, la nueva ya puso los suyos):
        // así la actividad destruida no queda retenida por el motor.
        if (current === this) {
            current = null
            BordePagina.solicitar = null
            app.alCrearPool = null
            if (app.engineStarted) {
                app.pool.beforeClose = null
                app.pool.externalOpener = null
                app.pool.webAppOpener = null
                app.pool.sharer = null
                app.pool.androidPermissions = null
            }
            ClipboardBridge.copy = null
        }
        super.onDestroy()
    }

    // ── Intents: enlaces de otras apps, compartir, búsquedas ──────────

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACCION_ATAJO) {
            atajo = intent.getStringExtra(EXTRA_ATAJO)?.takeIf { it in setOf("nueva", "privada", "qr") }
            return
        }
        if (intent?.action == WebNotifications.ACTION_CLICK) {
            intent.getStringExtra(WebNotifications.EXTRA_TAG)?.let(app.webNotifications::click)
            return
        }
        val url = when (intent?.action) {
            // Solo webs: otra app no puede abrirnos file://, content:// ni javascript: (leerían datos privados).
            Intent.ACTION_VIEW -> intent.dataString?.takeIf(Urls::isWeb)
            // Texto con formato (CharSequence) también vale; los extras de otra app pueden venir dañados.
            Intent.ACTION_SEND -> runCatching { (intent.getCharSequenceExtra(Intent.EXTRA_TEXT) ?: intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT))?.toString() }.getOrNull()
                ?.let { Urls.fromExternal(it, app.settings.searchEngine) }
            Intent.ACTION_WEB_SEARCH, Intent.ACTION_SEARCH ->
                runCatching { intent.getStringExtra(SearchManager.QUERY) }.getOrNull()?.let { Urls.fromExternal(it, app.settings.searchEngine) }
            // Texto seleccionado en otra app → "Buscar en Fyx".
            Intent.ACTION_PROCESS_TEXT ->
                runCatching { intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString() }.getOrNull()?.let { Urls.fromExternal(it, app.settings.searchEngine) }
            else -> null
        } ?: return
        // Lo que llega de otras apps nunca se mezcla con la navegación privada: va al primer espacio normal.
        val store = app.store
        val space = if (store.currentSpaceId == Space.PRIVATE_ID) store.profileSpaces.firstOrNull()?.id ?: store.currentSpaceId else store.currentSpaceId
        // El mismo enlace ya abierto y a la vista (doble toque en otra app): no se duplica la pestaña.
        val same = store.selectedTab?.takeIf { it.url == url && !it.isPrivate }
        if (same != null) store.select(same) else store.newTab(url, spaceId = space)
        showTabs = false
    }

    private fun share(url: String, title: String? = null) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
        title?.let { send.putExtra(Intent.EXTRA_SUBJECT, it) }
        startActivity(Intent.createChooser(send, null))
    }

    private fun restart() {
        app.settings.saveTrackers()
        app.store.flush()
        // Se cierra el proceso: antes hay que esperar (fuera del hilo de la pantalla) a que todo esté escrito.
        Thread {
            runCatching { app.store.awaitWrites() }
            runCatching { app.settings.awaitWrites() }
            runOnUiThread {
                val i = packageManager.getLaunchIntentForPackage(packageName)!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
                Runtime.getRuntime().exit(0)
            }
        }.start()
    }

    // ── UI ────────────────────────────────────────────────────────────

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Root() {
        val store = app.store
        val ui = app.ui
        val k = LocalKaze.current
        val tab = store.selectedTab

        var search by remember { mutableStateOf<SearchTarget?>(null) }
        // Atajos del ícono: abren el buscador listo para escribir (o con la cámara para el QR).
        var qrPedido by remember { mutableIntStateOf(0) }
        LaunchedEffect(atajo) {
            val a = atajo ?: return@LaunchedEffect
            atajo = null
            if (a == "pestanas") { showTabs = true; return@LaunchedEffect }
            showTabs = false
            if (a == "inicio") {
                // Una página de inicio limpia (si ya estás en una, se usa esa).
                if (store.selectedTab?.isStart != true) store.newTab(Urls.START)
                return@LaunchedEffect
            }
            val espacio = if (a == "privada") Space.PRIVATE_ID else store.currentSpaceId.takeIf { it != Space.PRIVATE_ID }
                ?: store.profileSpaces.firstOrNull()?.id ?: store.currentSpaceId
            if (a == "qr") qrPedido++
            search = SearchTarget.NewTab(espacio, private = a == "privada")
        }
        var tabMenu by remember { mutableStateOf<Tab?>(null) }
        var moveTab by remember { mutableStateOf<Tab?>(null) }
        var aaMenu by remember { mutableStateOf(false) }
        var shareMenu by remember { mutableStateOf(false) }
        var mainMenu by remember { mutableStateOf(false) }
        var clearData by remember { mutableStateOf(false) }
        var recentClosed by remember { mutableStateOf(false) }
        var tabsQuick by remember { mutableStateOf(false) }
        var groups by remember { mutableStateOf(false) }
        var editSpace by remember { mutableStateOf<Space?>(null) }
        var newSpace by remember { mutableStateOf(false) }
        var library by remember { mutableStateOf(false) }
        var librarySection by remember { mutableIntStateOf(0) }
        // Alto que la página deja libre abajo (la barra nunca tapa la página).
        var pageBottomPx by remember { mutableIntStateOf(0) }
        var barExpandedPx by remember { mutableIntStateOf(0) }
        var settings by remember { mutableStateOf(false) }
        var privacy by remember { mutableStateOf(false) }
        var finding by remember { mutableStateOf(false) }
        var barHidden by remember { mutableStateOf(false) }
        var zenPanel by remember { mutableStateOf(false) }
        var historyMenu by remember { mutableIntStateOf(0) }
        // Tras buscar, la barra queda en píldora para dejarle la pantalla a la página.
        var pillAfterSearch by remember { mutableStateOf(false) }
        var downloadsOpen by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        // Buscar una versión nueva en GitHub al abrir (solo en las versiones publicadas).
        LaunchedEffect(Unit) {
            val u = app.updater
            if (!BuildConfig.DEBUG && u.shouldAutoCheck()) {
                val info = withContext(Dispatchers.IO) { u.check() }
                if (info != null && !u.isSkipped(info)) u.showSheet = true
            }
        }

        // El motor, si aún no hizo falta, arranca tras la apertura (dura 280 ms): ni la frena ni se nota al navegar.
        LaunchedEffect(Unit) {
            if (!app.engineStarted) { delay(600); app.arrancarMotor() }
        }

        // Al abrir: volver a la última pestaña del espacio, o una pestaña nueva con la página de inicio.
        LaunchedEffect(Unit) {
            // Archivar las pestañas que llevan días sin verse (de Fir): el mazo queda limpio y gasta menos.
            val archived = app.archive.archiveStale(store, app.settings.archiveAfterDays) { if (app.engineStarted) app.pool.close(it); app.thumbnails.delete(it.id) }
            if (archived > 0) ui.show(if (archived == 1) "1 pestaña archivada" else "$archived pestañas archivadas")
            if (store.selectedTab == null && !showTabs) {
                val last = ultimaPestana()
                if (last != null) store.select(last) else store.newTab(Urls.START)
            }
        }

        /** Foto de la página actual para la vista de pestañas (solo la visible: no gasta RAM extra). */
        fun snapshot(zoom: Boolean = false, then: () -> Unit) {
            val t = store.selectedTab
            if (t == null || t.isStart || geckoView.visibility != View.VISIBLE || geckoView.session == null) {
                then(); return
            }
            geckoView.capturePixels().accept({ bmp ->
                // La página se encoge hasta su tarjeta (su foto, no la vista viva). Copia: save() recicla la original.
                val shot = if (zoom && bmp != null && Movimiento.enabled) bmp.copy(bmp.config ?: android.graphics.Bitmap.Config.ARGB_8888, false) else null
                if (bmp != null) app.thumbnails.save(t.id, bmp, private = t.isPrivate)
                then()
                if (shot != null) CardZoom.start(t.id, shot, opening = false)
            }, { then() })
        }

        fun open(t: Tab) {
            // Desde la vista de pestañas, la página crece desde su tarjeta.
            if (showTabs) CardZoom.start(t.id, app.thumbnails.cached(t.id), opening = true)
            store.select(t)
            showTabs = false
        }

        fun newTab(private: Boolean = false) {
            // Botón +: de primera y suelta (no dentro de la carpeta de la pestaña que estabas viendo).
            val t = store.newTab(Urls.START, private = private)
            open(t)
        }

        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        fun closeTab(t: Tab) {
            // Un toque corto confirma el cierre (y deshacer queda a mano en la píldora).
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick)
            val wasSelected = t.id == store.selectedTabId
            val url = t.url
            val sid = t.spaceId
            val kind = t.kind
            val priv = t.isPrivate
            val folder = t.folder
            val zenId = t.zenId
            val home = t.pinnedUrl
            // Si está sincronizada con Zen, el cierre no se sube mientras se puede deshacer.
            // Si está en Zen, el cierre no se sube mientras se vea el aviso de "Deshacer" (y al menos 5 s).
            val release = zenId?.let { app.tabSync.hold(it) }
            val next = if (wasSelected) store.nextAfterClose(t) else null
            app.pool.close(t)
            app.thumbnails.delete(t.id)
            store.close(t)
            // Cerrar no te lleva a otra pestaña: te quedas en la vista de pestañas (o vas a ella si cerraste la que veías).
            if (wasSelected) { next?.let(store::select); showTabs = true }
            else if (store.selectedTab == null) showTabs = true
            // Píldora para deshacer el cierre.
            ui.show(if (zenId != null) "Pestaña cerrada (también se quitará de Zen)" else "Pestaña cerrada", "Deshacer", onAction = {
                store.recentlyClosed.removeAll { it.first == url }
                val back = store.reopen(url, sid, kind, folder, zenId, home, priv, select = wasSelected)
                if (wasSelected) open(back)
            }, onDismiss = release)
        }

        fun showTabsGrid() = snapshot(zoom = true) { showTabs = true }

        /** Deslizar la barra: pestaña anterior/siguiente del espacio (como Safari). */
        fun swipeTab(delta: Int) {
            val t = store.selectedTab ?: return
            val list = (store.pinned(store.currentSpaceId) + store.normal(store.currentSpaceId)).filter { !it.isPrivate == !t.isPrivate }
            val i = list.indexOfFirst { it.id == t.id }
            val next = list.getOrNull(i + delta) ?: return
            snapshot { open(next) }
        }

        /** Ir a otro espacio (Zen): su última pestaña, o una nueva con la página de inicio. */
        fun goToSpace(id: String) {
            if (id == store.currentSpaceId) return
            store.selectSpace(id)
            val last = (store.pinned(id) + store.normal(id)).maxByOrNull { it.lastUsed }
            snapshot { if (last != null) open(last) else newTab(private = id == Space.PRIVATE_ID) }
        }

        fun stepSpace(delta: Int) {
            val list = store.profileSpaces
            val i = list.indexOfFirst { it.id == store.currentSpaceId }
            if (i < 0 || list.isEmpty()) return
            goToSpace(list[(i + delta + list.size) % list.size].id)
        }

        // Mostrar la pestaña seleccionada en el GeckoView (o pausar todo en la vista de pestañas).
        LaunchedEffect(store.selectedTabId, store.selectionNonce, showTabs, tab?.isStart, tab?.isPdf) {
            val t = store.selectedTab
            if (!showTabs && t != null && !t.isStart && !t.isPdf) {
                val s: GeckoSession = app.pool.show(t)
                if (geckoView.session !== s) {
                    if (geckoView.session != null) geckoView.releaseSession()
                    geckoView.setSession(s)
                }
                geckoView.visibility = View.VISIBLE
                ui.scrollDirection = -1
                barHidden = false
            } else {
                if (app.engineStarted) app.pool.hideAll()
                // INVISIBLE destruye la superficie de dibujo: Gecko libera memoria de GPU.
                geckoView.visibility = View.INVISIBLE
                if (t == null && !showTabs) showTabs = true
            }
        }

        // Pantalla completa (videos): esconder barras del sistema.
        LaunchedEffect(ui.fullscreen) {
            val c = WindowCompat.getInsetsController(window, window.decorView)
            if (ui.fullscreen) {
                c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                c.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                c.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        // Color de la página (como Safari): la franja de la hora y la batería se pinta como la cabecera del sitio,
        // y los íconos de arriba pasan a claros u oscuros según ese color.
        val tintePagina = tab?.pageColor
            ?.takeIf { app.settings.pageTint && !tab.isStart && !showTabs && search == null && !ui.fullscreen && !tab.readerMode }
            ?.let { androidx.compose.ui.graphics.Color(it) }
        val franjaArriba by androidx.compose.animation.animateColorAsState(
            tintePagina ?: k.paper, androidx.compose.animation.core.tween(380, easing = CurvaSalidaArista), label = "tintePagina",
        )
        androidx.compose.runtime.SideEffect { TintePagina.color = tintePagina }
        // La barra toma los colores reales de la franja de página que tiene encima (como Tara/Safari):
        // se leen al cambiar de pestaña, al cargar y al desplazar (SessionPool), nunca en bucle.
        val brilloOn = tab != null && app.settings.pageTint && !tab.isStart && !showTabs && search == null && !ui.fullscreen && !tab.readerMode
        LaunchedEffect(Unit) { BordePagina.suavizar() }
        LaunchedEffect(brilloOn, tab?.id, tab?.loading, tab?.pintada) {
            borde.encendido = brilloOn
            if (brilloOn) { kotlinx.coroutines.delay(140); borde.pedir() } else BordePagina.apagar()
        }
        val iconosOscuros = tintePagina?.let { it.luminance() > 0.5f } ?: !k.isDark
        LaunchedEffect(iconosOscuros) {
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = iconosOscuros
        }
        LaunchedEffect(k.isDark) {
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !k.isDark
        }

        // Atrás: pantalla completa → buscar → historial de la página → vista de pestañas → salir.
        BackHandler(enabled = showTabs) { if (store.selectedTab != null) showTabs = false else moveTaskToBack(true) }
        BackHandler(enabled = !showTabs) {
            val t = store.selectedTab
            when {
                t != null && t.readerMode -> app.pool.setReader(t, false)
                t != null && t.canGoBack -> app.pool.sessionOf(t.id)?.goBack()
                else -> showTabsGrid()
            }
        }
        BackHandler(enabled = finding) { finding = false; tab?.let { app.pool.sessionOf(it.id)?.finder?.clear() } }
        BackHandler(enabled = ui.fullscreen) { tab?.let { app.pool.sessionOf(it.id)?.exitFullScreen() } }

        val actions = tab?.let { t ->
            ChromeActions(
                onAddress = { search = SearchTarget.Navigate(t, if (t.isStart || t.isPdf || t.url.startsWith("about:")) "" else t.url) },
                onReload = { app.pool.sessionOf(t.id)?.reload() },
                onStop = { app.pool.sessionOf(t.id)?.stop() },
                onAa = { aaMenu = true },
                onBack = {
                    when {
                        t.readerMode -> app.pool.setReader(t, false)
                        t.canGoBack -> app.pool.sessionOf(t.id)?.goBack()
                        else -> showTabsGrid()
                    }
                },
                onForward = { app.pool.sessionOf(t.id)?.goForward() },
                onShare = { mainMenu = true },
                onLibrary = { library = true },
                onTabs = { showTabsGrid() },
                onTabsLong = { tabsQuick = true },
                onSwipeTab = ::swipeTab,
                onExpand = { barHidden = false; pillAfterSearch = false; ui.scrollDirection = -1 },
                onSpaces = { zenPanel = true },
                onHistoryMenu = { dir -> historyMenu = dir },
                onHome = {
                    // Volver a la página de inicio de Kaze en esta pestaña.
                    store.onUrl(t, Urls.START)
                    pillAfterSearch = false
                },
                onNewTab = { newTab(private = t.isPrivate) },
            )
        }
        // Modo tableta: automático (pantalla de 600 dp o más) o forzado desde Ajustes.
        val config = androidx.compose.ui.platform.LocalConfiguration.current
        val tabletNow = when (app.settings.tabletMode) {
            "on" -> true
            "off" -> false
            // Tableta de verdad: 600 dp o más Y pantalla física de 7" o más (un teléfono grande con
            // "tamaño de pantalla" pequeño puede pasar de 600 dp sin ser tableta).
            else -> config.smallestScreenWidthDp >= 600 && resources.displayMetrics.let { dm ->
                val w = dm.widthPixels / dm.xdpi
                val h = dm.heightPixels / dm.ydpi
                kotlin.math.sqrt(w * w + h * h) >= 6.9f
            }
        }
        SideEffect { ui.tablet = tabletNow }
        val layout = app.settings.barLayout
        // En tableta, Compacta y Arriba son la fila de Safari en iPad (pestañas en línea, arriba).
        val tabletBar = tabletNow && layout != "bottom"
        val barTop = tabletBar
        // Arriba (teléfono): la dirección arriba y los botones abajo, como Safari.
        val barSplit = layout == "top" && !tabletBar
        val barCompact = layout == "compact" && !tabletBar
        // La portada sale solo al abrir Fyx en la página de inicio; en cuanto se navega, ya no vuelve.
        var portada by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(aperturaAlAbrir && app.settings.alAbrir != "buscar" && app.settings.alAbrir != "pestanas") }
        LaunchedEffect(tab?.id, tab?.isStart) { if (tab != null && !tab.isStart) portada = false }
        val collapsed = tab != null && !tab.isStart && !tabletBar && (ui.scrollDirection > 0 || barHidden || pillAfterSearch)
        // Subir por la página vuelve a abrir la barra minimizada.
        LaunchedEffect(ui.scrollDirection) { if (ui.scrollDirection < 0) pillAfterSearch = false }
        // Como Safari: al terminar de cargar la página, la barra se minimiza sola (tocarla o subir la vuelve a abrir).
        var wasLoading by remember { mutableStateOf(false) }
        LaunchedEffect(tab?.id, tab?.loading) {
            val t = tab ?: return@LaunchedEffect
            if (t.loading) wasLoading = true
            else if (wasLoading) {
                wasLoading = false
                if (!t.isStart) { delay(350); pillAfterSearch = true }
            }
        }

        val imeVisible = WindowInsets.isImeVisible
        val showBar = !ui.fullscreen && tab != null && !showTabs && actions != null && (!imeVisible || finding)
        val density = LocalDensity.current
        val collapsedPx = with(density) { 32.dp.roundToPx() } + if (barTop) 0 else WindowInsets.navigationBars.getBottom(density)
        fun onBarHeight(h: Int) {
            // La altura real de la barra abierta (con o sin fila de pestañas): si la fila se esconde, la página no deja un hueco;
            // si aparece, la página se aparta y nada queda tapado. Las alturas intermedias de la animación se agrupan abajo.
            if (!collapsed) barExpandedPx = h
        }
        // Al encogerse, la página crece al momento (queda debajo de la barra que baja: sin huecos negros).
        // Al abrirse, la barra crece encima y la página se ajusta al terminar: nada queda tapado.
        LaunchedEffect(showBar, collapsed, barExpandedPx, collapsedPx) {
            pageBottomPx = when {
                !showBar -> 0
                collapsed -> collapsedPx
                else -> { delay(280); barExpandedPx.coerceAtLeast(collapsedPx) }
            }
        }
        // Barra dinámica de GeckoView (lo que hace Safari con su barra flotante): la página ocupa toda la pantalla,
        // y lo que está fijo abajo en la página (como el cuadro de escribir de un chat) queda justo encima de la
        // barra. Al minimizarse, ese contenido baja con un resorte hasta quedar encima de la píldora pequeña.
        // Cada diseño tiene su altura de barra: al cambiar de diseño se vuelve a medir.
        LaunchedEffect(layout, tabletBar) { barExpandedPx = 0 }
        // Atajos de teclado como en Chrome y Firefox (teclado físico en tableta o con funda).
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { keyHandler = null } }
        SideEffect {
            keyHandler = { e ->
                val cur = store.selectedTab
                val shift = e.isShiftPressed
                when {
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_T && shift ->
                        store.recentlyClosed.removeFirstOrNull()?.let { (url, _) -> open(store.newTab(url, after = cur)) } != null
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_T -> { newTab(); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_N && shift -> { newTab(private = true); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_W -> { cur?.let(::closeTab); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_TAB -> { swipeTab(if (shift) -1 else 1); true }
                    e.isCtrlPressed && e.keyCode in android.view.KeyEvent.KEYCODE_1..android.view.KeyEvent.KEYCODE_9 -> {
                        val list = (store.pinned(store.currentSpaceId) + store.normal(store.currentSpaceId))
                        val i = e.keyCode - android.view.KeyEvent.KEYCODE_1
                        (if (i == 8) list.lastOrNull() else list.getOrNull(i))?.let { t -> snapshot { open(t) } }; true
                    }
                    e.isCtrlPressed && (e.keyCode == android.view.KeyEvent.KEYCODE_L || e.keyCode == android.view.KeyEvent.KEYCODE_K) -> { actions?.onAddress?.invoke(); true }
                    (e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_R) || e.keyCode == android.view.KeyEvent.KEYCODE_F5 -> { actions?.onReload?.invoke(); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_F -> { finding = true; true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_D -> { actions?.onLibrary?.invoke(); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_J -> { downloadsOpen = true; true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_H -> { librarySection = 2; library = true; true }
                    e.isCtrlPressed && shift && e.keyCode == android.view.KeyEvent.KEYCODE_BACKSLASH -> { showTabsGrid(); true }
                    e.isAltPressed && e.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { actions?.onBack?.invoke(); true }
                    e.isAltPressed && e.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { actions?.onForward?.invoke(); true }
                    // Botón "adelante" del ratón o del teclado.
                    e.keyCode == android.view.KeyEvent.KEYCODE_FORWARD -> { actions?.onForward?.invoke(); true }
                    e.isCtrlPressed && shift && e.keyCode == android.view.KeyEvent.KEYCODE_A -> { showTabsGrid(); true }
                    e.isCtrlPressed && e.keyCode == android.view.KeyEvent.KEYCODE_P && shift -> { newTab(private = true); true }
                    else -> false
                }
            }
        }

        // Primera descarga en Android 13+: pedir permiso de notificaciones para ver el progreso (una sola vez).
        LaunchedEffect(app.downloads.items.size) {
            if (app.downloads.items.isEmpty() || android.os.Build.VERSION.SDK_INT < 33) return@LaunchedEffect
            val prefs = getSharedPreferences("permisos", MODE_PRIVATE)
            if (prefs.getBoolean("notif", false) ||
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) return@LaunchedEffect
            prefs.edit().putBoolean("notif", true).apply()
            androidPermissions.ask(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        // Sincronización con el escritorio (si hay sesión): poco después de abrir, sin frenar el arranque.
        // Luego, cada vez que la app vuelve al primer plano (onStart), como mucho una vez cada 5 minutos.
        LaunchedEffect(Unit) {
            app.tabSync.onNews = { n -> ui.show(if (n == 1) "1 pestaña nueva del escritorio" else "$n pestañas nuevas del escritorio") }
            app.tabSync.onProblem = { ui.show(it) }
            if (withContext(Dispatchers.IO) { runCatching { ZenSync.email(this@MainActivity) }.getOrNull() } == null) return@LaunchedEffect
            delay(4000)
            app.tabSync.onForeground()
            runCatching { ZenSync.syncPasswords(this@MainActivity, app.logins) }
        }
        val navPx = WindowInsets.navigationBars.getBottom(density)
        val smallPx = with(density) { 60.dp.roundToPx() }
        val clip = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(barCompact, showBar, collapsed, barExpandedPx, navPx) {
            val max = (barExpandedPx - navPx).coerceAtLeast(0)
            if (!barCompact || !showBar || max == 0) {
                clip.snapTo(0f)
                geckoView.setDynamicToolbarMaxHeight(0)
                geckoView.setVerticalClipping(0)
                return@LaunchedEffect
            }
            // Mientras la barra crece (o aparece la fila de pestañas) llegan varias alturas seguidas: se espera a la última.
            if (!collapsed) delay(150)
            geckoView.setDynamicToolbarMaxHeight(max)
            // 0 = barra entera a la vista; negativo = cuánto de la barra está escondido.
            val target = if (collapsed) -(max - smallPx).coerceAtLeast(0).toFloat() else 0f
            clip.animateTo(target, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 420f)) {
                geckoView.setVerticalClipping(value.toInt())
            }
        }

        Box(Modifier.fillMaxSize().background(k.paper)) {
            if (!ui.fullscreen) Box(
                Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).drawBehind { drawRect(franjaArriba) },
            )
            Box(Modifier.fillMaxSize().then(if (ui.fullscreen) Modifier else Modifier.statusBarsPadding().imePadding())) {
                // La página termina donde empieza la barra (y los botones de Android): nada queda debajo.
                val estadoTirar = remember { EstadoTirar() }
                // El hueco que ocupa la página (lo comparten la página y su imagen mientras despierta).
                val areaPagina = Modifier
                    .then(
                            with(density) {
                                val inset = (if (showBar) pageBottomPx.coerceAtLeast(collapsedPx) else 0).toDp()
                                // Barra arriba: la página empieza debajo de ella (y deja libres los botones de Android).
                                when {
                                    barTop -> Modifier.padding(top = inset).navigationBarsPadding()
                                    barSplit -> Modifier.padding(top = if (collapsed) 32.dp else 60.dp)
                                    .then(if (collapsed) Modifier.navigationBarsPadding() else Modifier.padding(bottom = inset))
                                    // Compacta: abierta flota encima de la página (como Safari); minimizada, la página termina
                                    // justo encima de la píldora pequeña y nada fijo abajo queda tapado.
                                    // Compacta (como Safari): la página llega hasta abajo y pasa por detrás de la barra;
                                    // lo fijo abajo lo sube el motor por encima de ella (barra dinámica, ver más abajo).
                                    barCompact -> Modifier.navigationBarsPadding()
                                    else -> Modifier.padding(bottom = inset)
                                }
                            },
                        )
                    .then(if (showBar || ui.fullscreen) Modifier else Modifier.navigationBarsPadding())
                AndroidView(
                    factory = { geckoView },
                    // La página es el fondo del vidrio: las barras y avisos la desenfocan al pasar por encima.
                    modifier = Modifier.fillMaxSize().fondoDelVidrio()
                        // Tirar hacia abajo para recargar (solo con la página arriba del todo).
                        .tirarParaRecargar(
                            estadoTirar,
                            activo = { app.settings.pullToRefresh && !ui.fullscreen && tab != null && !tab.isStart && !showTabs },
                            puede = { (geckoView as? GeckoTirar)?.puedeTirar == true },
                            onRecargar = { tab?.let { app.pool.sessionOf(it.id)?.reload() } },
                        )
                        .then(areaPagina),
                )

                // Como Fir: mientras una pestaña despierta (al abrir Fyx o al volver a una dormida), su última imagen la
                // cubre y se funde cuando la página pinta (a lo sumo 4 s). El primer toque en la página la quita al instante.
                tab?.let { t ->
                    var imagen by remember(t.id) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                    LaunchedEffect(t.id, t.pintada) {
                        if (t.pintada) return@LaunchedEffect
                        imagen = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.thumbnails.load(t.id)?.asImageBitmap() }
                        kotlinx.coroutines.delay(4000)
                        t.pintada = true
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        !t.pintada && imagen != null && !t.isStart && !t.isPdf && !showTabs,
                        enter = androidx.compose.animation.EnterTransition.None,
                        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(240)),
                    ) {
                        imagen?.let { img ->
                            androidx.compose.foundation.Image(
                                img, null,
                                // Sin entrada táctil: los toques pasan a la página (GeckoTirar quita la imagen al primer toque).
                                Modifier.fillMaxSize().then(areaPagina).background(k.paper),
                                contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                                alignment = Alignment.TopCenter,
                            )
                        }
                    }
                }

                if (tab != null && tab.isStart && !showTabs) Box(
                    // Con la barra arriba (tableta), la página de inicio empieza debajo de ella: nada queda tapado.
                    Modifier.fondoDelVidrio().padding(top = with(density) { if (barTop) barExpandedPx.toDp() else 0.dp }),
                ) {
                    StartPage(
                        private = tab.isPrivate,
                        onOpenUrl = { url -> app.pool.ensure(tab).loadUri(url); store.onUrl(tab, url) },
                        onOpenFavorite = ::open,
                        onFavoriteMenu = { tabMenu = it },
                        onPrivacyReport = { privacy = true },
                    )
                    if (portada && !tab.isPrivate) Portada(
                        abiertas = store.tabs.count { !it.isPrivate },
                        bloqueados = app.settings.trackersTotal,
                        animar = app.settings.animationsOn,
                        onCerrar = { portada = false },
                    )
                }

                // Pestaña de PDF: el visor de Fyx ocupa el lugar de la página.
                if (tab != null && tab.isPdf && !showTabs) {
                    val doc = remember(tab.url) { PdfDoc.from(tab.url, tab.isPrivate) }
                    if (doc != null) Box(Modifier.fillMaxSize().then(areaPagina)) {
                        PdfViewer(doc, onChange = { store.onUrl(tab, it.toUrl()) }, onDismiss = null, bottomInset = if (barCompact) 96.dp else 0.dp)
                    }
                }

                if (showBar && tab != null && actions != null) {
                    if (finding) {
                        FindBar(
                            query = ui.findQuery.orEmpty(),
                            current = ui.findCurrent, total = ui.findTotal,
                            onQuery = { q -> find(tab, q, backwards = false, restart = true) },
                            onNext = { find(tab, ui.findQuery.orEmpty(), backwards = false) },
                            onPrev = { find(tab, ui.findQuery.orEmpty(), backwards = true) },
                            onClose = { finding = false; app.pool.sessionOf(tab.id)?.finder?.clear() },
                            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                                .onSizeChanged { onBarHeight(it.height) },
                        )
                    } else {
                        SafariBottomBar(
                            tab = tab,
                            space = store.spaceById(tab.spaceId),
                            tabCount = store.tabs.count { it.spaceId == tab.spaceId && it.kind != TabKind.ESSENTIAL },
                            collapsed = collapsed,
                            a = actions,
                            modifier = Modifier.align(if (barTop) Alignment.TopCenter else Alignment.BottomCenter)
                                .onSizeChanged { onBarHeight(it.height) },
                            tabs = (store.pinned(tab.spaceId) + store.normal(tab.spaceId)).filter { it.isPrivate == tab.isPrivate },
                            onSelectTab = { t -> snapshot { open(t) } },
                            top = barTop,
                            compact = barCompact,
                            tablet = tabletBar,
                            split = barSplit,
                            onCloseTab = ::closeTab,
                        )
                        if (barSplit) SafariTopAddress(
                            tab, store.spaceById(tab.spaceId), collapsed, actions,
                            (store.pinned(tab.spaceId) + store.normal(tab.spaceId)).filter { it.isPrivate == tab.isPrivate },
                            { t -> snapshot { open(t) } }, Modifier.align(Alignment.TopCenter),
                        )
                    }
                }

                IndicadorTirar(
                    estadoTirar,
                    Modifier.align(Alignment.TopCenter).padding(top = with(density) { if (barTop && showBar) barExpandedPx.toDp() else 0.dp }),
                )

                // Descargas: un aviso en píldora sobre la barra (entra y sale por el mismo lado).
                if (!ui.fullscreen) AvisoDescargas(
                    app.downloads.items, onTap = { downloadsOpen = true },
                    modifier = Modifier.align(Alignment.BottomCenter).then(
                        when {
                            // Buscar en la página: su barra no cuenta los botones de Android en la medida.
                            showBar && finding && !barTop -> Modifier.navigationBarsPadding()
                                .padding(bottom = with(density) { barExpandedPx.toDp() } + 8.dp)
                            // Barra encogida: la píldora llega a 52 dp sobre los botones de Android.
                            showBar && barCompact && collapsed -> Modifier.navigationBarsPadding().padding(bottom = 60.dp)
                            showBar && !barTop && !barSplit -> Modifier.padding(
                                bottom = with(density) { (if (collapsed) collapsedPx else barExpandedPx).toDp() } + 8.dp,
                            )
                            // Dirección arriba y botones abajo: se deja libre su barra.
                            showBar && barSplit -> Modifier.navigationBarsPadding().padding(bottom = 76.dp)
                            else -> Modifier.navigationBarsPadding().padding(bottom = 16.dp)
                        },
                    ),
                )
            }

            AnimatedVisibility(
                visible = showTabs,
                // Arista: la capa aparece desde 0,96 con la curva de hoja y se va más rápido de lo que llegó.
                enter = entrarCapa(),
                exit = salirCapa(),
            ) {
                TabsScreen(
                    onOpen = ::open,
                    onNewTab = { newTab(private = store.currentSpaceId == Space.PRIVATE_ID) },
                    onDone = { if (store.selectedTab != null) showTabs = false else newTab() },
                    onGroups = { groups = true },
                    onTabMenu = { tabMenu = it },
                    onClose = ::closeTab,
                    onHistory = { librarySection = 2; library = true },
                )
            }
            CardZoomOverlay()

            search?.let { target ->
                SearchScreen(
                    initial = target.initial,
                    scanRequest = qrPedido,
                    private = (target as? SearchTarget.NewTab)?.private ?: (target as SearchTarget.Navigate).tab.isPrivate,
                    onSubmit = { url ->
                        search = null
                        pillAfterSearch = true
                        when (target) {
                            is SearchTarget.NewTab -> {
                                store.newTab(url, spaceId = target.spaceId, private = target.private)
                                showTabs = false
                            }
                            is SearchTarget.Navigate -> {
                                app.pool.ensure(target.tab).loadUri(url)
                                store.onUrl(target.tab, url)
                                open(target.tab)
                            }
                        }
                    },
                    onSwitchTab = { t -> search = null; open(t) },
                    onDismiss = { search = null },
                )
            }

            // ── Hojas ──
            tabMenu?.let { t ->
                TabMenuSheet(t, onDismiss = { tabMenu = null }, onOpen = { open(t) }, onMove = { moveTab = t })
            }
            moveTab?.let { t -> MoveToSpaceSheet(t) { moveTab = null } }
            if (aaMenu && tab != null) {
                PageMenuSheet(
                    tab = tab,
                    onDismiss = { aaMenu = false },
                    onHideBar = { aaMenu = false; barHidden = true },
                    onPrivacyReport = { aaMenu = false; privacy = true },
                )
            }
            if (mainMenu && tab != null) {
                MainMenuSheet(
                    tab = tab,
                    onDismiss = { mainMenu = false },
                    a = MenuActions(
                        onNewTab = { newTab() },
                        onNewPrivate = { newTab(private = true) },
                        onMove = { moveTab = tab },
                        onLibrary = { library = true },
                        onRecent = { recentClosed = true },
                        onClearData = { clearData = true },
                        onDownloads = {
                            downloadsOpen = true
                        },
                        onFind = { finding = true },
                        onShare = { shareMenu = true },
                        onSavePdf = {
                            val name = (tab.title.ifBlank { Urls.displayHost(tab.url) }).replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(60) + ".pdf"
                            app.pool.sessionOf(tab.id)?.saveAsPdf()?.accept({ input ->
                                if (input != null) Thread { runCatching { app.downloads.write(input, name, "application/pdf") } }.start()
                            }, { ui.show("No se pudo guardar el PDF") })
                            ui.show("Guardando PDF en Descargas…")
                        },
                        onSettings = { settings = true },
                        onCustomizeHome = { settings = true },
                        onHelp = { store.newTab("https://github.com/Saerling/Fyx/issues"); showTabs = false },
                        onDefaultBrowser = {
                            runCatching {
                                val rm = if (android.os.Build.VERSION.SDK_INT >= 29) getSystemService(android.app.role.RoleManager::class.java) else null
                                if (android.os.Build.VERSION.SDK_INT >= 29 && rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER) && !rm.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)) {
                                    startActivity(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER))
                                } else {
                                    startActivity(Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                                }
                            }
                        },
                    ),
                )
            }
            if (clearData) ClearDataSheet { clearData = false }
            if (downloadsOpen) DownloadsSheet { downloadsOpen = false }
            if (recentClosed) {
                RecentlyClosedSheet(onDismiss = { recentClosed = false }) { url ->
                    store.newTab(url); showTabs = false
                }
            }
            if (shareMenu && tab != null) {
                ShareSheet(
                    tab = tab,
                    onDismiss = { shareMenu = false },
                    onSystemShare = { tab.enlace?.let { share(it, tab.title) } },
                    onFind = { shareMenu = false; finding = true },
                    onMove = { shareMenu = false; moveTab = tab },
                )
            }
            if (tabsQuick) {
                TabsQuickSheet(
                    tab = tab,
                    onDismiss = { tabsQuick = false },
                    onNewTab = { tabsQuick = false; newTab() },
                    onNewPrivate = { tabsQuick = false; newTab(private = true) },
                    onCloseTab = { tabsQuick = false; tab?.let(::closeTab) },
                    onCloseAll = {
                        tabsQuick = false
                        store.clearNormal(store.currentSpaceId).forEach { app.pool.close(it); app.thumbnails.delete(it.id) }
                        if (store.selectedTab == null) showTabs = true
                    },
                )
            }
            if (groups) {
                GroupsSheet(
                    onDismiss = { groups = false },
                    onSelect = { id ->
                        groups = false
                        store.selectSpace(id)
                    },
                    onNew = { groups = false; newSpace = true },
                    onEdit = { s -> groups = false; editSpace = s },
                    onProfile = { id ->
                        groups = false
                        store.switchProfile(id).forEach(app.pool::unload)
                        showTabs = true
                    },
                )
            }
            if (historyMenu != 0 && tab != null) {
                HistoryPopup(
                    tab = tab, direction = historyMenu,
                    onGo = { i -> app.pool.sessionOf(tab.id)?.gotoHistoryIndex(i) },
                    onDismiss = { historyMenu = 0 },
                )
                BackHandler { historyMenu = 0 }
            }
            AnimatedVisibility(
                visible = zenPanel,
                // El dock crece desde el cubo por su cuenta; aquí solo se funde (y se va más rápido de lo que llega).
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
            ) {
                ZenPanel(
                    essentials = store.essentials(),
                    spaces = store.profileSpaces,
                    currentSpaceId = store.currentSpaceId,
                    tabCount = { sp -> store.tabs.count { it.spaceId == sp.id && it.kind != TabKind.ESSENTIAL } },
                    onEssential = { t -> zenPanel = false; snapshot { open(t) } },
                    onSpace = { sp -> zenPanel = false; goToSpace(sp.id) },
                    onNewSpace = { zenPanel = false; newSpace = true },
                    onEditSpace = { sp -> zenPanel = false; editSpace = sp },
                    onNewTab = { zenPanel = false; newTab(private = store.currentSpaceId == Space.PRIVATE_ID) },
                    onClearSpace = {
                        zenPanel = false
                        val cerradas = store.clearNormal(store.currentSpaceId)
                        // Lo justo para reabrirlas con «Deshacer» (dirección, espacio, grupo y si eran privadas).
                        val copia = cerradas.map { t -> listOf(t.url, t.spaceId, t.folder, t.isPrivate.toString()) }
                        cerradas.forEach { app.pool.close(it); app.thumbnails.delete(it.id) }
                        if (store.selectedTab == null) newTab()
                        if (copia.isNotEmpty()) {
                            ui.show(if (copia.size == 1) "Se cerró 1 pestaña" else "Se cerraron ${copia.size} pestañas", "Deshacer", onAction = {
                                copia.forEach { (url, sid, folder, priv) ->
                                    store.recentlyClosed.removeAll { it.first == url }
                                    store.reopen(url, sid, TabKind.NORMAL, folder, private = priv.toBoolean())
                                }
                            })
                        } else ui.show("No había pestañas sin fijar")
                    },
                    onCompact = { zenPanel = false; barHidden = true },
                    onDismiss = { zenPanel = false },
                    tabs = tab?.let { t -> (store.pinned(t.spaceId) + store.normal(t.spaceId)).filter { it.isPrivate == t.isPrivate } }.orEmpty(),
                    currentTab = tab,
                    onTab = { t -> zenPanel = false; snapshot { open(t) } },
                    onAllTabs = { zenPanel = false; showTabsGrid() },
                    onHome = { zenPanel = false; actions?.onHome?.invoke() },
                )
            }
            BackHandler(enabled = zenPanel) { zenPanel = false }
            editSpace?.let { s -> SpaceEditorSheet(s) { editSpace = null } }
            if (newSpace) SpaceEditorSheet(null) { newSpace = false }
            if (library) {
                LibrarySheet(
                    initialSection = librarySection,
                    onDismiss = { library = false; librarySection = 0 },
                    onOpenUrl = { url ->
                        library = false
                        val t = store.selectedTab
                        if (t != null && t.isStart) { app.pool.ensure(t).loadUri(url); store.onUrl(t, url); open(t) }
                        else { store.newTab(url); showTabs = false }
                    },
                    onOpenTab = { t -> library = false; open(t) },
                )
            }
            if (privacy) PrivacyReportSheet(tab) { privacy = false }
            if (settings) {
                SettingsSheet(
                    onDismiss = { settings = false },
                    onRestart = ::restart,
                    onCheckUpdates = {
                        settings = false
                        app.updater.showSheet = true
                        scope.launch { withContext(Dispatchers.IO) { app.updater.check() } }
                    },
                )
            }
            if (app.updater.showSheet) UpdateSheet { app.updater.showSheet = false }

            ui.contextMenu?.let { req ->
                ContextMenuSheet(
                    link = req.element.linkUri,
                    image = req.element.srcUri.takeIf {
                        req.element.type == org.mozilla.geckoview.GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE
                    },
                    title = req.element.title ?: req.element.linkText,
                    onDismiss = { ui.contextMenu = null },
                    onOpenNew = { url, foreground ->
                        val private = url.startsWith("private:") || req.tab.isPrivate
                        val target = url.removePrefix("private:")
                        val t = store.newTab(target, spaceId = req.tab.spaceId, private = private, select = foreground, after = req.tab)
                        if (foreground) open(t) else ui.show("Abierta en segundo plano")
                    },
                    onShare = { share(it) },
                    onDownload = { url ->
                        app.downloads.fetch(url, private = req.tab.isPrivate, referrer = req.tab.url.takeIf { it.startsWith("http") })
                        // Los espacios aislados y los perfiles tienen sus propias cookies, y esta descarga va sin ellas.
                        if (!req.tab.isPrivate && store.spaceById(req.tab.spaceId)?.contextId(store.profileOf(req.tab)) != null) {
                            ui.show("Si el archivo pide iniciar sesión, tócalo en la página para descargarlo")
                        }
                    },
                    media = req.element.srcUri.takeIf {
                        req.element.type == org.mozilla.geckoview.GeckoSession.ContentDelegate.ContextElement.TYPE_VIDEO ||
                            req.element.type == org.mozilla.geckoview.GeckoSession.ContentDelegate.ContextElement.TYPE_AUDIO
                    },
                    onGlance = { ui.glance = GlanceRequest(req.tab, it, title = req.element.title ?: req.element.linkText, expanded = true) },
                )
            }
            ui.summary?.let { t ->
                SummarySheet(t, onDismiss = { ui.summary = null }) { url -> open(store.newTab(url, after = t)) }
            }
            ui.glance?.let { g ->
                GlanceSheet(
                    g,
                    onDismiss = { ui.glance = null },
                    onOpen = { url, foreground ->
                        val t = store.newTab(url, spaceId = g.from.spaceId, private = g.from.isPrivate, select = foreground, after = g.from)
                        TraspasoScroll.pasarA(t.id)
                        if (foreground) open(t) else ui.show("Abierta en segundo plano")
                    },
                    onOpenPrivate = { url -> open(store.newTab(url, spaceId = g.from.spaceId, private = true, after = g.from)) },
                    onShare = { share(it) },
                    onDownload = { url -> app.downloads.fetch(url, private = g.from.isPrivate, referrer = g.from.url.takeIf { it.startsWith("http") }) },
                )
            }

            // Un PDF nuevo se abre en su propia pestaña, junto a la página de la que vino.
            LaunchedEffect(ui.pdf) {
                val d = ui.pdf ?: return@LaunchedEffect
                ui.pdf = null
                val from = store.selectedTab
                val t = store.newTab(d.toUrl(), private = d.private || from?.isPrivate == true, after = from)
                store.onTitle(t, d.name.removeSuffix(".pdf").removeSuffix(".PDF"))
                open(t)
            }

            // ── Diálogos de la página ──
            ui.prompt?.let { p -> PromptHost(p, onDone = { ui.prompt = null }, onFile = filePicker::open) }
            ui.permission?.let { p -> PermissionHost(p) { ui.permission = null } }

            // Aviso de Arista: píldora de vidrio encima de la barra; entra y sale por abajo.
            val toastAction = ui.toastAction
            val current = ui.toast?.let { msg ->
                remember(ui.toastId, msg, toastAction) {
                    Aviso(ui.toastId, msg, toastAction?.first, toastAction?.second, if (toastAction != null) 4500L else 2200L)
                }
            }
            // El aviso va arriba (diseño liquid glass); con la barra arriba (tableta), debajo de ella.
            val arriba = with(LocalDensity.current) { if (showBar && barTop) barExpandedPx.toDp() + 8.dp else 10.dp }
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = arriba)) {
                AvisoHost(current, onDismiss = { id -> if (id == ui.toastId && ui.toast != null) ui.dismissToast() }, acento = LocalKaze.current.accent)
            }
        }

        // Ajustes se abre desde la Biblioteca y desde la vista de pestañas.
        LaunchedEffect(ui.openSettings) {
            if (ui.openSettings) { settings = true; ui.openSettings = false }
        }
    }

    companion object {
        const val ACCION_ATAJO = "app.kaze.browser.action.ATAJO"
        const val EXTRA_ATAJO = "atajo"
        /** La actividad que tiene puestos sus enlaces en el motor (ver onDestroy). */
        private var current: MainActivity? = null
    }

    private fun find(tab: Tab, query: String, backwards: Boolean, restart: Boolean = false) {
        val ui = app.ui
        ui.findQuery = query
        val finder = app.pool.sessionOf(tab.id)?.finder ?: return
        if (query.isEmpty()) {
            finder.clear(); ui.findTotal = 0; ui.findCurrent = 0; return
        }
        if (restart) finder.clear()
        val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
        finder.find(query, flags).accept { r ->
            ui.findTotal = r?.total ?: 0
            ui.findCurrent = r?.current ?: 0
        }
    }
}
