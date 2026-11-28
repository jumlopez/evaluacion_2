package com.rinconsur.conteo

import android.app.Application
import com.rinconsur.conteo.data.AppDatabase
import com.rinconsur.conteo.data.FlujoRepository
import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.ClienteRemoto
import com.rinconsur.conteo.data.remoto.ReglasRemotoRepositorio

class RinconApp : Application() {
    private val baseDatos: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repositorio: FlujoRepository by lazy {
        FlujoRepository(baseDatos.registroDao(), baseDatos.conteoPorticoDao())
    }

    /** Cliente Retrofit contra el backend Spring Boot de reglas de negocio. */
    val api: ApiRincon by lazy { ClienteRemoto.crear() }

    val reglasRemoto: ReglasRemotoRepositorio by lazy { ReglasRemotoRepositorio(api) }
}
