package com.rinconsur.conteo

import com.rinconsur.conteo.data.remoto.ClienteRemoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Comprueba la normalización de la URL del backend, que es lo que el operador
 * escribe en Perfil cuando el APK ya está instalado en el teléfono.
 *
 * Se acepta lo que la gente escribe de verdad: solo la IP, la IP con puerto, la
 * URL completa con o sin barra final. Lo que no es una dirección se rechaza para
 * no dejar el cliente Retrofit apuntando a la nada.
 */
class ServidorUrlTest {

    @Test
    fun soloLaIpUsaHttpYPuerto8080() {
        assertEquals("http://192.168.1.10:8080/", ClienteRemoto.normalizarBase("192.168.1.10"))
    }

    @Test
    fun respetaElPuertoEscrito() {
        assertEquals(
            "http://192.168.1.10:9090/",
            ClienteRemoto.normalizarBase("http://192.168.1.10:9090")
        )
    }

    @Test
    fun noDuplicaLaBarraFinal() {
        assertEquals(
            "http://192.168.1.10:8080/",
            ClienteRemoto.normalizarBase("  http://192.168.1.10:8080/  ")
        )
    }

    @Test
    fun aceptaHttps() {
        assertEquals(
            "https://api.rinconsur.cl/",
            ClienteRemoto.normalizarBase("https://api.rinconsur.cl")
        )
    }

    @Test
    fun rechazaTextoVacioOConEspacios() {
        assertNull(ClienteRemoto.normalizarBase("   "))
        assertNull(ClienteRemoto.normalizarBase("mi pc"))
    }

    @Test
    fun laUrlDeArranqueDependeDelDispositivo() {
        assertEquals(ClienteRemoto.URL_EMULADOR, ClienteRemoto.urlPorDefecto(emulador = true))
        assertEquals(ClienteRemoto.URL_TELEFONO, ClienteRemoto.urlPorDefecto(emulador = false))
    }
}
