/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Peticiones HTTP mínimas (sin OkHttp: una librería menos en memoria). */
internal object Http {
    fun get(url: String, maxBytes: Int = 512 * 1024, timeoutMs: Int = 4000): ByteArray? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = timeoutMs
        c.readTimeout = timeoutMs
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) Fyx")
        try {
            if (c.responseCode !in 200..299) null
            else c.inputStream.use { ins ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = ins.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > maxBytes) return null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        } finally {
            c.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

/** Sugerencias de búsqueda del motor elegido (formato OpenSearch). Llamar fuera del hilo principal. */
object Suggestions {
    fun fetch(engine: SearchEngine, query: String): List<String> {
        val url = engine.suggestUrl(query) ?: return emptyList()
        val bytes = Http.get(url, maxBytes = 64 * 1024, timeoutMs = 2500) ?: return emptyList()
        return try {
            val arr = JSONArray(String(bytes)).getJSONArray(1)
            (0 until minOf(arr.length(), 6)).map { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

/**
 * Íconos de los sitios. Se piden directamente al sitio (sin pasar por Google ni otros
 * servicios), se guardan en disco y se mantienen pocos en memoria.
 */
class Favicons(context: Context) {
    private val dir = File(context.cacheDir, "favicons").apply { mkdirs() }
    private val memory = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    // Lo usan varios hilos de fondo a la vez (un ícono por fila): conjunto seguro entre hilos.
    private val missing: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    fun cached(host: String): Bitmap? = memory.get(host)

    private companion object { const val Lado = 144 }

    /** Bloqueante: llamar desde un hilo de fondo. */
    fun load(host: String): Bitmap? {
        memory.get(host)?.let { return it }
        if (host in missing) return null
        // "-2": los íconos guardados antes eran de 96 px; estos se vuelven a pedir más nítidos.
        val file = File(dir, host.replace(Regex("[^a-z0-9.-]"), "_") + "-2.png")
        if (file.exists()) {
            BitmapFactory.decodeFile(file.path)?.let { memory.put(host, it); return it }
        }
        // El mejor ícono que el sitio ofrezca, del más nítido al más pobre: los que declara la página
        // (el más grande primero, también los incrustados en data:), los de su manifiesto de app web,
        // el ícono grande de iOS y, al final, el favicon.ico clásico. Si el dominio pelado no responde,
        // se prueba con www.
        val bmp = mejorIcono(host) ?: if (!host.startsWith("www.") && host.count { it == '.' } == 1) mejorIcono("www.$host") else null
        if (bmp == null) {
            missing.add(host)
            return null
        }
        // 144 px: nítido en pantallas 3× a 48 dp. Alto entre 1 y 576 (un ícono muy ancho daba alto 0).
        val scaled = if (bmp.width > Lado) Bitmap.createScaledBitmap(bmp, Lado, (Lado * bmp.height / bmp.width).coerceIn(1, Lado * 4), true) else bmp
        runCatching { file.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        memory.put(host, scaled)
        return scaled
    }

    private fun mejorIcono(host: String): Bitmap? {
        val declarados = iconosDeLaPagina(host)
        // Uno declarado de 96 px o más gana sin buscar más; si no, se comparan con los de siempre.
        declarados.firstOrNull { it.second >= 96 }?.let { (u, _) -> bajar(u)?.let { return it } }
        val candidatos = declarados.map { it.first } + listOf("https://$host/apple-touch-icon.png", "https://$host/favicon.ico")
        var mejor: Bitmap? = null
        for (u in candidatos.distinct()) {
            val b = bajar(u) ?: continue
            if (mejor == null || b.width > mejor.width) mejor = b
            if ((mejor?.width ?: 0) >= 96) break
        }
        return mejor
    }

    private fun bajar(u: String): Bitmap? {
        if (u.startsWith("data:")) {
            // data:image/png;base64,....
            val coma = u.indexOf(',')
            if (coma < 0 || !u.substring(0, coma).contains("base64")) return null
            return runCatching { android.util.Base64.decode(u.substring(coma + 1), android.util.Base64.DEFAULT) }.getOrNull()?.let(::decode)
        }
        return Http.get(u, maxBytes = 256 * 1024)?.let(::decode)
    }

    private val linkTag = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val relIcon = Regex("rel\\s*=\\s*[\"']?[^\"'>]*icon", RegexOption.IGNORE_CASE)
    private val relManifest = Regex("rel\\s*=\\s*[\"']?manifest", RegexOption.IGNORE_CASE)
    private val href = Regex("href\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
    private val sizes = Regex("sizes\\s*=\\s*[\"']?(\\d+)x(\\d+)", RegexOption.IGNORE_CASE)

    /**
     * Lee el inicio de la página y devuelve sus íconos declarados (dirección, lado en px), el más
     * grande primero. Incluye los del manifiesto de app web (suelen ser de 192 o 512). Sin SVG:
     * Android no los decodifica.
     */
    private fun iconosDeLaPagina(host: String): List<Pair<String, Int>> {
        val base = "https://$host/"
        val html = Http.get(base, maxBytes = 192 * 1024)?.let { String(it) } ?: return emptyList()
        val head = html.substringBefore("</head>")
        val tags = linkTag.findAll(head).map { it.value }.toList()
        fun resolver(h: String) = if (h.startsWith("data:")) h else runCatching { java.net.URI(base).resolve(h.replace("&amp;", "&")).toString() }.getOrNull()
        val declarados = tags.filter { relIcon.containsMatchIn(it) }.mapNotNull { tag ->
            val h = href.find(tag)?.groupValues?.get(1) ?: return@mapNotNull null
            if (h.endsWith(".svg") || h.startsWith("data:image/svg")) return@mapNotNull null
            val lado = sizes.find(tag)?.groupValues?.get(1)?.toIntOrNull()
                ?: if ("apple" in tag.lowercase()) 180 else Regex("(\\d{2,3})").findAll(h).mapNotNull { it.value.toIntOrNull() }.filter { it in 16..512 }.maxOrNull() ?: 32
            resolver(h)?.let { it to lado }
        }
        val manifiesto = tags.firstOrNull { relManifest.containsMatchIn(it) }?.let { href.find(it)?.groupValues?.get(1) }?.let(::resolver)
        val deManifiesto = manifiesto?.let { iconosDelManifiesto(it) }.orEmpty()
        return (declarados + deManifiesto).sortedByDescending { if (it.second > 256) 256 - (it.second - 256) / 4 else it.second }
    }

    /** Los íconos PNG de un manifiesto de app web, con su lado. */
    private fun iconosDelManifiesto(url: String): List<Pair<String, Int>> = runCatching {
        val json = org.json.JSONObject(String(Http.get(url, maxBytes = 64 * 1024) ?: return emptyList()))
        val arr = json.optJSONArray("icons") ?: return emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val src = o.optString("src").takeIf { it.isNotBlank() && !it.endsWith(".svg") } ?: return@mapNotNull null
            if (o.optString("type").contains("svg")) return@mapNotNull null
            val lado = Regex("(\\d+)x").find(o.optString("sizes"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
            java.net.URI(url).resolve(src).toString() to lado
        }
    }.getOrDefault(emptyList())

    private fun decode(bytes: ByteArray): Bitmap? =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.takeIf { it.width >= 16 }

    fun clear() {
        memory.evictAll()
        missing.clear()
        dir.listFiles()?.forEach { it.delete() }
    }
}
