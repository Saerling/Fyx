/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kaze.browser.ui.theme.KazeType
import app.kaze.browser.ui.theme.LocalKaze

// ── Fichas (filtros en una fila) ─────────────────────────────────────

/** Una ficha de una fila de filtros. */
data class Ficha<E>(
    val valor: E, val texto: String, val cuenta: Int? = null, val descripcion: String = texto,
    /** Color de carpeta: un cuadrito con el ícono de carpeta, igual que en su tarjeta (en vez del emoji). */
    val carpeta: androidx.compose.ui.graphics.Color? = null,
)

/**
 * Fila deslizable de fichas: la elegida se rellena con la tinta (alto contraste, sin color de acento
 * que compita con la página). [extra] añade piezas al final de la fila.
 */
@Composable
fun <E> FichasFila(
    fichas: List<Ficha<E>>,
    actual: E,
    alElegir: (E) -> Unit,
    modifier: Modifier = Modifier,
    extra: (LazyListScope.() -> Unit)? = null,
) {
    // La ficha elegida se trae a la vista (al elegir desde otro sitio o al volver a la pantalla).
    val estado = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(actual) {
        val i = fichas.indexOfFirst { it.valor == actual }
        if (i >= 0) estado.animateScrollToItem(i)
    }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        state = estado,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(fichas, key = { it.valor?.toString() ?: "\u0000todas" }) { f ->
            FichaBoton(
                texto = if (f.cuenta != null) "${f.texto}  ${f.cuenta}" else f.texto,
                elegida = f.valor == actual,
                descripcion = f.descripcion,
                carpeta = f.carpeta,
            ) { alElegir(f.valor) }
        }
        extra?.invoke(this)
    }
}

/** Una ficha suelta (también sirve como botón dentro de la fila). */
@Composable
fun FichaBoton(texto: String, elegida: Boolean, descripcion: String = texto, rol: Role = Role.Tab, carpeta: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    val k = LocalKaze.current
    val fondo by animateColorAsState(if (elegida) k.ink else k.lift, tween(180), label = "fichaFondo")
    val tinta by animateColorAsState(if (elegida) k.paper else k.ink, tween(180), label = "fichaTinta")
    val source = remember { MutableInteractionSource() }
    // Ficha de 32 que responde al toque en 48.
    Box(
        Modifier.height(48.dp)
            .clickable(source, indication = null, role = rol, onClick = onClick)
            .semantics { contentDescription = descripcion; selected = elegida },
        contentAlignment = Alignment.Center,
    ) {
      Box(
        Modifier.pulsar(source).height(32.dp).clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
      ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            if (carpeta != null) {
                Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(carpeta), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Folder, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(11.dp))
                }
                androidx.compose.foundation.layout.Spacer(Modifier.width(7.dp))
            }
            Text(texto, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = tinta, maxLines = 1)
        }
      }
    }
}

// ── Acciones redondas (menús) ────────────────────────────────────────

/** Fila de acciones redondas de igual ancho (las acciones de siempre, arriba de un menú). */
@Composable
fun FilaAcciones(modifier: Modifier = Modifier, contenido: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = contenido,
    )
}

/** Acción redonda: esfera con el ícono y el nombre debajo. [activa] la rellena con la tinta. */
@Composable
fun AccionRedonda(
    icono: ImageVector,
    texto: String,
    modifier: Modifier = Modifier,
    habilitada: Boolean = true,
    activa: Boolean = false,
    /** Acción que borra o cierra algo: el ícono va en rojo. */
    peligro: Boolean = false,
    onClick: () -> Unit,
) {
    val k = LocalKaze.current
    val source = remember { MutableInteractionSource() }
    val fondo by animateColorAsState(if (activa) k.ink else k.card, tween(180), label = "accionFondo")
    val tinta by animateColorAsState(
        when { !habilitada -> k.ink35; activa -> k.paper; peligro -> if (k.isDark) app.kaze.browser.ui.theme.SystemRedDark else app.kaze.browser.ui.theme.SystemRed; else -> k.ink }, tween(180), label = "accionTinta",
    )
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(20.dp))
            .clickable(source, indication = null, enabled = habilitada, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.pulsar(source, 0.94f).size(40.dp).clip(CircleShape).background(fondo),
            contentAlignment = Alignment.Center,
        ) { Icon(icono, null, tint = tinta, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(
            texto, style = KazeType.caption.copy(fontSize = KazeType.footnote.fontSize), color = if (habilitada) k.ink else k.ink35,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

// ── Controles de Personalización ─────────────────────────────────────

/** Tarjeta de un ajuste: título, valor a la derecha y el control debajo. */
@Composable
fun TarjetaAjuste(
    titulo: String,
    valor: String? = null,
    modifier: Modifier = Modifier,
    derecha: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit = {},
) {
    val k = LocalKaze.current
    Column(modifier.fillMaxWidth().clip(k.cardShape).background(k.card).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, style = KazeType.headline, color = k.ink, modifier = Modifier.weight(1f))
            if (valor != null) Text(valor, style = KazeType.subhead, color = k.ink55)
            if (derecha != null) { Spacer(Modifier.width(8.dp)); derecha() }
        }
        contenido()
    }
}

/**
 * Control segmentado: la píldora elegida se desliza bajo la opción (curva de desplazamiento).
 * Las opciones comparten el ancho por igual.
 */
@Composable
fun Segmentado(opciones: List<String>, elegida: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier, habilitado: Boolean = true) {
    val k = LocalKaze.current
    val n = opciones.size.coerceAtLeast(1)
    val pos by animateFloatAsState(elegida.toFloat(), tween(260, easing = CurvaDesplazar), label = "segmentado")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(50)).background(k.lift).padding(4.dp),
    ) {
        val ancho = maxWidth / n
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset((ancho * pos).roundToPx(), 0) }.width(ancho).fillMaxHeight()
                .clip(RoundedCornerShape(50)).background(k.ink),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            opciones.forEachIndexed { i, o ->
                val sel = i == elegida
                val tinta by animateColorAsState(if (sel) k.paper else k.ink, tween(180), label = "segTinta")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50))
                        .clickable(enabled = habilitado, role = Role.RadioButton) { alElegir(i) }
                        .semantics { selected = sel },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        o, style = KazeType.subhead.copy(fontWeight = FontWeight.SemiBold).let { if (n >= 4) it.copy(fontSize = 13.sp) else it },
                        color = if (habilitado) tinta else k.ink35, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Deslizador con etiquetas en los extremos ("Más claro" … "Más tintado"). */
@Composable
fun DeslizadorAjuste(
    valor: Float,
    alCambiar: (Float) -> Unit,
    alSoltar: () -> Unit,
    inicio: String,
    fin: String,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    pasos: Int = 0,
    rango: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val k = LocalKaze.current
    Column(modifier.fillMaxWidth()) {
        Slider(
            value = valor,
            onValueChange = alCambiar,
            onValueChangeFinished = alSoltar,
            enabled = habilitado,
            steps = pasos,
            valueRange = rango,
            colors = SliderDefaults.colors(
                thumbColor = k.ink, activeTrackColor = k.ink, inactiveTrackColor = k.lift,
                activeTickColor = k.paper.copy(alpha = 0.6f), inactiveTickColor = k.ink35,
                disabledThumbColor = k.ink35, disabledActiveTrackColor = k.ink35, disabledInactiveTrackColor = k.lift,
            ),
        )
        Row(Modifier.fillMaxWidth()) {
            Text(inicio, style = KazeType.footnote, color = k.ink55, modifier = Modifier.weight(1f))
            Text(fin, style = KazeType.footnote, color = k.ink55)
        }
    }
}

/** Muestra redonda de color (acento): anillo de la tinta cuando está elegida. */
@Composable
fun MuestraColor(color: Color, nombre: String, elegida: Boolean, modifier: Modifier = Modifier, contenido: @Composable () -> Unit = {}, onClick: () -> Unit) {
    val k = LocalKaze.current
    val anillo by animateColorAsState(if (elegida) k.ink else Color.Transparent, tween(180), label = "anillo")
    Box(
        modifier.size(44.dp).clip(CircleShape).background(anillo).padding(3.dp).clip(CircleShape).background(k.card).padding(2.dp)
            .clip(CircleShape).background(color)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "Color $nombre"; selected = elegida },
        contentAlignment = Alignment.Center,
    ) { contenido() }
}
