package cl.costostock.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.costostock.app.data.Rol
import cl.costostock.app.data.Usuario
import cl.costostock.app.ui.components.Dato
import cl.costostock.app.ui.components.Pantalla

@Composable
fun PerfilScreen(usuario: Usuario?, onCerrarSesion: () -> Unit) {
    Pantalla("Perfil") { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AccountCircle, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
            if (usuario != null) {
                Dato("Nombre", usuario.nombre)
                Dato("Correo", usuario.correo)
                Dato("Rol", when (usuario.rol) { Rol.PROVEEDOR -> "Proveedor"; Rol.ADMINISTRADOR -> "Administrador"; else -> "Comprador" })
            }
            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.padding(top = 24.dp)) {
                Icon(Icons.AutoMirrored.Filled.Logout, null)
                Text("  Cerrar sesión")
            }
        }
    }
}
