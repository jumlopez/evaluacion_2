package com.rinconsur.conteo.model

/**
 * Claves de las reglas de negocio que administra el backend Spring Boot.
 * Son las mismas cadenas que usa `ReglaNegocioServicio` en el servidor: si cambian
 * aquí hay que cambiarlas allá.
 */
object ClavesRegla {
    const val MAX_PERSONAS_POR_REGISTRO = "MAX_PERSONAS_POR_REGISTRO"
    const val MAX_NINOS_ACOMPANANTES = "MAX_NINOS_ACOMPANANTES"
    const val ACCESOS_HABILITADOS = "ACCESOS_HABILITADOS"
    const val CARACTERISTICAS_ETARIAS = "CARACTERISTICAS_ETARIAS"
    const val GENEROS_CAPTURABLES = "GENEROS_CAPTURABLES"
    const val COMPRA_OBLIGATORIA_EN_SALIDA = "COMPRA_OBLIGATORIA_EN_SALIDA"
}

/** Tipo del valor de una regla; el servidor lo guarda como texto. */
enum class TipoRegla { ENTERO, TEXTO, BOOLEANO }

/**
 * Regla de negocio editable desde la app. `id` es null mientras la regla no exista
 * en el servidor (por ejemplo las reglas locales de respaldo).
 */
data class ReglaNegocio(
    val id: Long? = null,
    val clave: String,
    val valor: String,
    val tipo: TipoRegla = TipoRegla.TEXTO,
    val descripcion: String? = null,
    val activa: Boolean = true
) {

    /** Valor entero de la regla, o null si el texto no es un número. */
    fun comoEntero(): Int? = valor.trim().toIntOrNull()

    /** Valor booleano de la regla ("true"/"false"). */
    fun comoBooleano(): Boolean = valor.trim().equals("true", ignoreCase = true)

    /** Lista separada por comas, sin espacios ni elementos vacíos. */
    fun comoLista(): List<String> = valor.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

/**
 * Copia local de las reglas que el servidor siembra al arrancar. Se usa solo para
 * que la app pueda mostrar algo cuando el backend no está disponible; la fuente de
 * verdad sigue siendo el servidor.
 */
object ReglasPorDefecto {

    val lista: List<ReglaNegocio> = listOf(
        ReglaNegocio(
            clave = ClavesRegla.MAX_PERSONAS_POR_REGISTRO,
            valor = "500",
            tipo = TipoRegla.ENTERO,
            descripcion = "Tope de personas adultas por registro de captura"
        ),
        ReglaNegocio(
            clave = ClavesRegla.MAX_NINOS_ACOMPANANTES,
            valor = "20",
            tipo = TipoRegla.ENTERO,
            descripcion = "Tope de niños acompañantes por registro"
        ),
        ReglaNegocio(
            clave = ClavesRegla.ACCESOS_HABILITADOS,
            valor = "1,2,3,4",
            tipo = TipoRegla.TEXTO,
            descripcion = "Accesos operativos: 1, 2 y 3 en el primer piso; 4 en el segundo piso"
        ),
        ReglaNegocio(
            clave = ClavesRegla.CARACTERISTICAS_ETARIAS,
            valor = RangosEtarios.opciones.joinToString(","),
            tipo = TipoRegla.TEXTO,
            descripcion = "Características etarias que el operador puede elegir"
        ),
        ReglaNegocio(
            clave = ClavesRegla.GENEROS_CAPTURABLES,
            valor = generosCapturables.joinToString(",") { it.name },
            tipo = TipoRegla.TEXTO,
            descripcion = "Géneros que el operador puede contar"
        ),
        ReglaNegocio(
            clave = ClavesRegla.COMPRA_OBLIGATORIA_EN_SALIDA,
            valor = "true",
            tipo = TipoRegla.BOOLEANO,
            descripcion = "Exige informar si la persona compró al registrar una salida"
        )
    )

    fun porClave(clave: String): ReglaNegocio? = lista.firstOrNull { it.clave == clave }
}
