/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import app.kaze.browser.ui.components.LocalApp
import app.kaze.browser.ui.screens.TabsScreen
import app.kaze.browser.ui.theme.KazeTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Cómo se ve y en qué orden queda la vista de pestañas con 159 pestañas abiertas (el caso real de uso
 * intenso), con y sin el orden automático por tema. Las capturas quedan en docs/capturas.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MuchasPestanasTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var app: Kaze

    private val sitios = listOf(
        "https://www.youtube.com/watch?v=" to "YouTube — video",
        "https://es.wikipedia.org/wiki/" to "Wikipedia —",
        "https://www.reddit.com/r/" to "Reddit — r/",
        "https://github.com/" to "GitHub —",
        "https://x.com/" to "X — post",
        "https://www.amazon.com/dp/" to "Amazon — producto",
        "https://www.mercadolibre.com.co/" to "Mercado Libre —",
        "https://www.instagram.com/p/" to "Instagram — publicación",
        "https://medium.com/@" to "Medium — artículo",
        "https://stackoverflow.com/questions/" to "Stack Overflow —",
        "https://www.eltiempo.com/" to "El Tiempo —",
        "https://www.bbc.com/mundo/" to "BBC Mundo —",
        "https://docs.google.com/document/d/" to "Google Docs —",
        "https://www.pinterest.com/pin/" to "Pinterest — pin",
        "https://unal.edu.co/" to "UNAL —",
    )

    @Before fun seed() {
        app = Kaze.get(ApplicationProvider.getApplicationContext())
        val s = app.store
        if (s.normal(s.currentSpaceId).size >= 159) return
        // Como se abren de verdad: una tras otra desde la barra (cada una nueva queda de primera).
        for (i in 1..159) {
            val (u, t) = sitios[i % sitios.size]
            s.newTab("$u$i", select = false).title = "$t $i"
        }
        val colores = listOf(0xFF5B8DEF, 0xFFE07A5F, 0xFF81B29A, 0xFFF2CC8F, 0xFF3D405B, 0xFF9C89B8).map { it.toInt() }
        s.normal(s.currentSpaceId).take(24).forEachIndexed { i, t ->
            val b = android.graphics.Bitmap.createBitmap(360, 550, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(b).apply {
                drawColor(android.graphics.Color.WHITE)
                drawRect(0f, 0f, 360f, 130f, android.graphics.Paint().apply { color = colores[i % colores.size] })
            }
            app.thumbnails.save(t.id, b)
        }
        Thread.sleep(800)
    }

    @Test fun orden_al_crear() {
        val s = app.store
        val lista = s.normal(s.currentSpaceId)
        // La última creada queda de primera arriba a la izquierda.
        assertEquals("Stack Overflow — 159", lista.first().title)
        assertEquals("Wikipedia — 1", lista.last().title)
    }

    @Test fun sin_orden_automatico() {
        app.settings.autoOrganize = false
        compose.setContent { KazeTheme(true) { CompositionLocalProvider(LocalApp provides app) { TabsScreen({}, {}, {}, {}, {}, {}) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/capturas/android-159-pestanas.png")
    }

    @Test fun con_orden_automatico() {
        app.settings.autoOrganize = true
        compose.setContent { KazeTheme(true) { CompositionLocalProvider(LocalApp provides app) { TabsScreen({}, {}, {}, {}, {}, {}) } } }
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/capturas/android-159-pestanas-ordenadas.png")
    }

    @Test fun lista() {
        app.settings.autoOrganize = false
        app.settings.tabsView = "list"
        compose.setContent { KazeTheme(true) { CompositionLocalProvider(LocalApp provides app) { TabsScreen({}, {}, {}, {}, {}, {}) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../../docs/capturas/android-159-pestanas-lista.png")
        app.settings.tabsView = "grid"
    }
}
