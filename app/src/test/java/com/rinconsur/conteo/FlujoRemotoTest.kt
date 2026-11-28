package com.rinconsur.conteo

import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.CruceRemoto
import com.rinconsur.conteo.data.remoto.FlujoRemotoRepositorio
import com.rinconsur.conteo.data.remoto.PorticoRemoto
import com.rinconsur.conteo.data.remoto.RegistroRemoto
import com.rinconsur.conteo.data.remoto.ReglaRemota
import com.rinconsur.conteo.data.remoto.ResumenRemoto
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.model.ConteoPortico
import com.rinconsur.conteo.model.RegistroFlujo
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Comprueba el envío del flujo capturado al backend sin tocar la red. Lo que se
 * verifica es lo que el operador nota:
 *  - los registros locales llegan al servidor con sus datos y sin el id local,
 *  - los pórticos se envían con su acceso y su día,
 *  - un registro rechazado por una regla no bloquea a los demás,
 *  - si no hay conexión se corta el envío en vez de esperar un timeout por fila.
 */
class FlujoRemotoTest {

    // ------------------------------------------------------------------ fakes

    private class ApiFlujoFalsa : ApiRincon {

        val registrosEnviados = mutableListOf<RegistroRemoto>()
        val porticosEnviados = mutableListOf<PorticoRemoto>()
        var error: Throwable? = null
        var rechazar: (RegistroRemoto) -> Boolean = { false }
        var intentos = 0

        override suspend fun crearRegistro(registro: RegistroRemoto): RegistroRemoto {
            intentos++
            error?.let { throw it }
            if (rechazar(registro)) throw errorDelServidor()
            registrosEnviados += registro
            return registro.copy(id = registrosEnviados.size.toLong())
        }

        override suspend fun guardarPortico(portico: PorticoRemoto): PorticoRemoto {
            intentos++
            error?.let { throw it }
            porticosEnviados += portico
            return portico.copy(id = porticosEnviados.size.toLong())
        }

        override suspend fun listarReglas(): List<ReglaRemota> = emptyList()

        override suspend fun obtenerRegla(id: Long): ReglaRemota = ReglaRemota(id = id)

        override suspend fun obtenerReglaPorClave(clave: String): ReglaRemota = ReglaRemota(clave = clave)

        override suspend fun crearRegla(regla: ReglaRemota): ReglaRemota = regla

        override suspend fun actualizarRegla(id: Long, regla: ReglaRemota): ReglaRemota = regla

        override suspend fun eliminarRegla(id: Long) = Unit

        override suspend fun listarFlujo(accesoId: Int?, desde: Long?): List<RegistroRemoto> =
            emptyList()

        override suspend fun resumen(): List<ResumenRemoto> = emptyList()

        override suspend fun cruce(): CruceRemoto = CruceRemoto()

        override suspend fun listarPorticos(accesoId: Int?, dia: Long?): List<PorticoRemoto> =
            emptyList()
    }

    private fun registro(
        id: Long = 0,
        accesoId: Int = 2,
        fechaHora: Long = 1_700_000_000_000,
        movimiento: String = "ENTRADA",
        genero: String = "FEMENINO",
        rangoEtario: String = "Joven",
        cantidad: Int = 3,
        ninos: Int = 1,
        compro: Boolean? = null
    ) = RegistroFlujo(
        id = id,
        accesoId = accesoId,
        fechaHora = fechaHora,
        movimiento = movimiento,
        genero = genero,
        rangoEtario = rangoEtario,
        cantidad = cantidad,
        ninosAcompanantes = ninos,
        compro = compro
    )

    // ------------------------------------------------------------------ casos

    @Test
    fun `los registros locales se envian con sus datos y sin el id local`() = runBlocking {
        val api = ApiFlujoFalsa()

        val resultado = FlujoRemotoRepositorio(api).enviarRegistros(
            listOf(registro(id = 42), registro(id = 43, genero = "MASCULINO", compro = null))
        )

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(2, (resultado as ResultadoRemoto.Ok).datos)
        assertEquals(2, api.registrosEnviados.size)

        val primero = api.registrosEnviados.first()
        assertNull("el id de Room no viaja al servidor", primero.id)
        assertEquals(2, primero.accesoId)
        assertEquals("ENTRADA", primero.movimiento)
        assertEquals("FEMENINO", primero.genero)
        assertEquals("Joven", primero.rangoEtario)
        assertEquals(3, primero.cantidad)
        assertEquals(1, primero.ninosAcompanantes)
        assertNull(primero.compro)
    }

    @Test
    fun `los porticos se envian con su acceso y su dia`() = runBlocking {
        val api = ApiFlujoFalsa()
        val conteo = ConteoPortico(
            id = 7,
            accesoId = 4,
            fechaMillis = 1_700_000_000_000,
            personas = 128,
            actualizadoEn = 1_700_000_500_000
        )

        val resultado = FlujoRemotoRepositorio(api).enviarPorticos(listOf(conteo))

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(1, (resultado as ResultadoRemoto.Ok).datos)
        val enviado = api.porticosEnviados.single()
        assertNull(enviado.id)
        assertEquals(4, enviado.accesoId)
        assertEquals(1_700_000_000_000, enviado.fechaMillis)
        assertEquals(128, enviado.personas)
    }

    @Test
    fun `un registro rechazado por el servidor no bloquea a los demas`() = runBlocking {
        val api = ApiFlujoFalsa().apply {
            rechazar = { it.accesoId == 9 }
        }

        val resultado = FlujoRemotoRepositorio(api).enviarRegistros(
            listOf(registro(accesoId = 1), registro(accesoId = 9), registro(accesoId = 3))
        )

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(2, (resultado as ResultadoRemoto.Ok).datos)
        assertEquals(3, api.intentos)
        assertEquals(listOf(1, 3), api.registrosEnviados.map { it.accesoId })
    }

    @Test
    fun `sin conexion se corta el envio en vez de esperar por cada fila`() = runBlocking {
        val api = ApiFlujoFalsa().apply { error = IOException("sin conexión") }

        val resultado = FlujoRemotoRepositorio(api).enviarRegistros(
            (1..10).map { registro(accesoId = 1) }
        )

        assertTrue(resultado is ResultadoRemoto.Error)
        assertNull((resultado as ResultadoRemoto.Error).mensaje)
        assertEquals("solo se intentó el primer registro", 1, api.intentos)
    }

    @Test
    fun `sin datos locales no se llama al servidor`() = runBlocking {
        val api = ApiFlujoFalsa()
        val repositorio = FlujoRemotoRepositorio(api)

        assertEquals(0, (repositorio.enviarRegistros(emptyList()) as ResultadoRemoto.Ok).datos)
        assertEquals(0, (repositorio.enviarPorticos(emptyList()) as ResultadoRemoto.Ok).datos)
        assertEquals(0, api.intentos)
    }
}

/** Respuesta 400 con el cuerpo de error que produce `GlobalExceptionHandler` en el servidor. */
private fun errorDelServidor(): HttpException = HttpException(
    Response.error<Any>(
        400,
        """{"status":400,"message":"El acceso 9 no está habilitado"}"""
            .toResponseBody("application/json".toMediaType())
    )
)
