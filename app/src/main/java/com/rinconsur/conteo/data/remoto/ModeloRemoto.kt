package com.rinconsur.conteo.data.remoto

import com.rinconsur.conteo.model.ReglaNegocio
import com.rinconsur.conteo.model.TipoRegla

/**
 * Cuerpo JSON que devuelve el backend cuando algo falla:
 * `{"timestamp":"...","status":400,"message":"...","errors":{"campo":"..."}}`.
 * Lo produce `GlobalExceptionHandler` en el servidor; `errors` solo viene en los
 * fallos de validación.
 */
data class ErrorRemoto(
    val timestamp: String? = null,
    val status: Int? = null,
    val message: String? = null,
    val errors: Map<String, String>? = null
)

/** Credenciales que espera `POST /api/auth/login`. */
data class LoginRemoto(
    val usuario: String = "",
    val clave: String = ""
)

/** Sesión que devuelve el backend (misma forma que `SesionDto`). */
data class SesionRemota(
    val token: String = "",
    val usuario: String = "",
    val nombre: String = "",
    val rol: String = "OPERADOR",
    val expiraEn: Long = 0
) {
    fun aModelo(): com.rinconsur.conteo.data.SesionActual = com.rinconsur.conteo.data.SesionActual(
        token = token,
        usuario = usuario,
        nombre = nombre,
        rol = rol,
        expiraEn = expiraEn
    )
}

/** Respuesta pública de `GET /api/estado`. */
data class EstadoRemoto(
    val estado: String = "",
    val hora: Long = 0
)

/** Regla de negocio tal como viaja por HTTP (misma forma que `ReglaNegocioDto`). */
data class ReglaRemota(
    val id: Long? = null,
    val clave: String = "",
    val valor: String = "",
    val tipo: String? = null,
    val descripcion: String? = null,
    val activa: Boolean? = null,
    val actualizadoEn: Long? = null
) {

    /** Lleva el DTO del servidor al modelo de la app. */
    fun aModelo(): ReglaNegocio = ReglaNegocio(
        id = id,
        clave = clave,
        valor = valor,
        tipo = tipo?.let { texto -> TipoRegla.entries.firstOrNull { it.name == texto } }
            ?: TipoRegla.TEXTO,
        descripcion = descripcion,
        activa = activa ?: true
    )

    companion object {
        /** Lleva el modelo de la app al DTO que espera el servidor. */
        fun desdeModelo(regla: ReglaNegocio): ReglaRemota = ReglaRemota(
            id = regla.id,
            clave = regla.clave,
            valor = regla.valor,
            tipo = regla.tipo.name,
            descripcion = regla.descripcion,
            activa = regla.activa
        )
    }
}

/** Registro de flujo tal como lo expone el backend. */
data class RegistroRemoto(
    val id: Long? = null,
    val accesoId: Int = 1,
    val fechaHora: Long = 0,
    val movimiento: String = "ENTRADA",
    val genero: String = "FEMENINO",
    val rangoEtario: String = "Adulto",
    val cantidad: Int = 1,
    val ninosAcompanantes: Int = 0,
    val compro: Boolean? = null
)

/** Conteo del pórtico de un acceso en un día. */
data class PorticoRemoto(
    val id: Long? = null,
    val accesoId: Int = 1,
    val fechaMillis: Long = 0,
    val personas: Int = 0,
    val actualizadoEn: Long? = null
)

/** Totales por acceso que calcula el servidor. */
data class ResumenRemoto(
    val accesoId: Int = 0,
    val personasEntradas: Int = 0,
    val personasSalidas: Int = 0,
    val aforoNeto: Int = 0,
    val compradores: Int = 0,
    val ninosEntradas: Int = 0,
    val ninosSalidas: Int = 0,
    val pctCompra: Double? = null
)

/** Fila del cruce entre pórticos y lo registrado desde las cámaras. */
data class FilaCruceRemota(
    val accesoId: Int = 0,
    val porticoPersonas: Int = 0,
    val registradoEntradas: Int = 0,
    val registradoSalidas: Int = 0,
    val registradoTotal: Int = 0,
    val diferencia: Int = 0
)

data class CruceRemoto(
    val filas: List<FilaCruceRemota> = emptyList(),
    val totalPorticoPersonas: Int = 0,
    val totalRegistrado: Int = 0,
    val diferencia: Int = 0,
    val cobertura: Double? = null
)
