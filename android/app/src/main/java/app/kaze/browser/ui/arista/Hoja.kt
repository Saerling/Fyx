/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

/** Velocidad (px/s) a partir de la cual un tirón cierra o abre la hoja sin importar la distancia. */
private const val TironPxS = 1100f

/** Opacidad del velo con la hoja abierta. */
private const val Velo = 0.30f

/**
 * Panel de Arista: lo corto crece donde se toca, lo largo abre su pantalla y la hoja que sube queda para
 * decisiones cortas. Como hoja inferior, Sube con la curva de hoja (320 ms), sigue al dedo y al soltar decide por
 * distancia (más de un tercio) o por velocidad (un tirón basta). Se cierra más rápido de lo que se abre.
 * Tocar el velo, "Atrás" o bajarla la cierran; [onDismiss] llega cuando ya terminó de bajar.
 */
@Composable
fun HojaArista(
    onDismiss: () -> Unit,
    fondo: Color,
    tinta: Color,
    forma: Shape,
    barrasClaras: Boolean,
    titulo: String = "Hoja",
    /** Solo el asa (y lo que vaya en ella) arrastra la hoja: para hojas con una página web dentro, que necesita
     *  el desplazamiento vertical para sí. */
    soloAsa: Boolean = false,
    /** Con un punto (px de pantalla), la hoja es una tarjeta flotante que nace de él y vuelve a él. */
    origen: Offset? = null,
    asa: @Composable () -> Unit,
    /** Lo largo: ocupa la pantalla entera, naciendo de [origen]; se cierra arrastrando o con "Atrás". */
    pantalla: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val alCerrar by rememberUpdatedState(onDismiss)
    val kaze = app.kaze.browser.ui.theme.LocalKaze.current
    val vidrio = kaze.glassOn
    val oscuro = kaze.isDark
    val contexto = androidx.compose.ui.platform.LocalContext.current
    // Translúcida solo si el sistema de verdad desenfoca detrás; si no, la hoja sigue sólida y legible.
    val vidrioActivo = remember(vidrio) {
        vidrio && android.os.Build.VERSION.SDK_INT >= 31 &&
            (contexto.getSystemService(android.view.WindowManager::class.java)?.isCrossWindowBlurEnabled == true)
    }
    // 0 = escondida, 1 = abierta. No depende del alto: si la ventana cambia de tamaño mientras sube
    // (llegan las barras del sistema), la hoja sigue subiendo en vez de quedarse escondida.
    val apertura = remember { Animatable(0f) }
    // Cuánto la bajó el dedo, en px (0 = en su sitio).
    val arrastre = remember { Animatable(0f) }
    var alto by remember { mutableFloatStateOf(0f) }
    // Esquina y tamaño de la tarjeta en pantalla, para saber hacia dónde queda el punto del que nace.
    var caja by remember { mutableStateOf<Rect?>(null) }
    var cerrando by remember { mutableStateOf(false) }
    var avisado by remember { mutableStateOf(false) }

    fun avisar() {
        if (avisado) return
        avisado = true
        alCerrar()
    }

    fun cerrar() {
        if (cerrando) return
        cerrando = true
        scope.launch {
            try {
                apertura.animateTo(0f, tween(200, easing = CurvaSalida))
            } finally {
                avisar()
            }
        }
    }

    fun volver() {
        scope.launch { arrastre.animateTo(0f, tween(280, easing = CurvaHoja)) }
    }

    fun arrastrar(delta: Float) {
        if (cerrando) return
        scope.launch { arrastre.snapTo((arrastre.value + delta).coerceIn(0f, alto.coerceAtLeast(0f))) }
    }

    fun soltar(velocidad: Float) {
        if (cerrando) return
        when {
            velocidad > TironPxS -> cerrar()
            velocidad < -TironPxS -> volver()
            alto > 0f && arrastre.value > alto / 3f -> cerrar()
            else -> volver()
        }
    }

    // Una lista dentro de la hoja: al llegar arriba, seguir bajando el dedo baja la hoja.
    val anidado = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && arrastre.value > 0f && source == NestedScrollSource.UserInput) {
                    val toma = (-available.y).coerceAtMost(arrastre.value)
                    arrastrar(-toma)
                    return Offset(0f, -toma)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    arrastrar(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (arrastre.value > 0f) {
                    soltar(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    // Sube al aparecer, con la curva de hoja.
    androidx.compose.runtime.LaunchedEffect(Unit) { apertura.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 420f)) }

    Dialog(
        onDismissRequest = { cerrar() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: (view.context as? Activity)?.window
            if (window != null) {
                window.setDimAmount(0f)
                // Liquid glass: Android desenfoca lo que queda detrás de la hoja (la página incluida), y la hoja
                // translúcida deja ver ese desenfoque. Solo donde el sistema lo permite (Android 12+, sin ahorro).
                if (vidrio && android.os.Build.VERSION.SDK_INT >= 31 && window.windowManager.isCrossWindowBlurEnabled) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply { blurBehindRadius = 48 }
                }
                @Suppress("DEPRECATION")
                window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightNavigationBars = barrasClaras
                    isAppearanceLightStatusBars = barrasClaras
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val arriba = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = (apertura.value * (1f - if (alto > 0f) arrastre.value / alto else 0f)).coerceIn(0f, 1f) }
                    .background(Color.Black.copy(alpha = Velo))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { cerrar() }
                    .clearAndSetSemantics {},
            )
            // Lo corto que nace arriba se queda arriba; lo demás, sobre los botones de Android.
            val altoPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxHeight.toPx() }
            val desdeArriba = !pantalla && origen != null && origen.y < altoPx * 0.4f
            Column(
                Modifier
                    .align(if (desdeArriba) Alignment.TopCenter else Alignment.BottomCenter)
                    .then(
                        when {
                            pantalla -> Modifier.widthIn(max = 840.dp).fillMaxSize()
                            desdeArriba -> Modifier.statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp)
                            vidrioActivo || origen != null -> Modifier.navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            else -> Modifier
                        },
                    )
                    .widthIn(max = if (pantalla) 840.dp else 640.dp)
                    .fillMaxWidth()
                    .heightIn(max = if (pantalla) maxHeight else maxHeight - arriba - 24.dp)
                    .onSizeChanged { alto = it.height.toFloat() }
                    // Antes de la capa que la mueve: así la medida es la de la tarjeta en reposo.
                    .onGloballyPositioned { c ->
                        if (origen != null) {
                            val enVista = c.positionInRoot()
                            val vistaEnPantalla = IntArray(2).also(view::getLocationOnScreen)
                            caja = Rect(
                                Offset(enVista.x + vistaEnPantalla[0], enVista.y + vistaEnPantalla[1]),
                                c.size.toSize(),
                            )
                        }
                    }
                    .graphicsLayer {
                        val r = caja
                        if (origen == null) {
                            // Pegada al borde de abajo, el rebote del resorte no la despega (se vería un hueco debajo).
                            val subida = if (vidrioActivo) 1f - apertura.value else (1f - apertura.value).coerceAtLeast(0f)
                            translationY = subida * size.height + arrastre.value
                        } else {
                            // Crece desde el enlace (y al cerrar vuelve a él).
                            val s = 0.15f + 0.85f * apertura.value
                            scaleX = s
                            scaleY = s
                            alpha = (apertura.value * 1.8f).coerceIn(0f, 1f)
                            if (r != null) transformOrigin = TransformOrigin(
                                ((origen.x - r.left) / r.width).coerceIn(-0.5f, 1.5f),
                                ((origen.y - r.top) / r.height).coerceIn(-0.5f, 1.5f),
                            )
                            translationY = arrastre.value
                        }
                    }
                    .clip(if (pantalla) androidx.compose.ui.graphics.RectangleShape else forma)
                    // A pantalla entera no flota: fondo liso, sin vidrio.
                    .background(if (vidrioActivo && !pantalla) fondo.copy(alpha = if (oscuro) 0.72f else 0.74f) else fondo)
                    .then(if (vidrioActivo && !pantalla) Modifier.border(0.5.dp, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.White.copy(alpha = if (oscuro) 0.10f else 0.60f), Color.White.copy(alpha = if (oscuro) 0.04f else 0.25f))), forma) else Modifier)
                    .semantics { paneTitle = titulo }
                    .nestedScroll(anidado)
                    .then(if (soloAsa) Modifier else Modifier.draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> arrastrar(delta) },
                        onDragStopped = { velocidad -> soltar(velocidad) },
                    ))
                    .then(if (pantalla) Modifier.statusBarsPadding() else Modifier)
                    .imePadding(),
            ) {
                Box(
                    Modifier.fillMaxWidth().then(if (soloAsa) Modifier.draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> arrastrar(delta) },
                        onDragStopped = { velocidad -> soltar(velocidad) },
                    ) else Modifier).semantics {
                        contentDescription = "Cerrar hoja"
                        onClick { cerrar(); true }
                    },
                    contentAlignment = Alignment.Center,
                ) { asa() }
                CompositionLocalProvider(LocalContentColor provides tinta) {
                    contenido()
                }
            }
        }
    }
}
