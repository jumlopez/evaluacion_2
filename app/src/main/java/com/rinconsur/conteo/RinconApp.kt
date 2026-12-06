package com.rinconsur.conteo

import android.app.Application
import com.rinconsur.conteo.data.AppDatabase
import com.rinconsur.conteo.data.FlujoRepository
import com.rinconsur.conteo.data.ServidorPreferido
import com.rinconsur.conteo.data.SesionPreferida
import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.AuthRemotoRepositorio
import com.rinconsur.conteo.data.remoto.ClienteRemoto
import com.rinconsur.conteo.data.remoto.FlujoRemotoRepositorio
import com.rinconsur.conteo.data.remoto.ReglasRemotoRepositorio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class RinconApp : Application() {
    private val baseDatos: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repositorio: FlujoRepository by lazy {
        FlujoRepository(baseDatos.registroDao(), baseDatos.conteoPorticoDao())
    }

    /** URL del backend elegida por el operador en Perfil. */
    val servidor: ServidorPreferido by lazy { ServidorPreferido(this) }

    /** Token de sesión; el interceptor de Retrofit lo lee en cada petición. */
    val sesion: SesionPreferida by lazy { SesionPreferida(this) }

    @Volatile
    private var apiActual: ApiRincon? = null

    /**
     * Cliente Retrofit contra el backend Spring Boot. Se construye la primera vez
     * que se usa y se reemplaza cuando el operador cambia la IP del servidor, así
     * la app pasa del emulador al teléfono sin recompilar.
     */
    val api: ApiRincon
        get() = apiActual ?: synchronized(this) {
            apiActual ?: ClienteRemoto.crear(servidor.url) { sesion.token }
                .also { apiActual = it }
        }

    /** Cambia la IP del servidor en caliente. Devuelve false si la URL no sirve. */
    fun cambiarServidor(texto: String): Boolean {
        if (!servidor.guardar(texto)) return false
        synchronized(this) {
            apiActual = ClienteRemoto.crear(servidor.url) { sesion.token }
        }
        return true
    }

    /** Login, validación de sesión y logout. */
    val authRemoto: AuthRemotoRepositorio get() = AuthRemotoRepositorio(api)

    val reglasRemoto: ReglasRemotoRepositorio get() = ReglasRemotoRepositorio(api)

    /** Envío del flujo capturado al backend. */
    val flujoRemoto: FlujoRemotoRepositorio get() = FlujoRemotoRepositorio(api)

    /**
     * Alcance vivo mientras viva el proceso. El envío al servidor no debe
     * cancelarse cuando el operador cambia de pantalla, y `SupervisorJob` evita
     * que un envío fallido tumbe los demás.
     */
    val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
