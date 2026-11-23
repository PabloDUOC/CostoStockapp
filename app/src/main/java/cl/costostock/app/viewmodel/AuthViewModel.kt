package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.CorreoDuplicadoException
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Rol
import cl.costostock.app.util.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUi(
    val correo: Campo = Campo(),
    val password: Campo = Campo(),
    val cargando: Boolean = false,
    val errorGeneral: String? = null
) {
    val errCorreo get() = correo.visible(Validadores.correo(correo.valor))
    val errPassword get() = password.visible(Validadores.obligatorio(password.valor, "tu contraseña"))
    val valido get() = Validadores.correo(correo.valor) == null &&
        Validadores.obligatorio(password.valor, "") == null
}

data class RegistroUi(
    val nombre: Campo = Campo(),
    val correo: Campo = Campo(),
    val password: Campo = Campo(),
    val confirmacion: Campo = Campo(),
    val rol: Rol = Rol.COMPRADOR,
    val cargando: Boolean = false,
    val errorCorreoDuplicado: Boolean = false,
    val errorGeneral: String? = null
) {
    val errNombre get() = nombre.visible(Validadores.nombre(nombre.valor))
    val errCorreo get() = if (errorCorreoDuplicado) "Este correo ya está registrado"
        else correo.visible(Validadores.correo(correo.valor))
    val errPassword get() = password.visible(Validadores.password(password.valor))
    val errConfirmacion get() = confirmacion.visible(Validadores.confirmacion(password.valor, confirmacion.valor))
    val valido get() = Validadores.nombre(nombre.valor) == null &&
        Validadores.correo(correo.valor) == null &&
        Validadores.password(password.valor) == null &&
        Validadores.confirmacion(password.valor, confirmacion.valor) == null
}

class AuthViewModel(
    private val repo: Repositorio,
    private val session: SessionManager
) : ViewModel() {

    private val _login = MutableStateFlow(LoginUi())
    val login: StateFlow<LoginUi> = _login.asStateFlow()

    private val _registro = MutableStateFlow(RegistroUi())
    val registro: StateFlow<RegistroUi> = _registro.asStateFlow()

    // ---- Login ----
    fun loginCorreo(v: String) = _login.update { it.copy(correo = Campo(v, true), errorGeneral = null) }
    fun loginPassword(v: String) = _login.update { it.copy(password = Campo(v, true), errorGeneral = null) }

    fun iniciarSesion() {
        val s = _login.value
        if (!s.valido || s.cargando) return
        viewModelScope.launch {
            _login.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                val usuario = repo.iniciarSesion(s.correo.valor, s.password.valor)
                if (usuario != null) {
                    session.iniciar(usuario)
                    _login.value = LoginUi()
                } else {
                    _login.update { it.copy(cargando = false, errorGeneral = "Correo o contraseña incorrectos") }
                }
            } catch (e: Exception) {
                // Sin internet, servidor apagado o error del servidor: se explica con el mensaje del repositorio.
                _login.update { it.copy(cargando = false, errorGeneral = e.message ?: "No se pudo iniciar sesión") }
            }
        }
    }

    // ---- Registro ----
    fun regNombre(v: String) = _registro.update { it.copy(nombre = Campo(v, true)) }
    fun regCorreo(v: String) = _registro.update { it.copy(correo = Campo(v, true), errorCorreoDuplicado = false) }
    fun regPassword(v: String) = _registro.update { it.copy(password = Campo(v, true)) }
    fun regConfirmacion(v: String) = _registro.update { it.copy(confirmacion = Campo(v, true)) }
    fun regRol(r: Rol) = _registro.update { it.copy(rol = r) }

    fun registrar() {
        val s = _registro.value
        if (!s.valido || s.cargando) return
        viewModelScope.launch {
            _registro.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                val u = repo.registrar(s.nombre.valor, s.correo.valor, s.password.valor, s.rol)
                session.iniciar(u)
                _registro.value = RegistroUi()
            } catch (e: CorreoDuplicadoException) {
                _registro.update { it.copy(cargando = false, errorCorreoDuplicado = true) }
            } catch (e: Exception) {
                _registro.update { it.copy(cargando = false, errorGeneral = e.message ?: "No se pudo crear la cuenta") }
            }
        }
    }

    fun limpiarFormularios() {
        _login.value = LoginUi()
        _registro.value = RegistroUi()
    }
}
