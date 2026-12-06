package com.rinconsur.conteo

import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.CruceRemoto
import com.rinconsur.conteo.data.remoto.EstadoRemoto
import com.rinconsur.conteo.data.remoto.FlujoRemotoRepositorio
import com.rinconsur.conteo.data.remoto.LoginRemoto
import com.rinconsur.conteo.data.remoto.PorticoRemoto
import com.rinconsur.conteo.data.remoto.RegistroRemoto
import com.rinconsur.conteo.data.remoto.ReglaRemota
import com.rinconsur.conteo.data.remoto.ResumenRemoto
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.data.remoto.SesionRemota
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
        val actualizados = mutableListOf<Pair<Long, RegistroRemoto>>()
        val eliminados = mutableListOf<Long>()

        /** Lo que ya está en el servidor; `listarFlujo` lo devuelve. */
        var servidor: List<RegistroRemoto> = emptyList()
        var error: Throwable? = null
        var rechazar: (RegistroRemoto) -> Boolean = { false }
        var intentos = 0
        var listados = 0

        override suspend fun crearRegistro(registro: RegistroRemoto): RegistroRemoto {
            intentos++
            error?.let { throw it }
            if (rechazar(registro)) throw errorDelServidor()
            registrosEnviados += registro
            return registro.copy(id = registrosEnviados.size.toLong())
        }

        override suspend fun actualizarRegistro(
            id: Long,
            registro: RegistroRemoto
        ): RegistroRemoto {
            intentos++
            error?.let { throw it }
            actualizados += id to registro
            return registro.copy(id = id)
        }

        override suspend fun eliminarRegistro(id: Long) {
            intentos++
            error?.let { throw it }
            eliminados += id
        }

        override suspend fun guardarPortico(portico: PorticoRemoto): PorticoRemoto {
            intentos++
            error?.let { throw it }
            porticosEnviados += portico
            return portico.copy(id = porticosEnviados.size.toLong())
        }

        override suspend fun listarReglas(): List<ReglaRemota> = emptyList()

        override suspend fun iniciarSesion(credenciales: LoginRemoto): SesionRemota =
            SesionRemota()

        override suspend fun sesionActual(): SesionRemota = SesionRemota()

        override suspend fun cerrarSesion() = Unit

        override suspend fun estado(): EstadoRemoto = EstadoRemoto("ok", 0)

        override suspend fun obtenerRegla(id: Long): ReglaRemota = ReglaRemota(id = id)

        override suspend fun obtenerReglaPorClave(clave: String): ReglaRemota = ReglaRemota(clave = clave)

        override suspend fun listarFlujo(accesoId: Int?, desde: Long?): List<RegistroRemoto> {
            error?.let { throw it }
            listados++
            return servidor
        }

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

    /** El mismo registro visto desde el servidor: ya tiene id. */
    private fun registroRemoto(
        id: Long = 5,
        accesoId: Int = 2,
        fechaHora: Long = 1_700_000_000_000,
        movimiento: String = "ENTRADA",
        genero: String = "FEMENINO",
        rangoEtario: String = "Joven",
        cantidad: Int = 3,
        ninos: Int = 1,
        compro: Boolean? = null
    ) = RegistroRemoto(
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

    @Test
    fun `una edicion busca el original en el servidor y lo actualiza`() = runBlocking {
        val api = ApiFlujoFalsa().apply { servidor = listOf(registroRemoto(id = 5)) }
        val original = registro(id = 1)
        val nuevo = original.copy(cantidad = 9, compro = true)

        val resultado = FlujoRemotoRepositorio(api).actualizarRegistro(original, nuevo)

        assertTrue(resultado is ResultadoRemoto.Ok)
        val (idRemoto, enviado) = api.actualizados.single()
        assertEquals("se usa el id del servidor, no el de Room", 5, idRemoto)
        assertNull("el id local no viaja", enviado.id)
        assertEquals(9, enviado.cantidad)
        assertEquals(true, enviado.compro)
        assertTrue("editar no debe crear otro registro", api.registrosEnviados.isEmpty())
    }

    @Test
    fun `una edicion de algo que nunca llego al servidor se envia como alta`() = runBlocking {
        val api = ApiFlujoFalsa()
        val original = registro(id = 1)

        val resultado = FlujoRemotoRepositorio(api)
            .actualizarRegistro(original, original.copy(cantidad = 9))

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertTrue(api.actualizados.isEmpty())
        assertEquals(9, api.registrosEnviados.single().cantidad)
    }

    @Test
    fun `eliminar borra en el servidor el registro que coincide con el local`() = runBlocking {
        val api = ApiFlujoFalsa().apply { servidor = listOf(registroRemoto(id = 5)) }

        val resultado = FlujoRemotoRepositorio(api).eliminarRegistro(registro(id = 1))

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(listOf(5L), api.eliminados)
    }

    @Test
    fun `eliminar en bloque pide la lista una vez y borra las coincidencias`() = runBlocking {
        val api = ApiFlujoFalsa().apply {
            servidor = listOf(registroRemoto(id = 5), registroRemoto(id = 6, cantidad = 8))
        }

        val resultado = FlujoRemotoRepositorio(api).eliminarRegistros(
            listOf(
                registro(id = 1),
                registro(id = 2, cantidad = 8),
                registro(id = 3, cantidad = 99)
            )
        )

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(2, (resultado as ResultadoRemoto.Ok).datos)
        assertEquals("la lista del servidor se pide una sola vez", 1, api.listados)
        assertEquals(listOf(5L, 6L), api.eliminados)
    }

    @Test
    fun `eliminar algo que no estaba en el servidor no llama al borrado`() = runBlocking {
        val api = ApiFlujoFalsa()

        val resultado = FlujoRemotoRepositorio(api).eliminarRegistro(registro(id = 1))

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertTrue(api.eliminados.isEmpty())
    }

    @Test
    fun `editar sin conexion devuelve error sin mensaje del servidor`() = runBlocking {
        val api = ApiFlujoFalsa().apply { error = IOException("sin conexión") }
        val original = registro(id = 1)

        val resultado = FlujoRemotoRepositorio(api)
            .actualizarRegistro(original, original.copy(cantidad = 2))

        assertTrue(resultado is ResultadoRemoto.Error)
        assertNull((resultado as ResultadoRemoto.Error).mensaje)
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
