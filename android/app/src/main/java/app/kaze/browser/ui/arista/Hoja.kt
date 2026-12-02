/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
 * Hoja inferior de Arista. Sube con la curva de hoja (320 ms), sigue al dedo y al soltar decide por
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
    asa: @Composable () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val alCerrar by rememberUpdatedState(onDismiss)
    // Cuánto está bajada la hoja en px: 0 = abierta; su alto = escondida.
    val bajada = remember { Animatable(Float.MAX_VALUE) }
    var alto by remember { mutableFloatStateOf(0f) }
    var cerrando by remember { mutableStateOf(false) }
    var avisado by remember { mutableStateOf(false) }

    fun log(m: String) = android.util.Log.i("FyxHoja", "$titulo: $m (bajada=${bajada.value}, alto=$alto)")

    fun avisar() {
        if (avisado) return
        avisado = true
        alCerrar()
    }

    fun cerrar() {
        log("cerrar")
        if (cerrando) return
        cerrando = true
        if (alto <= 0f) { avisar(); return }
        scope.launch {
            try {
                bajada.animateTo(alto, tween(200, easing = CurvaSalida))
            } finally {
                avisar()
            }
        }
    }

    fun abrir() {
        scope.launch { bajada.animateTo(0f, tween(320, easing = CurvaHoja)) }
    }

    fun arrastrar(delta: Float) {
        if (cerrando) return
        scope.launch { bajada.snapTo((bajada.value + delta).coerceIn(0f, alto)) }
    }

    fun soltar(velocidad: Float) {
        if (cerrando) return
        when {
            velocidad > TironPxS -> cerrar()
            velocidad < -TironPxS -> abrir()
            bajada.value > alto / 3f -> cerrar()
            else -> abrir()
        }
    }

    // Una lista dentro de la hoja: al llegar arriba, seguir bajando el dedo baja la hoja.
    val anidado = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && bajada.value > 0f && source == NestedScrollSource.UserInput) {
                    val toma = (-available.y).coerceAtMost(bajada.value)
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
                if (bajada.value > 0f && bajada.value < alto) {
                    soltar(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Dialog(
        onDismissRequest = { cerrar() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: (view.context as? Activity)?.window
            if (window != null) {
                window.setDimAmount(0f)
                @Suppress("DEPRECATION")
                window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightNavigationBars = barrasClaras
                    isAppearanceLightStatusBars = barrasClaras
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            SideEffect { log("compone ${maxWidth}x${maxHeight}") }
            val arriba = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = if (alto > 0f) (1f - bajada.value / alto).coerceIn(0f, 1f) else 0f }
                    .background(Color.Black.copy(alpha = Velo))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { cerrar() }
                    .clearAndSetSemantics {},
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight - arriba - 8.dp)
                    .onSizeChanged { size ->
                        val h = size.height.toFloat()
                        log("tamaño $h")
                        if (h == alto) return@onSizeChanged
                        val primera = alto == 0f
                        alto = h
                        if (cerrando) return@onSizeChanged
                        if (primera) scope.launch {
                            log("abre")
                            bajada.snapTo(h)
                            try { bajada.animateTo(0f, tween(320, easing = CurvaHoja)) } finally { log("abrió") }
                        }
                        else if (bajada.value > h) scope.launch { bajada.snapTo(h) }
                    }
                    .graphicsLayer { translationY = bajada.value.coerceAtMost(if (alto > 0f) alto else 10_000f) }
                    .clip(forma)
                    .background(fondo)
                    .semantics { paneTitle = titulo }
                    .nestedScroll(anidado)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> arrastrar(delta) },
                        onDragStopped = { velocidad -> soltar(velocidad) },
                    )
                    .imePadding(),
            ) {
                Box(
                    Modifier.fillMaxWidth().semantics {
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
