package com.rinconsur.conteo

import com.rinconsur.conteo.data.SesionActual
import com.rinconsur.conteo.data.remoto.ApiRincon
import com.rinconsur.conteo.data.remoto.AuthRemotoRepositorio
import com.rinconsur.conteo.data.remoto.CruceRemoto
import com.rinconsur.conteo.data.remoto.EstadoRemoto
import com.rinconsur.conteo.data.remoto.LoginRemoto
import com.rinconsur.conteo.data.remoto.PorticoRemoto
import com.rinconsur.conteo.data.remoto.RegistroRemoto
import com.rinconsur.conteo.data.remoto.ReglaRemota
import com.rinconsur.conteo.data.remoto.ResumenRemoto
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.data.remoto.SesionRemota
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Comprueba el login de la app sin tocar la red: el repositorio debe devolver la
 * sesión con su rol, conservar el mensaje del servidor cuando las credenciales
 * fallan y llamar al logout del backend.
 */
class AuthRemotoTest {

    private class ApiAuthFalsa : ApiRincon {

        var sesion: SesionRemota = SesionRemota(
            token = "token-123",
            usuario = "admin",
            nombre = "Administrador",
            rol = "ADMIN",
            expiraEn = 9_999_999_999_999L
        )
        var error: Throwable? = null
        var credencialesEnviadas: LoginRemoto? = null
        var logoutLlamado = false

        override suspend fun iniciarSesion(credenciales: LoginRemoto): SesionRemota {
            credencialesEnviadas = credenciales
            error?.let { throw it }
            return sesion
        }

        override suspend fun sesionActual(): SesionRemota {
            error?.let { throw it }
            return sesion
        }

        override suspend fun cerrarSesion() {
            logoutLlamado = true
        }

        override suspend fun estado(): EstadoRemoto = EstadoRemoto("ok", 0)

        override suspend fun listarReglas(): List<ReglaRemota> = emptyList()

        override suspend fun obtenerRegla(id: Long): ReglaRemota = ReglaRemota(id = id)

        override suspend fun obtenerReglaPorClave(clave: String): ReglaRemota =
            ReglaRemota(clave = clave)

        override suspend fun listarFlujo(accesoId: Int?, desde: Long?): List<RegistroRemoto> =
            emptyList()

        override suspend fun crearRegistro(registro: RegistroRemoto): RegistroRemoto = registro

        override suspend fun actualizarRegistro(id: Long, registro: RegistroRemoto): RegistroRemoto =
            registro

        override suspend fun eliminarRegistro(id: Long) = Unit

        override suspend fun resumen(): List<ResumenRemoto> = emptyList()

        override suspend fun cruce(): CruceRemoto = CruceRemoto()

        override suspend fun listarPorticos(accesoId: Int?, dia: Long?): List<PorticoRemoto> =
            emptyList()

        override suspend fun guardarPortico(portico: PorticoRemoto): PorticoRemoto = portico
    }

    @Test
    fun `el login devuelve la sesion con su rol y recorta el usuario`() = runBlocking {
        val api = ApiAuthFalsa()

        val resultado = AuthRemotoRepositorio(api).iniciarSesion("  admin  ", "admin123")

        assertTrue(resultado is ResultadoRemoto.Ok)
        val sesion = (resultado as ResultadoRemoto.Ok).datos
        assertEquals("token-123", sesion.token)
        assertEquals("ADMIN", sesion.rol)
        assertTrue(sesion.esAdmin)
        assertEquals("admin", api.credencialesEnviadas?.usuario)
        assertEquals("admin123", api.credencialesEnviadas?.clave)
    }

    @Test
    fun `credenciales incorrectas conservan el mensaje y el codigo 401`() = runBlocking {
        val api = ApiAuthFalsa().apply {
            error = HttpException(
                Response.error<Any>(
                    401,
                    """{"status":401,"message":"Usuario o contraseña incorrectos"}"""
                        .toResponseBody("application/json".toMediaType())
                )
            )
        }

        val resultado = AuthRemotoRepositorio(api).iniciarSesion("admin", "mala")

        assertTrue(resultado is ResultadoRemoto.Error)
        val error = resultado as ResultadoRemoto.Error
        assertEquals(401, error.codigo)
        assertEquals("Usuario o contraseña incorrectos", error.mensaje)
    }

    @Test
    fun `el logout avisa al backend`() = runBlocking {
        val api = ApiAuthFalsa()

        val resultado = AuthRemotoRepositorio(api).cerrarSesion()

        assertTrue(resultado is ResultadoRemoto.Ok)
        assertTrue(api.logoutLlamado)
    }

    @Test
    fun `una sesion expirada no sirve y el rol se compara sin mayusculas`() {
        val vencida = SesionActual("t", "op", "Operador", "operador", expiraEn = 100)
        assertFalse(vencida.vigente(ahora = 101))
        assertFalse(vencida.esAdmin)

        val vigente = SesionActual("t", "admin", "Admin", "admin", expiraEn = 200)
        assertTrue(vigente.vigente(ahora = 100))
        assertTrue(vigente.esAdmin)
    }
}
