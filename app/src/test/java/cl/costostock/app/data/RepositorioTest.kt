package cl.costostock.app.data

import cl.costostock.app.Datos
import cl.costostock.app.data.remote.ApiService
import cl.costostock.app.data.remote.AuthResponse
import cl.costostock.app.data.remote.Co2Respuesta
import cl.costostock.app.data.remote.CompraCreada
import cl.costostock.app.data.remote.IdResponse
import cl.costostock.app.data.remote.OkResponse
import cl.costostock.app.data.remote.PublicarRequest
import cl.costostock.app.data.remote.TokenStore
import cl.costostock.app.fallo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Pruebas del Repositorio con la API (Retrofit) y el DAO de favoritos simulados con MockK. */
class RepositorioTest {
    private val api = mockk<ApiService>()
    private val dao = mockk<FavoritoDao>()
    private val tokens = TokenStore()
    private val repo = Repositorio(api, tokens, dao)

    private fun http(codigo: Int, cuerpo: String) =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

    // ---------- Cuentas ----------

    @Test fun registrar_normalizaDatosYGuardaToken() = runTest {
        val u = Datos.usuario()
        val peticion = slot<cl.costostock.app.data.remote.RegistroRequest>()
        coEvery { api.registro(capture(peticion)) } returns AuthResponse("tok-1", u)

        val r = repo.registrar("  Ana  ", " ANA@X.CL ", "clave123", Rol.COMPRADOR)

        assertEquals(u, r)
        assertEquals("tok-1", tokens.token)
        assertEquals("ana@x.cl", peticion.captured.correo)
        assertEquals("Ana", peticion.captured.nombre)
    }

    @Test fun registrar_correoDuplicado() = runTest {
        coEvery { api.registro(any()) } throws http(409, """{"mensaje":"Correo ya registrado","codigo":"CORREO_DUPLICADO"}""")
        fallo<CorreoDuplicadoException> { repo.registrar("Ana", "a@x.cl", "clave123", Rol.COMPRADOR) }
        assertNull(tokens.token)
    }

    @Test fun iniciarSesion_correcto() = runTest {
        val u = Datos.usuario()
        coEvery { api.login(any()) } returns AuthResponse("tok-2", u)
        assertEquals(u, repo.iniciarSesion("a@x.cl", "clave123"))
        assertEquals("tok-2", tokens.token)
    }

    @Test fun iniciarSesion_credencialesIncorrectasDevuelveNull() = runTest {
        coEvery { api.login(any()) } throws http(401, """{"mensaje":"Correo o contraseña incorrectos.","codigo":null}""")
        assertNull(repo.iniciarSesion("a@x.cl", "mala"))
    }

    @Test fun iniciarSesion_errorDelServidorSePropaga() = runTest {
        coEvery { api.login(any()) } throws http(500, """{"mensaje":"Error interno","codigo":null}""")
        val e = fallo<ApiException> { repo.iniciarSesion("a@x.cl", "clave123") }
        assertEquals(500, e.codigoHttp)
        assertEquals("Error interno", e.message)
    }

    @Test fun errorSinCuerpoJsonUsaMensajeGenerico() = runTest {
        coEvery { api.login(any()) } throws http(502, "")
        val e = fallo<ApiException> { repo.iniciarSesion("a@x.cl", "clave123") }
        assertEquals("Error del servidor (502).", e.message)
    }

    @Test fun sinInternetLanzaSinConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        fallo<SinConexionException> { repo.iniciarSesion("a@x.cl", "clave123") }
    }

    @Test fun actualizarPerfil() = runTest {
        val u = Datos.usuario()
        coEvery { api.actualizarPerfil(any()) } returns u
        assertEquals(u, repo.actualizarPerfil("  Nuevo Nombre ", "vieja", "nueva123"))
        coVerify { api.actualizarPerfil(match { it.nombre == "Nuevo Nombre" && it.passwordActual == "vieja" }) }
    }

    // ---------- Lecturas (Flow que consulta la API) ----------

    @Test fun lecturasDelCatalogo() = runTest {
        val o = Datos.oferta()
        coEvery { api.ofertas() } returns listOf(o)
        coEvery { api.oferta(1) } returns o
        assertEquals(listOf(o), repo.ofertasConStock().first())
        assertEquals(o, repo.oferta(1).first())
    }

    @Test fun oferta_noExisteDevuelveNull() = runTest {
        coEvery { api.oferta(9) } throws http(404, "{}")
        assertNull(repo.oferta(9).first())
    }

    @Test fun lectura_reintentaSiLaPrimeraLlamadaFalla() = runTest {
        val o = Datos.oferta()
        coEvery { api.ofertas() } throws IOException("sin red") andThen listOf(o)
        assertEquals(listOf(o), repo.ofertasConStock().first())
    }

    @Test fun lecturasDeProveedorAdminYCompras() = runTest {
        val o = Datos.oferta()
        val u = Datos.usuario()
        val detalle = CompraDetalle(Compra(1, 1, 1, 2, 12_000, 3.8, "CS-ABC12345", 0L), "Silla", "Av. 1")
        coEvery { api.misOfertas() } returns listOf(o)
        coEvery { api.misMetricas() } returns Metricas(2, 12_000, 3.8)
        coEvery { api.yo() } returns u
        coEvery { api.proveedoresPendientes() } returns listOf(u)
        coEvery { api.ofertasPendientes() } returns listOf(OfertaPendiente(o, "Pedro"))
        coEvery { api.compras() } returns listOf(detalle)
        coEvery { api.compra(1) } returns detalle
        coEvery { api.co2Total() } returns Co2Respuesta(3.8)

        assertEquals(listOf(o), repo.ofertasDe(3).first())
        assertEquals(2, repo.metricas(3).first().unidades)
        assertEquals(u, repo.usuario(1).first())
        assertEquals(listOf(u), repo.proveedoresPendientes().first())
        assertEquals("Pedro", repo.ofertasPendientes().first().first().proveedorNombre)
        assertEquals(listOf(detalle), repo.comprasDe(1).first())
        assertEquals(detalle, repo.compra(1).first())
        assertEquals(3.8, repo.co2Total(1).first(), 1e-9)
    }

    // ---------- Publicar, editar, eliminar, moderar ----------

    @Test fun ofertaUnica() = runTest {
        val o = Datos.oferta()
        coEvery { api.oferta(1) } returns o
        coEvery { api.oferta(2) } throws http(404, "{}")
        coEvery { api.oferta(3) } throws http(500, "{}")
        assertEquals(o, repo.ofertaUnica(1))
        assertNull(repo.ofertaUnica(2))
        fallo<ApiException> { repo.ofertaUnica(3) }
    }

    @Test fun publicar_enviaLosDatosDelFormulario() = runTest {
        val cuerpo = slot<PublicarRequest>()
        coEvery { api.publicar(capture(cuerpo)) } returns IdResponse(77)

        val id = repo.publicar(Datos.oferta(titulo = "Mesa", precioOferta = 4_000))

        assertEquals(77L, id)
        assertEquals("Mesa", cuerpo.captured.titulo)
        assertEquals(4_000, cuerpo.captured.precioOferta)
        assertNull(cuerpo.captured.fotoBase64) // sin foto
    }

    @Test fun publicar_conRutaDeFotoQueNoExisteNoEnviaFoto() = runTest {
        val cuerpo = slot<PublicarRequest>()
        coEvery { api.publicar(capture(cuerpo)) } returns IdResponse(1)
        repo.publicar(Datos.oferta().copy(fotoPath = "/uploads/ya-esta-en-el-servidor.jpg"))
        assertNull(cuerpo.captured.fotoBase64)
    }

    @Test fun actualizarYEliminarOferta() = runTest {
        coEvery { api.actualizarOferta(any(), any()) } returns Datos.oferta()
        coEvery { api.eliminarOferta(any()) } returns OkResponse(true)
        repo.actualizarOferta(5, Datos.oferta(titulo = "Editada"))
        repo.eliminarOferta(5)
        coVerify { api.actualizarOferta(5, match { it.titulo == "Editada" }) }
        coVerify { api.eliminarOferta(5) }
    }

    @Test fun moderacion() = runTest {
        coEvery { api.resolverProveedor(any(), any()) } returns OkResponse(true)
        coEvery { api.resolverOferta(any(), any()) } returns OkResponse(true)
        repo.resolverProveedor(4, true)
        repo.resolverOferta(8, false)
        coVerify { api.resolverProveedor(4, match { it.aprobar }) }
        coVerify { api.resolverOferta(8, match { !it.aprobar }) }
    }

    // ---------- Compra ----------

    @Test fun comprar_exito() = runTest {
        coEvery { api.comprar(any()) } returns CompraCreada(55)
        assertEquals(CompraResultado.Exito(55), repo.comprar(1, 7, 2))
        coVerify { api.comprar(match { it.ofertaId == 7L && it.cantidad == 2 }) }
    }

    @Test fun comprar_errorDelServidorSeConvierteEnMensaje() = runTest {
        coEvery { api.comprar(any()) } throws http(409, """{"mensaje":"Lo sentimos, el stock se agotó.","codigo":null}""")
        assertEquals(CompraResultado.Error("Lo sentimos, el stock se agotó."), repo.comprar(1, 7, 2))
    }

    @Test fun comprar_sinConexion() = runTest {
        coEvery { api.comprar(any()) } throws IOException("sin red")
        val r = repo.comprar(1, 7, 2)
        assertTrue(r is CompraResultado.Error)
    }

    // ---------- Favoritos (base local) ----------

    @Test fun alternarFavorito_agregaSiNoExiste() = runTest {
        val guardado = slot<Favorito>()
        coEvery { dao.contar(1, 10) } returns 0
        coEvery { dao.insertar(capture(guardado)) } just runs

        repo.alternarFavorito(1, Datos.oferta(id = 10, titulo = "Silla"))

        assertEquals(10L, guardado.captured.ofertaId)
        assertEquals(1L, guardado.captured.usuarioId)
        assertEquals("Silla", guardado.captured.titulo)
    }

    @Test fun alternarFavorito_quitaSiYaExiste() = runTest {
        coEvery { dao.contar(1, 10) } returns 1
        coEvery { dao.eliminar(1, 10) } just runs
        repo.alternarFavorito(1, Datos.oferta(id = 10))
        coVerify { dao.eliminar(1, 10) }
    }

    @Test fun quitarFavorito() = runTest {
        coEvery { dao.eliminar(1, 10) } just runs
        repo.quitarFavorito(1, 10)
        coVerify { dao.eliminar(1, 10) }
    }

    @Test fun favoritosIds() = runTest {
        every { dao.observarIds(1) } returns kotlinx.coroutines.flow.flowOf(listOf(3L, 4L, 3L))
        assertEquals(setOf(3L, 4L), repo.favoritosIds(1).first())
    }

    private fun favorito(id: Long) =
        Favorito(1, id, "Producto $id", "Oficina", 10_000, 6_000, true, null, 0L)

    @Test fun favoritos_vacio() = runTest {
        every { dao.observar(1) } returns kotlinx.coroutines.flow.flowOf(emptyList())
        assertEquals(emptyList<FavoritoItem>(), repo.favoritos(1).first())
    }

    @Test fun favoritos_primeroLoLocalYLuegoLoDelServidor() = runTest {
        val f = favorito(10)
        val viva = Datos.oferta(id = 10, stock = 3)
        every { dao.observar(1) } returns kotlinx.coroutines.flow.flowOf(listOf(f))
        coEvery { api.ofertasPorIds("10") } returns listOf(viva)

        val emisiones = repo.favoritos(1).take(2).toList()

        assertEquals(listOf(FavoritoItem(f, null, false)), emisiones[0])
        assertEquals(listOf(FavoritoItem(f, viva, true)), emisiones[1])
    }

    @Test fun favoritos_productoQueYaNoEstaPublicado() = runTest {
        val f = favorito(10)
        every { dao.observar(1) } returns kotlinx.coroutines.flow.flowOf(listOf(f))
        coEvery { api.ofertasPorIds("10") } returns emptyList()
        val ultimo = repo.favoritos(1).take(2).toList().last().first()
        assertNull(ultimo.vivo)
        assertTrue(ultimo.consultado)
    }

    @Test fun refrescarNoRompeLasLecturas() = runTest {
        coEvery { api.ofertas() } returns emptyList()
        repo.refrescar()
        assertEquals(emptyList<Oferta>(), repo.ofertasConStock().first())
    }
}
