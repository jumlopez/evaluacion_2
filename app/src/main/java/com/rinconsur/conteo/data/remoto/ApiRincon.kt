package com.rinconsur.conteo.data.remoto

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato HTTP del backend Spring Boot (`backend/`). Los métodos `suspend` los
 * resuelve Retrofit con corrutinas, así que se llaman desde `viewModelScope`.
 *
 * Reglas de negocio (catálogo fijo de solo lectura: las define el negocio y el
 * servidor las siembra; la app no las crea, edita ni elimina):
 * ```
 * GET api/reglas            lista
 * GET api/reglas/{id}       una regla
 * GET api/reglas/clave/{c}  una regla por clave
 * ```
 *
 * Registros de flujo (aquí vive el CRUD completo):
 * ```
 * GET    api/flujo        lista filtrada
 * POST   api/flujo        crea
 * PUT    api/flujo/{id}   actualiza
 * DELETE api/flujo/{id}   elimina
 * ```
 *
 * Sesión: el login es público y devuelve el token que la app envía como
 * `Authorization: Bearer <token>` en el resto de las llamadas.
 * ```
 * POST api/auth/login     usuario y clave -> token + rol
 * GET  api/auth/sesion    valida el token actual
 * POST api/auth/logout    invalida el token (204)
 * GET  api/estado         comprobación pública de que el backend responde
 * ```
 */
interface ApiRincon {

    @POST("api/auth/login")
    suspend fun iniciarSesion(@Body credenciales: LoginRemoto): SesionRemota

    @GET("api/auth/sesion")
    suspend fun sesionActual(): SesionRemota

    @POST("api/auth/logout")
    suspend fun cerrarSesion()

    @GET("api/estado")
    suspend fun estado(): EstadoRemoto

    @GET("api/reglas")
    suspend fun listarReglas(): List<ReglaRemota>

    @GET("api/reglas/{id}")
    suspend fun obtenerRegla(@Path("id") id: Long): ReglaRemota

    @GET("api/reglas/clave/{clave}")
    suspend fun obtenerReglaPorClave(@Path("clave") clave: String): ReglaRemota

    // ------------------------------------------------------------- flujo

    @GET("api/flujo")
    suspend fun listarFlujo(
        @Query("acceso") accesoId: Int? = null,
        @Query("desde") desde: Long? = null
    ): List<RegistroRemoto>

    @POST("api/flujo")
    suspend fun crearRegistro(@Body registro: RegistroRemoto): RegistroRemoto

    @PUT("api/flujo/{id}")
    suspend fun actualizarRegistro(
        @Path("id") id: Long,
        @Body registro: RegistroRemoto
    ): RegistroRemoto

    @DELETE("api/flujo/{id}")
    suspend fun eliminarRegistro(@Path("id") id: Long)

    @GET("api/flujo/resumen")
    suspend fun resumen(): List<ResumenRemoto>

    @GET("api/flujo/cruce")
    suspend fun cruce(): CruceRemoto

    // ----------------------------------------------------------- pórticos

    @GET("api/porticos")
    suspend fun listarPorticos(
        @Query("acceso") accesoId: Int? = null,
        @Query("dia") dia: Long? = null
    ): List<PorticoRemoto>

    @POST("api/porticos")
    suspend fun guardarPortico(@Body portico: PorticoRemoto): PorticoRemoto
}
