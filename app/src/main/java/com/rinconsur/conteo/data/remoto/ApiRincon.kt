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
 * Reglas de negocio (CRUD completo):
 * ```
 * GET    api/reglas            lista
 * GET    api/reglas/{id}       una regla
 * GET    api/reglas/clave/{c}  una regla por clave
 * POST   api/reglas            crea (201 + Location)
 * PUT    api/reglas/{id}       actualiza
 * DELETE api/reglas/{id}       elimina (204)
 * ```
 */
interface ApiRincon {

    @GET("api/reglas")
    suspend fun listarReglas(): List<ReglaRemota>

    @GET("api/reglas/{id}")
    suspend fun obtenerRegla(@Path("id") id: Long): ReglaRemota

    @GET("api/reglas/clave/{clave}")
    suspend fun obtenerReglaPorClave(@Path("clave") clave: String): ReglaRemota

    @POST("api/reglas")
    suspend fun crearRegla(@Body regla: ReglaRemota): ReglaRemota

    @PUT("api/reglas/{id}")
    suspend fun actualizarRegla(@Path("id") id: Long, @Body regla: ReglaRemota): ReglaRemota

    @DELETE("api/reglas/{id}")
    suspend fun eliminarRegla(@Path("id") id: Long)

    // ------------------------------------------------------------- flujo

    @GET("api/flujo")
    suspend fun listarFlujo(
        @Query("acceso") accesoId: Int? = null,
        @Query("desde") desde: Long? = null
    ): List<RegistroRemoto>

    @POST("api/flujo")
    suspend fun crearRegistro(@Body registro: RegistroRemoto): RegistroRemoto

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
