/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.screens

import app.kaze.browser.fx.fxOn
import app.kaze.browser.fx.hazBorde
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.kaze.browser.data.HistoryEntry
import app.kaze.browser.data.Suggestions
import app.kaze.browser.data.Tab
import app.kaze.browser.data.Urls
import app.kaze.browser.ui.components.Favicon
import app.kaze.browser.ui.components.IosGroup
import app.kaze.browser.ui.components.IosRow
import app.kaze.browser.ui.components.IosSectionHeader
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.components.SiteTile
import app.kaze.browser.ui.sheets.ClipboardBridge
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.glass
import app.kaze.browser.ui.theme.liftCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Búsqueda / dirección como en Safari: el campo queda abajo, sobre el teclado, y
 * encima van las coincidencias (pestañas abiertas, historial) y las sugerencias del buscador.
 * Con el campo vacío se muestran los Favoritos.
 */
@Composable
fun SearchScreen(
    initial: String,
    private: Boolean,
    scanRequest: Int = 0,
    onSubmit: (String) -> Unit,
    onSwitchTab: (Tab) -> Unit,
    onDismiss: () -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val engine = app.settings.searchEngine
    var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    var history by remember { mutableStateOf(emptyList<HistoryEntry>()) }
    var remote by remember { mutableStateOf(emptyList<String>()) }
    val query = field.text.trim()

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(query) {
        history = if (query.isEmpty() || private) emptyList() else withContext(Dispatchers.IO) { app.db.suggest(query, 4) }
        remote = emptyList()
        if (query.length >= 2 && app.settings.searchSuggestions && !private && !Urls.looksLikeUrl(query)) {
            delay(150)
            remote = withContext(Dispatchers.IO) { Suggestions.fetch(engine, query) }
        }
    }
    val openTabs = remember(query) {
        if (query.length < 2) emptyList()
        else app.store.tabs.filter { !it.isPrivate && !it.isStart && (it.title.contains(query, true) || it.url.contains(query, true)) }.take(3)
    }
    val favorites = app.store.favorites()

    BackHandler(onBack = onDismiss)

    // Búsqueda por voz (el dictado del teléfono) y lector de códigos QR.
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { r ->
        r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            ?.takeIf { it.isNotEmpty() }?.let { onSubmit(Urls.fromInput(it, engine)) }
    }
    val qr = androidx.activity.compose.rememberLauncherForActivityResult(com.journeyapps.barcodescanner.ScanContract()) { r ->
        val text = r.contents?.trim().orEmpty()
        when {
            text.isEmpty() -> Unit
            // Solo las direcciones web se abren solas; cualquier otro contenido queda escrito para que tú decidas.
            text.startsWith("https://", true) || text.startsWith("http://", true) -> onSubmit(text)
            else -> field = TextFieldValue(text, TextRange(text.length))
        }
    }
    fun startVoice() {
        val i = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Di qué quieres buscar")
        runCatching { voice.launch(i) }.onFailure { app.ui.show("Este teléfono no tiene dictado por voz") }
    }
    fun startQr() {
        val o = com.journeyapps.barcodescanner.ScanOptions()
            .setDesiredBarcodeFormats(com.journeyapps.barcodescanner.ScanOptions.QR_CODE)
            .setPrompt("Apunta la cámara al código QR")
            .setBeepEnabled(false)
            .setOrientationLocked(false)
        runCatching { qr.launch(o) }.onFailure { app.ui.show("No se pudo abrir la cámara") }
    }
    // Atajo "Escanear código QR" del ícono de Fyx: la cámara se abre sola.
    // También si el buscador ya estaba abierto: cada pedido nuevo abre la cámara.
    var qrAtendido by remember { mutableIntStateOf(scanRequest - 1) }
    LaunchedEffect(scanRequest) { if (scanRequest > 0 && scanRequest != qrAtendido) { qrAtendido = scanRequest; startQr() } }

    // Como Chrome: si copiaste un enlace hace poco, se ofrece abrirlo. Solo se mira la descripción de lo
    // copiado (Android no avisa); el contenido se lee al tocar, así el aviso "pegado desde" sale solo entonces.
    val context = androidx.compose.ui.platform.LocalContext.current
    val hayEnlaceCopiado = remember { !private && Portapapeles.tieneEnlace(context) }

    Box(Modifier.fillMaxSize().background(k.paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = false) {
                if (query.isEmpty()) {
                    if (hayEnlaceCopiado) {
                        item {
                            IosSectionHeader("Enlace copiado")
                            IosGroup {
                                IosRow("Abrir el enlace que copiaste", Icons.Outlined.ContentPaste, divider = false) {
                                    val texto = Portapapeles.leerEnlace(context)
                                    if (texto != null) onSubmit(Urls.fromInput(texto, engine)) else app.ui.show("Lo que copiaste no es un enlace")
                                }
                            }
                        }
                    }
                    if (initial.isNotEmpty() && Urls.looksLikeUrl(initial)) {
                        item {
                            IosSectionHeader("Página actual")
                            IosGroup {
                                IosRow(initial, Icons.Outlined.ContentCopy, subtitle = "Copiar dirección", divider = false) {
                                    ClipboardBridge.copy?.invoke(initial)
                                }
                            }
                        }
                    }
                    if (favorites.isNotEmpty()) {
                        item {
                            Text("FAVORITOS", style = KazeType.sectionHeader, color = k.ink55, modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 12.dp))
                            Column(Modifier.padding(horizontal = 12.dp)) {
                                favorites.take(8).chunked(4).forEach { row ->
                                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                        row.forEach { t ->
                                            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                                SiteTile(t.url, t.title.ifBlank { Urls.displayHost(t.url) }, onClick = { app.store.favoriteTab(t)?.let(onSwitchTab) ?: onSubmit(t.url) })
                                            }
                                        }
                                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        IosSectionHeader("Mejor coincidencia")
                        IosGroup {
                            if (Urls.looksLikeUrl(query)) {
                                IosRow(Urls.fromInput(query, engine), Icons.AutoMirrored.Outlined.CallMade, subtitle = "Ir al sitio", divider = openTabs.isNotEmpty() || history.isNotEmpty()) {
                                    onSubmit(Urls.fromInput(query, engine))
                                }
                            } else {
                                IosRow(query, Icons.Outlined.Search, subtitle = "Buscar con ${engine.label}", divider = openTabs.isNotEmpty() || history.isNotEmpty()) {
                                    onSubmit(engine.searchUrl(query))
                                }
                            }
                            openTabs.forEachIndexed { i, t ->
                                IosRow(
                                    t.displayTitle, subtitle = "Cambiar a pestaña · ${Urls.displayHost(t.url)}",
                                    leading = { Icon(Icons.Outlined.Tab, null, tint = k.accent, modifier = Modifier.size(22.dp)) },
                                    divider = i < openTabs.lastIndex || history.isNotEmpty(),
                                ) { onSwitchTab(t) }
                            }
                            history.forEachIndexed { i, h ->
                                IosRow(
                                    h.title.ifBlank { Urls.displayHost(h.url) }, subtitle = Urls.displayHost(h.url),
                                    leading = { Favicon(h.url, 22.dp) }, divider = i < history.lastIndex,
                                ) { onSubmit(h.url) }
                            }
                        }
                    }
                    val sugg = remote.filter { !it.equals(query, true) }
                    if (sugg.isNotEmpty()) {
                        item {
                            IosSectionHeader("Sugerencias de ${engine.label}")
                            IosGroup {
                                sugg.forEachIndexed { i, s ->
                                    IosRow(s, Icons.Outlined.Search, iconTint = k.ink55, divider = i < sugg.lastIndex) { onSubmit(engine.searchUrl(s)) }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }

            // Campo abajo, como en Safari, con "Cancelar".
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp)
                    .glass(RoundedCornerShape(24.dp)).padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f).height(44.dp).liftCard(RoundedCornerShape(12.dp)).then(if (fxOn("searchinput")) Modifier.hazBorde(12.dp, k.accent) else Modifier).padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Search, null, tint = k.ink55, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = field,
                        onValueChange = { field = it },
                        singleLine = true,
                        textStyle = KazeType.body.copy(color = k.ink),
                        cursorBrush = SolidColor(k.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                        keyboardActions = KeyboardActions(onGo = { if (query.isNotEmpty()) onSubmit(Urls.fromInput(query, engine)) }),
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        decorationBox = { inner ->
                            if (field.text.isEmpty()) {
                                Text(if (private) "Búsqueda privada" else "Buscar o escribir dirección", style = KazeType.body, color = k.ink55, maxLines = 1)
                            }
                            inner()
                        },
                    )
                    if (field.text.isNotEmpty()) {
                        Box(Modifier.size(36.dp).clip(CircleShape).clickable { field = TextFieldValue("") }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Cancel, "Borrar", tint = k.ink35, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Box(Modifier.size(36.dp).clip(CircleShape).clickable { startVoice() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Mic, "Buscar por voz", tint = k.ink55, modifier = Modifier.size(20.dp))
                        }
                        Box(Modifier.size(36.dp).clip(CircleShape).clickable { startQr() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.QrCodeScanner, "Leer código QR", tint = k.ink55, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(
                    "Cancelar", style = KazeType.body, color = k.accent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDismiss).padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}


/** Enlace copiado en el portapapeles (para "Abrir el enlace que copiaste"). */
internal object Portapapeles {
    /** Hace cuánto vale lo copiado: pasado ese tiempo ya no se ofrece (como Chrome). */
    private const val VIGENCIA_MS = 5 * 60_000L

    /** ¿Lo último copiado (hace poco) parece un enlace? Sin leer el contenido en Android 12+. */
    fun tieneEnlace(context: android.content.Context): Boolean = runCatching {
        val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return false
        if (!cm.hasPrimaryClip()) return false
        val d = cm.primaryClipDescription ?: return false
        if (!d.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_PLAIN) && !d.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_URILIST)) return false
        if (android.os.SystemClock.elapsedRealtime() - d.timestamp > VIGENCIA_MS) return false
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            // Android ya clasificó lo copiado: se sabe si es un enlace sin abrirlo.
            d.classificationStatus == android.content.ClipDescription.CLASSIFICATION_COMPLETE &&
                d.getConfidenceScore(android.view.textclassifier.TextClassifier.TYPE_URL) >= 0.7f
        } else {
            leerEnlace(context) != null
        }
    }.getOrDefault(false)

    /** El enlace copiado, o null si no es uno. */
    fun leerEnlace(context: android.content.Context): String? = runCatching {
        val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return null
        val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        t.takeIf { it.isNotEmpty() && it.length < 4096 && !it.contains(' ') && Urls.looksLikeUrl(it) }
    }.getOrNull()
}
