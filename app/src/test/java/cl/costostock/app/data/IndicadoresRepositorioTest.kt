package cl.costostock.app.data

import cl.costostock.app.data.remote.Indicador
import cl.costostock.app.data.remote.Indicadores
import cl.costostock.app.data.remote.IndicadoresApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IndicadoresRepositorioTest {
    private val api = mockk<IndicadoresApi>()
    private var ahora = 1_000_000L
    private val repo = IndicadoresRepositorio(api, reloj = { ahora }, vigenciaCacheMs = 60_000L)

    private fun indicadores(dolar: Double) =
        Indicadores("2026-11-23", null, Indicador("dolar", "Dólar", "Pesos", "2026-11-23", dolar), null)

    @Test fun usaLaCacheMientrasEsteVigente() = runTest {
        coEvery { api.indicadores() } returns indicadores(900.0)
        assertEquals(900.0, repo.obtener()!!.dolar!!.valor!!, 1e-9)
        ahora += 30_000
        repo.obtener()
        coVerify(exactly = 1) { api.indicadores() }
    }

    @Test fun vuelveAConsultarCuandoLaCacheVencio() = runTest {
        coEvery { api.indicadores() } returns indicadores(900.0) andThen indicadores(950.0)
        repo.obtener()
        ahora += 61_000
        assertEquals(950.0, repo.obtener()!!.dolar!!.valor!!, 1e-9)
        coVerify(exactly = 2) { api.indicadores() }
    }

    @Test fun siLaApiFallaDevuelveLoUltimoConocido() = runTest {
        coEvery { api.indicadores() } returns indicadores(900.0) andThenThrows IOException("sin red")
        repo.obtener()
        ahora += 61_000
        assertEquals(900.0, repo.obtener()!!.dolar!!.valor!!, 1e-9)
    }

    @Test fun siLaApiFallaYNoHayCacheDevuelveNull() = runTest {
        coEvery { api.indicadores() } throws IOException("sin red")
        assertNull(repo.obtener())
    }
}
