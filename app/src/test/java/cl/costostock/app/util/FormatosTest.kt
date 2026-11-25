package cl.costostock.app.util

import cl.costostock.app.viewmodel.Campo
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatosTest {
    private fun soloDigitos(s: String) = s.filter { it.isDigit() }

    @Test fun clp() {
        assertTrue(1500.clp().startsWith("$"))
        assertEquals("1500", soloDigitos(1500.clp()))
        assertEquals("2500000", soloDigitos(2_500_000L.clp()))
    }

    @Test fun co2() {
        assertTrue(1.5.kgCo2().endsWith("kg CO₂"))
        assertEquals("150", soloDigitos(1.5.kgCo2()))
    }

    @Test fun descuento() {
        assertEquals(0, descuentoPorcentaje(0, 100))
        assertEquals(58, descuentoPorcentaje(6000, 2500))
        assertEquals(0, descuentoPorcentaje(1000, 1000))
    }

    @Test fun fechaHoraTieneFormato() {
        assertTrue(Regex("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}").matches(fechaHora(System.currentTimeMillis())))
    }

    @Test fun tiempoRestante() {
        assertEquals("00:00:00", tiempoRestante(0))
        assertEquals("00:00:00", tiempoRestante(-5000))
        assertEquals("01:01:01", tiempoRestante(3_661_000))
        assertEquals("1d 01:00:00", tiempoRestante(25 * 3_600_000L))
    }

    @Test fun distanciaTexto() {
        assertEquals("500 m", distanciaTexto(0.5))
        assertTrue(distanciaTexto(2.0).endsWith("km"))
    }

    @Test fun distanciaKm_santiagoValparaiso() {
        val km = distanciaKm(-33.45, -70.66, -33.05, -71.62)
        assertTrue("distancia fuera de rango: $km", km in 95.0..105.0)
        assertEquals(0.0, distanciaKm(-33.45, -70.66, -33.45, -70.66), 1e-6)
    }

    @Test fun fechaHoraAMillis_conservaHora() {
        val local = java.time.Instant.ofEpochMilli(fechaHoraAMillis(LocalDate.of(2030, 1, 15), 18))
            .atZone(java.time.ZoneId.systemDefault())
        assertEquals(18, local.hour)
        assertEquals(15, local.dayOfMonth)
    }

    @Test fun dolares() {
        assertNull(clpADolares(9000, null))
        assertNull(clpADolares(9000, 0.0))
        assertEquals(10.0, clpADolares(9000, 900.0)!!, 1e-9)
        assertTrue(usd(49.32).startsWith("US$"))
        assertEquals("4932", soloDigitos(usd(49.32)))
        assertTrue(pesosConDecimales(912.5).startsWith("$"))
        assertEquals("91250", soloDigitos(pesosConDecimales(912.5)))
    }

    @Test fun campoMuestraErrorSoloSiFueTocado() {
        assertNull(Campo("", false).visible("Error"))
        assertEquals("Error", Campo("", true).visible("Error"))
        assertNotNull(Campo("x", true).visible("Otro"))
    }
}
