package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.costostock.app.Datos
import cl.costostock.app.MainDispatcherRule
import cl.costostock.app.SessionManager
import cl.costostock.app.activar
import cl.costostock.app.data.Compra
import cl.costostock.app.data.CompraDetalle
import cl.costostock.app.data.CompraResultado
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetalleYComprasViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val repo = mockk<Repositorio>()
    private val session = SessionManager(TokenStore())
    private val oferta = Datos.oferta(id = 7, stock = 5, precioOferta = 6_000)

    // ---------- Detalle ----------

    @Test fun detalleMuestraLaOfertaYSuFavorito() {
        every { repo.oferta(7) } returns flowOf(oferta)
        every { repo.favoritosIds(1) } returns flowOf(setOf(7L))
        coEvery { repo.alternarFavorito(1, oferta) } just runs
        session.iniciar(Datos.usuario(id = 1))

        val vm = DetalleViewModel(repo, session, SavedStateHandle(mapOf("id" to 7L)))
        vm.oferta.activar()
        vm.esFavorito.activar()
        vm.ahora.activar()

        assertEquals(oferta, vm.oferta.value)
        assertTrue(vm.esFavorito.value)
        vm.alternarFavorito()
        coVerify { repo.alternarFavorito(1, oferta) }
    }

    @Test fun detalleParaVisitanteNoEsFavoritoNiAlterna() {
        every { repo.oferta(7) } returns flowOf(oferta)
        val vm = DetalleViewModel(repo, session, SavedStateHandle(mapOf("id" to 7L)))
        vm.oferta.activar()
        vm.esFavorito.activar()
        assertFalse(vm.esFavorito.value)
        vm.alternarFavorito()
        coVerify(exactly = 0) { repo.alternarFavorito(any(), any()) }
    }

    // ---------- Compra ----------

    private fun compraVm(): CompraViewModel {
        every { repo.oferta(7) } returns flowOf(oferta)
        return CompraViewModel(repo, session, SavedStateHandle(mapOf("id" to 7L)))
    }

    private fun llenarPagoValido(vm: CompraViewModel) {
        vm.tarjeta("4111 1111 1111 1111")
        vm.vencimiento("1299")
        vm.cvv("123")
        vm.aceptarRetiro(true)
    }

    @Test fun cantidadSeMantieneEntre1YElStock() {
        val vm = compraVm()
        vm.ui.activar()
        vm.cambiarCantidad(+1)
        assertEquals(2, vm.ui.value.form.cantidad)
        vm.cambiarCantidad(+10)
        assertEquals(5, vm.ui.value.form.cantidad)
        vm.cambiarCantidad(-10)
        assertEquals(1, vm.ui.value.form.cantidad)
    }

    @Test fun calculaTotalYCo2() {
        val vm = compraVm()
        vm.ui.activar()
        vm.cambiarCantidad(+2) // 3 unidades
        assertEquals(18_000L, vm.ui.value.total)
        assertEquals(2.0 * 3 * 1.9, vm.ui.value.co2, 1e-9)
    }

    @Test fun formateaLosCamposDeTarjeta() {
        val vm = compraVm()
        vm.ui.activar()
        vm.tarjeta("4111-1111 1111 1111 9999")
        assertEquals("4111111111111111", vm.ui.value.form.tarjeta.valor)
        vm.vencimiento("12")
        assertEquals("12", vm.ui.value.form.vencimiento.valor)
        vm.vencimiento("1299")
        assertEquals("12/99", vm.ui.value.form.vencimiento.valor)
        vm.cvv("12a3456")
        assertEquals("1234", vm.ui.value.form.cvv.valor)
    }

    @Test fun elFormularioNoEsValidoHastaCompletarloYAceptarElRetiro() {
        val vm = compraVm()
        vm.ui.activar()
        assertFalse(vm.ui.value.valido)
        vm.tarjeta("123")
        assertTrue(vm.ui.value.errTarjeta != null)
        vm.vencimiento("0120")
        assertTrue(vm.ui.value.errVenc != null)
        vm.cvv("1")
        assertTrue(vm.ui.value.errCvv != null)
        llenarPagoValido(vm)
        assertTrue(vm.ui.value.valido)
        assertNull(vm.ui.value.errCantidad)
        vm.aceptarRetiro(false)
        assertFalse(vm.ui.value.valido)
    }

    @Test fun pagoExitosoDejaElIdDeLaCompra() {
        coEvery { repo.comprar(1, 7, 2) } returns CompraResultado.Exito(55)
        session.iniciar(Datos.usuario(id = 1))
        val vm = compraVm()
        vm.ui.activar()
        vm.cambiarCantidad(+1)
        llenarPagoValido(vm)

        vm.pagar()
        assertTrue(vm.ui.value.form.procesando) // el pago simulado tarda 900 ms
        main.dispatcher.scheduler.advanceUntilIdle()

        assertFalse(vm.ui.value.form.procesando)
        assertEquals(55L, vm.ui.value.form.compraId)
    }

    @Test fun pagoRechazadoMuestraElMensaje() {
        coEvery { repo.comprar(any(), any(), any()) } returns CompraResultado.Error("Lo sentimos, el stock se agotó.")
        session.iniciar(Datos.usuario(id = 1))
        val vm = compraVm()
        vm.ui.activar()
        llenarPagoValido(vm)
        vm.pagar()
        main.dispatcher.scheduler.advanceUntilIdle()
        assertEquals("Lo sentimos, el stock se agotó.", vm.ui.value.form.error)
        assertNull(vm.ui.value.form.compraId)
    }

    @Test fun noPagaSiElFormularioEsInvalidoOSinSesion() {
        val vm = compraVm()
        vm.ui.activar()
        llenarPagoValido(vm)
        vm.pagar() // sin sesión
        vm.tarjeta("1") // formulario inválido
        session.iniciar(Datos.usuario(id = 1))
        vm.pagar()
        coVerify(exactly = 0) { repo.comprar(any(), any(), any()) }
    }

    // ---------- Historial y voucher ----------

    @Test fun historialYVoucher() {
        val detalle = CompraDetalle(Compra(9, 1, 7, 2, 12_000, 3.8, "CS-ABCD2345", 0L), "Silla", "Av. 1")
        session.iniciar(Datos.usuario(id = 1))
        every { repo.comprasDe(1) } returns flowOf(listOf(detalle))
        every { repo.co2Total(1) } returns flowOf(3.8)
        every { repo.compra(9) } returns flowOf(detalle)

        val historial = HistorialViewModel(repo, session)
        historial.compras.activar()
        historial.co2Total.activar()
        assertEquals(listOf(detalle), historial.compras.value)
        assertEquals(3.8, historial.co2Total.value, 1e-9)

        val voucher = VoucherViewModel(repo, SavedStateHandle(mapOf("id" to 9L)))
        voucher.compra.activar()
        assertEquals("CS-ABCD2345", voucher.compra.value?.compra?.codigoVoucher)
    }
}
