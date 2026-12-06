package com.rinconsur.conteo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinconsur.conteo.R
import com.rinconsur.conteo.model.Accesos
import com.rinconsur.conteo.model.Genero
import com.rinconsur.conteo.model.MAX_NINOS_ACOMPANANTES
import com.rinconsur.conteo.model.MAX_PERSONAS_POR_REGISTRO
import com.rinconsur.conteo.model.Movimiento
import com.rinconsur.conteo.model.Periodo
import com.rinconsur.conteo.model.RangosEtarios
import com.rinconsur.conteo.model.RegistroFlujo
import com.rinconsur.conteo.model.formatearFechaHora
import com.rinconsur.conteo.model.generosCapturables
import com.rinconsur.conteo.model.parsearFechaHora
import com.rinconsur.conteo.viewmodel.RegistrosViewModel

/** Valores del chip "¿Compró?" en el formulario: sí, no o sin dato. */
private const val COMPRA_SI = "SI"
private const val COMPRA_NO = "NO"
private const val COMPRA_SIN_DATO = ""

/**
 * CRUD completo de los registros de entrada y salida: crear, leer, modificar y
 * eliminar. Es el único lugar donde la app cambia datos de negocio; las reglas son
 * un catálogo fijo del servidor y solo se consultan en la pantalla Reglas.
 *
 * Todo se guarda primero en Room/SQLite y después se copia al backend como
 * best-effort, igual que la captura rápida.
 */
@Composable
fun RegistrosScreen(
    onRegistroRapido: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegistrosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var formularioAbierto by rememberSaveable { mutableStateOf(false) }
    // Se guarda el id y no el registro: así el formulario sobrevive a una rotación
    // y siempre edita la fila vigente.
    var idEnEdicion by rememberSaveable { mutableStateOf<Long?>(null) }
    var registroAEliminar by remember { mutableStateOf<RegistroFlujo?>(null) }
    var confirmarEliminarSeleccionados by remember { mutableStateOf(false) }

    val registroEnEdicion = idEnEdicion?.let { id ->
        estado.registros.firstOrNull { it.id == id }
    }

    LaunchedEffect(estado.mensaje) {
        val texto = estado.mensaje ?: return@LaunchedEffect
        snackbar.showSnackbar(texto)
        viewModel.consumirMensaje()
    }

    if (estado.cargando) {
        Cargando(modifier)
        return
    }

    PantallaConSnackbar(snackbar, modifier) {
        EncabezadoPantalla(R.string.pantalla_registros, R.string.registros_descripcion)

        FiltrosRegistros(
            periodo = estado.periodo,
            accesoId = estado.accesoId,
            onPeriodo = viewModel::onPeriodo,
            onAcceso = viewModel::onAcceso
        )

        Button(
            onClick = {
                idEnEdicion = null
                formularioAbierto = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.registros_nuevo))
        }
        OutlinedButton(onClick = onRegistroRapido, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Bolt, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.registros_rapido))
        }

        Text(
            stringResource(
                R.string.registros_resumen,
                estado.visibles.size,
                estado.totalPersonas,
                estado.totalNinos
            ),
            style = MaterialTheme.typography.bodySmall
        )

        if (estado.visibles.isEmpty()) {
            Text(
                stringResource(R.string.registros_vacio),
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (estado.visibles.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = estado.todosVisiblesSeleccionados,
                    onCheckedChange = { marcado ->
                        if (marcado) viewModel.seleccionarTodos() else viewModel.limpiarSeleccion()
                    }
                )
                Text(stringResource(R.string.registros_seleccionar_todos))
                if (estado.seleccionados.isNotEmpty()) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(R.string.registros_seleccionados, estado.seleccionados.size),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (estado.seleccionados.isNotEmpty()) {
                Button(
                    onClick = { confirmarEliminarSeleccionados = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            R.string.registros_eliminar_seleccionados,
                            estado.seleccionados.size
                        )
                    )
                }
            }
        }

        estado.visibles.forEach { registro ->
            TarjetaRegistro(
                registro = registro,
                seleccionado = registro.id in estado.seleccionados,
                onSeleccionar = { viewModel.alternarSeleccion(registro.id) },
                onEditar = {
                    idEnEdicion = registro.id
                    formularioAbierto = true
                },
                onEliminar = { registroAEliminar = registro }
            )
        }

        Text(
            stringResource(R.string.registros_pie),
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (formularioAbierto && (idEnEdicion == null || registroEnEdicion != null)) {
        DialogoRegistro(
            original = registroEnEdicion,
            onGuardar = { registro ->
                formularioAbierto = false
                viewModel.guardar(registroEnEdicion, registro)
            },
            onCerrar = { formularioAbierto = false }
        )
    }

    registroAEliminar?.let { registro ->
        AlertDialog(
            onDismissRequest = { registroAEliminar = null },
            title = { Text(stringResource(R.string.registros_confirmar_eliminar_titulo)) },
            text = {
                Text(
                    stringResource(
                        R.string.registros_confirmar_eliminar_texto,
                        descripcionCorta(registro)
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        registroAEliminar = null
                        viewModel.eliminar(registro)
                    }
                ) { Text(stringResource(R.string.accion_eliminar)) }
            },
            dismissButton = {
                TextButton(onClick = { registroAEliminar = null }) {
                    Text(stringResource(R.string.accion_cancelar))
                }
            }
        )
    }

    if (confirmarEliminarSeleccionados) {
        AlertDialog(
            onDismissRequest = { confirmarEliminarSeleccionados = false },
            title = { Text(stringResource(R.string.registros_confirmar_eliminar_varios_titulo)) },
            text = {
                Text(
                    stringResource(
                        R.string.registros_confirmar_eliminar_varios_texto,
                        estado.seleccionados.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarEliminarSeleccionados = false
                        viewModel.eliminarSeleccionados()
                    }
                ) { Text(stringResource(R.string.accion_eliminar)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminarSeleccionados = false }) {
                    Text(stringResource(R.string.accion_cancelar))
                }
            }
        )
    }
}

/** Chips de periodo y de acceso que filtran la lista. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltrosRegistros(
    periodo: Periodo,
    accesoId: Int?,
    onPeriodo: (Periodo) -> Unit,
    onAcceso: (Int?) -> Unit
) {
    Text(
        stringResource(R.string.registros_filtro_periodo),
        style = MaterialTheme.typography.labelLarge
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Periodo.entries.forEach { opcion ->
            FilterChip(
                selected = periodo == opcion,
                onClick = { onPeriodo(opcion) },
                label = { Text(opcion.etiqueta) }
            )
        }
    }

    Text(
        stringResource(R.string.registros_filtro_acceso),
        style = MaterialTheme.typography.labelLarge
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = accesoId == null,
            onClick = { onAcceso(null) },
            label = { Text(stringResource(R.string.registros_todos)) }
        )
        Accesos.ids.forEach { id ->
            FilterChip(
                selected = accesoId == id,
                onClick = { onAcceso(id) },
                label = { Text(Accesos.etiquetaCorta(id)) }
            )
        }
    }
}

/** Fila de la lista con los datos del registro y sus acciones. */
@Composable
private fun TarjetaRegistro(
    registro: RegistroFlujo,
    seleccionado: Boolean,
    onSeleccionar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val esEntrada = registro.movimiento == Movimiento.ENTRADA.name
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = seleccionado, onCheckedChange = { onSeleccionar() })
                Icon(
                    imageVector = if (esEntrada) {
                        Icons.AutoMirrored.Filled.Login
                    } else {
                        Icons.AutoMirrored.Filled.Logout
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(
                        R.string.registros_titulo,
                        if (esEntrada) Movimiento.ENTRADA.etiqueta else Movimiento.SALIDA.etiqueta,
                        Accesos.etiqueta(registro.accesoId)
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                formatearFechaHora(registro.fechaHora),
                style = MaterialTheme.typography.bodySmall
            )
            Text(descripcionGrupo(registro), style = MaterialTheme.typography.bodyLarge)
            if (registro.ninosAcompanantes > 0) {
                Text(
                    stringResource(R.string.registros_ninos, registro.ninosAcompanantes),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            registro.compro?.let { compro ->
                Text(
                    stringResource(
                        if (compro) R.string.etiqueta_compro else R.string.etiqueta_no_compro
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.accion_editar))
                }
                OutlinedButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.accion_eliminar))
                }
            }
        }
    }
}

/** Formulario de alta y edición de un registro de flujo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoRegistro(
    original: RegistroFlujo?,
    onGuardar: (RegistroFlujo) -> Unit,
    onCerrar: () -> Unit
) {
    var accesoId by rememberSaveable { mutableIntStateOf(original?.accesoId ?: Accesos.ids.first()) }
    var movimiento by rememberSaveable { mutableStateOf(original?.movimiento ?: Movimiento.ENTRADA.name) }
    var genero by rememberSaveable { mutableStateOf(original?.genero ?: Genero.FEMENINO.name) }
    var rango by rememberSaveable { mutableStateOf(original?.rangoEtario ?: RangosEtarios.ADULTO) }
    var cantidad by rememberSaveable { mutableStateOf((original?.cantidad ?: 1).toString()) }
    var ninos by rememberSaveable { mutableStateOf((original?.ninosAcompanantes ?: 0).toString()) }
    var compra by rememberSaveable {
        mutableStateOf(
            when (original?.compro) {
                true -> COMPRA_SI
                false -> COMPRA_NO
                null -> COMPRA_SIN_DATO
            }
        )
    }
    var fecha by rememberSaveable {
        mutableStateOf(formatearFechaHora(original?.fechaHora ?: System.currentTimeMillis()))
    }

    val personas = cantidad.toIntOrNull()
    val acompanantes = ninos.toIntOrNull()
    val fechaMillis = parsearFechaHora(fecha)
    val esSalida = movimiento == Movimiento.SALIDA.name

    val errorPersonas = personas == null || personas !in 1..MAX_PERSONAS_POR_REGISTRO
    val errorNinos = acompanantes == null || acompanantes !in 0..MAX_NINOS_ACOMPANANTES
    val errorFecha = fechaMillis == null

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                stringResource(
                    if (original == null) R.string.registros_dialogo_nuevo
                    else R.string.registros_dialogo_editar
                )
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.registros_campo_acceso),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accesos.ids.forEach { id ->
                        FilterChip(
                            selected = accesoId == id,
                            onClick = { accesoId = id },
                            label = { Text(Accesos.etiquetaCorta(id)) }
                        )
                    }
                }

                Text(
                    stringResource(R.string.registros_campo_movimiento),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Movimiento.entries.forEach { opcion ->
                        FilterChip(
                            selected = movimiento == opcion.name,
                            onClick = { movimiento = opcion.name },
                            label = { Text(opcion.etiqueta) }
                        )
                    }
                }

                Text(
                    stringResource(R.string.registros_campo_genero),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    generosCapturables.forEach { opcion ->
                        FilterChip(
                            selected = genero == opcion.name,
                            onClick = { genero = opcion.name },
                            label = { Text(opcion.etiqueta) }
                        )
                    }
                }

                Text(
                    stringResource(R.string.registros_campo_rango),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RangosEtarios.opciones.forEach { opcion ->
                        FilterChip(
                            selected = rango == opcion,
                            onClick = { rango = opcion },
                            label = { Text(opcion) }
                        )
                    }
                }

                OutlinedTextField(
                    value = cantidad,
                    onValueChange = { cantidad = soloDigitos(it, 3) },
                    label = { Text(stringResource(R.string.registros_campo_cantidad)) },
                    isError = errorPersonas,
                    supportingText = {
                        Text(
                            if (errorPersonas) {
                                stringResource(
                                    R.string.registros_error_cantidad,
                                    MAX_PERSONAS_POR_REGISTRO
                                )
                            } else {
                                stringResource(R.string.registros_campo_cantidad_ayuda)
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = ninos,
                    onValueChange = { ninos = soloDigitos(it, 2) },
                    label = { Text(stringResource(R.string.registros_campo_ninos)) },
                    isError = errorNinos,
                    supportingText = {
                        if (errorNinos) {
                            Text(
                                stringResource(
                                    R.string.registros_error_ninos,
                                    MAX_NINOS_ACOMPANANTES
                                )
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (esSalida) {
                    Text(
                        stringResource(R.string.registros_campo_compro),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = compra == COMPRA_SI,
                            onClick = { compra = COMPRA_SI },
                            label = { Text(stringResource(R.string.etiqueta_compro)) }
                        )
                        FilterChip(
                            selected = compra == COMPRA_NO,
                            onClick = { compra = COMPRA_NO },
                            label = { Text(stringResource(R.string.etiqueta_no_compro)) }
                        )
                        FilterChip(
                            selected = compra == COMPRA_SIN_DATO,
                            onClick = { compra = COMPRA_SIN_DATO },
                            label = { Text(stringResource(R.string.etiqueta_sin_dato)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = { Text(stringResource(R.string.registros_campo_fecha)) },
                    isError = errorFecha,
                    supportingText = {
                        Text(
                            stringResource(
                                if (errorFecha) R.string.registros_error_fecha
                                else R.string.registros_campo_fecha_ayuda
                            )
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(
                        RegistroFlujo(
                            id = original?.id ?: 0,
                            accesoId = accesoId,
                            fechaHora = fechaMillis ?: System.currentTimeMillis(),
                            movimiento = movimiento,
                            genero = genero,
                            rangoEtario = rango,
                            cantidad = personas ?: 0,
                            ninosAcompanantes = acompanantes ?: 0,
                            compro = when {
                                !esSalida -> null
                                compra == COMPRA_SI -> true
                                compra == COMPRA_NO -> false
                                else -> null
                            }
                        )
                    )
                },
                enabled = !errorPersonas && !errorNinos && !errorFecha
            ) { Text(stringResource(R.string.accion_guardar)) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(stringResource(R.string.accion_cancelar))
            }
        }
    )
}

/** Texto de una fila: "Femenino · Adulto · 3 personas". */
@Composable
private fun descripcionGrupo(registro: RegistroFlujo): String {
    val genero = Genero.entries.firstOrNull { it.name == registro.genero }?.etiqueta
        ?: registro.genero
    return stringResource(
        R.string.registros_grupo,
        genero,
        registro.rangoEtario,
        registro.cantidad
    )
}

/** Texto corto para la confirmación de borrado. */
@Composable
private fun descripcionCorta(registro: RegistroFlujo): String = stringResource(
    R.string.registros_titulo,
    if (registro.movimiento == Movimiento.ENTRADA.name) {
        Movimiento.ENTRADA.etiqueta
    } else {
        Movimiento.SALIDA.etiqueta
    },
    Accesos.etiqueta(registro.accesoId)
)

private fun soloDigitos(valor: String, maximo: Int): String =
    valor.filter(Char::isDigit).take(maximo)
