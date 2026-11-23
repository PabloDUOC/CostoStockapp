package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Usuario
import cl.costostock.app.util.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUi(
    val guardando: Boolean = false,
    val mensaje: String? = null,
    /** true cuando el último guardado fue exitoso (cierra el diálogo de edición). */
    val guardado: Boolean = false
)

/** Perfil del usuario: ver y editar sus datos (UPDATE de la cuenta en el servidor). */
class PerfilViewModel(
    private val repo: Repositorio,
    private val session: SessionManager
) : ViewModel() {
    val usuario: StateFlow<Usuario?> = session.usuario

    private val _ui = MutableStateFlow(PerfilUi())
    val ui: StateFlow<PerfilUi> = _ui.asStateFlow()

    fun cerrarMensaje() = _ui.update { it.copy(mensaje = null) }
    fun guardadoVisto() = _ui.update { it.copy(guardado = false) }

    /** Cambia el nombre y, si se escribe una contraseña nueva, también la contraseña. */
    fun guardar(nombre: String, passwordActual: String, passwordNueva: String) {
        Validadores.nombre(nombre)?.let { error -> _ui.update { it.copy(mensaje = error) }; return }
        if (passwordNueva.isNotEmpty()) {
            Validadores.password(passwordNueva)?.let { error -> _ui.update { it.copy(mensaje = error) }; return }
            if (passwordActual.isEmpty()) {
                _ui.update { it.copy(mensaje = "Escribe tu contraseña actual para cambiarla") }
                return
            }
        }
        if (_ui.value.guardando) return
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true) }
            try {
                val actualizado = repo.actualizarPerfil(
                    nombre,
                    passwordActual.ifEmpty { null },
                    passwordNueva.ifEmpty { null }
                )
                session.iniciar(actualizado)
                _ui.value = PerfilUi(mensaje = "Perfil actualizado", guardado = true)
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, mensaje = e.message ?: "No se pudo actualizar el perfil") }
            }
        }
    }
}
