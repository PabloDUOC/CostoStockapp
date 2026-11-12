package cl.costostock.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.R
import cl.costostock.app.data.Rol
import cl.costostock.app.data.SemillaDatos
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.BotonAnimado
import cl.costostock.app.ui.components.CampoValidado
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    onRegistro: () -> Unit,
    onExplorar: () -> Unit = {},
    desdeCompra: Boolean = false
) {
    val s by vm.login.collectAsStateWithLifecycle()
    Pantalla("Costo Stock") { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(painterResource(R.drawable.logo_costostock), contentDescription = "Logo Costo Stock", modifier = Modifier.size(96.dp))
                Text("Compra excedentes de stock y evita CO₂", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(
                    if (desdeCompra) "Inicia sesión o regístrate para completar tu compra"
                    else "Inicia sesión para comprar y ver tu historial",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                CampoValidado(s.correo.valor, vm::loginCorreo, "Correo", Icons.Default.Email, s.errCorreo, teclado = KeyboardType.Email)
                CampoValidado(s.password.valor, vm::loginPassword, "Contraseña", Icons.Default.Lock, s.errPassword, esPassword = true)
                s.errorGeneral?.let { BannerMensaje(it) }
                BotonAnimado("Iniciar sesión", vm::iniciarSesion, habilitado = s.valido, cargando = s.cargando)
                TextButton(onClick = onRegistro) { Text("¿No tienes cuenta? Regístrate") }
                TextButton(onClick = onExplorar) { Text("Seguir explorando sin cuenta") }
                Text(
                    "Demo (clave ${SemillaDatos.PASSWORD_DEMO}): ${SemillaDatos.CORREO_COMPRADOR} · ${SemillaDatos.CORREO_PROVEEDOR} · ${SemillaDatos.CORREO_ADMIN}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun RegistroScreen(vm: AuthViewModel, onVolver: () -> Unit) {
    val s by vm.registro.collectAsStateWithLifecycle()
    Pantalla("Crear cuenta", onBack = onVolver) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoValidado(s.nombre.valor, vm::regNombre, "Nombre", Icons.Default.Person, s.errNombre)
                CampoValidado(s.correo.valor, vm::regCorreo, "Correo", Icons.Default.Email, s.errCorreo, teclado = KeyboardType.Email)
                CampoValidado(s.password.valor, vm::regPassword, "Contraseña", Icons.Default.Lock, s.errPassword, esPassword = true)
                CampoValidado(s.confirmacion.valor, vm::regConfirmacion, "Confirmar contraseña", Icons.Default.Lock, s.errConfirmacion, esPassword = true)
                Text("Quiero usar la app como:", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val roles = listOf(Rol.COMPRADOR to "Comprador", Rol.PROVEEDOR to "Proveedor")
                    roles.forEachIndexed { i, (rol, texto) ->
                        SegmentedButton(
                            selected = s.rol == rol,
                            onClick = { vm.regRol(rol) },
                            shape = SegmentedButtonDefaults.itemShape(i, roles.size)
                        ) { Text(texto) }
                    }
                }
                if (s.rol == Rol.PROVEEDOR) {
                    BannerMensaje("Las cuentas de proveedor deben ser aprobadas por un administrador antes de publicar.", error = false)
                }
                s.errorGeneral?.let { BannerMensaje(it) }
                Spacer(Modifier.height(8.dp))
                BotonAnimado("Registrarme", vm::registrar, habilitado = s.valido, cargando = s.cargando)
            }
        }
    }
}
