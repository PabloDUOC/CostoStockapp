package cl.costostock.app.viewmodel

import cl.costostock.app.Datos
import cl.costostock.app.MainDispatcherRule
import cl.costostock.app.SessionManager
import cl.costostock.app.data.CorreoDuplicadoException
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Rol
import cl.costostock.app.data.SinConexionException
import cl.costostock.app.data.remote.TokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val repo = mockk<Repositorio>()
    private val session = SessionManager(TokenStore())
    private val vm = AuthViewModel(repo, session)

    private fun llenarLogin(correo: String = "ana@x.cl", password: String = "clave123") {
        vm.loginCorreo(correo)
        vm.loginPassword(password)
    }

    private fun llenarRegistro(
        nombre: String = "Ana Pérez", correo: String = "ana@x.cl",
        password: String = "clave123", confirmacion: String = "clave123"
    ) {
        vm.regNombre(nombre)
        vm.regCorreo(correo)
        vm.regPassword(password)
        vm.regConfirmacion(confirmacion)
    }

    // ---------- Login ----------

    @Test fun loginCorrectoIniciaSesion() {
        coEvery { repo.iniciarSesion("ana@x.cl", "clave123") } returns Datos.usuario()
        llenarLogin()
        assertTrue(vm.login.value.valido)
        vm.iniciarSesion()
        assertEquals("Ana Pérez", session.usuario.value?.nombre)
        assertFalse(vm.login.value.cargando)
        assertEquals("", vm.login.value.correo.valor) // el formulario se limpia
    }

    @Test fun loginConCredencialesIncorrectas() {
        coEvery { repo.iniciarSesion(any(), any()) } returns null
        llenarLogin(password = "mala-clave")
        vm.iniciarSesion()
        assertEquals("Correo o contraseña incorrectos", vm.login.value.errorGeneral)
        assertNull(session.usuario.value)
        assertFalse(vm.login.value.cargando)
    }

    @Test fun loginSinConexionMuestraElMensajeDelRepositorio() {
        coEvery { repo.iniciarSesion(any(), any()) } throws SinConexionException()
        llenarLogin()
        vm.iniciarSesion()
        assertEquals(SinConexionException().message, vm.login.value.errorGeneral)
    }

    @Test fun loginInvalidoNoLlamaAlRepositorio() {
        vm.loginCorreo("no-es-correo")
        vm.loginPassword("")
        assertFalse(vm.login.value.valido)
        vm.iniciarSesion()
        coVerify(exactly = 0) { repo.iniciarSesion(any(), any()) }
    }

    @Test fun erroresDeLoginSoloSeVenSiElCampoFueTocado() {
        assertNull(vm.login.value.errCorreo)
        vm.loginCorreo("mal")
        assertNotNull(vm.login.value.errCorreo)
        vm.loginPassword("")
        assertNotNull(vm.login.value.errPassword)
    }

    // ---------- Registro ----------

    @Test fun registroCorrecto() {
        coEvery { repo.registrar("Ana Pérez", "ana@x.cl", "clave123", Rol.PROVEEDOR) } returns Datos.usuario(rol = Rol.PROVEEDOR)
        llenarRegistro()
        vm.regRol(Rol.PROVEEDOR)
        assertTrue(vm.registro.value.valido)
        vm.registrar()
        assertEquals(Rol.PROVEEDOR, session.usuario.value?.rol)
        assertEquals("", vm.registro.value.nombre.valor)
    }

    @Test fun registroConCorreoDuplicado() {
        coEvery { repo.registrar(any(), any(), any(), any()) } throws CorreoDuplicadoException()
        llenarRegistro()
        vm.registrar()
        assertTrue(vm.registro.value.errorCorreoDuplicado)
        assertEquals("Este correo ya está registrado", vm.registro.value.errCorreo)
        vm.regCorreo("otro@x.cl") // al editar el correo el error desaparece
        assertFalse(vm.registro.value.errorCorreoDuplicado)
    }

    @Test fun registroConErrorGeneral() {
        coEvery { repo.registrar(any(), any(), any(), any()) } throws RuntimeException("Servidor caído")
        llenarRegistro()
        vm.registrar()
        assertEquals("Servidor caído", vm.registro.value.errorGeneral)
        assertFalse(vm.registro.value.cargando)
    }

    @Test fun registroInvalidoNoLlamaAlRepositorio() {
        llenarRegistro(confirmacion = "distinta")
        assertFalse(vm.registro.value.valido)
        assertNotNull(vm.registro.value.errConfirmacion)
        vm.registrar()
        coVerify(exactly = 0) { repo.registrar(any(), any(), any(), any()) }
    }

    @Test fun erroresDeRegistroVisiblesTrasEditar() {
        vm.regNombre("ab")
        vm.regPassword("123")
        assertNotNull(vm.registro.value.errNombre)
        assertNotNull(vm.registro.value.errPassword)
    }

    @Test fun limpiarFormularios() {
        llenarLogin()
        llenarRegistro()
        vm.limpiarFormularios()
        assertEquals("", vm.login.value.correo.valor)
        assertEquals("", vm.registro.value.nombre.valor)
    }
}
