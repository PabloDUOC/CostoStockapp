package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.costostock.app.Datos
import cl.costostock.app.MainDispatcherRule
import cl.costostock.app.SessionManager
import cl.costostock.app.activar
import cl.costostock.app.data.Estado
import cl.costostock.app.data.Metricas
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Rol
import cl.costostock.app.data.remote.TokenStore
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProveedorViewModelsTest {
    @get:Rule val main = MainDispatcherRule()

    private val repo = mockk<Repositorio>()
    private val session = SessionManager(TokenStore()).also { it.iniciar(Datos.usuario(id = 1, rol = Rol.PROVEEDOR)) }

    // ---------- Mis ofertas ----------

    @Test fun misOfertasMuestraOfertasMetricasYEstado() {
        val o = Datos.oferta()
        every { repo.ofertasDe(1) } returns flowOf(listOf(o))
        every { repo.metricas(1) } returns flowOf(Metricas(3, 18_000, 11.4))
        every { repo.usuario(1) } returns flowOf(Datos.usuario(id = 1, rol = Rol.PROVEEDOR, estado = Estado.PENDIENTE))

        val vm = MisOfertasViewModel(repo, session)
        vm.ofertas.activar(); vm.metricas.activar(); vm.estadoProveedor.activar(); vm.ahora.activar()

        assertEquals(listOf(o), vm.ofertas.value)
        assertEquals(3, vm.metricas.value.unidades)
        assertEquals(Estado.PENDIENTE, vm.estadoProveedor.value)
    }

    @Test fun eliminarOfertaAvisaElResultado() {
        val vm = MisOfertasViewModel(repo, session)
        coEvery { repo.eliminarOferta(5) } returns Unit
        vm.eliminar(5)
        assertEquals("Producto eliminado", vm.mensaje.value)
        vm.cerrarMensaje()
        assertNull(vm.mensaje.value)

        coEvery { repo.eliminarOferta(6) } throws RuntimeException("No se pudo")
        vm.eliminar(6)
        assertEquals("No se pudo", vm.mensaje.value)
    }

    // ---------- Publicar ----------

    private fun crear(saved: SavedStateHandle = SavedStateHandle()) = PublicarViewModel(repo, session, saved)

    private fun aprobar() {
        every { repo.usuario(1) } returns flowOf(Datos.usuario(id = 1, rol = Rol.PROVEEDOR, estado = Estado.APROBADO))
    }

    private fun llenarFormulario(vm: PublicarViewModel, enOferta: Boolean = true) {
        vm.enOferta(enOferta)
        vm.titulo("Silla nueva")
        vm.descripcion("Silla de oficina en muy buen estado")
        vm.categoria("Oficina")
        vm.precioOriginal("10000")
        if (enOferta) vm.precioOferta("6000")
        vm.stock("4")
        vm.peso("2,5")
        vm.fechaVigencia(LocalDate.now().plusDays(2))
        vm.horaVigencia(12)
        vm.direccion("Av. Siempre Viva 123")
    }

    @Test fun camposFiltranLoQueSeEscribe() {
        val vm = crear()
        vm.precioOriginal("12a3")
        vm.precioOferta("4x5")
        vm.stock("1o2")
        vm.peso("1,5kg")
        vm.horaVigencia(40)
        val s = vm.ui.value
        assertEquals("123", s.precioOriginal.valor)
        assertEquals("45", s.precioOferta.valor)
        assertEquals("12", s.stock.valor)
        assertEquals("1,5", s.peso.valor)
        assertEquals(23, s.horaVigencia)
        assertTrue(s.vigenciaTocada)
        assertFalse(vm.esEdicion)
    }

    @Test fun formularioCompletoEsValidoYMuestraErroresSoloTrasEditar() {
        val vm = crear()
        assertFalse(vm.ui.value.valido)
        assertNull(vm.ui.value.errTitulo)
        assertNull(vm.ui.value.errVigencia)
        vm.titulo("a"); vm.descripcion("corta"); vm.precioOriginal("0"); vm.precioOferta("5")
        vm.stock("0"); vm.peso("0"); vm.direccion("x")
        val s = vm.ui.value
        assertNotNull(s.errTitulo); assertNotNull(s.errDescripcion); assertNotNull(s.errPrecioOriginal)
        assertNotNull(s.errPrecioNormal); assertNotNull(s.errStock); assertNotNull(s.errPeso); assertNotNull(s.errDireccion)
        assertNotNull(s.errPrecioOferta)

        llenarFormulario(vm)
        assertTrue(vm.ui.value.valido)
        assertNull(vm.ui.value.errVigencia)
        vm.fechaVigencia(LocalDate.now().minusDays(1)) // fecha pasada
        assertNotNull(vm.ui.value.errVigencia)
        assertFalse(vm.ui.value.valido)
    }

    @Test fun productoSinOfertaNoPideVigenciaNiPrecioDeOferta() {
        val vm = crear()
        llenarFormulario(vm, enOferta = false)
        vm.fechaVigencia(LocalDate.now().minusDays(5))
        assertTrue(vm.ui.value.valido)
    }

    @Test fun soloUnProveedorAprobadoPuedePublicar() {
        every { repo.usuario(1) } returns flowOf(Datos.usuario(id = 1, rol = Rol.PROVEEDOR, estado = Estado.PENDIENTE))
        val vm = crear()
        vm.aprobado.activar()
        llenarFormulario(vm)
        vm.publicar()
        coVerify(exactly = 0) { repo.publicar(any()) }
    }

    @Test fun publicarEnviaLaOfertaYMarcaComoPublicada() {
        aprobar()
        val enviada = slot<Oferta>()
        coEvery { repo.publicar(capture(enviada)) } returns 9L
        val vm = crear()
        vm.aprobado.activar()
        llenarFormulario(vm)

        vm.publicar()

        assertTrue(vm.ui.value.publicada)
        assertEquals(10_000, enviada.captured.precioOriginal)
        assertEquals(6_000, enviada.captured.precioOferta)
        assertEquals(2.5, enviada.captured.pesoKg, 1e-9)
        assertEquals(1.9, enviada.captured.factorCo2, 1e-9)
        assertNotNull(enviada.captured.vigenciaMillis)
        assertEquals(1L, enviada.captured.proveedorId)
        vm.publicadaVista()
        assertFalse(vm.ui.value.publicada)
    }

    @Test fun productoFueraDeOfertaSeEnviaSinVigencia() {
        aprobar()
        val enviada = slot<Oferta>()
        coEvery { repo.publicar(capture(enviada)) } returns 9L
        val vm = crear()
        vm.aprobado.activar()
        llenarFormulario(vm, enOferta = false)
        vm.publicar()
        assertNull(enviada.captured.vigenciaMillis)
        assertEquals(10_000, enviada.captured.precioOferta)
        assertFalse(enviada.captured.enOferta)
    }

    @Test fun siFallaPublicarSeMuestraElError() {
        aprobar()
        coEvery { repo.publicar(any()) } throws RuntimeException("Servidor caído")
        val vm = crear()
        vm.aprobado.activar()
        llenarFormulario(vm)
        vm.publicar()
        assertEquals("Servidor caído", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.publicando)
        vm.cerrarMensaje()
        assertNull(vm.ui.value.mensaje)
    }

    @Test fun ubicacionYAvisos() {
        val vm = crear()
        vm.ubicacionObtenida(-33.45, -70.66)
        assertEquals(-33.45, vm.ui.value.latitud!!, 1e-9)
        assertTrue(vm.ui.value.direccion.valor.startsWith("Ubicación actual"))
        assertEquals("Ubicación de retiro guardada", vm.ui.value.mensaje)

        vm.direccion("Mi dirección escrita")
        vm.ubicacionObtenida(-33.0, -70.0)
        assertEquals("Mi dirección escrita", vm.ui.value.direccion.valor) // no pisa la dirección escrita

        vm.ubicacionNoDisponible("Sin permiso")
        assertEquals("Sin permiso", vm.ui.value.mensaje)
        vm.avisar("Hola")
        assertEquals("Hola", vm.ui.value.mensaje)
    }

    @Test fun fotoConfirmadaReemplazaALaAnteriorYCanceladaSeBorra() {
        val vm = crear()
        val primera = File.createTempFile("foto1", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val segunda = File.createTempFile("foto2", ".jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val cancelada = File.createTempFile("foto3", ".jpg")

        vm.prepararFoto(primera)
        vm.resultadoFoto(true)
        assertEquals(primera.absolutePath, vm.ui.value.fotoPath)

        vm.prepararFoto(segunda)
        vm.resultadoFoto(true)
        assertEquals(segunda.absolutePath, vm.ui.value.fotoPath)
        assertFalse(primera.exists()) // la foto anterior se elimina

        vm.prepararFoto(cancelada)
        vm.resultadoFoto(false)
        assertFalse(cancelada.exists())
        assertEquals(segunda.absolutePath, vm.ui.value.fotoPath)
        segunda.delete()
    }

    // ---------- Editar ----------

    @Test fun editarCargaLosDatosDeLaOferta() {
        val o = Datos.oferta(id = 4, titulo = "Mesa", vigenciaMillis = System.currentTimeMillis() + 2 * 86_400_000L)
        coEvery { repo.ofertaUnica(4) } returns o
        val vm = crear(SavedStateHandle(mapOf("id" to 4L)))

        assertTrue(vm.esEdicion)
        val s = vm.ui.value
        assertFalse(s.cargando)
        assertEquals("Mesa", s.titulo.valor)
        assertEquals("10000", s.precioOriginal.valor)
        assertEquals("6000", s.precioOferta.valor)
        assertNotNull(s.fechaVigencia)
        assertTrue(s.valido)
    }

    @Test fun editarProductoSinOfertaDejaVacioElPrecioDeOferta() {
        coEvery { repo.ofertaUnica(4) } returns Datos.oferta(id = 4, enOferta = false, vigenciaMillis = null, precioOferta = 10_000)
        val vm = crear(SavedStateHandle(mapOf("id" to 4L)))
        assertEquals("", vm.ui.value.precioOferta.valor)
        assertNull(vm.ui.value.fechaVigencia)
        assertFalse(vm.ui.value.enOferta)
    }

    @Test fun guardarCambiosActualizaLaOferta() {
        aprobar()
        coEvery { repo.ofertaUnica(4) } returns Datos.oferta(id = 4, vigenciaMillis = System.currentTimeMillis() + 2 * 86_400_000L)
        coEvery { repo.actualizarOferta(any(), any()) } returns Unit
        val vm = crear(SavedStateHandle(mapOf("id" to 4L)))
        vm.aprobado.activar()
        vm.titulo("Título editado")
        vm.publicar()
        coVerify { repo.actualizarOferta(4, match { it.titulo == "Título editado" }) }
        coVerify(exactly = 0) { repo.publicar(any()) }
        assertTrue(vm.ui.value.publicada)
    }

    @Test fun editarUnProductoQueYaNoExiste() {
        coEvery { repo.ofertaUnica(4) } returns null
        val vm = crear(SavedStateHandle(mapOf("id" to 4L)))
        assertEquals("El producto ya no existe", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.cargando)
    }

    @Test fun editarConErrorDeRed() {
        coEvery { repo.ofertaUnica(4) } throws RuntimeException("Sin conexión")
        val vm = crear(SavedStateHandle(mapOf("id" to 4L)))
        assertEquals("Sin conexión", vm.ui.value.mensaje)
        assertFalse(vm.ui.value.cargando)
    }
}
