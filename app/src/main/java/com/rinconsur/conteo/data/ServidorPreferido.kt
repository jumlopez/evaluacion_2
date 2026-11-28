package com.rinconsur.conteo.data

import android.content.Context
import com.rinconsur.conteo.data.remoto.ClienteRemoto

/**
 * Guarda la URL del backend en SharedPreferences.
 *
 * Se usa SharedPreferences y no DataStore porque [com.rinconsur.conteo.RinconApp]
 * necesita la URL de forma síncrona al construir el cliente Retrofit, antes de
 * que exista un `CoroutineScope` para leer un `Flow`.
 */
class ServidorPreferido(context: Context) {

    private val preferencias =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    /** URL lista para Retrofit (con esquema, puerto y barra final). */
    val url: String
        get() = preferencias.getString(CLAVE_URL, null)
            ?.let { ClienteRemoto.normalizarBase(it) }
            ?: ClienteRemoto.urlPorDefecto()

    /** Devuelve false y no guarda nada si [texto] no es una URL utilizable. */
    fun guardar(texto: String): Boolean {
        val normalizada = ClienteRemoto.normalizarBase(texto) ?: return false
        preferencias.edit().putString(CLAVE_URL, normalizada).apply()
        return true
    }

    private companion object {
        const val ARCHIVO = "servidor_rincon"
        const val CLAVE_URL = "url_servidor"
    }
}
