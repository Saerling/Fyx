/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.kaze.browser.R
import app.kaze.browser.data.AccentColor
import app.kaze.browser.data.UiStyle
import app.kaze.browser.ui.arista.CurvaSalida
import app.kaze.browser.ui.arista.FormaContinua
import app.kaze.browser.ui.arista.pulsar
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

/*
 * Arista: el lenguaje visual de Fyx.
 * Base en blanco y negro (negro puro de noche, crema de día) con Nord como tema opcional, un acento
 * azul hielo, vidrio mate sin brillos y la letra común de las apps de Juan: Geist en la interfaz,
 * Instrument Serif en títulos y Geist Mono en los encabezados de sección.
 * Los nombres (paper, ink, lift…) se mantienen para que toda la app tome los colores nuevos.
 */

/** Hielo: el acento de Arista. */
val Hielo = Color(0xFF4C6F9E)
val HieloOscuro = Color(0xFF8FB4D9)
/** El mismo hielo, un punto más oscuro para leerse sobre la crema. */
val HieloDia = Color(0xFF3F6A9C)

/** Se conservan los nombres viejos: ahora son el acento y el rojo de Arista. */
val SystemBlue = Hielo
val SystemBlueDark = HieloOscuro
val SystemRed = Color(0xFFA5444D)
val SystemRedDark = Color(0xFFE39AA1)

/** Tintes de espacio (aurora de Nord): se mezclan con el fondo, nunca como degradado. */
val TintesEspacio = listOf(
    Color(0xFFA3BE8C), Color(0xFF88C0D0), Color(0xFFEBCB8B), Color(0xFFD08770), Color(0xFFB48EAD), Color(0xFF8FBCBB),
)

@Immutable
data class KazeColors(
    /** Fondo de la app: escarcha (claro) o noche (oscuro). */
    val paper: Color,
    /** Texto principal: pizarra (claro) o nieve (oscuro). */
    val ink: Color,
    /** Relleno de campos, fichas y botones secundarios. */
    val lift: Color,
    /** Acento (hielo, o el color elegido en Personalización). */
    val accent: Color,
    val isDark: Boolean,
    /** Tarjetas y listas: papel. */
    val card: Color,
    /** Barras flotantes de vidrio. */
    val glass: Color,
    val separator: Color,
    /** Se conservan por compatibilidad: en Arista siempre están apagados. */
    val material: Boolean = false,
    val tonal: Color = lift,
    val onTonal: Color = ink,
    val flow: Boolean = false,
    val zen: Boolean = false,
    /** Transparencia del vidrio elegida en Personalización (0 = más tintado, 1 = más claro). */
    val glassClear: Float = DEFAULT_GLASS_CLEAR,
    /** Radio elegido en Personalización (dp); -1 = el de Arista. */
    val cornerOverride: Int = -1,
    /** Esquinas continuas (la curva de los íconos de apps). */
    val smooth: Boolean = false,
    /** Vidrio encendido; apagado, las barras son opacas. */
    val glassOn: Boolean = true,
) {
    /** Radio de las tarjetas: 20 (píldoras finas que eligió Juan: tarjeta 20, hoja 28). */
    val corner get() = if (cornerOverride >= 0) cornerOverride else 20
    /** Forma de las tarjetas con el radio y la curva elegidos. */
    val cardShape: Shape get() = shapeOf(corner)
    /** Una forma de [radius] dp con la curva elegida. */
    fun shapeOf(radius: Int): Shape = if (smooth) FormaContinua(radius.dp) else RoundedCornerShape(radius.dp)
    /** Radio de hojas y grupos: el de Arista, o el elegido (con tope para que las hojas no queden raras). */
    fun cornerOr(styleDefault: Int, max: Int = 32): Int = if (cornerOverride >= 0) cornerOverride.coerceAtMost(max) else styleDefault
    // Tonos de la tinta: el secundario (0,64) mantiene 4,5:1 sobre papel y escarcha.
    val ink70 get() = ink.copy(alpha = 0.78f)
    val ink55 get() = ink.copy(alpha = 0.66f)
    val ink35 get() = ink.copy(alpha = 0.38f)
    val ink12 get() = ink.copy(alpha = 0.10f)
    val rim get() = (if (isDark) Color.White else Color.Black).copy(alpha = if (isDark) 0.08f else 0.05f)
}

/** Paleta de toda la app. Es estado de Compose: al cambiarla en Ajustes todo se repinta al momento. */
object Paleta {
    var nord by mutableStateOf(false)
}

fun kazeColors(dark: Boolean, nord: Boolean = Paleta.nord) = when {
    nord && dark -> KazeColors(
        paper = Color(0xFF111419), ink = Color(0xFFE6EAF0), lift = Color(0xFF262C36), accent = HieloOscuro,
        isDark = true, card = Color(0xFF1A1F27), glass = Color(0xC7202530), separator = Color(0x1FFFFFFF),
    )
    nord -> KazeColors(
        paper = Color(0xFFEDF0F4), ink = Color(0xFF1E232C), lift = Color(0xFFE3E7ED), accent = Hielo,
        isDark = false, card = Color(0xFFF8F9FB), glass = Color(0xCCF8F9FB), separator = Color(0x1A1E232C),
    )
    dark -> KazeColors(
        paper = Color(0xFF000000), ink = Color(0xFFF4F2EC), lift = Color(0xFF1F1F22), accent = HieloOscuro,
        isDark = true, card = Color(0xFF141416), glass = Color(0xC71A1A1D), separator = Color(0x1FFFFFFF),
    )
    else -> KazeColors(
        paper = Color(0xFFF4F2EC), ink = Color(0xFF161614), lift = Color(0xFFEBE8DF), accent = HieloDia,
        isDark = false, card = Color(0xFFFBFAF6), glass = Color(0xCCFBFAF6), separator = Color(0x1A161614),
    )
}

/** El color elegido llevado a la paleta de Arista: tonos apagados que pasan 4,5:1 con texto blanco. */
fun acentoArista(accent: AccentColor, dark: Boolean): Color {
    val base = when (accent) {
        AccentColor.AUTO -> return kazeColors(dark).accent
        AccentColor.BLUE -> Color(0xFF3F6A9C)
        AccentColor.TEAL -> Color(0xFF3B7B80)
        AccentColor.GREEN -> Color(0xFF587644)
        AccentColor.PURPLE -> Color(0xFF7E5A78)
        AccentColor.PINK -> Color(0xFF9C4F74)
        AccentColor.ORANGE -> Color(0xFF8A6418)
        AccentColor.RED -> Color(0xFFA5444D)
    }
    // En oscuro se aclara para leerse sobre la noche.
    return if (dark) lerp(base, Color.White, 0.42f) else base
}

/**
 * Colores de Arista. [style] se conserva para no romper las preferencias guardadas, pero ya no
 * cambia la apariencia: Fyx tiene una sola identidad.
 */
@Suppress("UNUSED_PARAMETER")
fun styledColors(context: android.content.Context, dark: Boolean, style: UiStyle, accent: AccentColor): KazeColors =
    kazeColors(dark).copy(accent = acentoArista(accent, dark))

/** 20 % es el vidrio de siempre; más alto = más claro. */
const val DEFAULT_GLASS_CLEAR = 0.2f

/**
 * Color del vidrio según la transparencia elegida. Nunca baja de 0,4 de opacidad para que el texto
 * encima se siga leyendo.
 */
fun KazeColors.glassFill(): Color {
    if (!glassOn) return glass.copy(alpha = 1f)
    val factor = 1.12f - glassClear * 0.62f
    return glass.copy(alpha = (glass.alpha * factor).coerceIn(0.4f, 1f))
}

val LocalKaze = staticCompositionLocalOf { kazeColors(false) }

@Composable
fun KazeTheme(
    dark: Boolean,
    style: UiStyle = UiStyle.SAFARI,
    accent: AccentColor = AccentColor.AUTO,
    glassTransparency: Int = (DEFAULT_GLASS_CLEAR * 100).toInt(),
    cornerRadius: Int = -1,
    smoothCorners: Boolean = false,
    glassOn: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val nord = Paleta.nord
    val target = remember(dark, style, accent, nord) { styledColors(context, dark, style, accent) }
    val spec = tween<Color>(260, easing = CurvaSalida)
    val paper by animateColorAsState(target.paper, spec, label = "paper")
    val ink by animateColorAsState(target.ink, spec, label = "ink")
    val accentC by animateColorAsState(target.accent, spec, label = "accent")
    val colors = target.copy(
        paper = paper, ink = ink, accent = accentC, glassClear = glassTransparency.coerceIn(0, 100) / 100f,
        cornerOverride = cornerRadius, smooth = smoothCorners, glassOn = glassOn,
    )

    val scheme = if (dark) {
        darkColorScheme(
            primary = accentC, onPrimary = Color(0xFF111419), background = paper, onBackground = ink,
            surface = target.card, onSurface = ink, surfaceVariant = target.lift, onSurfaceVariant = ink.copy(alpha = 0.66f),
            surfaceContainer = target.card, surfaceContainerHigh = target.lift,
            surfaceContainerHighest = if (nord) Color(0xFF2E3541) else Color(0xFF2A2A2E), surfaceContainerLow = target.card,
            outlineVariant = target.separator, error = SystemRedDark,
        )
    } else {
        lightColorScheme(
            primary = accentC, onPrimary = Color.White, background = paper, onBackground = ink,
            surface = target.card, onSurface = ink, surfaceVariant = target.lift, onSurfaceVariant = ink.copy(alpha = 0.66f),
            surfaceContainer = target.card, surfaceContainerHigh = target.paper,
            surfaceContainerHighest = target.lift, surfaceContainerLow = target.card,
            outlineVariant = target.separator, error = SystemRed,
        )
    }
    CompositionLocalProvider(LocalKaze provides colors) {
        // Menús desplegables a 16 y diálogos a 20, como las filas y las tarjetas flotantes.
        MaterialTheme(
            colorScheme = scheme,
            shapes = Shapes(extraSmall = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(20.dp)),
            content = content,
        )
    }
}

/** Geist: la letra de la interfaz. */
val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

/** Instrument Serif: títulos y saludos grandes. */
val Serif = FontFamily(Font(R.font.instrument_serif_regular, FontWeight.Normal))

/** Geist Mono: encabezados de sección, en mayúsculas. */
val Mono = FontFamily(Font(R.font.geist_mono_medium, FontWeight.Medium))

/** Literata: la letra para leer (resúmenes, vista rápida). */
val Literata = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal),
    Font(R.font.literata_semibold, FontWeight.SemiBold),
)

/** Escala tipográfica de Arista. */
object KazeType {
    private val f = Geist
    val largeTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 38.sp)
    val title2 = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 27.sp)
    val headline = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = (-0.01).em)
    val body = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 16.sp)
    val subhead = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 15.sp)
    val footnote = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 13.sp)
    val caption = TextStyle(fontFamily = f, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    /** En mayúsculas en el sitio donde se usa (TextStyle no puede hacerlo). */
    val sectionHeader = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.1.em)
    /** Cifras y saludos grandes de la página de inicio. */
    val display = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 50.sp, lineHeight = 50.sp)
    /** Texto para leer: Literata con más interlineado. */
    val reading = TextStyle(fontFamily = Literata, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 28.sp)

    // Alias de la versión anterior
    val spaceTitle = title2
    val tabTitle = headline.copy(fontWeight = FontWeight.Medium)
    val small = footnote
    val sheetTitle = title2
}

val CardShape = RoundedCornerShape(20.dp)
val PillShape = RoundedCornerShape(50)

/** Relleno de campos y botones secundarios. */
@Composable
fun Modifier.liftCard(shape: Shape = CardShape): Modifier {
    val k = LocalKaze.current
    return this.clip(shape).background(k.lift, shape)
}

/** Tarjeta de papel sobre la escarcha. */
@Composable
fun Modifier.card(shape: Shape = CardShape): Modifier {
    val k = LocalKaze.current
    return this.clip(shape).background(k.card, shape)
}

/**
 * Vidrio de Arista: translúcido, con desenfoque del sistema donde lo hay y una sombra suave.
 * Sin contorno ni brillo: la profundidad sale de la sombra.
 */
@Composable
/**
 * [opacidadMin]: sobre la página web no hay desenfoque real (Gecko pinta en su propia superficie), así que en las
 * barras del navegador el texto de la web se leía a través del vidrio y se mezclaba con la dirección.
 */
fun Modifier.glass(shape: Shape = PillShape, elevation: Float = 18f, tinte: Color? = null, opacidadMin: Float = 0f): Modifier {
    val k = LocalKaze.current
    val haze = LocalGlassHaze.current
    // Vidrio de verdad: lo de atrás (la web incluida, ver MainActivity) se desenfoca y el relleno puede ser más claro.
    val real = k.glassOn && haze != null && vidrioRealDisponible()
    // Escarcha mate (como visionOS / paneles de macOS): mucho desenfoque, relleno lechoso, sin brillos ni reflejos.
    // Sin desenfoque real queda el relleno casi opaco de siempre para que se lea.
    val lechoso = when {
        Paleta.nord -> if (k.isDark) Color(0xFF1E1E24) else Color(0xFFF6F7FA)
        else -> if (k.isDark) Color(0xFF17171A) else Color(0xFFFBFAF6)
    }
    val base = when {
        !k.glassOn -> k.glassFill()
        real -> lechoso.copy(alpha = if (k.isDark) 0.70f else 0.72f)
        else -> lechoso.copy(alpha = 0.94f)
    }
    // Con el color de la página (barra del navegador) el vidrio toma un poco de él, como en Safari.
    val mezcla = if (tinte != null && k.glassOn) lerp(base, tinte.copy(alpha = base.alpha), if (k.isDark) 0.14f else 0.10f) else base
    val relleno = if (!real && mezcla.alpha < opacidadMin) mezcla.copy(alpha = opacidadMin) else mezcla
    val estilo = remember(k.isDark) {
        HazeBlurStyle {
            blurRadius(36.dp)
            noiseFactor(0.06f)
        }
    }
    val sombra = if (k.isDark) 0.40f else 0.10f
    var m = this
        .shadow((elevation * 0.7f).dp, shape, ambientColor = Color.Black.copy(alpha = sombra * 0.5f), spotColor = Color.Black.copy(alpha = sombra))
        .clip(shape)
    if (real) m = m.hazeBlur(HazeInput.Backdrop(haze), estilo)
    m = m.background(relleno, shape)
    if (!k.glassOn) return m
    // Solo un filo fino de luz arriba (0,5 dp): da el canto del vidrio sin parecer plástico.
    return m.border(
        0.5.dp,
        Brush.verticalGradient(listOf(Color.White.copy(alpha = if (k.isDark) 0.10f else 0.60f), Color.White.copy(alpha = if (k.isDark) 0.04f else 0.25f))),
        shape,
    )
}

/**
 * Estado de Haze de la ventana principal: lo que se marca con hazeSource (la página, el inicio, la rejilla de
 * pestañas) es lo que el vidrio desenfoca. En Android 16+ el vidrio toma directamente lo que tiene detrás.
 */
val LocalGlassHaze = staticCompositionLocalOf<HazeState?> { null }

/** El desenfoque de Haze necesita Android 12 (RenderEffect); antes queda el relleno translúcido de siempre. */
fun vidrioRealDisponible(): Boolean = android.os.Build.VERSION.SDK_INT >= 31

/** Marca algo como fondo del vidrio (si el vidrio de verdad está activo). */
@Composable
fun Modifier.fondoDelVidrio(): Modifier {
    val haze = LocalGlassHaze.current ?: return this
    return if (LocalKaze.current.glassOn && vidrioRealDisponible()) this.hazeSource(haze) else this
}

/** Al pulsar se encoge un poco y vuelve al soltar (sin atenuar: el cambio de tamaño basta). */
@Composable
fun Modifier.pressFeedback(source: MutableInteractionSource, scaleTo: Float = 0.96f): Modifier = pulsar(source, scaleTo)

/**
 * El tinte de un espacio para puntos y halos. Los colores pastel de antes de Arista casi no se ven
 * sobre la escarcha: se llevan hacia la niebla para que el punto se distinga.
 */
fun tinteVisible(argb: Int): Color {
    val c = Color(argb)
    return if (c.luminance() > 0.62f) lerp(c, Color(0xFF5B6474), 0.35f) else c
}

/** Fondo de un espacio: su tinte mezclado con el fondo de Arista (13 % en claro, 10 % en oscuro). */
fun spaceColor(argb: Int, dark: Boolean): Color {
    val fondo = kazeColors(dark).paper
    return lerp(fondo, Color(argb), if (dark) 0.10f else 0.13f)
}

fun spaceBase(colors: List<Int>, dark: Boolean, paper: Color): Color =
    colors.firstOrNull()?.let { lerp(paper, Color(it), if (dark) 0.10f else 0.13f) } ?: paper

fun Color.isLight(): Boolean = (0.299 * red + 0.587 * green + 0.114 * blue) > 0.6

/** Se conserva por compatibilidad; Arista no pinta manchas de color en el fondo. */
@Suppress("UNUSED_PARAMETER")
fun Modifier.flowBackground(k: KazeColors): Modifier = this
