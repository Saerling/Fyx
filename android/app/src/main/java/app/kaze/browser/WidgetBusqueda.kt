/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Widget de búsqueda (como el de Chrome y Firefox): la píldora abre el buscador de Fyx listo para escribir
 * y el ícono de la derecha abre la cámara para un código QR. Usa los mismos atajos que el ícono de la app.
 */
class WidgetBusqueda : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val vistas = RemoteViews(context.packageName, R.layout.widget_busqueda).apply {
            setOnClickPendingIntent(R.id.widget_barra, abrir(context, "nueva", 1))
            setOnClickPendingIntent(R.id.widget_qr, abrir(context, "qr", 2))
        }
        manager.updateAppWidget(ids, vistas)
    }

    private fun abrir(context: Context, atajo: String, codigo: Int): PendingIntent = PendingIntent.getActivity(
        context, codigo,
        Intent(MainActivity.ACCION_ATAJO).setClass(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ATAJO, atajo)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
