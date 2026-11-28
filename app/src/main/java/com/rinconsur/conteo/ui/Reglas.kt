package com.rinconsur.conteo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinconsur.conteo.R
import com.rinconsur.conteo.model.ReglaNegocio
import com.rinconsur.conteo.model.TipoRegla
import com.rinconsur.conteo.viewmodel.AvisoReglas
import com.rinconsur.conteo.viewmodel.ReglasViewModel

/**
 * CRUD de las reglas de negocio que valida el backend Spring Boot. Las reglas se
 * leen y escriben por HTTP con Retrofit; si el servidor no responde, la pantalla
 * muestra las reglas locales de `ReglasPorDefecto` en modo lectura.
 */
@Composable
fun ReglasScreen(modifier: Modifier = Modifier, viewModel: ReglasViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var reglaEnEdicion by remember { mutableStateOf<ReglaNegocio?>(null) }
    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var reglaAEliminar by remember { mutableStateOf<ReglaNegocio?>(null) }

    val mensajeGuardada = stringResource(R.string.reglas_guardada)
    val mensajeEliminada = stringResource(R.string.reglas_eliminada)

    LaunchedEffect(estado.aviso) {
        when (estado.aviso) {
            AvisoReglas.GUARDADA -> snackbar.showSnackbar(mensajeGuardada)
            AvisoReglas.ELIMINADA -> snackbar.showSnackbar(mensajeEliminada)
            null -> return@LaunchedEffect
        }
        viewModel.consumirAviso()
    }

    if (estado.cargando) {
        Cargando(modifier)
        return
    }

    PantallaConSnackbar(snackbar, modifier) {
        EncabezadoPantalla(R.string.pantalla_reglas, R.string.reglas_descripcion)

        AvisoServidor(
            soloLectura = estado.soloLectura,
            sinConexion = estado.sinConexion,
            errorServidor = estado.errorServidor,
            onReintentar = viewModel::recargar
        )

        Button(
            onClick = {
                reglaEnEdicion = null
                mostrarFormulario = true
            },
            enabled = !estado.soloLectura && !estado.guardando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.reglas_nueva))
        }

        if (estado.reglas.isEmpty()) {
            Text(
                stringResource(R.string.reglas_vacio),
                style = MaterialTheme.typography.bodySmall
            )
        }

        estado.reglas.forEach { regla ->
            TarjetaRegla(
                regla = regla,
                habilitada = !estado.soloLectura && !estado.guardando,
                onEditar = {
                    reglaEnEdicion = regla
                    mostrarFormulario = true
                },
                onEliminar = { reglaAEliminar = regla }
            )
        }

        Text(
            stringResource(R.string.reglas_pie),
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (mostrarFormulario) {
        DialogoRegla(
            regla = reglaEnEdicion,
            onGuardar = { regla ->
                mostrarFormulario = false
                viewModel.guardar(regla)
            },
            onCerrar = { mostrarFormulario = false }
        )
    }

    reglaAEliminar?.let { regla ->
        AlertDialog(
            onDismissRequest = { reglaAEliminar = null },
            title = { Text(stringResource(R.string.reglas_confirmar_eliminar_titulo)) },
            text = {
                Text(stringResource(R.string.reglas_confirmar_eliminar_texto, regla.clave))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reglaAEliminar = null
                        viewModel.eliminar(regla)
                    }
                ) { Text(stringResource(R.string.reglas_eliminar)) }
            },
            dismissButton = {
                TextButton(onClick = { reglaAEliminar = null }) {
                    Text(stringResource(R.string.reglas_cancelar))
                }
            }
        )
    }
}

/** Tarjeta con la clave, el valor y las acciones de una regla. */
@Composable
private fun TarjetaRegla(
    regla: ReglaNegocio,
    habilitada: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(regla.clave, style = MaterialTheme.typography.titleSmall)
            Text(regla.valor, style = MaterialTheme.typography.bodyLarge)
            regla.descripcion?.takeIf { it.isNotBlank() }?.let { texto ->
                Text(texto, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(regla.tipo.name) }
                )
                if (!regla.activa) {
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.reglas_inactiva)) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEditar, enabled = habilitada) {
                    Icon(Icons.Filled.Edit, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reglas_editar))
                }
                OutlinedButton(
                    onClick = onEliminar,
                    enabled = habilitada && regla.id != null
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reglas_eliminar))
                }
            }
        }
    }
}

/** Aviso de conexión con el servidor y botón para reintentar la lectura. */
@Composable
private fun AvisoServidor(
    soloLectura: Boolean,
    sinConexion: Boolean,
    errorServidor: String?,
    onReintentar: () -> Unit
) {
    if (!soloLectura && errorServidor == null) return

    val texto = errorServidor
        ?: stringResource(
            if (sinConexion) R.string.reglas_sin_conexion else R.string.reglas_error_servidor_generico
        )

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                texto,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(onClick = onReintentar) {
                Icon(Icons.Filled.Refresh, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.reglas_reintentar))
            }
        }
    }
}

/** Formulario de alta y edición de una regla de negocio. */
@Composable
private fun DialogoRegla(
    regla: ReglaNegocio?,
    onGuardar: (ReglaNegocio) -> Unit,
    onCerrar: () -> Unit
) {
    var clave by rememberSaveable { mutableStateOf(regla?.clave.orEmpty()) }
    var valor by rememberSaveable { mutableStateOf(regla?.valor.orEmpty()) }
    var descripcion by rememberSaveable { mutableStateOf(regla?.descripcion.orEmpty()) }
    var tipo by rememberSaveable { mutableStateOf(regla?.tipo ?: TipoRegla.TEXTO) }
    var activa by rememberSaveable { mutableStateOf(regla?.activa ?: true) }

    val valido = clave.isNotBlank() && valor.isNotBlank()

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                stringResource(
                    if (regla == null) R.string.reglas_dialogo_nueva else R.string.reglas_dialogo_editar
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it.uppercase() },
                    label = { Text(stringResource(R.string.reglas_campo_clave)) },
                    supportingText = { Text(stringResource(R.string.reglas_campo_clave_ayuda)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valor,
                    onValueChange = { valor = it },
                    label = { Text(stringResource(R.string.reglas_campo_valor)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text(stringResource(R.string.reglas_campo_descripcion)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    stringResource(R.string.reglas_campo_tipo),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoRegla.entries.forEach { opcion ->
                        FilterChip(
                            selected = tipo == opcion,
                            onClick = { tipo = opcion },
                            label = { Text(opcion.name) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.reglas_campo_activa),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = activa, onCheckedChange = { activa = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(
                        ReglaNegocio(
                            id = regla?.id,
                            clave = clave.trim(),
                            valor = valor.trim(),
                            tipo = tipo,
                            descripcion = descripcion.trim().ifBlank { null },
                            activa = activa
                        )
                    )
                },
                enabled = valido
            ) { Text(stringResource(R.string.reglas_guardar)) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(stringResource(R.string.reglas_cancelar))
            }
        }
    )
}
