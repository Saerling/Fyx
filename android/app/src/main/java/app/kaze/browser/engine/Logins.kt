/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.engine

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.GeckoResult
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Contraseñas guardadas de Fyx (como el gestor de Firefox): Gecko detecta los formularios de inicio de
 * sesión, pregunta si guardar y luego rellena solo. Se guardan cifradas (AES-GCM con una clave del
 * almacén seguro de Android, que nunca sale del teléfono).
 */
class Logins(context: Context) : Autocomplete.StorageDelegate {
    private val prefs = context.getSharedPreferences("contrasenas", Context.MODE_PRIVATE)
    /** Borradas en el teléfono que hay que borrar también de la cuenta de Firefox. */
    val pendingDeletes: MutableSet<String> get() = prefs.getStringSet("borrar", emptySet())!!.toMutableSet()
    /** El borrado de [id] ya está en la cuenta. */
    @Synchronized
    fun clearPendingDelete(id: String) = prefs.edit().putStringSet("borrar", pendingDeletes - id).apply()
    private val file = File(context.filesDir, "contrasenas.bin")
    private val backup = File(context.filesDir, "contrasenas.bak")
    /** Si el archivo no se pudo leer, no se escribe encima (así nunca se pierden las guardadas). */
    @Volatile private var readOnly = false
    private val items: MutableList<JSONObject> by lazy { load() }
    val count get() = items.size
    /** Se llama al guardar una contraseña nueva (para subirla a la cuenta de Firefox si hay sesión). */
    var onSaved: (() -> Unit)? = null

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
            )
        }.generateKey()
    }

    /** true si había contraseñas guardadas que ya no se pueden leer (la clave del teléfono cambió). */
    @Volatile var perdidas = false
        private set

    private fun load(): MutableList<JSONObject> {
        if (!file.exists() && !backup.exists()) return mutableListOf()
        for (f in listOf(file, backup)) runCatching { return read(f) }
        // Antes quedaba en solo lectura para siempre: nada nuevo se guardaba y cada visita volvía a preguntar
        // "¿Guardar la contraseña?". Ahora el archivo ilegible se aparta (no se borra) y se empieza de nuevo.
        runCatching { file.renameTo(File(file.parentFile, "contrasenas.ilegible")) }
        runCatching { backup.delete() }
        perdidas = true
        return mutableListOf()
    }

    private fun read(f: File): MutableList<JSONObject> {
        val raw = Base64.decode(f.readText(), Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, 12)) }
        val arr = JSONArray(String(c.doFinal(raw, 12, raw.size - 12)))
        return MutableList(arr.length()) { arr.getJSONObject(it) }
    }

    @Synchronized
    private fun save() = runCatching {
        if (readOnly) return@runCatching
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val body = c.doFinal(JSONArray(items).toString().toByteArray())
        // Escritura segura: a un archivo temporal y luego se cambia de nombre (si la app se cierra a medias,
        // queda el anterior). La versión anterior se guarda como respaldo.
        val tmp = File(file.parentFile, "contrasenas.tmp")
        tmp.writeText(Base64.encodeToString(c.iv + body, Base64.NO_WRAP))
        if (file.exists()) file.copyTo(backup, overwrite = true)
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    /** Lista para la pantalla de contraseñas: sitio, usuario y contraseña. */
    @Synchronized
    fun all(): List<Triple<String, String, String>> =
        items.map { Triple(host(it.optString("origin")), it.optString("username"), it.optString("password")) }.sortedBy { it.first }

    @Synchronized
    fun remove(site: String, user: String) {
        val gone = items.filter { host(it.optString("origin")) == site && it.optString("username") == user }
        items.removeAll(gone)
        prefs.edit().putStringSet("borrar", pendingDeletes + gone.map { it.optString("guid") }.filter { it.startsWith("{") }).apply()
        save()
    }

    private fun host(origin: String) = origin.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("www.").lowercase()

    /**
     * ¿La contraseña guardada en [guardado] sirve para [dominio]? Gecko pregunta por el dominio base
     * ("google.com") y la contraseña se guardó en el sitio exacto ("accounts.google.com"): antes solo se aceptaba
     * la coincidencia exacta, no se encontraba nada y el navegador volvía a ofrecer guardarla cada vez.
     */
    internal fun coincide(guardado: String, dominio: String): Boolean {
        val g = host(guardado)
        val d = host(dominio)
        return g.isNotEmpty() && (g == d || g.endsWith(".$d") || d.endsWith(".$g"))
    }

    private fun JSONObject.toEntry() = Autocomplete.LoginEntry.Builder()
        .guid(optString("guid")).origin(optString("origin")).formActionOrigin(optString("formActionOrigin").ifEmpty { null })
        .httpRealm(optString("httpRealm").ifEmpty { null }).username(optString("username")).password(optString("password")).build()

    @Synchronized
    override fun onLoginFetch(domain: String): GeckoResult<Array<Autocomplete.LoginEntry>> {
        val h = host(domain)
        return GeckoResult.fromValue(
            items.filter { coincide(it.optString("origin"), h) }.sortedByDescending { it.optLong("used") }.map { it.toEntry() }.toTypedArray(),
        )
    }

    @Synchronized
    override fun onLoginSave(login: Autocomplete.LoginEntry) {
        // La misma cuenta en el mismo sitio se actualiza (contraseña nueva), nunca se duplica.
        val existing = items.firstOrNull { (!login.guid.isNullOrEmpty() && it.optString("guid") == login.guid) ||
            (host(it.optString("origin")) == host(login.origin) && it.optString("username") == login.username) }
        val o = existing ?: JSONObject().put("guid", login.guid ?: UUID.randomUUID().toString()).also { items += it }
        o.put("origin", login.origin).put("formActionOrigin", login.formActionOrigin ?: "").put("httpRealm", login.httpRealm ?: "")
            .put("username", login.username).put("password", login.password).put("used", System.currentTimeMillis())
            .put("synced", false)
        save()
        onSaved?.invoke()
    }

    /**
     * Junta las contraseñas de la cuenta de Firefox (registros de la colección "passwords", ya descifrados)
     * con las del teléfono. Devuelve las que llegaron y las locales que faltan por subir (en formato Firefox).
     */
    @Synchronized
    fun merge(remote: List<JSONObject>): Pair<Int, List<JSONObject>> {
        var added = 0
        // Borradas aquí cuyo borrado aún no llegó a la cuenta: no vuelven.
        val porBorrar = pendingDeletes
        remote.forEach { r ->
            if (r.optString("id") in porBorrar) return@forEach
            if (r.optBoolean("deleted")) { items.removeAll { it.optString("guid") == r.optString("id") }; return@forEach }
            val origin = r.optString("hostname"); val user = r.optString("username")
            val o = items.firstOrNull { it.optString("guid") == r.optString("id") || (host(it.optString("origin")) == host(origin) && it.optString("username") == user) }
                ?: JSONObject().also { items += it; added++ }
            o.put("guid", r.optString("id")).put("origin", origin).put("formActionOrigin", r.optString("formSubmitURL").takeIf { it != "null" } ?: "")
                .put("httpRealm", r.optString("httpRealm").takeIf { it != "null" } ?: "").put("username", user).put("password", r.optString("password"))
                .put("synced", true)
        }
        val ids = remote.map { it.optString("id") }.toHashSet()
        val upload = items.filter { !it.optBoolean("synced") || it.optString("guid") !in ids }.map { o ->
            if (!o.optString("guid").startsWith("{")) o.put("guid", "{" + UUID.randomUUID() + "}")
            val now = System.currentTimeMillis()
            JSONObject().put("id", o.optString("guid")).put("hostname", o.optString("origin"))
                .put("formSubmitURL", o.optString("formActionOrigin").ifEmpty { JSONObject.NULL })
                .put("httpRealm", o.optString("httpRealm").ifEmpty { JSONObject.NULL })
                .put("username", o.optString("username")).put("password", o.optString("password"))
                .put("usernameField", "").put("passwordField", "")
                .put("timeCreated", now).put("timePasswordChanged", now)
        }
        save()
        return added to upload
    }

    @Synchronized
    fun markSynced(ids: Collection<String>) { items.filter { it.optString("guid") in ids }.forEach { it.put("synced", true) }; save() }

    @Synchronized
    override fun onLoginUsed(login: Autocomplete.LoginEntry, usedFields: Int) {
        items.firstOrNull { it.optString("guid") == login.guid }?.put("used", System.currentTimeMillis())
        save()
    }

    @Synchronized
    fun clear() {
        items.clear()
        file.delete()
        // Sin esto el respaldo seguía en disco y al reabrir la app load() lo leía: volvían las contraseñas borradas.
        backup.delete()
        File(file.parentFile, "contrasenas.tmp").delete()
        // Borrado a propósito por el usuario: desde aquí se puede volver a guardar.
        readOnly = false
    }

    private companion object { const val ALIAS = "fyx-contrasenas" }
}
