/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.PanZoomController
import org.mozilla.geckoview.ScreenLength
import java.util.concurrent.ConcurrentHashMap

/**
 * Lleva el punto de lectura de la vista previa de un enlace a la pestaña que lo abre: «Abrir» no
 * empieza arriba del todo, sigue donde ibas leyendo. La vista previa anota cuánto bajó; la pestaña
 * nueva se desplaza ahí cuando termina de cargar (una sola vez).
 */
object TraspasoScroll {
    /** Lo que bajó la vista previa abierta ahora (px de la página). */
    @Volatile var desdeVista = 0

    private val pendientes = ConcurrentHashMap<String, Int>()

    /** La pestaña [tabId] acaba de abrirse desde la vista previa. */
    fun pasarA(tabId: String) {
        val y = desdeVista
        desdeVista = 0
        if (y > 40) pendientes[tabId] = y
    }

    /** Al terminar de cargar la pestaña: si venía de una vista previa, baja hasta donde ibas. */
    fun aplicar(tabId: String, session: GeckoSession) {
        val y = pendientes.remove(tabId) ?: return
        runCatching {
            session.panZoomController.scrollTo(ScreenLength.zero(), ScreenLength.fromPixels(y.toDouble()), PanZoomController.SCROLL_BEHAVIOR_AUTO)
        }
    }
}
