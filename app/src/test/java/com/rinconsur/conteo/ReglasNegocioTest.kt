package com.rinconsur.conteo

import com.rinconsur.conteo.model.ClavesRegla
import com.rinconsur.conteo.model.ReglaNegocio
import com.rinconsur.conteo.model.ReglasPorDefecto
import com.rinconsur.conteo.model.TipoRegla
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba 1 — "la mía".
 *
 * Verifica el modelo de reglas de negocio del lado de la app: cómo se lee el valor
 * de cada regla (`comoEntero`, `comoBooleano`, `comoLista`) y que la copia local de
 * respaldo ([ReglasPorDefecto]) coincida con lo que siembra el backend.
 *
 * No usa red ni base de datos: son funciones puras, así que corre en milisegundos.
 */
class ReglasNegocioTest {

    @Test
    fun `una regla entera se lee como numero y devuelve null si no lo es`() {
        assertEquals(500, ReglaNegocio(clave = "X", valor = "500").comoEntero())
        assertEquals(20, ReglaNegocio(clave = "X", valor = "  20  ").comoEntero())
        assertNull(ReglaNegocio(clave = "X", valor = "quinientos").comoEntero())
    }

    @Test
    fun `una regla booleana acepta true en cualquier combinacion de mayusculas`() {
        assertTrue(ReglaNegocio(clave = "X", valor = "true").comoBooleano())
        assertTrue(ReglaNegocio(clave = "X", valor = " TRUE ").comoBooleano())
        assertFalse(ReglaNegocio(clave = "X", valor = "false").comoBooleano())
        // Cualquier cosa que no sea "true" se interpreta como deshabilitado.
        assertFalse(ReglaNegocio(clave = "X", valor = "").comoBooleano())
    }

    @Test
    fun `una regla de lista ignora espacios y elementos vacios`() {
        val regla = ReglaNegocio(clave = "X", valor = " 1, 2 ,3,, 4 ")
        assertEquals(listOf("1", "2", "3", "4"), regla.comoLista())
        assertTrue(ReglaNegocio(clave = "X", valor = "").comoLista().isEmpty())
    }

    @Test
    fun `las reglas por defecto cubren las seis claves y son coherentes`() {
        assertEquals(6, ReglasPorDefecto.lista.size)
        val claves = ReglasPorDefecto.lista.map { it.clave }.toSet()
        assertEquals(
            setOf(
                ClavesRegla.MAX_PERSONAS_POR_REGISTRO,
                ClavesRegla.MAX_NINOS_ACOMPANANTES,
                ClavesRegla.ACCESOS_HABILITADOS,
                ClavesRegla.CARACTERISTICAS_ETARIAS,
                ClavesRegla.GENEROS_CAPTURABLES,
                ClavesRegla.COMPRA_OBLIGATORIA_EN_SALIDA
            ),
            claves
        )

        assertEquals(
            500,
            ReglasPorDefecto.porClave(ClavesRegla.MAX_PERSONAS_POR_REGISTRO)?.comoEntero()
        )
        assertEquals(
            20,
            ReglasPorDefecto.porClave(ClavesRegla.MAX_NINOS_ACOMPANANTES)?.comoEntero()
        )
        assertEquals(
            listOf("1", "2", "3", "4"),
            ReglasPorDefecto.porClave(ClavesRegla.ACCESOS_HABILITADOS)?.comoLista()
        )
        assertTrue(
            ReglasPorDefecto.porClave(ClavesRegla.COMPRA_OBLIGATORIA_EN_SALIDA)?.comoBooleano()
                ?: false
        )
        // Las reglas locales de respaldo todavía no existen en el servidor.
        assertTrue(ReglasPorDefecto.lista.all { it.id == null })
    }

    @Test
    fun `el tipo de cada regla por defecto coincide con el valor guardado`() {
        ReglasPorDefecto.lista.forEach { regla ->
            when (regla.tipo) {
                TipoRegla.ENTERO -> assertTrue(
                    "La regla ${regla.clave} debería ser numérica",
                    regla.comoEntero() != null
                )

                TipoRegla.BOOLEANO -> assertTrue(
                    "La regla ${regla.clave} debería ser true/false",
                    regla.valor in listOf("true", "false")
                )

                TipoRegla.TEXTO -> assertTrue(
                    "La regla ${regla.clave} no debería estar vacía",
                    regla.comoLista().isNotEmpty()
                )
            }
        }
    }
}
