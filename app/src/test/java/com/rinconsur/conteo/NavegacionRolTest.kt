package com.rinconsur.conteo

import com.rinconsur.conteo.ui.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifica que cada rol tenga su propio conjunto de módulos: el ADMIN suma los
 * módulos de análisis (modo y gráficos) y el OPERADOR solo ve los compartidos.
 */
class NavegacionRolTest {

    private val compartidos = listOf(
        Screen.Dashboard,
        Screen.Registro,
        Screen.Registros,
        Screen.Porticos,
        Screen.Perfil
    )

    @Test
    fun `el admin ve todos los modulos incluidos los de analisis`() {
        val menu = Screen.menuLateral(esAdmin = true)

        assertEquals(6, menu.size)
        assertEquals(menu.toSet(), (compartidos + Screen.Modo).toSet())
        assertEquals(Screen.Modo, menu[menu.indexOf(Screen.Porticos) + 1])
        assertTrue(Screen.disponible(true, Screen.Modo))
        assertTrue(Screen.disponible(true, Screen.Analisis))
    }

    @Test
    fun `el operador no ve los modulos de analisis`() {
        val menu = Screen.menuLateral(esAdmin = false)

        assertEquals(compartidos, menu)
        assertFalse(menu.contains(Screen.Modo))
        assertFalse(menu.contains(Screen.Analisis))
        assertFalse(Screen.disponible(false, Screen.Modo))
        assertFalse(Screen.disponible(false, Screen.Analisis))
    }

    @Test
    fun `los modulos compartidos estan para los dos roles`() {
        compartidos.forEach { screen ->
            assertTrue("admin deberia ver ${screen.route}", Screen.disponible(true, screen))
            assertTrue("operador deberia ver ${screen.route}", Screen.disponible(false, screen))
        }
    }

    @Test
    fun `la barra inferior es igual para ambos roles`() {
        val admin = Screen.barraInferior(esAdmin = true)
        val operador = Screen.barraInferior(esAdmin = false)

        assertEquals(compartidos, admin)
        assertEquals(admin, operador)
        assertTrue(admin.none { it.soloAdmin })
    }

    @Test
    fun `solo el modo y los graficos son exclusivos del admin`() {
        val soloAdmin = Screen.menuLateral(esAdmin = true)
            .filter { it.soloAdmin }
            .toSet()

        assertEquals(setOf(Screen.Modo), soloAdmin)
        assertTrue(Screen.Analisis.soloAdmin)
        assertTrue(Screen.Registros.let { !it.soloAdmin })
    }
}
