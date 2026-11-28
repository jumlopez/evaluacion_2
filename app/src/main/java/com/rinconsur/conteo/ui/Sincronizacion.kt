package com.rinconsur.conteo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinconsur.conteo.R
import com.rinconsur.conteo.viewmodel.SincronizacionViewModel

/**
 * Copia al backend Spring Boot lo que ya está guardado en el teléfono. La captura
 * diaria se envía sola; este botón sirve para subir lo que se guardó mientras el
 * servidor estaba apagado.
 */
@Composable
fun TarjetaSincronizacion(
    modifier: Modifier = Modifier,
    viewModel: SincronizacionViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.sync_titulo),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                stringResource(R.string.sync_descripcion),
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = viewModel::sincronizar, enabled = !estado.enviando) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (estado.enviando) R.string.sync_enviando else R.string.sync_boton
                        )
                    )
                }
                if (estado.enviando) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            estado.mensaje?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            estado.error?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
