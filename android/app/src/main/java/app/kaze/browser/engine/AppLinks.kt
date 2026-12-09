/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import app.kaze.browser.data.Urls

/**
 * Enlaces que no son páginas web (tel:, mailto:, whatsapp:, market:, intent:…): se abren con la app que
 * corresponda. Sigue el patrón de AppLinksUseCases de Firefox para Android:
 *  - nunca se mandan a otra app los esquemas peligrosos ([DENY]);
 *  - un `intent:` se limpia (sin componente ni selector fijos, solo actividades "navegables");
 *  - si la app no está instalada: primero la dirección web de respaldo (`browser_fallback_url`) y,
 *    si no trae, la ficha de la app en la tienda.
 */
object AppLinks {
    /** Lo que nunca sale hacia otra app (lo maneja el motor o no se abre). */
    val DENY = setOf("jar", "file", "javascript", "data", "about", "content", "blob", "resource", "view-source", "moz-extension")

    sealed interface Result {
        /** Se abrió otra app. */
        data object Opened : Result
        /** No hay app: cargar esta dirección web en la pestaña. */
        data class Web(val url: String) : Result
        /** No hay nada que pueda abrirlo. */
        data object None : Result
    }

    class Target(val intent: Intent?, val fallbackUrl: String?, val market: Intent?)

    fun scheme(uri: String): String = uri.substringBefore(':', "").trim().lowercase()

    /** Arma (sin lanzar nada) lo que se intentará para [uri]; null si no se debe abrir. */
    fun target(uri: String, ownPackage: String): Target? {
        val scheme = scheme(uri)
        if (scheme.isEmpty() || scheme in DENY) return null
        if (scheme != "intent" && scheme != "android-app") {
            return Target(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).clean(), null, null)
        }
        val parsed = runCatching {
            Intent.parseUri(uri, if (scheme == "intent") Intent.URI_INTENT_SCHEME else Intent.URI_ANDROID_APP_SCHEME)
        }.getOrNull() ?: return null
        val data = parsed.dataString
        val dataScheme = parsed.data?.scheme?.lowercase()
        // Respaldo: el que trae el enlace o, si el propio enlace apunta a una web, esa web.
        val fallback = parsed.getStringExtra("browser_fallback_url")?.takeIf(Urls::isWeb)
            ?: data?.takeIf(Urls::isWeb)
        val pkg = parsed.`package`
        val market = pkg?.takeIf { it != ownPackage && Regex("[A-Za-z0-9_.]+").matches(it) }
            ?.let { Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$it")).clean() }
        // Nada de apuntar a Fyx mismo ni a esquemas peligrosos escondidos dentro del intent.
        val launchable = pkg != ownPackage && (dataScheme == null || dataScheme !in DENY)
        parsed.removeExtra("browser_fallback_url")
        return Target(if (launchable) parsed.clean() else null, fallback, market)
    }

    private fun Intent.clean(): Intent = apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        component = null
        selector?.let { it.addCategory(Intent.CATEGORY_BROWSABLE); it.component = null }
        // Solo "tarea nueva": se descartan permisos de lectura y demás banderas que traiga el enlace.
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    /** Intenta abrir [uri] fuera de Fyx. */
    fun open(context: Context, uri: String): Result {
        val t = target(uri, context.packageName) ?: return Result.None
        if (t.intent != null && start(context, t.intent)) return Result.Opened
        if (t.fallbackUrl != null) return Result.Web(t.fallbackUrl)
        if (t.market != null && start(context, t.market)) return Result.Opened
        // Sin app: si el enlace esconde una dirección web (googlechrome://, x-safari-https://, ?url=…), se abre esa.
        webInside(uri)?.let { return Result.Web(it) }
        return Result.None
    }

    /**
     * La dirección web metida dentro de un enlace a otra app. Hay sitios (aerolíneas, bancos) que en Android
     * mandan el PDF o la página "a Chrome" con googlechrome:// o x-safari-https://, o con un parámetro ?url=.
     */
    fun webInside(uri: String): String? {
        val scheme = scheme(uri)
        val rest = uri.substringAfter(':').removePrefix("//")
        when (scheme) {
            "googlechrome", "x-safari-http" -> if (!rest.startsWith("navigate")) return "http://$rest".takeIf(Urls::isWeb)
            "googlechromes", "x-safari-https" -> return "https://$rest".takeIf(Urls::isWeb)
        }
        if (scheme in DENY || scheme == "http" || scheme == "https") return null
        val u = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        val params = runCatching { if (u.isHierarchical) u.queryParameterNames else emptySet() }.getOrDefault(emptySet())
        for (name in listOf("url", "link", "uri", "u", "href", "target", "fallback", "fallback_url")) {
            val key = params.firstOrNull { it.equals(name, ignoreCase = true) } ?: continue
            val v = u.getQueryParameter(key)?.trim() ?: continue
            if (Urls.isWeb(v)) return v
        }
        return null
    }

    // ── Páginas web que tienen su app (YouTube, Instagram, Maps, Spotify…) ──────────────

    /** Una app instalada, que no es un navegador, capaz de abrir una dirección web. */
    class NativeApp(val label: String, val packageName: String, val intent: Intent)

    /** Paquetes de los navegadores instalados (abren cualquier dirección); se recuerdan un minuto. */
    @Volatile private var browsers: Pair<Long, Set<String>>? = null

    private fun browserPackages(context: Context): Set<String> {
        val now = android.os.SystemClock.elapsedRealtime()
        browsers?.let { (t, set) -> if (now - t < 60_000) return set }
        // Una dirección inventada: solo un navegador dice que la puede abrir.
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://fyx-sonda.invalid/")).addCategory(Intent.CATEGORY_BROWSABLE)
        val set = runCatching {
            context.packageManager.queryIntentActivities(probe, PackageManager.MATCH_ALL).map { it.activityInfo.packageName }.toSet()
        }.getOrDefault(emptySet())
        browsers = now to set
        return set
    }

    /** La app que abriría [url] en vez del navegador, o null si solo la abren navegadores. */
    fun nativeApp(context: Context, url: String): NativeApp? {
        if (!Urls.isWeb(url)) return null
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
        val handlers = runCatching { pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull().orEmpty()
        if (handlers.isEmpty()) return null
        val skip = browserPackages(context) + context.packageName
        val apps = handlers.filter { it.activityInfo?.packageName?.let { p -> p !in skip } == true }
        if (apps.isEmpty()) return null
        // Varias apps (raro): que Android pregunte; una sola: directo a ella.
        val one = apps.map { it.activityInfo.packageName }.distinct().singleOrNull()
        val launch = Intent(intent).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            if (one != null) `package` = one
        }
        val label = runCatching { apps.first().loadLabel(pm).toString() }.getOrDefault("la app")
        return NativeApp(label, one ?: apps.first().activityInfo.packageName, launch)
    }

    /**
     * Abre [url] en su app si la hay, como Chrome: en Android 11+ el sistema decide (solo apps verificadas
     * para ese dominio, nunca otro navegador); antes, se busca a mano. Devuelve si se abrió.
     */
    fun openNative(context: Context, url: String): Boolean {
        if (!Urls.isWeb(url)) return false
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
            // Sin app para ese dominio Android lanza ActivityNotFoundException: la página sigue en Fyx.
            return runCatching { context.startActivity(intent); true }.getOrDefault(false)
        }
        val app = nativeApp(context, url) ?: return false
        return start(context, app.intent)
    }

    /** Abre la app ya encontrada (botón "Abrir" del aviso o del menú). */
    fun launch(context: Context, app: NativeApp): Boolean = start(context, app.intent)

    /**
     * Dominio base para comparar sitios: "m.youtube.com" y "www.youtube.com" son el mismo sitio;
     * "tienda.com.co" conserva tres partes.
     */
    fun siteOf(host: String?): String {
        val parts = host.orEmpty().lowercase().trimEnd('.').split('.').filter { it.isNotEmpty() }
        if (parts.size <= 2) return parts.joinToString(".")
        val second = parts[parts.size - 2]
        val keep = if (parts.last().length == 2 && second in SEGUNDO_NIVEL) 3 else 2
        return parts.takeLast(keep).joinToString(".")
    }

    private val SEGUNDO_NIVEL = setOf("com", "co", "org", "net", "gov", "gob", "edu", "ac", "mil", "nom", "or", "ne")

    private fun start(context: Context, intent: Intent): Boolean {
        // Si quien lo abriría es Fyx (por ser el navegador predeterminado), no se lanza: sería un bucle.
        val self = runCatching {
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
        if (self) return false
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }
}
