package cl.costostock.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.ui.components.AparicionAnimada
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.FotoOferta
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.util.clp
import cl.costostock.app.viewmodel.AdminViewModel

@Composable
fun ModeracionScreen(vm: AdminViewModel) {
    val proveedores by vm.proveedores.collectAsStateWithLifecycle()
    val ofertas by vm.ofertas.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    Pantalla("Moderación") { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            error?.let { mensaje ->
                item { BannerMensaje(mensaje, error = true, modifier = Modifier.clickable { vm.cerrarError() }) }
            }
            item { Text("Proveedores pendientes (${proveedores.size})", style = MaterialTheme.typography.titleMedium) }
            if (proveedores.isEmpty()) item { Text("No hay proveedores por aprobar.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(proveedores, key = { _, u -> "u${u.id}" }) { i, u ->
                AparicionAnimada(i) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(u.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(u.correo, style = MaterialTheme.typography.bodyMedium)
                            Acciones(
                                onRechazar = { vm.resolverProveedor(u.id, false) },
                                onAprobar = { vm.resolverProveedor(u.id, true) }
                            )
                        }
                    }
                }
            }

            item { Text("Publicaciones pendientes (${ofertas.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (ofertas.isEmpty()) item { Text("No hay publicaciones por revisar.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(ofertas, key = { _, p -> "o${p.oferta.id}" }) { i, p ->
                val o = p.oferta
                AparicionAnimada(i) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FotoOferta(o.fotoPath, Modifier.size(72.dp).clip(MaterialTheme.shapes.medium))
                                Column(Modifier.weight(1f)) {
                                    Text(o.titulo, style = MaterialTheme.typography.titleMedium)
                                    Text("Proveedor: ${p.proveedorNombre}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        if (o.enOferta) "Oferta: ${o.precioOferta.clp()} (antes ${o.precioOriginal.clp()})" else "Precio normal: ${o.precioOferta.clp()}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text("${o.categoria} · stock ${o.stock} · ${o.pesoKg} kg", style = MaterialTheme.typography.bodySmall)
                                    Text("Retiro: ${o.direccion}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Acciones(
                                onRechazar = { vm.resolverOferta(o.id, false) },
                                onAprobar = { vm.resolverOferta(o.id, true) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Acciones(onRechazar: () -> Unit, onAprobar: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onRechazar, modifier = Modifier.weight(1f)) { Text("Rechazar") }
        Button(onClick = onAprobar, modifier = Modifier.weight(1f)) { Text("Aprobar") }
    }
}
