package cl.costostock.app.viewmodel

import androidx.lifecycle.viewModelScope
import cl.costostock.app.Datos
import cl.costostock.app.MainDispatcherRule
import cl.costostock.app.SessionManager
import cl.costostock.app.activar
import cl.costostock.app.data.Favorito
import cl.costostock.app.data.FavoritoItem
import cl.costostock.app.data.IndicadoresRepositorio
import cl.costostock.app.data.OfertaPendiente
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.remote.Indicador
import cl.costostock.app.data.remote.Indicadores
import cl.costostock.app.data.remote.TokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OtrosViewModelsTest {
    @get:Rule val main = MainDispatcherRule()

    private val repo = mockk<Repositorio>()
    private val session = SessionManager(TokenStore())

    // ---------- Administrador ----------

    @Test fun adminListaPendientesYLosResuelve() {
        val proveedor = Datos.usuario(id = 4)
        val pendiente = OfertaPendiente(Datos.oferta(id = 8), "Pedro")
        every { repo.proveedoresPendientes() } returns flowOf(listOf(proveedor))
        every { repo.ofertasPendientes() } returns flowOf(listOf(pendiente))
        coEvery { repo.resolverProveedor(any(), any()) } returns Unit
        coEvery { repo.resolverOferta(any(), any()) } returns Unit

        val vm = AdminViewModel(repo)
        vm.proveedores.activar(); vm.ofertas.activar()
        assertEquals(listOf(proveedor), vm.proveedores.value)
        assertEquals(listOf(pendiente), vm.ofertas.value)

        vm.resolverProveedor(4, true)
        vm.resolverOferta(8, false)
        coVerify { repo.resolverProveedor(4, true) }
        coVerify { repo.resolverOferta(8, false) }
        assertNull(vm.error.value)
    }

    @Test fun adminMuestraElErrorSiElServidorFalla() {
        every { repo.proveedoresPendientes() } returns flowOf(emptyList())
        every { repo.ofertasPendientes() } returns flowOf(emptyList())
        coEvery { repo.resolverProveedor(any(), any()) } throws RuntimeException("Sin conexión")
        coEvery { repo.resolverOferta(any(), any()) } throws RuntimeException("Error")

        val vm = AdminViewModel(repo)
        vm.resolverProveedor(1, true)
        assertEquals("Sin conexión", vm.error.value)
        vm.cerrarError()
        assertNull(vm.error.value)
        vm.resolverOferta(1, true)
        assertEquals("Error", vm.error.value)
    }

    // ---------- Favoritos ----------

    @Test fun favoritosDelCompradorYQuitar() {
        val f = Favorito(1, 10, "Silla", "Oficina", 10_000, 6_000, true, null, 0L)
        val item = FavoritoItem(f, null, false)
        session.iniciar(Datos.usuario(id = 1))
        every { repo.favoritos(1) } returns flowOf(listOf(item))
        coEvery { repo.quitarFavorito(1, 10) } returns Unit

        val vm = FavoritosViewModel(repo, session)
        vm.items.activar(); vm.ahora.activar()
        assertEquals(listOf(item), vm.items.value)
        vm.quitar(10)
        coVerify { repo.quitarFavorito(1, 10) }
    }

    @Test fun quitarFavoritoSinSesionNoHaceNada() {
        val vm = FavoritosViewModel(repo, session)
        vm.quitar(10)
        coVerify(exactly = 0) { repo.quitarFavorito(any(), any()) }
    }

    // ---------- Perfil ----------

    @Test fun perfilGuardaNombreYActualizaLaSesion() {
        session.iniciar(Datos.usuario(id = 1))
        val actualizado = Datos.usuario(id = 1).copy(nombre = "Nuevo Nombre")
        coEvery { repo.actualizarPerfil("Nuevo Nombre", null, null) } returns actualizado
        val vm = PerfilViewModel(repo, session)

        vm.guardar("Nuevo Nombre", "", "")

        assertEquals("Nuevo Nombre", session.usuario.value?.nombre)
        assertEquals("Nuevo Nombre", vm.usuario.value?.nombre)
        assertTrue(vm.ui.value.guardado)
        assertEquals("Perfil actualizado", vm.ui.value.mensaje)
        vm.guardadoVisto()
        assertFalse(vm.ui.value.guardado)
        vm.cerrarMensaje()
        assertNull(vm.ui.value.mensaje)
    }

    @Test fun perfilCambiaLaContrasena() {
        coEvery { repo.actualizarPerfil("Ana Pérez", "vieja123", "nueva123") } returns Datos.usuario()
        val vm = PerfilViewModel(repo, session)
        vm.guardar("Ana Pérez", "vieja123", "nueva123")
        assertTrue(vm.ui.value.guardado)
    }

    @Test fun perfilValidaAntesDeEnviar() {
        val vm = PerfilViewModel(repo, session)
        vm.guardar("ab", "", "")
        assertEquals("Mínimo 3 caracteres", vm.ui.value.mensaje)
        vm.guardar("Ana Pérez", "", "123")
        assertEquals("Mínimo 6 caracteres", vm.ui.value.mensaje)
        vm.guardar("Ana Pérez", "", "nueva123")
        assertEquals("Escribe tu contraseña actual para cambiarla", vm.ui.value.mensaje)
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any(), any()) }
    }

    @Test fun perfilMuestraElErrorDelServidor() {
        coEvery { repo.actualizarPerfil(any(), any(), any()) } throws RuntimeException("La contraseña actual no es correcta.")
        val vm = PerfilViewModel(repo, session)
        vm.guardar("Ana Pérez", "mala", "nueva123")
        assertEquals("La contraseña actual no es correcta.", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.guardando)
        assertFalse(vm.ui.value.guardado)
    }

    // ---------- Indicadores (API externa) ----------

    @Test fun indicadoresSeCarganAlIniciar() {
        val datos = Indicadores("2026-11-23", null, Indicador("dolar", "Dólar", "Pesos", "2026-11-23", 912.5), null)
        val api = mockk<IndicadoresRepositorio>()
        coEvery { api.obtener() } returns datos
        val vm = IndicadoresViewModel(api)
        assertEquals(912.5, vm.indicadores.value!!.dolar!!.valor!!, 1e-9)
        vm.viewModelScope.cancel()
    }

    @Test fun siLaApiExternaFallaNoHayIndicadores() {
        val api = mockk<IndicadoresRepositorio>()
        coEvery { api.obtener() } returns null
        val vm = IndicadoresViewModel(api)
        assertNull(vm.indicadores.value)
        vm.viewModelScope.cancel()
    }

    // ---------- Utilidades de ViewModel ----------

    @Test fun relojEmiteLaHoraActual() = runBlocking {
        val antes = System.currentTimeMillis()
        val hora = relojCadaSegundo().first()
        assertTrue(hora >= antes)
    }
}
