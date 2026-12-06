/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PanZoomController

/**
 * GeckoView que sabe si "tirar hacia abajo para recargar" vale para el toque en curso (como Fenix):
 * solo cuando la página entera ya está arriba del todo y el toque lo maneja el navegador, no un
 * elemento de la página que se desplaza por su cuenta (un chat, un mapa, un carrusel).
 */
class GeckoTirar(context: Context) : GeckoView(context) {
    /** Lo decide el motor al empezar cada toque; mientras no responde, no se puede tirar. */
    @Volatile var puedeTirar = false
        private set

    /** Se llama al empezar cada toque en la página. */
    var alTocar: (() -> Unit)? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        alTocar?.invoke()
        puedeTirar = false
        onTouchEventForDetailResult(event).accept { d ->
            puedeTirar = d != null &&
                d.handledResult() == PanZoomController.INPUT_RESULT_HANDLED &&
                (d.scrollableDirections() and PanZoomController.SCROLLABLE_FLAG_TOP) == 0 &&
                (d.overscrollDirections() and PanZoomController.OVERSCROLL_FLAG_VERTICAL) != 0
        }
        return true
    }
}
