/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.components

import app.kaze.browser.ui.arista.Movimiento
import app.kaze.browser.fx.*
import app.kaze.browser.ui.arista.realceMorfo
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.mutableFloatStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import app.kaze.browser.Kaze
import app.kaze.browser.data.Urls
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze
import app.kaze.browser.ui.theme.card
import app.kaze.browser.ui.theme.glass
import app.kaze.browser.ui.theme.pressFeedback
import app.kaze.browser.ui.theme.spaceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

val LocalApp = staticCompositionLocalOf<Kaze> { error("Fyx no inicializado") }

// ── Fondo suave del grupo (página de inicio y vista de pestañas) ──────

/**
 * Fondo con atmósfera (la "niebla" de Tara, reescrita para Fyx): los colores del espacio como una
 * niebla muy desenfocada que se mueve despacio, un núcleo de luz hacia el centro y un grano fino
 * encima. La niebla se dibuja más allá de los bordes antes de desenfocarla, así el borde nunca se
 * desvanece al color de base.
 *
 * Cada nube cambia de color con un fundido de 280 ms. Con [instantaneo] (mientras el dedo desliza
 * entre espacios) el color sigue al dedo sin retraso; al soltar, se funde desde donde quedó.
 */
@Composable
fun SpaceBackground(
    colors: List<Int>,
    modifier: Modifier = Modifier,
    strength: Float = 0.55f,
    instantaneo: Boolean = false,
) {
    val k = LocalKaze.current
    // Las nubes van y vuelven en 26 s; con las animaciones apagadas se quedan quietas (no gastan fotogramas).
    // La deriva avanza con un reloj lento (~15 pasos por segundo): las nubes van tan despacio que no se nota, y
    // ni se repinta ni se piden fotogramas a 60–120 Hz. Con la app fuera de pantalla se detiene.
    val quieta = Movimiento.reduced
    val deriva = remember { mutableFloatStateOf(if (quieta) 0.5f else 0f) }
    val vida = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(quieta, vida) {
        if (quieta) { deriva.floatValue = 0.5f; return@LaunchedEffect }
        var sentido = 1f
        while (true) {
            if (!vida.currentState.isAtLeast(Lifecycle.State.STARTED)) vida.currentStateFlow.first { it.isAtLeast(Lifecycle.State.STARTED) }
            delay(PASO_NIEBLA_MS)
            // Sigue la velocidad de animación elegida, como las demás.
            val vuelta = 26_000f * Movimiento.durationScale.scaleFactor.coerceAtLeast(0.01f)
            val v = deriva.floatValue + sentido * PASO_NIEBLA_MS / vuelta
            if (v >= 1f) sentido = -1f else if (v <= 0f) sentido = 1f
            deriva.floatValue = v.coerceIn(0f, 1f)
        }
    }
    val grano = remember { granoTile() }
    val granoBrush = remember(grano) {
        androidx.compose.ui.graphics.ShaderBrush(
            androidx.compose.ui.graphics.ImageShader(grano, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated),
        )
    }
    // La niebla lleva el color del espacio más lleno que un tinte plano: el desenfoque y [strength] lo suavizan.
    fun niebla(argb: Int) = androidx.compose.ui.graphics.lerp(k.paper, Color(argb), if (k.isDark) 0.30f else 0.38f)
    val base = colors.map(::niebla).ifEmpty { listOf(k.accent.copy(alpha = 0.45f)) }
    val spec: androidx.compose.animation.core.AnimationSpec<Color> = if (instantaneo) androidx.compose.animation.core.snap() else tween(280)
    val n0 by animateColorAsState(base[0], spec, label = "niebla0")
    val n1 by animateColorAsState(base[1 % base.size], spec, label = "niebla1")
    val n2 by animateColorAsState(base[2 % base.size], spec, label = "niebla2")
    val luzObjetivo = if (k.isDark) base[0].copy(alpha = 0.22f) else Color.White.copy(alpha = 0.75f)
    val luz by animateColorAsState(luzObjetivo, spec, label = "nieblaLuz")
    Box(modifier.fillMaxSize().background(k.paper).clipToBounds()) {
        Box(
            Modifier.fillMaxSize()
                .drawBehind {
                    val t = deriva.floatValue * 2f * Math.PI.toFloat()
                    val maxDim = maxOf(size.width, size.height)
                    val sangrado = 120.dp.toPx()
                    // Tres nubes que se mueven despacio en círculos pequeños.
                    val nubes = listOf(
                        Triple(Offset(size.width * (0.12f + 0.06f * kotlin.math.sin(t)), size.height * (0.02f + 0.05f * kotlin.math.cos(t))), 0.80f, n0),
                        Triple(Offset(size.width * (0.98f - 0.07f * kotlin.math.cos(t)), size.height * (0.28f + 0.06f * kotlin.math.sin(t))), 0.70f, n1),
                        Triple(Offset(size.width * (0.40f + 0.08f * kotlin.math.cos(t * 0.7f)), size.height * (1.02f - 0.04f * kotlin.math.sin(t))), 0.65f, n2.copy(alpha = n2.alpha * 0.6f)),
                    )
                    nubes.forEach { (centro, r, col) ->
                        drawRect(
                            Brush.radialGradient(0f to col.copy(alpha = col.alpha * 0.9f), 1f to col.copy(alpha = 0f), center = centro, radius = maxDim * r),
                            topLeft = Offset(-sangrado, -sangrado),
                            size = androidx.compose.ui.geometry.Size(size.width + 2 * sangrado, size.height + 2 * sangrado),
                        )
                    }
                    // El núcleo de luz, un poco por encima del centro.
                    drawRect(
                        Brush.radialGradient(0f to luz, 1f to luz.copy(alpha = 0f), center = Offset(size.width * 0.5f, size.height * 0.42f), radius = maxDim * 0.55f),
                    )
                    // La fuerza: el color de base encima, translúcido. Sobre un fondo liso da exactamente lo mismo que
                    // bajarle la opacidad a la niebla, sin necesitar una capa aparte del tamaño de la pantalla.
                    drawRect(k.paper, alpha = (1f - strength).coerceIn(0f, 1f))
                },
        )
        // Grano fino, nítido encima de todo: en oscuro aclara en vez de oscurecer.
        Box(Modifier.fillMaxSize().drawBehind { drawRect(granoBrush, alpha = if (k.isDark) 0.035f else 0.05f) })
    }
}

private const val PASO_NIEBLA_MS = 66L

/**
 * El fondo de la vista de pestañas: mientras deslizas hacia otro espacio, la niebla pasa a sus
 * colores al ritmo del dedo. Lee el arrastre solo aquí, así deslizar no recompone toda la vista.
 */
@Composable
fun FondoDeslizable(colors: List<Int>, vecinoIzq: List<Int>?, vecinoDer: List<Int>?, arrastre: () -> Float, arrastrando: Boolean, ancho: Int, strength: Float) {
    // Solo se recompone en 30 pasos del deslizamiento (no en cada evento del dedo).
    val paso by remember(ancho) {
        androidx.compose.runtime.derivedStateOf {
            val d = arrastre()
            val f = if (ancho > 0) (kotlin.math.abs(d) / (ancho * 0.45f)).coerceIn(0f, 1f) else 0f
            (if (d < 0f) 1 else -1) * (f * 30f).toInt()
        }
    }
    // Dedo a la izquierda (paso > 0) = espacio siguiente.
    val vecino = (if (paso > 0) vecinoDer else vecinoIzq)?.takeIf { it.isNotEmpty() }
    val f = if (arrastrando && vecino != null) kotlin.math.abs(paso) / 30f else 0f
    val mezcla = if (f <= 0f || vecino == null) colors else {
        val n = maxOf(colors.size, vecino.size, 1)
        List(n) { i ->
            val a = colors.getOrNull(i % maxOf(colors.size, 1)) ?: vecino[i % vecino.size]
            val b = vecino.getOrNull(i % maxOf(vecino.size, 1)) ?: a
            androidx.compose.ui.graphics.lerp(Color(a), Color(b), f).toArgb()
        }
    }
    SpaceBackground(mezcla, strength = strength, instantaneo = arrastrando)
}

/** Una tesela de grano de 128 px, creada una vez (gris al azar con transparencia). */
private fun granoTile(): androidx.compose.ui.graphics.ImageBitmap {
    val lado = 128
    val r = java.util.Random(20261222L)
    val px = IntArray(lado * lado) {
        val v = r.nextInt(256)
        val a = 40 + r.nextInt(160)
        (a shl 24) or (v shl 16) or (v shl 8) or v
    }
    return android.graphics.Bitmap.createBitmap(px, lado, lado, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

// ── Íconos de sitios ──────────────────────────────────────────────────

@Composable
fun Favicon(url: String, size: Dp, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val host = remember(url) { Urls.host(url)?.removePrefix("www.") }
    var bmp by remember(host) { mutableStateOf(host?.let { app.favicons.cached(it) }) }
    LaunchedEffect(host) {
        if (host != null && bmp == null) bmp = withContext(Dispatchers.IO) { app.favicons.load(host) }
    }
    val b = bmp
    if (b != null) {
        Image(b.asImageBitmap(), null, modifier.size(size).clip(RoundedCornerShape(size / 4.5f)))
    } else {
        LetterIcon(host ?: url, size, modifier)
    }
}

/**
 * Ícono del sitio sobre un mosaico claro, como los Favoritos de Safari: así los logos oscuros
 * (negros, transparentes) también se ven en modo oscuro.
 */
@Composable
fun FaviconTile(url: String, tile: Dp, icon: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    val k = LocalKaze.current
    // Arista: los sitios son esferas de papel (como en el dock y la página de inicio).
    val shape = CircleShape
    Box(
        modifier.size(tile).clip(shape)
            .background(if (k.isDark) Color(0xFFF2F4F7) else k.card, shape)
            .border(if (selected) 2.5.dp else 0.5.dp, if (selected) k.accent else Color.Black.copy(alpha = 0.06f), shape),
        contentAlignment = Alignment.Center,
    ) { Favicon(url, icon) }
}

@Composable
private fun LetterIcon(text: String, size: Dp, modifier: Modifier) {
    val letter = text.removePrefix("www.").firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '•'
    val hue = (abs(text.hashCode()) % 360).toFloat()
    val bg = Color.hsv(hue, 0.45f, 0.78f)
    Box(modifier.size(size).clip(RoundedCornerShape(size / 4.5f)).background(bg), contentAlignment = Alignment.Center) {
        Text(letter.toString(), fontSize = (size.value * 0.5f).sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

// ── Toques ────────────────────────────────────────────────────────────

/** Toque sin onda de Material: se encoge un poco, como en iOS. */
@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressFeedback(source).fx("ripple") { ondaAlTocar(androidx.compose.ui.graphics.Color.Gray) }.clickable(interactionSource = source, indication = null, onClick = onClick)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.tap(onClick: () -> Unit, onLongClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    return pressFeedback(source).fx("ripple") { ondaAlTocar(androidx.compose.ui.graphics.Color.Gray) }.combinedClickable(
        interactionSource = source, indication = null, onClick = onClick,
        // Mantener presionado se siente: una vibración corta, como en iOS y Android.
        onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onLongClick() },
    )
}

// ── Listas agrupadas de iOS ───────────────────────────────────────────

@Composable
fun IosSectionHeader(text: String, modifier: Modifier = Modifier) {
    val k = LocalKaze.current
    if (k.material) {
        // Material You: título de sección en el color principal, sin mayúsculas (como Ajustes de Android).
        Text(
            text, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold), color = k.accent,
            modifier = modifier.padding(start = 30.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        )
    } else {
        Text(
            text.uppercase(), style = KazeType.sectionHeader, color = k.ink55,
            modifier = modifier.padding(start = 32.dp, end = 16.dp, top = 22.dp, bottom = 7.dp),
        )
    }
}

/** Bloque blanco con esquinas redondeadas y filas separadas por líneas finas. */
@Composable
fun IosGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val k = LocalKaze.current
    Column(modifier.fx("blurfade") { aparecerDifuso() }.fillMaxWidth().padding(horizontal = 16.dp).card(k.shapeOf(k.cornerOr(if (k.material) 26 else 16))), content = content)
}

@Composable
fun IosRow(
    title: String,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    subtitle: String? = null,
    titleColor: Color? = null,
    divider: Boolean = true,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val k = LocalKaze.current
    val fuente = remember { MutableInteractionSource() }
    Column(Modifier.fx("animatedlist") { aparecerDifuso() }) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (k.material) 58.dp else 46.dp)
                // Al tocar, una placa con esquinas que se redondean bajo el dedo (en vez de la onda).
                .then(if (onClick != null && enabled) Modifier.realceMorfo(fuente, k.ink.copy(alpha = if (k.isDark) 0.10f else 0.07f)) else Modifier)
                .then(if (onClick != null && enabled) Modifier.fx("ripple") { ondaAlTocar(k.ink) }.clickable(fuente, null, onClick = onClick) else Modifier)
                .alpha(if (enabled) 1f else 0.4f)
                .padding(start = 16.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                leading != null -> { leading(); Spacer(Modifier.width(14.dp)) }
                icon != null -> {
                    Icon(icon, null, tint = iconTint ?: k.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = KazeType.body, color = titleColor ?: k.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = KazeType.footnote, color = k.ink55, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            trailing?.invoke(this)
            if (chevron) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = k.ink35, modifier = Modifier.size(20.dp))
        }
        if (divider) {
            // Material You: filas como mosaicos separados por un hueco del color de fondo.
            if (k.material) HorizontalDivider(thickness = 2.dp, color = k.paper)
            else HorizontalDivider(
                Modifier.padding(start = if (icon != null || leading != null) 52.dp else 16.dp),
                thickness = 0.5.dp, color = k.separator,
            )
        }
    }
}

// ── Botones ───────────────────────────────────────────────────────────

/** Botón redondo de vidrio (como los de la barra flotante de Safari). */
@Composable
fun GlassCircle(icon: ImageVector, label: String, modifier: Modifier = Modifier, size: Dp = 40.dp, enabled: Boolean = true, onClick: () -> Unit) {
    val k = LocalKaze.current
    Box(
        modifier.size(size).glass(CircleShape, 10f).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (enabled) k.ink else k.ink35, modifier = Modifier.size(22.dp))
    }
}

/** Ícono de barra de herramientas: azul, plano, como en Safari. */
@Composable
fun ToolbarIcon(icon: ImageVector, label: String, enabled: Boolean = true, tint: Color? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val k = LocalKaze.current
    val source = remember { MutableInteractionSource() }
    // Arista: íconos en la tinta (el acento queda para lo activo); sin onda: un círculo tenue detrás
    // mientras se pulsa y el ícono se encoge un poco.
    val color by animateColorAsState(if (enabled) (tint ?: k.ink) else k.ink35, tween(180), label = "iconTint")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val pressed by source.collectIsPressedAsState()
    val circulo by animateColorAsState(if (pressed) k.ink.copy(alpha = 0.08f) else Color.Transparent, tween(120), label = "iconPress")
    val highlight: androidx.compose.foundation.Indication? = null
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(circulo)
            .then(
                when {
                    !enabled -> Modifier
                    onLong != null -> Modifier.combinedClickable(
                        source, indication = highlight, onClick = onClick,
                        onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onLong() },
                    )
                    else -> Modifier.clickable(source, indication = highlight, onClick = onClick)
                },
            )
            .pressFeedback(source, 0.9f)
            // Lectores de pantalla: es un botón, y se anuncia cuando está desactivado.
            .semantics {
                contentDescription = label
                androidx.compose.ui.semantics.Role.Button.let { role = it }
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
    }
}

/** Mosaico de sitio de la página de inicio: ícono grande en tarjeta + nombre debajo. */
@Composable
fun SiteTile(url: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    val k = LocalKaze.current
    Column(modifier.tap(onClick, onLongClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp).card(RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Favicon(url, 38.dp) }
        Spacer(Modifier.height(6.dp))
        Text(
            label, style = KazeType.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal), color = k.ink,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.width(76.dp),
        )
    }
}
