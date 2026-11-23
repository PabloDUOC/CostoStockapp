package cl.costostock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.data.Rol
import cl.costostock.app.data.Usuario
import cl.costostock.app.ui.components.Dato
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.viewmodel.PerfilViewModel

@Composable
fun PerfilScreen(vm: PerfilViewModel, onCerrarSesion: () -> Unit) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editando by remember { mutableStateOf(false) }

    LaunchedEffect(ui.mensaje) {
        ui.mensaje?.let { snackbar.showSnackbar(it); vm.cerrarMensaje() }
    }
    LaunchedEffect(ui.guardado) {
        if (ui.guardado) { editando = false; vm.guardadoVisto() }
    }

    val u = usuario
    if (editando && u != null) {
        EditarPerfilDialogo(u, guardando = ui.guardando, onCancelar = { editando = false }, onGuardar = vm::guardar)
    }

    Pantalla("Perfil", snackbar = snackbar) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AccountCircle, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
            if (u != null) {
                Dato("Nombre", u.nombre)
                Dato("Correo", u.correo)
                Dato("Rol", when (u.rol) { Rol.PROVEEDOR -> "Proveedor"; Rol.ADMINISTRADOR -> "Administrador"; else -> "Comprador" })
                OutlinedButton(onClick = { editando = true }, modifier = Modifier.padding(top = 16.dp)) {
                    Icon(Icons.Default.Edit, null)
                    Text("  Editar perfil")
                }
            }
            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.padding(top = 12.dp)) {
                Icon(Icons.AutoMirrored.Filled.Logout, null)
                Text("  Cerrar sesión")
            }
        }
    }
}

@Composable
private fun EditarPerfilDialogo(
    usuario: Usuario,
    guardando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (nombre: String, passwordActual: String, passwordNueva: String) -> Unit
) {
    var nombre by remember { mutableStateOf(usuario.nombre) }
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Para cambiar la contraseña (opcional):", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    actual, { actual = it }, label = { Text("Contraseña actual") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    nueva, { nueva = it }, label = { Text("Contraseña nueva") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onGuardar(nombre, actual, nueva) }, enabled = !guardando) {
                Text(if (guardando) "Guardando…" else "Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !guardando) { Text("Cancelar") } }
    )
}
