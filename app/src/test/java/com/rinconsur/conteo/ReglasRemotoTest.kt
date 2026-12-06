package com.rinconsur.conteo

import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.ClienteRemoto
import com.rinconsur.conteo.data.remoto.CruceRemoto
import com.rinconsur.conteo.data.remoto.EstadoRemoto
import com.rinconsur.conteo.data.remoto.LoginRemoto
import com.rinconsur.conteo.data.remoto.PorticoRemoto
import com.rinconsur.conteo.data.remoto.RegistroRemoto
import com.rinconsur.conteo.data.remoto.ReglaRemota
import com.rinconsur.conteo.data.remoto.ReglasRemotoRepositorio
import com.rinconsur.conteo.data.remoto.ResumenRemoto
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.data.remoto.SesionRemota
import com.rinconsur.conteo.model.TipoRegla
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
 * Prueba 2 — "la de mi compañero".
 *
 * Comprueba la capa Retrofit sin tocar la red: se inyecta un [ApiRincon] falso en
 * [ReglasRemotoRepositorio] y se verifica que
 *  - una respuesta correcta se envuelva en `ResultadoRemoto.Ok` y se traduzca al modelo,
 *  - el repositorio solo consulte (listar y obtener por clave): las reglas son un
 *    catálogo fijo del servidor y la app no las escribe,
 *  - un error del servidor (`{status, message}`) llegue como `ResultadoRemoto.Error`
 *    con el mensaje y el código HTTP,
 *  - un fallo de red (sin conexión) llegue como `Error` sin mensaje del servidor.
 */
class ReglasRemotoTest {

    // ------------------------------------------------------------------ fakes

    /** Implementación de mentira: devuelve lo que se le configure y registra las llamadas. */
    private class ApiFalsa : ApiRincon {

        var reglas: List<ReglaRemota> = emptyList()
        var error: Throwable? = null

        var llamadas: MutableList<String> = mutableListOf()

        private fun fallarSiHaceFalta() {
            error?.let { throw it }
        }

        override suspend fun iniciarSesion(credenciales: LoginRemoto): SesionRemota =
            SesionRemota()

        override suspend fun sesionActual(): SesionRemota = SesionRemota()

        override suspend fun cerrarSesion() = Unit

        override suspend fun estado(): EstadoRemoto = EstadoRemoto("ok", 0)

        override suspend fun listarReglas(): List<ReglaRemota> {
            llamadas += "GET api/reglas"
            fallarSiHaceFalta()
            return reglas
        }

        override suspend fun obtenerRegla(id: Long): ReglaRemota {
            llamadas += "GET api/reglas/$id"
            fallarSiHaceFalta()
            return reglas.first { it.id == id }
        }

        override suspend fun obtenerReglaPorClave(clave: String): ReglaRemota {
            llamadas += "GET api/reglas/clave/$clave"
            fallarSiHaceFalta()
            return reglas.first { it.clave == clave }
        }

        override suspend fun listarFlujo(accesoId: Int?, desde: Long?): List<RegistroRemoto> =
            emptyList()

        override suspend fun crearRegistro(registro: RegistroRemoto): RegistroRemoto = registro

        override suspend fun actualizarRegistro(
            id: Long,
            registro: RegistroRemoto
        ): RegistroRemoto = registro

        override suspend fun eliminarRegistro(id: Long) = Unit

        override suspend fun resumen(): List<ResumenRemoto> = emptyList()

        override suspend fun cruce(): CruceRemoto = CruceRemoto()

        override suspend fun listarPorticos(accesoId: Int?, dia: Long?): List<PorticoRemoto> =
            emptyList()

        override suspend fun guardarPortico(portico: PorticoRemoto): PorticoRemoto = portico
    }

    private fun errorHttp(codigo: Int, cuerpo: String): HttpException = HttpException(
        Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
    )

    private val reglaSembrada = ReglaRemota(
        id = 7,
        clave = "MAX_PERSONAS_POR_REGISTRO",
        valor = "500",
        tipo = "ENTERO",
        descripcion = "Tope de personas por registro",
        activa = true
    )

    // ------------------------------------------------------------------ casos

    @Test
    fun `una respuesta correcta se traduce al modelo de la app`() = runBlocking {
        val api = ApiFalsa().apply { reglas = listOf(reglaSembrada) }

        val resultado = ReglasRemotoRepositorio(api).listar()

        assertTrue(resultado is ResultadoRemoto.Ok)
        val regla = (resultado as ResultadoRemoto.Ok).datos.single()
        assertEquals(7L, regla.id)
        assertEquals("MAX_PERSONAS_POR_REGISTRO", regla.clave)
        assertEquals(500, regla.comoEntero())
        assertEquals(TipoRegla.ENTERO, regla.tipo)
        assertEquals(listOf("GET api/reglas"), api.llamadas)
    }

    @Test
    fun `el catalogo se consulta por clave sin escribir en el servidor`() = runBlocking {
        val api = ApiFalsa().apply { reglas = listOf(reglaSembrada) }
        val repositorio = ReglasRemotoRepositorio(api)

        val resultado = repositorio.obtenerPorClave("MAX_PERSONAS_POR_REGISTRO")

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertEquals(500, (resultado as ResultadoRemoto.Ok).datos.comoEntero())
        assertEquals(
            "las reglas solo se leen: no hay POST, PUT ni DELETE",
            listOf("GET api/reglas/clave/MAX_PERSONAS_POR_REGISTRO"),
            api.llamadas
        )
    }

    @Test
    fun `un error del servidor conserva el mensaje y el codigo HTTP`() = runBlocking {
        val api = ApiFalsa().apply {
            error = errorHttp(
                400,
                """{"status":400,"message":"El valor debe ser numérico"}"""
            )
        }

        val resultado = ReglasRemotoRepositorio(api).obtenerPorClave("MAX_PERSONAS_POR_REGISTRO")

        assertTrue(resultado is ResultadoRemoto.Error)
        val error = resultado as ResultadoRemoto.Error
        assertEquals(400, error.codigo)
        assertEquals("El valor debe ser numérico", error.mensaje)
    }

    @Test
    fun `un fallo de red no inventa mensaje del servidor`() = runBlocking {
        val api = ApiFalsa().apply { error = IOException("sin conexión") }

        val resultado = ReglasRemotoRepositorio(api).listar()

        assertTrue(resultado is ResultadoRemoto.Error)
        assertNull((resultado as ResultadoRemoto.Error).mensaje)
        assertNull(resultado.codigo)
    }

    @Test
    fun `el lector de errores ignora cuerpos vacios o que no son JSON`() {
        assertNull(ClienteRemoto.leerMensaje(null))
        assertNull(ClienteRemoto.leerMensaje("   "))
        assertNull(ClienteRemoto.leerMensaje("no soy json"))
        assertEquals(
            "Acceso no habilitado",
            ClienteRemoto.leerMensaje("""{"status":400,"message":"Acceso no habilitado"}""")
        )
    }
}
