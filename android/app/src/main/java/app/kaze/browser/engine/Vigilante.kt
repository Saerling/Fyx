/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import app.kaze.browser.MainActivity
import app.kaze.browser.R
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * "Avísame si esta página cambia" (como Notify Me de Safari). Cada 4 horas, con internet, Fyx baja el texto de
 * las páginas vigiladas (sin cookies ni JavaScript: sirve para páginas públicas como precios, resultados o
 * avisos de la universidad) y, si el texto visible cambió, manda una notificación que abre la página.
 * Se guarda solo la dirección, el título y una huella del texto; nunca el contenido.
 */
object Vigilante {
    private const val PREFS = "vigilante"
    private const val KEY = "paginas"
    private const val JOB_ID = 4_712
    private const val CANAL = "vigilante"
    private const val MAX = 20

    /** [huella]: la del texto confirmado; [candidata]: una distinta vista una vez (se avisa si se repite). */
    data class Pagina(val url: String, val titulo: String, val huella: String, val candidata: String = "")

    /** Se pone al detener el trabajo periódico: la revisión en curso para en la siguiente página. */
    @Volatile var detener = false

    @Synchronized
    fun lista(context: Context): List<Pagina> = runCatching {
        val a = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Pagina(o.getString("u"), o.optString("t"), o.optString("h"), o.optString("c")) } }
    }.getOrDefault(emptyList())

    @Synchronized
    private fun guardar(context: Context, paginas: List<Pagina>) {
        val a = JSONArray()
        paginas.forEach { a.put(JSONObject().put("u", it.url).put("t", it.titulo).put("h", it.huella).put("c", it.candidata)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
        programar(context, paginas.isNotEmpty())
    }

    fun vigila(context: Context, url: String) = lista(context).any { it.url == url }

    /** Empieza a vigilar [url]. La primera huella se toma en segundo plano (no avisa de inmediato). */
    @Synchronized
    fun agregar(context: Context, url: String, titulo: String): Boolean {
        val actual = lista(context)
        if (actual.any { it.url == url }) return true
        if (actual.size >= MAX) return false
        guardar(context, actual + Pagina(url, titulo.take(120), ""))
        Thread { revisar(context.applicationContext) }.start()
        return true
    }

    @Synchronized
    fun quitar(context: Context, url: String) = guardar(context, lista(context).filterNot { it.url == url })

    private fun programar(context: Context, activo: Boolean) {
        val js = context.getSystemService(JobScheduler::class.java) ?: return
        if (!activo) { js.cancel(JOB_ID); return }
        if (js.getPendingJob(JOB_ID) != null) return
        runCatching { js.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(context, VigilanteJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(4 * 60 * 60 * 1000L)
                .setPersisted(true)
                .build(),
        ) }
    }

    /**
     * Revisa todas (bloquea; llamar fuera del hilo de la pantalla). Un cambio se confirma en dos revisiones
     * seguidas con el mismo texto nuevo: lo que cambia en cada visita (anuncios, "hace 5 minutos") no avisa.
     */
    fun revisar(context: Context) {
        val paginas = lista(context)
        if (paginas.isEmpty()) return
        val nuevas = HashMap<String, String>()
        for (p in paginas) {
            if (detener) break
            nuevas[p.url] = huella(p.url) ?: continue // sin conexión o error: se intenta la próxima vez
        }
        synchronized(this) {
            // Se vuelve a leer por si mientras tanto se quitó o agregó alguna.
            guardar(context, lista(context).map { a ->
                val h = nuevas[a.url] ?: return@map a
                when {
                    a.huella.isEmpty() || h == a.huella -> a.copy(huella = h, candidata = "")
                    h == a.candidata -> { avisar(context, a); a.copy(huella = h, candidata = "") }
                    else -> a.copy(candidata = h)
                }
            })
        }
    }

    /** Huella del texto visible: sin scripts, estilos ni etiquetas, con los espacios normalizados. */
    private fun huella(url: String): String? = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android 16; Mobile; rv:146.0) Gecko/146.0 Firefox/146.0")
            if (c.responseCode !in 200..299) return null
            // Hasta 2 MB: suficiente para el texto de casi cualquier página.
            val html = c.inputStream.bufferedReader().use { r ->
                val sb = StringBuilder()
                val buf = CharArray(8192)
                while (sb.length < 2_000_000) {
                    val n = r.read(buf)
                    if (n <= 0) break
                    sb.append(buf, 0, n)
                }
                sb.toString()
            }
            // Solo el contenido principal si la página lo marca: menos menús, anuncios y pies que cambian solos.
            val principal = Regex("(?is)<(main|article)[^>]*>(.*)</\\1>").find(html)?.groupValues?.get(2) ?: html
            val texto = principal
                .replace(Regex("(?is)<(script|style|noscript|svg|template)[^>]*>.*?</\\1>"), " ")
                .replace(Regex("(?s)<!--.*?-->"), " ")
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("&[a-zA-Z#0-9]+;"), " ")
                .replace(Regex("\\b\\d{1,2}:\\d{2}\\b"), " ") // horas sueltas
                .replace(Regex("\\s+"), " ")
                .trim()
            if (texto.length < 40) return null
            MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }
        } finally {
            c.disconnect()
        }
    }.getOrNull()

    private fun avisar(context: Context, p: Pagina) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CANAL, "Páginas vigiladas", NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = PendingIntent.getActivity(
            context, p.url.hashCode(),
            Intent(Intent.ACTION_VIEW, Uri.parse(p.url)).setClass(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(
            p.url.hashCode(),
            NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle("Cambió: ${p.titulo.ifBlank { Uri.parse(p.url).host.orEmpty() }}")
                .setContentText("Toca para ver qué hay de nuevo")
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build(),
        )
    }
}

/** El trabajo periódico que revisa las páginas vigiladas. */
class VigilanteJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Vigilante.detener = false
        Thread {
            runCatching { Vigilante.revisar(applicationContext) }
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        Vigilante.detener = true
        return true
    }
}
