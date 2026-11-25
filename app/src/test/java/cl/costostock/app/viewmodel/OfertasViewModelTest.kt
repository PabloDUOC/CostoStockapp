package cl.costostock.app.viewmodel

import cl.costostock.app.Datos
import cl.costostock.app.MainDispatcherRule
import cl.costostock.app.SessionManager
import cl.costostock.app.activar
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.remote.TokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OfertasViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val ahora = System.currentTimeMillis()
    private val hora = 3_600_000L

    private val silla = Datos.oferta(id = 1, titulo = "Silla ergonómica", categoria = "Oficina", vigenciaMillis = ahora + 2 * hora)
    private val mesa = Datos.oferta(id = 2, titulo = "Mesa de comedor", categoria = "Muebles", vigenciaMillis = ahora + hora, latitud = -33.50, longitud = -70.70)
    private val arroz = Datos.oferta(id = 3, titulo = "Arroz", categoria = "Abarrotes", vigenciaMillis = null, enOferta = false, latitud = null, longitud = null)
    private val agotada = Datos.oferta(id = 4, titulo = "Agotada", stock = 0)
    private val vencida = Datos.oferta(id = 5, titulo = "Vencida", vigenciaMillis = ahora - 1_000)

    private val repo = mockk<Repositorio>()
    private val session = SessionManager(TokenStore())

    private fun crear(): OfertasViewModel {
        every { repo.ofertasConStock() } returns flowOf(listOf(silla, mesa, arroz, agotada, vencida))
        return OfertasViewModel(repo, session)
    }

    private fun ids(vm: OfertasViewModel) = vm.ui.value.items.map { it.oferta.id }

    @Test fun ocultaAgotadasYVencidasYOrdenaPorVigencia() {
        val vm = crear()
        vm.ui.activar()
        // la que vence antes primero; el producto sin vencimiento al final
        assertEquals(listOf(2L, 1L, 3L), ids(vm))
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun buscaPorNombreSinImportarMayusculas() {
        val vm = crear()
        vm.ui.activar()
        vm.buscar("  SILLA ")
        assertEquals(listOf(1L), ids(vm))
    }

    @Test fun filtraPorCategoria() {
        val vm = crear()
        vm.ui.activar()
        vm.categoria("Muebles")
        assertEquals(listOf(2L), ids(vm))
        vm.categoria(null)
        assertEquals(3, ids(vm).size)
    }

    @Test fun soloOfertasExcluyeProductosAPrecioNormal() {
        val vm = crear()
        vm.ui.activar()
        vm.soloOfertas(true)
        assertEquals(listOf(2L, 1L), ids(vm))
    }

    @Test fun ordenaPorCercaniaYCalculaDistancias() {
        val vm = crear()
        vm.ui.activar()
        vm.ubicacionObtenida(-33.45, -70.66) // exactamente donde está la silla
        val items = vm.ui.value.items
        assertEquals(listOf(1L, 2L, 3L), items.map { it.oferta.id })
        assertTrue(items[0].distanciaKm!! < 0.01)
        assertTrue(items[1].distanciaKm!! > 1.0)
        assertNull(items[2].distanciaKm) // el arroz no tiene coordenadas
        assertTrue(vm.ui.value.filtros.ordenarPorCercania)
    }

    @Test fun ubicacionNoDisponibleDesactivaElOrdenYMuestraMensaje() {
        val vm = crear()
        vm.ui.activar()
        vm.ubicacionObtenida(-33.45, -70.66)
        vm.ubicacionNoDisponible("Activa el GPS")
        assertFalse(vm.ui.value.filtros.ordenarPorCercania)
        assertEquals("Activa el GPS", vm.ui.value.filtros.mensaje)
        vm.cerrarMensaje()
        assertNull(vm.ui.value.filtros.mensaje)
        vm.ubicacionObtenida(-33.45, -70.66)
        vm.desactivarCercania()
        assertFalse(vm.ui.value.filtros.ordenarPorCercania)
    }

    // ---------- Favoritos ----------

    @Test fun visitanteNoTieneFavoritos() {
        val vm = crear()
        vm.favoritos.activar()
        assertTrue(vm.favoritos.value.isEmpty())
        vm.alternarFavorito(silla) // sin sesión: no hace nada
        coVerify(exactly = 0) { repo.alternarFavorito(any(), any()) }
    }

    @Test fun compradorVeSusFavoritosYPuedeAlternarlos() {
        every { repo.favoritosIds(1) } returns flowOf(setOf(1L))
        coEvery { repo.alternarFavorito(1, silla) } just runs
        session.iniciar(Datos.usuario(id = 1))
        val vm = crear()
        vm.favoritos.activar()
        assertEquals(setOf(1L), vm.favoritos.value)
        vm.alternarFavorito(silla)
        coVerify { repo.alternarFavorito(1, silla) }
        assertNotNull(vm.ui.value)
    }
}
