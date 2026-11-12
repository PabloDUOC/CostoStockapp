package cl.costostock.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

val PERMISOS_UBICACION = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
val PERMISOS_CAMARA = arrayOf(Manifest.permission.CAMERA)

private fun concedido(context: Context, permisos: Array<String>) =
    permisos.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

/**
 * RF-18: pide el permiso solo cuando se usa, explica para qué y avisa si se rechaza.
 * Devuelve la función que hay que invocar al pulsar el botón que necesita el recurso.
 */
@Composable
fun rememberSolicitudPermiso(
    permisos: Array<String>,
    titulo: String,
    explicacion: String,
    onConcedido: () -> Unit,
    onDenegado: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    var mostrarExplicacion by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) onConcedido() else onDenegado()
    }
    if (mostrarExplicacion) {
        AlertDialog(
            onDismissRequest = { mostrarExplicacion = false; onDenegado() },
            title = { Text(titulo) },
            text = { Text(explicacion) },
            confirmButton = {
                TextButton(onClick = { mostrarExplicacion = false; launcher.launch(permisos) }) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarExplicacion = false; onDenegado() }) { Text("Ahora no") }
            }
        )
    }
    return {
        if (concedido(context, permisos)) onConcedido() else mostrarExplicacion = true
    }
}
