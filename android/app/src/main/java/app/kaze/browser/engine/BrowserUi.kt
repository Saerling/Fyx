/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.kaze.browser.data.Tab
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession.ContentDelegate.ContextElement
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate.BasePrompt
import org.mozilla.geckoview.GeckoSession.PromptDelegate.PromptResponse

/** Un diálogo que pidió la página (alert, select, login, archivo...). La UI lo muestra y responde. */
class PendingPrompt(val prompt: BasePrompt, private val result: GeckoResult<PromptResponse>) {
    private var done = false
    fun finish(response: PromptResponse) {
        if (done) return
        done = true
        result.complete(response)
    }
    fun dismiss() = finish(prompt.dismiss())
}

/** Permisos que la página pide (ubicación, cámara, notificaciones...). */
sealed interface PermissionAsk {
    val host: String

    class Content(
        override val host: String,
        val permission: PermissionDelegate.ContentPermission,
        val result: GeckoResult<Int>,
    ) : PermissionAsk

    class Media(
        override val host: String,
        val video: Array<PermissionDelegate.MediaSource>?,
        val audio: Array<PermissionDelegate.MediaSource>?,
        val callback: PermissionDelegate.MediaCallback,
    ) : PermissionAsk
}

class ContextMenuRequest(val tab: Tab, val element: ContextElement)

/** Vista rápida (Glance de Fir): la página de un enlace, en vivo en una hoja, sin abrir pestaña. */
class GlanceRequest(
    val from: Tab, val url: String, val title: String? = null, val expanded: Boolean = false,
    /** Punto de la pantalla (px) del que nace la tarjeta; null = sube desde abajo. */
    val origen: androidx.compose.ui.geometry.Offset? = null,
)

/** Dónde cayó el último dedo en la ventana principal (px de pantalla). */
object UltimoToque {
    var x = 0f
    var y = 0f
}

/** Un PDF ya guardado en Descargas, para el visor propio de Fyx. */
data class PdfDoc(
    val uri: String,
    val name: String,
    /** Ya está en Descargas; si no, solo se está viendo (copia temporal) y el visor ofrece "Descargar". */
    val saved: Boolean = true,
    val url: String? = null,
    val private: Boolean = false,
    val referrer: String? = null,
) {
    /** Dirección interna de la pestaña que muestra este PDF (kaze:pdf?u=…&n=…). */
    fun toUrl(): String {
        fun e(v: String) = java.net.URLEncoder.encode(v, "UTF-8")
        return buildString {
            append(PREFIX).append("u=").append(e(uri)).append("&n=").append(e(name)).append("&s=").append(if (saved) 1 else 0)
            url?.let { append("&src=").append(e(it)) }
            referrer?.let { append("&r=").append(e(it)) }
        }
    }

    companion object {
        const val PREFIX = "kaze:pdf?"

        fun from(url: String, private: Boolean = false): PdfDoc? {
            if (!url.startsWith(PREFIX)) return null
            val q = url.removePrefix(PREFIX).split('&').mapNotNull {
                val k = it.substringBefore('=', "")
                if (k.isEmpty()) null else k to runCatching { java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8") }.getOrDefault("")
            }.toMap()
            val uri = q["u"]?.takeIf { it.isNotEmpty() } ?: return null
            return PdfDoc(uri, q["n"].orEmpty().ifEmpty { "documento.pdf" }, q["s"] == "1", q["src"], private, q["r"])
        }
    }
}

/**
 * Estado de la UI que nace en Gecko: diálogos, menú contextual, pantalla completa, avisos.
 * Vive aparte de las pantallas para que sobreviva a rotaciones y cambios de tema.
 */
class BrowserUi {
    var prompt by mutableStateOf<PendingPrompt?>(null)
    var permission by mutableStateOf<PermissionAsk?>(null)
    var contextMenu by mutableStateOf<ContextMenuRequest?>(null)
    var glance by mutableStateOf<GlanceRequest?>(null)
    var pdf by mutableStateOf<PdfDoc?>(null)
    /** Pestaña cuyo resumen con IA se está mostrando. */
    var summary by mutableStateOf<Tab?>(null)
    var fullscreen by mutableStateOf(false)
    var toast by mutableStateOf<String?>(null)
    /** Sube con cada aviso: dos avisos iguales seguidos cuentan como dos (y reinician su tiempo). */
    var toastId by mutableLongStateOf(0L)
    /** Acción del aviso (p. ej. "Deshacer"). */
    var toastAction by mutableStateOf<Pair<String, () -> Unit>?>(null)
    /** Pide abrir Ajustes desde cualquier hoja. */
    var openSettings by mutableStateOf(false)
    /** Interfaz de tableta activa (la decide MainActivity según la pantalla y Ajustes). */
    var tablet by mutableStateOf(false)

    /** Dirección del último scroll de la página: >0 bajando, <0 subiendo. */
    var scrollDirection by mutableIntStateOf(0)

    var findQuery by mutableStateOf<String?>(null)
    var findCurrent by mutableIntStateOf(0)
    var findTotal by mutableIntStateOf(0)

    private var toastDismiss: (() -> Unit)? = null

    /**
     * Muestra un aviso. [onDismiss] se llama cuando el aviso desaparece (se acaba su tiempo, se toca su
     * acción u otro aviso lo reemplaza).
     */
    fun show(message: String, action: String? = null, onAction: (() -> Unit)? = null, onDismiss: (() -> Unit)? = null) {
        val previous = toastDismiss
        toastDismiss = onDismiss
        previous?.invoke()
        toastAction = if (action != null && onAction != null) action to onAction else null
        toastId++
        toast = message
    }

    /** El aviso desapareció. */
    fun dismissToast() {
        toast = null
        toastAction = null
        val done = toastDismiss
        toastDismiss = null
        done?.invoke()
    }
}
