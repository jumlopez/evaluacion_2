package com.rinconsur.conteo.data

import android.content.Context

/** Sesión activa del operador, tal como la devolvió el backend. */
data class SesionActual(
    val token: String,
    val usuario: String,
    val nombre: String,
    val rol: String,
    val expiraEn: Long
) {
    /** Solo ADMIN puede crear, editar y eliminar reglas de negocio. */
    val esAdmin: Boolean get() = rol.equals("ADMIN", ignoreCase = true)

    fun vigente(ahora: Long = System.currentTimeMillis()): Boolean =
        token.isNotBlank() && expiraEn > ahora
}

/**
 * Guarda el token de sesión en SharedPreferences. Igual que
 * [ServidorPreferido], se usa SharedPreferences porque [com.rinconsur.conteo.RinconApp]
 * necesita el token de forma síncrona al construir el cliente Retrofit.
 */
class SesionPreferida(context: Context) {

    private val preferencias =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    /** Sesión guardada, o null si no hay o ya expiró. */
    val actual: SesionActual?
        get() {
            val token = preferencias.getString(CLAVE_TOKEN, null)
            val expiraEn = preferencias.getLong(CLAVE_EXPIRA, 0L)
            val usuario = preferencias.getString(CLAVE_USUARIO, null)
            if (token.isNullOrBlank() || usuario.isNullOrBlank() || expiraEn <= ahora()) {
                limpiar()
                return null
            }
            return SesionActual(
                token = token,
                usuario = usuario,
                nombre = preferencias.getString(CLAVE_NOMBRE, null).orEmpty(),
                rol = preferencias.getString(CLAVE_ROL, null).orEmpty(),
                expiraEn = expiraEn
            )
        }

    val token: String?
        get() = actual?.token

    val rol: String
        get() = actual?.rol.orEmpty()

    fun guardar(sesion: SesionActual) {
        preferencias.edit()
            .putString(CLAVE_TOKEN, sesion.token)
            .putString(CLAVE_USUARIO, sesion.usuario)
            .putString(CLAVE_NOMBRE, sesion.nombre)
            .putString(CLAVE_ROL, sesion.rol)
            .putLong(CLAVE_EXPIRA, sesion.expiraEn)
            .apply()
    }

    fun limpiar() {
        preferencias.edit().clear().apply()
    }

    private fun ahora(): Long = System.currentTimeMillis()

    private companion object {
        const val ARCHIVO = "sesion_rincon"
        const val CLAVE_TOKEN = "token"
        const val CLAVE_USUARIO = "usuario"
        const val CLAVE_NOMBRE = "nombre"
        const val CLAVE_ROL = "rol"
        const val CLAVE_EXPIRA = "expira_en"
    }
}
