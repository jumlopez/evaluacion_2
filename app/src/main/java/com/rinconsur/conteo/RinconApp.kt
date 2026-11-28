package com.rinconsur.conteo

import android.app.Application
import com.rinconsur.conteo.data.AppDatabase
import com.rinconsur.conteo.data.FlujoRepository
import com.rinconsur.conteo.data.remoto.ApiRincon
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

    /** Cliente Retrofit contra el backend Spring Boot de reglas de negocio. */
    val api: ApiRincon by lazy { ClienteRemoto.crear() }

    val reglasRemoto: ReglasRemotoRepositorio by lazy { ReglasRemotoRepositorio(api) }

    /** Envío del flujo capturado al backend. */
    val flujoRemoto: FlujoRemotoRepositorio by lazy { FlujoRemotoRepositorio(api) }

    /**
     * Alcance vivo mientras viva el proceso. El envío al servidor no debe
     * cancelarse cuando el operador cambia de pantalla, y `SupervisorJob` evita
     * que un envío fallido tumbe los demás.
     */
    val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
