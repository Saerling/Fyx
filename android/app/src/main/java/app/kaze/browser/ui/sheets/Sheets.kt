/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.sheets

import androidx.compose.material.icons.outlined.AutoAwesome
import app.kaze.browser.engine.UltimoToque
import app.kaze.browser.fx.*
import app.kaze.browser.ui.arista.AccionRedonda
import app.kaze.browser.ui.arista.FilaAcciones
import app.kaze.browser.ui.arista.HojaArista
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import app.kaze.browser.ui.screens.folderColor
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImportContacts
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kaze.browser.data.Space
import androidx.compose.material.icons.outlined.PersonAdd
import app.kaze.browser.data.Profile
import app.kaze.browser.data.SpacePalette
import app.kaze.browser.data.Tab
import app.kaze.browser.data.TabKind
import app.kaze.browser.data.Urls
import app.kaze.browser.engine.Engine
import app.kaze.browser.ui.components.Favicon
import app.kaze.browser.ui.components.IosGroup
import app.kaze.browser.ui.components.IosRow
import app.kaze.browser.ui.components.IosSectionHeader
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.components.tap
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.SystemRed
import app.kaze.browser.ui.theme.card
import app.kaze.browser.ui.theme.liftCard
import app.kaze.browser.ui.theme.spaceColor
import org.json.JSONObject

/** Cómo abre un panel: lo corto crece donde tocaste, lo largo abre su pantalla y la hoja es para decidir. */
enum class ModoPanel { CRECE, PANTALLA, HOJA }

/** Panel de Fyx (ver [ModoPanel]): sigue al dedo, se cierra con un tirón y vuelve a donde nació. */
@Composable
fun KazeSheet(onDismiss: () -> Unit, full: Boolean = false, modo: ModoPanel = if (full) ModoPanel.PANTALLA else ModoPanel.CRECE, content: @Composable ColumnScope.() -> Unit) {
    val k = LocalKaze.current
    // El punto se toma al abrir: si luego se toca dentro, el panel no cambia de sitio.
    val origen = androidx.compose.runtime.remember {
        // Sin ningún toque todavía (teclado), el panel sale de abajo como una hoja.
        if (modo == ModoPanel.HOJA || (UltimoToque.x == 0f && UltimoToque.y == 0f)) null else androidx.compose.ui.geometry.Offset(UltimoToque.x, UltimoToque.y)
    }
    HojaArista(
        onDismiss = onDismiss,
        origen = origen,
        pantalla = modo == ModoPanel.PANTALLA,
        fondo = k.paper,
        tinta = k.ink,
        // Con vidrio, la hoja flota (separada de los bordes) y es redonda en las cuatro esquinas, como en el diseño.
        forma = k.cornerOr(28).let { r -> if (k.glassOn || modo == ModoPanel.CRECE) RoundedCornerShape(r.dp) else RoundedCornerShape(topStart = r.dp, topEnd = r.dp) },
        barrasClaras = !k.isDark,
        asa = {
            Box(Modifier.padding(top = 8.dp, bottom = 8.dp).size(36.dp, 5.dp).clip(CircleShape).background(k.ink.copy(alpha = 0.18f)))
        },
    ) {
        // Dentro de la hoja de vidrio, las tarjetas y grupos también son translúcidos (escarcha sobre escarcha).
        val kHoja = if (k.glassOn && modo != ModoPanel.PANTALLA) k.copy(card = k.card.copy(alpha = if (k.isDark) 0.45f else 0.55f)) else k
        androidx.compose.runtime.CompositionLocalProvider(LocalKaze provides kHoja) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp), content = content)
        }
    }
}

/** Título de hoja con "OK" a la derecha, como los modales de iOS. */
@Composable
fun SheetTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    val k = LocalKaze.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = KazeType.title2, color = k.ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = k.ink,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(k.lift).clickable(onClick = onAction).padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun PageHeader(tab: Tab) {
    val k = LocalKaze.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).card(RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Favicon(tab.url, 28.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tab.displayTitle, style = KazeType.headline, color = k.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Urls.displayHost(tab.url), style = KazeType.footnote, color = k.ink55, maxLines = 1)
        }
    }
}

/** Copiar al portapapeles; lo conecta MainActivity (necesita un Context). */
object ClipboardBridge {
    var copy: ((String) -> Unit)? = null
}

/** Interruptor verde de iOS. */
@Composable
fun KazeSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val k = LocalKaze.current
    if (fxOn("switch")) { InterruptorCoss(checked, onChange, color = k.accent); return }
    if (k.material) {
        // Interruptor de Material 3: pista del color principal y palomita en el círculo.
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            thumbContent = if (checked) { { Icon(Icons.Outlined.Check, null, Modifier.size(SwitchDefaults.IconSize), tint = k.accent) } } else null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = k.accent, checkedThumbColor = k.paper, checkedBorderColor = k.accent,
                uncheckedTrackColor = k.tonal, uncheckedThumbColor = k.ink55, uncheckedBorderColor = k.ink55,
            ),
        )
    } else {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                // Arista: encendido con el acento (el verde de iOS no es de la paleta).
                checkedTrackColor = k.accent, checkedThumbColor = Color.White, checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = k.ink.copy(alpha = if (k.isDark) 0.22f else 0.14f), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

/** Botón grande de iOS (relleno gris o color). */
@Composable
fun TextPill(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val k = LocalKaze.current
    Box(
        modifier.height(if (k.material) 52.dp else 50.dp).tap(onClick)
            .then(if (k.material) Modifier.clip(RoundedCornerShape(50)).background(k.tonal) else Modifier.liftCard(RoundedCornerShape(14.dp))),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = KazeType.headline, color = color)
    }
}

// ── "AA": opciones de la página ───────────────────────────────────────

@Composable
fun PageMenuSheet(
    tab: Tab,
    onDismiss: () -> Unit,
    onHideBar: () -> Unit,
    onPrivacyReport: () -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val pool = app.pool
    var size by remember { mutableStateOf(app.settings.textSize) }
    var readerTheme by remember { mutableStateOf("claro") }
    var readerFont by remember { mutableStateOf("serif") }

    fun setSize(v: Int) {
        size = v.coerceIn(50, 300)
        app.settings.textSize = size
        Engine.applyTextSize(app.runtime, size)
    }

    KazeSheet(onDismiss) {
        // Tamaño del texto: A  100 %  A
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(48.dp).card(RoundedCornerShape(50)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).height(48.dp).clickable { setSize(size - 10) }, contentAlignment = Alignment.Center) {
                Text("A", fontSize = 14.sp, color = k.ink)
            }
            Text("$size %", style = KazeType.headline, color = k.ink, modifier = Modifier.clickable { setSize(100) }.padding(8.dp))
            Box(Modifier.weight(1f).height(48.dp).clickable { setSize(size + 10) }, contentAlignment = Alignment.Center) {
                Text("A", fontSize = 22.sp, color = k.ink)
            }
        }
        Spacer(Modifier.height(14.dp))
        IosGroup {
            IosRow(
                if (tab.readerMode) "Ocultar Lector" else "Mostrar Lector",
                Icons.Outlined.ImportContacts,
                subtitle = if (!tab.readerable && !tab.readerMode) "No hay un artículo en esta página" else null,
                enabled = tab.readerable || tab.readerMode,
            ) { pool.setReader(tab, !tab.readerMode); onDismiss() }
            val other = tab.pageLang != null && tab.pageLang != pool.userLang
            IosRow(
                if (tab.translated) "Ver original" else "Traducir al español",
                Icons.Outlined.Translate,
                subtitle = when {
                    tab.translated -> null
                    other -> "Página en ${java.util.Locale.forLanguageTag(tab.pageLang!!).getDisplayLanguage(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])}"
                    else -> "La página ya está en tu idioma"
                },
                enabled = tab.translated || other,
            ) { if (tab.translated) pool.showOriginal(tab) else pool.translate(tab); onDismiss() }
            IosRow("Ocultar barra de herramientas", Icons.Outlined.UnfoldLess) { onHideBar(); onDismiss() }
            if (!tab.isPrivate && tab.url.startsWith("http")) IosRow("Resumir página", Icons.Outlined.AutoAwesome) { onDismiss(); app.ui.summary = tab }
            // Si una página no carga bien, a veces es el bloqueo de rastreadores: se puede apagar solo aquí.
            var tracking by remember(tab.id) { mutableStateOf(true) }
            LaunchedEffect(tab.id, tab.url) { pool.trackingOn(tab) { tracking = it } }
            IosRow(
                "Bloquear rastreadores en este sitio", Icons.Outlined.Shield,
                subtitle = if (tracking) null else "Desactivado aquí: prueba si la página no cargaba bien",
                trailing = { KazeSwitch(tracking) { tracking = it; pool.setTracking(tab, it) } },
            ) { tracking = !tracking; pool.setTracking(tab, tracking) }
            IosRow(
                "Versión de escritorio", Icons.Outlined.DesktopWindows,
                trailing = { KazeSwitch(tab.desktopMode) { pool.setDesktopMode(tab, it) } },
            ) { pool.setDesktopMode(tab, !tab.desktopMode) }
            // Ajustes por sitio (como la hoja de página de Fir): JavaScript y borrar lo que guardó el sitio.
            if (app.settings.javascript && tab.url.startsWith("http")) {
                var js by remember(tab.id, tab.url) { mutableStateOf(pool.jsOn(tab)) }
                IosRow(
                    "JavaScript en este sitio", Icons.Outlined.Code,
                    subtitle = if (js) null else "Apagado aquí: la página carga más rápido pero puede fallar",
                    trailing = { KazeSwitch(js) { js = it; pool.setJs(tab, it) } },
                ) { js = !js; pool.setJs(tab, js) }
                IosRow("Borrar datos de este sitio", Icons.Outlined.DeleteSweep, titleColor = SystemRed) { pool.clearSiteData(tab); onDismiss() }
            }
            IosRow(
                "Reporte de privacidad", Icons.Outlined.Shield,
                subtitle = "${tab.trackersBlocked} rastreadores bloqueados en esta página", divider = false, chevron = true,
            ) { onDismiss(); onPrivacyReport() }
        }

        if (tab.readerMode) {
            IosSectionHeader("Apariencia del Lector")
            IosGroup {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(
                        "claro" to Color.White, "sepia" to Color(0xFFF8F1E3), "gris" to Color(0xFF4A4A4D), "oscuro" to Color.Black,
                    ).forEach { (name, c) ->
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(c)
                                .border(if (readerTheme == name) 3.dp else 1.dp, if (readerTheme == name) k.accent else k.separator, CircleShape)
                                .clickable {
                                    readerTheme = name
                                    pool.readerOptions(tab, JSONObject().put("tema", name))
                                },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("serif" to "Georgia", "sans" to "Sistema").forEach { (id, label) ->
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(50))
                                .background(if (readerFont == id) k.ink else k.lift)
                                .clickable {
                                    readerFont = id
                                    pool.readerOptions(tab, JSONObject().put("fuente", id))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, fontFamily = if (id == "serif") FontFamily.Serif else FontFamily.Default, color = if (readerFont == id) k.paper else k.ink)
                        }
                    }
                }
            }
        }
    }
}

// ── Compartir y más (botón ⬆) ─────────────────────────────────────────

@Composable
fun ShareSheet(
    tab: Tab,
    onDismiss: () -> Unit,
    onSystemShare: () -> Unit,
    onFind: () -> Unit,
    onMove: () -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val store = app.store
    KazeSheet(onDismiss) {
        PageHeader(tab)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Un PDF se comparte con su dirección de internet, nunca con la interna; si es un archivo del teléfono, lo comparte su visor.
            val enlace = tab.enlace
            if (enlace != null) {
                BigAction(Icons.Outlined.Share, "Compartir", Modifier.weight(1f)) { onDismiss(); onSystemShare() }
                BigAction(Icons.Outlined.ContentCopy, "Copiar", Modifier.weight(1f)) { ClipboardBridge.copy?.invoke(enlace); onDismiss() }
            }
            if (!tab.isPdf) BigAction(Icons.Outlined.FindInPage, "Buscar en la página", Modifier.weight(1f)) { onDismiss(); onFind() }
        }
        Spacer(Modifier.height(8.dp))
        IosGroup {
            if (!tab.isPrivate) {
                if (tab.kind == TabKind.ESSENTIAL) {
                    IosRow("Quitar de Essentials", Icons.Outlined.StarBorder) { store.setKind(tab, TabKind.PINNED); onDismiss() }
                } else {
                    IosRow("Añadir a Essentials", Icons.Outlined.Star) { store.setKind(tab, TabKind.ESSENTIAL); app.ui.show("Añadida a Essentials"); onDismiss() }
                }
                IosRow("Añadir a la lista de lectura", Icons.AutoMirrored.Outlined.MenuBook) {
                    app.db.addToReadingList(tab.enlace ?: tab.url, tab.title); app.ui.show("Añadida a la lista de lectura"); onDismiss()
                }
                when (tab.kind) {
                    TabKind.NORMAL -> IosRow("Fijar pestaña", Icons.Outlined.PushPin) { store.setKind(tab, TabKind.PINNED); onDismiss() }
                    TabKind.PINNED -> IosRow("Desfijar pestaña", Icons.Outlined.PushPin) { unpinWithUndo(app, tab); onDismiss() }
                    TabKind.ESSENTIAL -> Unit
                }
                val home = tab.pinnedUrl
                if (home != null && home != tab.url) {
                    IosRow("Volver a la página fijada", Icons.Outlined.Home) { app.pool.ensure(tab).loadUri(home); onDismiss() }
                }
                if (store.profileSpaces.size > 1) IosRow("Mover a otro espacio", Icons.AutoMirrored.Outlined.DriveFileMove) { onDismiss(); onMove() }
            }
            IosRow("Cerrar pestaña", Icons.Outlined.Close, iconTint = SystemRed, titleColor = SystemRed, divider = false) {
                closeWithUndo(app, tab); onDismiss()
            }
        }
    }
}

@Composable
private fun BigAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val k = LocalKaze.current
    Column(
        modifier.height(78.dp).card(RoundedCornerShape(16.dp)).tap(onClick).padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = k.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = KazeType.footnote, color = k.ink, maxLines = 2, textAlign = TextAlign.Center)
    }
}

// ── Menú rápido del botón de pestañas (mantener presionado) ───────────

@Composable
fun TabsQuickSheet(
    tab: Tab?,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivate: () -> Unit,
    onCloseTab: () -> Unit,
    onCloseAll: () -> Unit,
) {
    KazeSheet(onDismiss) {
        Spacer(Modifier.height(6.dp))
        IosGroup {
            IosRow("Nueva pestaña", Icons.Outlined.Add) { onDismiss(); onNewTab() }
            IosRow("Nueva pestaña privada", Icons.Outlined.VisibilityOff) { onDismiss(); onNewPrivate() }
            if (tab != null) IosRow("Cerrar esta pestaña", Icons.Outlined.Close) { onDismiss(); onCloseTab() }
            IosRow("Cerrar todas las pestañas del grupo", Icons.Outlined.Close, iconTint = SystemRed, titleColor = SystemRed, divider = false) {
                onDismiss(); onCloseAll()
            }
        }
    }
}

// ── Mantener presionada una pestaña o un favorito ─────────────────────

/**
 * Menú de una pestaña (mantener presionada). Además de lo básico, maneja sus grupos: añadirla a uno
 * existente o a uno nuevo, renombrar el suyo o sacarla. Las páginas del menú cambian dentro de la
 * misma hoja con un resorte suave (sin cerrar y abrir otra).
 */
@Composable
fun TabMenuSheet(tab: Tab, onDismiss: () -> Unit, onOpen: () -> Unit, onMove: () -> Unit, startPage: String = "menu") {
    val app = LocalApp.current
    val store = app.store
    var page by remember { mutableStateOf(startPage) }
    KazeSheet(onDismiss) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != "menu"
                val slide = spring<IntOffset>(dampingRatio = 0.9f, stiffness = 420f)
                (fadeIn(tween(180, 60)) + slideInHorizontally(slide) { w -> if (forward) w / 5 else -w / 5 }) togetherWith
                    (fadeOut(tween(120)) + slideOutHorizontally(slide) { w -> if (forward) -w / 5 else w / 5 }) using
                    SizeTransform(clip = false) { _, _ -> spring(dampingRatio = 0.85f, stiffness = 420f) }
            },
            label = "menu",
        ) { p ->
            Column {
                when (p) {
                    "groups" -> GroupPicker(tab, onBack = { page = "menu" }, onNew = { page = "new" }, onDone = onDismiss)
                    "new" -> GroupName(
                        title = "Nuevo grupo", action = "Crear",
                        initial = store.newFolderName(tab.spaceId, tab.kind),
                        onBack = { page = if (startPage == "new") "menu" else "groups" },
                    ) { name ->
                        store.setFolder(listOf(tab), name)
                        app.ui.show("Añadida al grupo «$name»")
                        onDismiss()
                    }
                    "rename" -> GroupName(
                        title = "Renombrar grupo", action = "Guardar", initial = tab.folder, onBack = { page = "menu" },
                        existing = store.folders(tab.spaceId, tab.kind).toSet() - tab.folder,
                    ) { name ->
                        store.renameFolder(tab.spaceId, tab.folder, name, tab.kind)
                        onDismiss()
                    }
                    else -> TabMenuMain(tab, onDismiss, onOpen, onMove, onGroups = { page = "groups" }, onRename = { page = "rename" })
                }
            }
        }
    }
}

@Composable
private fun TabMenuMain(tab: Tab, onDismiss: () -> Unit, onOpen: () -> Unit, onMove: () -> Unit, onGroups: () -> Unit, onRename: () -> Unit) {
    val app = LocalApp.current
    val store = app.store
    PageHeader(tab)
    // Las dos acciones de siempre como esferas de Arista; el resto en la lista.
    FilaAcciones(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)) {
        AccionRedonda(Icons.AutoMirrored.Outlined.OpenInNew, "Abrir", Modifier.weight(1f)) { onDismiss(); onOpen() }
        AccionRedonda(Icons.Outlined.Close, "Cerrar pestaña", Modifier.weight(1f), peligro = true) { closeWithUndo(app, tab); onDismiss() }
    }
    if (!tab.isPrivate && !tab.isStart) IosGroup {
        run {
            if (tab.kind == TabKind.ESSENTIAL) {
                IosRow("Quitar de Essentials", Icons.Outlined.StarBorder) { store.setKind(tab, TabKind.PINNED); onDismiss() }
            } else {
                IosRow("Añadir a Essentials", Icons.Outlined.Star) { store.setKind(tab, TabKind.ESSENTIAL); onDismiss() }
            }
            when (tab.kind) {
                TabKind.NORMAL -> IosRow("Fijar pestaña", Icons.Outlined.PushPin) { store.setKind(tab, TabKind.PINNED); onDismiss() }
                TabKind.PINNED -> IosRow("Desfijar pestaña", Icons.Outlined.PushPin) { unpinWithUndo(app, tab); onDismiss() }
                TabKind.ESSENTIAL -> Unit
            }
            if (tab.kind != TabKind.ESSENTIAL) {
                IosRow("Añadir a un grupo…", Icons.Outlined.CreateNewFolder, chevron = true, onClick = onGroups)
                if (tab.folder.isNotEmpty()) {
                    IosRow("Renombrar grupo «${tab.folder}»", Icons.Outlined.DriveFileRenameOutline, onClick = onRename)
                    IosRow("Sacar del grupo", Icons.Outlined.FolderOff) { store.setFolder(listOf(tab), ""); onDismiss() }
                }
            }
            if (store.profileSpaces.size > 1) IosRow("Mover a otro espacio", Icons.AutoMirrored.Outlined.DriveFileMove) { onDismiss(); onMove() }
            tab.enlace?.let { enlace ->
                IosRow("Copiar dirección", Icons.Outlined.ContentCopy, divider = false) { ClipboardBridge.copy?.invoke(enlace); onDismiss() }
            }
        }
    }
}

/**
 * Cerrar una pestaña desde el menú. Si está sincronizada con Zen, el aviso lo dice, trae "Deshacer" y
 * la subida espera a que el aviso desaparezca: si se deshace, en Zen no pasa nada.
 */
internal fun closeWithUndo(app: app.kaze.browser.Kaze, tab: Tab) {
    val store = app.store
    val zenId = tab.zenId
    // Si está en Zen, el cierre no se sube mientras se vea el aviso de "Deshacer" (y al menos 5 s).
    val release = zenId?.let { app.tabSync.hold(it) }
    val url = tab.url
    val sid = tab.spaceId
    val kind = tab.kind
    val folder = tab.folder
    val home = tab.pinnedUrl
    val priv = tab.isPrivate
    app.pool.close(tab); store.close(tab); app.thumbnails.delete(tab.id)
    if (zenId != null || kind != TabKind.NORMAL) {
        app.ui.show(if (zenId != null) "Pestaña cerrada (también se quitará de Zen)" else "Pestaña cerrada", "Deshacer", onAction = {
            store.recentlyClosed.removeAll { it.first == url }
            store.reopen(url, sid, kind, folder, zenId, home, priv)
        }, onDismiss = release)
    }
}

/** Desfijar con aviso y "Deshacer" si la fijada está en Zen (el cambio se sube cuando el aviso se va). */
internal fun unpinWithUndo(app: app.kaze.browser.Kaze, tab: Tab) {
    val store = app.store
    val zenId = tab.zenId
    val folder = tab.folder
    val home = tab.pinnedUrl
    val position = tab.position
    val release = zenId?.let { app.tabSync.hold(it) }
    store.setKind(tab, TabKind.NORMAL)
    if (zenId != null) {
        app.ui.show("Desfijada (también se quitará de Zen)", "Deshacer", onAction = {
            // Si mientras tanto se cerró, no hay nada que deshacer.
            store.tabById(tab.id)?.let { t -> store.repin(t, folder, home, position) }
        }, onDismiss = release)
    }
}

/** "Añadir a un grupo": los grupos del espacio (de fijadas o de normales, según la pestaña) y "Nuevo grupo". */
@Composable
internal fun GroupPicker(tab: Tab, onBack: () -> Unit, onNew: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val store = app.store
    SheetTitle("Añadir a un grupo", "Atrás", onBack)
    Text(
        if (tab.kind == TabKind.PINNED) "Grupos de fijadas de este espacio. Se sincronizan como carpetas de Zen." else "Grupos de pestañas de este espacio.",
        style = KazeType.footnote, color = k.ink55, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
    )
    val groups = store.folders(tab.spaceId, tab.kind)
    IosGroup {
        groups.forEach { name ->
            val count = store.folderTabs(tab.spaceId, name, tab.kind).size
            val current = name == tab.folder
            IosRow(
                name, subtitle = if (count == 1) "1 pestaña" else "$count pestañas", enabled = !current,
                leading = {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(folderColor(name)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Folder, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                },
                trailing = { if (current) Icon(Icons.Outlined.Check, null, tint = k.accent) },
            ) {
                store.setFolder(listOf(tab), name)
                app.ui.show("Añadida al grupo «$name»")
                onDone()
            }
        }
        IosRow("Nuevo grupo…", Icons.Outlined.Add, titleColor = k.accent, iconTint = k.accent, divider = false, onClick = onNew)
    }
}

/** Nombre de un grupo (nuevo o renombrado), con el teclado abierto y "Crear"/"Guardar" arriba. */
@Composable
private fun GroupName(title: String, action: String, initial: String, onBack: () -> Unit, existing: Set<String> = emptySet(), onSave: (String) -> Unit) {
    val k = LocalKaze.current
    var name by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    fun save() {
        name.text.trim().takeIf { it.isNotEmpty() }?.let(onSave)
    }
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Atrás", style = KazeType.body, color = k.accent) }
        Text(title, style = KazeType.headline, color = k.ink, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Box(
            Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(RoundedCornerShape(50))
                .clickable(enabled = name.text.isNotBlank()) { save() }.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text(action, style = KazeType.headline, color = if (name.text.isBlank()) k.ink35 else k.accent) }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(48.dp).card(RoundedCornerShape(50)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint by animateColorAsState(folderColor(name.text.trim()), spring(stiffness = 300f), label = "color")
        Icon(Icons.Outlined.Folder, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = name, onValueChange = { if (it.text.length <= 40) name = it }, singleLine = true,
            textStyle = KazeType.body.copy(color = k.ink), cursorBrush = SolidColor(k.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier.weight(1f).focusRequester(focus),
            decorationBox = { inner -> if (name.text.isEmpty()) Text("Nombre del grupo", style = KazeType.body, color = k.ink55); inner() },
        )
    }
    // Renombrar a un nombre que ya existe junta los dos grupos: se avisa antes de guardar.
    androidx.compose.animation.AnimatedVisibility(
        visible = name.text.trim() in existing,
        enter = androidx.compose.animation.expandVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) + fadeIn(),
        exit = androidx.compose.animation.shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 500f)) + fadeOut(),
    ) {
        Text(
            "Ya hay un grupo con ese nombre; se unirán.", style = KazeType.footnote, color = k.ink55,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
        )
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun MoveToSpaceSheet(tab: Tab, onDismiss: () -> Unit) {
    val app = LocalApp.current
    KazeSheet(onDismiss) {
        SheetTitle("Mover a otro espacio")
        Spacer(Modifier.height(8.dp))
        IosGroup {
            val list = app.store.profileSpaces.sortedBy { it.position }
            list.forEachIndexed { i, s ->
                IosRow(
                    s.name, leading = { Text(s.emoji, fontSize = 20.sp) }, divider = i < list.lastIndex,
                    enabled = s.id != tab.spaceId,
                    trailing = { if (s.id == tab.spaceId) Icon(Icons.Outlined.Check, null, tint = LocalKaze.current.accent) },
                ) {
                    app.pool.unload(tab) // cambia el contexto de cookies si el grupo está aislado
                    app.store.moveToSpace(tab, s.id)
                    onDismiss()
                }
            }
        }
    }
}

// ── Grupos de pestañas (los espacios) ─────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GroupsSheet(
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onEdit: (Space) -> Unit,
    onProfile: (String) -> Unit,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val store = app.store
    // Perfiles (como Safari): cada uno con sus grupos, Essentials, historial y cookies.
    var editing by remember { mutableStateOf<Profile?>(null) }
    var creating by remember { mutableStateOf(false) }
    KazeSheet(onDismiss) {
        SheetTitle("Grupos de pestañas", "OK", onDismiss)
        // La hoja se desplaza: con muchos grupos, nada (perfiles incluidos) queda fuera de la pantalla.
        Column(Modifier.verticalScroll(rememberScrollState())) {
        // Perfiles arriba, como píldoras: tocar cambia de perfil, mantener lo edita, "+" crea uno.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            store.profiles.sortedBy { it.position }.forEach { p ->
                val actual = store.currentProfileId == p.id
                Row(
                    Modifier.height(44.dp).clip(CircleShape)
                        .background(if (actual) k.ink else k.ink.copy(alpha = 0.07f))
                        .combinedClickable(onLongClickLabel = "Editar perfil", onLongClick = { editing = p }) { onProfile(p.id) }
                        .semantics { contentDescription = "Perfil ${p.name}" + if (actual) ", actual. Mantén para editarlo" else ". Mantén para editarlo" }
                        .padding(start = 10.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(p.emoji, fontSize = 18.sp)
                    Text(p.name, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = if (actual) k.paper else k.ink, maxLines = 1)
                }
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(k.ink.copy(alpha = 0.07f)).clickable { creating = true }
                    .semantics { contentDescription = "Nuevo perfil" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.PersonAdd, null, tint = k.ink, modifier = Modifier.size(20.dp)) }
        }
        IosGroup {
            val privados = store.tabs.count { it.isPrivate }
            IosRow(
                "Privada", leading = { Text("🕶️", fontSize = 20.sp) },
                subtitle = if (privados == 0) "Sin pestañas" else "$privados pestañas",
                trailing = { if (store.currentSpaceId == Space.PRIVATE_ID) Icon(Icons.Outlined.Check, null, tint = k.accent) },
                divider = false,
            ) { onSelect(Space.PRIVATE_ID) }
        }
        IosSectionHeader("Grupos de ${store.currentProfile?.name ?: "este perfil"}")
        IosGroup {
            val list = store.profileSpaces.sortedBy { it.position }
            list.forEach { s ->
                val n = store.tabs.count { it.spaceId == s.id && it.kind != TabKind.ESSENTIAL }
                IosRow(
                    s.name, leading = { Text(s.emoji, fontSize = 20.sp) },
                    subtitle = if (n == 1) "1 pestaña" else "$n pestañas",
                    trailing = {
                        if (store.currentSpaceId == s.id) Icon(Icons.Outlined.Check, null, tint = k.accent, modifier = Modifier.padding(end = 8.dp))
                        Icon(
                            Icons.Outlined.Edit, "Editar grupo", tint = k.ink55,
                            modifier = Modifier.size(34.dp).clip(CircleShape).clickable { onEdit(s) }.padding(7.dp),
                        )
                    },
                ) { onSelect(s.id) }
            }
            IosRow("Nuevo grupo de pestañas", Icons.Outlined.AddBox, divider = false) { onNew() }
        }
        IosGroup(Modifier.padding(top = 12.dp)) {
            IosRow("Ajustes", Icons.Outlined.Settings, divider = false) { onDismiss(); app.ui.openSettings = true }
        }
        }
        if (creating || editing != null) {
            val p = editing
            ProfileDialog(
                profile = p,
                onDismiss = { creating = false; editing = null },
                onSave = { name, emoji ->
                    if (p == null) onProfile(store.addProfile(name, emoji).id)
                    else { p.name = name; p.emoji = emoji; store.updateProfile(p) }
                    creating = false; editing = null
                },
                onDelete = if (p != null && p.id != Profile.DEFAULT_ID) {
                    { store.deleteProfile(p.id).forEach(app.pool::close); editing = null }
                } else null,
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Crear o editar un grupo: nombre, ícono, colores y aislamiento. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceEditorSheet(space: Space?, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val store = app.store
    var name by remember { mutableStateOf(space?.name ?: "") }
    var emoji by remember { mutableStateOf(space?.emoji ?: SpacePalette.emojis.random()) }
    var colors by remember { mutableStateOf(space?.colors ?: SpacePalette.presets.random()) }
    var isolated by remember { mutableStateOf(space?.isolated ?: false) }

    fun save() {
        val n = name.trim().ifEmpty { "Grupo" }
        if (space == null) {
            val s = store.addSpace(n, emoji, colors)
            s.isolated = isolated
            store.updateSpace(s)
            store.selectSpace(s.id)
        } else {
            if (space.isolated != isolated) store.tabs.filter { it.spaceId == space.id }.forEach(app.pool::unload)
            space.name = n; space.emoji = emoji; space.colors = colors; space.isolated = isolated
            store.updateSpace(space)
        }
        onDismiss()
    }

    KazeSheet(onDismiss, full = true) {
        SheetTitle(if (space == null) "Nuevo grupo" else "Editar grupo", "OK") { save() }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(48.dp).card(RoundedCornerShape(50)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(emoji, fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                    textStyle = KazeType.body.copy(color = k.ink), cursorBrush = SolidColor(k.accent), modifier = Modifier.weight(1f),
                    decorationBox = { inner -> if (name.isEmpty()) Text("Nombre del grupo", style = KazeType.body, color = k.ink55); inner() },
                )
            }
            IosSectionHeader("Ícono")
            FlowRow(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().card(RoundedCornerShape(16.dp)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SpacePalette.emojis.forEach { e ->
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (e == emoji) k.accent.copy(alpha = 0.18f) else Color.Transparent).clickable { emoji = e },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 22.sp) }
                }
            }
            IosSectionHeader("Color de la página de inicio")
            FlowRow(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().card(RoundedCornerShape(16.dp)).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpacePalette.presets.forEach { preset ->
                    val selected = preset == colors
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(Brush.linearGradient(preset.map { spaceColor(it, k.isDark) }.let { if (it.size == 1) it + it else it }))
                            .border(if (selected) 3.dp else 0.5.dp, if (selected) k.accent else k.separator, CircleShape)
                            .clickable { colors = preset },
                    )
                }
            }
            IosSectionHeader("Privacidad")
            IosGroup {
                IosRow(
                    "Aislar este grupo",
                    subtitle = "Cookies y sesiones propias: puedes tener dos cuentas del mismo sitio en grupos distintos.",
                    trailing = { KazeSwitch(isolated) { isolated = it } }, divider = false,
                ) { isolated = !isolated }
            }
            if (space != null && store.profileSpaces.size > 1) {
                IosSectionHeader("Orden")
                IosGroup {
                    IosRow("Mover antes") { store.moveSpace(space.id, -1) }
                    IosRow("Mover después", divider = false) { store.moveSpace(space.id, +1) }
                }
                Spacer(Modifier.height(20.dp))
                IosGroup {
                    IosRow("Eliminar grupo", titleColor = SystemRed, divider = false) {
                        store.deleteSpace(space.id).forEach(app.pool::close)
                        onDismiss()
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

// ── Reporte de privacidad ─────────────────────────────────────────────

@Composable
fun PrivacyReportSheet(tab: Tab?, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val total = app.settings.trackersTotal
    val since = app.settings.trackersSince.toLongOrNull()
    val days = since?.let { ((System.currentTimeMillis() - it) / 86_400_000L).coerceAtLeast(0) + 1 } ?: 0
    KazeSheet(onDismiss) {
        SheetTitle("Reporte de privacidad", "OK", onDismiss)
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().card(RoundedCornerShape(16.dp)).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, null, tint = k.ink, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(14.dp))
                Text(
                    if (days > 0) "En ${if (days == 1L) "el último día" else "los últimos $days días"}, Fyx evitó que $total rastreadores te siguieran."
                    else "Fyx bloquea los rastreadores que te siguen entre sitios.",
                    style = KazeType.subhead, color = k.ink, modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(total.toString(), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = k.ink)
            Text("rastreadores bloqueados", style = KazeType.footnote, color = k.ink55)
        }
        if (tab != null && !tab.isStart) {
            IosSectionHeader("Esta página")
            IosGroup {
                IosRow(
                    Urls.displayHost(tab.url), leading = { Favicon(tab.url, 24.dp) },
                    trailing = { Text("${tab.trackersBlocked}", style = KazeType.headline, color = k.ink) }, divider = false,
                )
            }
        }
        Text(
            "La protección contra rastreo está en «Estricta». Puedes cambiarla en Ajustes → Privacidad.",
            style = KazeType.footnote, color = k.ink55, modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp),
        )
    }
}

// ── Mantener presionado un enlace o imagen en la página ───────────────

@Composable
fun ContextMenuSheet(
    link: String?,
    image: String?,
    title: String?,
    onDismiss: () -> Unit,
    onOpenNew: (String, Boolean) -> Unit,
    onShare: (String) -> Unit,
    onDownload: (String) -> Unit,
    /** Dirección del video o audio pulsado (si lo hay). */
    media: String? = null,
    /** Vista rápida del enlace (Glance). */
    onGlance: ((String) -> Unit)? = null,
) {
    val app = LocalApp.current
    val k = LocalKaze.current
    val target = link ?: image ?: media
    // Nada que ofrecer: se suelta la petición para que no quede colgada.
    if (target == null) { androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }; return }
    KazeSheet(onDismiss) {
        Text(
            title?.takeIf { it.isNotBlank() } ?: target, style = KazeType.footnote, color = k.ink55, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        IosGroup {
            if (link != null) {
                if (onGlance != null && link.startsWith("http")) IosRow("Vista previa", Icons.Outlined.Visibility) { onDismiss(); onGlance(link) }
                IosRow("Abrir en pestaña nueva", Icons.AutoMirrored.Outlined.OpenInNew) { onOpenNew(link, true); onDismiss() }
                IosRow("Abrir en segundo plano", Icons.Outlined.Add) { onOpenNew(link, false); onDismiss() }
                IosRow("Abrir en pestaña privada", Icons.Outlined.VisibilityOff) { onOpenNew("private:$link", true); onDismiss() }
                IosRow("Añadir a la lista de lectura", Icons.AutoMirrored.Outlined.MenuBook) {
                    app.db.addToReadingList(link, title.orEmpty()); app.ui.show("Añadido a la lista de lectura"); onDismiss()
                }
                IosRow("Copiar enlace", Icons.Outlined.ContentCopy) { ClipboardBridge.copy?.invoke(link); onDismiss() }
                IosRow("Compartir enlace", Icons.Outlined.Share) { onShare(link); onDismiss() }
                IosRow("Descargar enlace", Icons.Outlined.Download, divider = image != null || media != null) { onDownload(link); onDismiss() }
            }
            if (image != null) {
                IosRow("Abrir imagen en pestaña nueva", Icons.AutoMirrored.Outlined.OpenInNew) { onOpenNew(image, true); onDismiss() }
                IosRow("Guardar imagen", Icons.Outlined.Download) { onDownload(image); onDismiss() }
                IosRow("Copiar dirección de la imagen", Icons.Outlined.ContentCopy, divider = media != null) { ClipboardBridge.copy?.invoke(image); onDismiss() }
            }
            if (media != null) {
                IosRow("Abrir video o audio en pestaña nueva", Icons.AutoMirrored.Outlined.OpenInNew) { onOpenNew(media, true); onDismiss() }
                IosRow("Guardar video o audio", Icons.Outlined.Download) { onDownload(media); onDismiss() }
                IosRow("Copiar dirección", Icons.Outlined.ContentCopy, divider = false) { ClipboardBridge.copy?.invoke(media); onDismiss() }
            }
        }
    }
}


/** Crear, renombrar o borrar un perfil. */
@Composable
private fun ProfileDialog(
    profile: Profile?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val k = LocalKaze.current
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var emoji by remember { mutableStateOf(profile?.emoji ?: "💼") }
    var confirmDelete by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        modifier = app.kaze.browser.ui.estiloDialogoFxM(),
        containerColor = k.paper,
        title = { Text(if (profile == null) "Nuevo perfil" else "Editar perfil", style = KazeType.headline, color = k.ink) },
        text = {
            Column {
                Text(
                    if (confirmDelete) "Se borrarán sus grupos, pestañas, historial y lista de lectura."
                    else "Cada perfil tiene sus propios grupos, Essentials, historial y cookies.",
                    style = KazeType.subhead, color = k.ink55,
                )
                if (!confirmDelete) {
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = name, onValueChange = { name = it.take(30) }, singleLine = true,
                        textStyle = KazeType.body.copy(color = k.ink), cursorBrush = SolidColor(k.accent),
                        modifier = Modifier.fillMaxWidth().height(44.dp).liftCard(RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 11.dp),
                        decorationBox = { inner -> if (name.isEmpty()) Text("Nombre", style = KazeType.body, color = k.ink55); inner() },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("🙂", "💼", "🎓", "🏠", "🎮", "🧪").forEach { e ->
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(if (e == emoji) k.ink12 else Color.Transparent)
                                    .clickable { emoji = e },
                                contentAlignment = Alignment.Center,
                            ) { Text(e, fontSize = 20.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                if (confirmDelete) onDelete?.invoke() else onSave(name.trim().ifEmpty { "Perfil" }, emoji)
            }) { Text(if (confirmDelete) "Borrar" else "Guardar", color = if (confirmDelete) Color(0xFFFF3B30) else k.accent) }
        },
        dismissButton = {
            Row {
                if (onDelete != null && !confirmDelete) {
                    androidx.compose.material3.TextButton(onClick = { confirmDelete = true }) { Text("Borrar perfil", color = Color(0xFFFF3B30)) }
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar", color = k.ink70) }
            }
        },
    )
}
