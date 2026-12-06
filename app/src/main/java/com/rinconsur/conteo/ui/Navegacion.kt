package com.rinconsur.conteo.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rinconsur.conteo.R
import com.rinconsur.conteo.data.SesionActual
import com.rinconsur.conteo.viewmodel.RegistroViewModel
import kotlinx.coroutines.launch

/**
 * Rutas tipo-safe de la app (Guía 10). Los títulos se guardan como recursos de
 * texto para que la UI los resuelva con `stringResource`; [tituloCortoRes] es la
 * etiqueta que se muestra en la barra inferior.
 *
 * [soloAdmin] marca los destinos exclusivos del rol ADMIN: la app arma el menú
 * según el rol de la sesión y devuelve al Dashboard si un OPERADOR llega a ellos.
 */
sealed class Screen(
    val route: String,
    @StringRes val tituloRes: Int,
    @StringRes val tituloCortoRes: Int = tituloRes,
    val soloAdmin: Boolean = false
) {
    data object Dashboard : Screen(
        "dashboard_page",
        R.string.pantalla_dashboard,
        R.string.pantalla_corta_dashboard
    )

    data object Registro : Screen(
        "registro_page",
        R.string.pantalla_registro,
        R.string.pantalla_corta_registro
    )

    data object Porticos : Screen(
        "porticos_page",
        R.string.pantalla_porticos,
        R.string.pantalla_corta_porticos
    )

    data object Modo : Screen("modo_page", R.string.pantalla_modo, soloAdmin = true)

    data object Analisis : Screen("analisis_page", R.string.pantalla_analisis, soloAdmin = true)

    data object Perfil : Screen(
        "perfil_page",
        R.string.pantalla_perfil,
        R.string.pantalla_corta_perfil
    )

    data object Registros : Screen("registros_page", R.string.pantalla_registros)

    companion object {
        /** Destinos de primer nivel que aparecen en el menú lateral según el rol. */
        fun menuLateral(esAdmin: Boolean): List<Screen> =
            listOf(Dashboard, Registro, Registros, Porticos, Modo, Perfil)
                .filter { disponible(esAdmin, it) }

        /** Destinos de primer nivel que aparecen en la barra inferior según el rol. */
        fun barraInferior(esAdmin: Boolean): List<Screen> =
            listOf(Dashboard, Registro, Registros, Porticos, Perfil)
                .filter { disponible(esAdmin, it) }

        /** Módulos que el rol puede abrir: el OPERADOR no entra a los de [soloAdmin]. */
        fun disponible(esAdmin: Boolean, screen: Screen): Boolean =
            esAdmin || !screen.soloAdmin

        private val todos =
            listOf(Dashboard, Registro, Registros, Porticos, Modo, Analisis, Perfil)

        fun desdeRuta(ruta: String?): Screen? = todos.firstOrNull { it.route == ruta }
    }
}

private fun icono(screen: Screen): ImageVector = when (screen) {
    Screen.Dashboard -> Icons.Default.Home
    Screen.Registro -> Icons.Default.Add
    Screen.Registros -> Icons.AutoMirrored.Filled.ReceiptLong
    Screen.Porticos -> Icons.Default.MeetingRoom
    Screen.Modo -> Icons.Default.Settings
    Screen.Analisis -> Icons.Default.BarChart
    Screen.Perfil -> Icons.Default.Person
}

/**
 * Guías 10 y 11: NavHost + TopAppBar + NavigationDrawer + NavigationBar. La
 * navegación se hace directamente sobre el `NavController`; el ViewModel de
 * registro se comparte para no perder el conteo al cambiar de pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    sesion: SesionActual,
    onCerrarSesion: () -> Unit,
    registroViewModel: RegistroViewModel = viewModel()
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val esAdmin = sesion.esAdmin

    fun irA(screen: Screen) {
        if (!Screen.disponible(esAdmin, screen)) return
        navController.navigate(screen.route) {
            popUpTo(Screen.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val entradaActual by navController.currentBackStackEntryAsState()
    val pantallaActual = Screen.desdeRuta(entradaActual?.destination?.route)

    // Si el rol no tiene el módulo abierto (p. ej. se cambió de sesión con la
    // pantalla guardada en el back stack), se vuelve al inicio.
    LaunchedEffect(pantallaActual, esAdmin) {
        val actual = pantallaActual
        if (actual != null && !Screen.disponible(esAdmin, actual)) {
            navController.navigate(Screen.Dashboard.route) {
                popUpTo(Screen.Dashboard.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.nav_encabezado_menu),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        sesion.nombre.ifBlank { sesion.usuario },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        stringResource(
                            if (esAdmin) R.string.nav_sesion_admin
                            else R.string.nav_sesion_operador
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                Text(
                    stringResource(
                        if (esAdmin) R.string.nav_modulo_admin
                        else R.string.nav_modulo_operador
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp)
                )
                Screen.menuLateral(esAdmin).forEach { screen ->
                    val titulo = stringResource(screen.tituloRes)
                    NavigationDrawerItem(
                        label = { Text(titulo) },
                        icon = { Icon(icono(screen), contentDescription = titulo) },
                        selected = pantallaActual == screen,
                        onClick = {
                            scope.launch { drawerState.close() }
                            irA(screen)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.sesion_cerrar)) },
                    icon = {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.sesion_cerrar)
                        )
                    },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onCerrarSesion()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            pantallaActual?.let { stringResource(it.tituloRes) }
                                ?: stringResource(R.string.nav_app)
                        )
                    },
                    navigationIcon = {
                        if (pantallaActual == Screen.Analisis) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.nav_volver)
                                )
                            }
                        } else {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(
                                    Icons.Default.Menu,
                                    contentDescription = stringResource(R.string.nav_menu)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                val barra = Screen.barraInferior(esAdmin)
                if (pantallaActual in barra) {
                    NavigationBar {
                        barra.forEach { screen ->
                            val titulo = stringResource(screen.tituloRes)
                            NavigationBarItem(
                                selected = pantallaActual == screen,
                                onClick = { irA(screen) },
                                label = { Text(stringResource(screen.tituloCortoRes)) },
                                icon = { Icon(icono(screen), contentDescription = titulo) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Dashboard.route) { DashboardScreen(esAdmin = esAdmin) }
                composable(Screen.Registro.route) { RegistroScreen(registroViewModel) }
                composable(Screen.Registros.route) {
                    RegistrosScreen(onRegistroRapido = { irA(Screen.Registro) })
                }
                composable(Screen.Porticos.route) { PorticosScreen() }
                // Modo y Gráficos quedan declarados para poder restaurar el back stack,
                // pero el OPERADOR no los ve en el menú y el LaunchedEffect de arriba lo
                // devuelve al Dashboard si llega a ellos.
                composable(Screen.Modo.route) {
                    ModoScreen(onVerGraficos = { navController.navigate(Screen.Analisis.route) })
                }
                composable(
                    route = Screen.Analisis.route,
                    enterTransition = {
                        slideInHorizontally(tween(320)) { ancho -> ancho } +
                            fadeIn(tween(220))
                    },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = {
                        slideOutHorizontally(tween(260)) { ancho -> ancho } +
                            fadeOut(tween(200))
                    }
                ) { AnalisisScreen() }
                composable(Screen.Perfil.route) {
                    PerfilScreen(sesion = sesion, onCerrarSesion = onCerrarSesion)
                }
            }
        }
    }
}
