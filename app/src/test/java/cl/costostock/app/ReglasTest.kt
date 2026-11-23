package cl.costostock.app

import cl.costostock.app.util.Co2
import cl.costostock.app.util.Validadores
import cl.costostock.app.util.descuentoPorcentaje
import cl.costostock.app.util.distanciaKm
import cl.costostock.app.util.fechaHoraAMillis
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasTest {
    @Test fun co2_rn05() = assertEquals(1.2 * 3 * 3.2, Co2.evitado(1.2, 3, 3.2), 1e-9)

    @Test fun precioOferta_rn02() {
        assertNotNull(Validadores.precioOferta("0", "1000"))
        assertNotNull(Validadores.precioOferta("1000", "1000"))
        assertNull(Validadores.precioOferta("999", "1000"))
    }

    @Test fun categoriasNoAlimenticias() {
        assertTrue(Co2.categorias.containsKey("Muebles"))
        assertEquals(1.0, Co2.factor("inexistente"), 1e-9)
    }

    @Test fun stock_minimo1() {
        assertNotNull(Validadores.stock("0"))
        assertNull(Validadores.stock("1"))
    }

    @Test fun cantidad_rn03() {
        assertNotNull(Validadores.cantidad(0, 5))
        assertNotNull(Validadores.cantidad(6, 5))
        assertNull(Validadores.cantidad(5, 5))
    }

    @Test fun correo() {
        assertNotNull(Validadores.correo("abc"))
        assertNull(Validadores.correo("a@b.cl"))
    }

    @Test fun vencimiento() {
        val hoy = YearMonth.of(2026, 10)
        assertNotNull(Validadores.vencimiento("09/26", hoy))
        assertNull(Validadores.vencimiento("10/26", hoy))
        assertNotNull(Validadores.vencimiento("13/30", hoy))
    }

    @Test fun descuento() = assertEquals(58, descuentoPorcentaje(6000, 2500))

    @Test fun haversine() = assertTrue(distanciaKm(-33.45, -70.66, -33.45, -70.66) < 0.001)

    @Test fun vigencia_fechaYHora() {
        val ahora = 1_000_000_000_000L
        val hora = 3_600_000L
        val dia = 24 * hora
        assertNotNull(Validadores.vigencia(null, ahora))              // falta elegir la fecha
        assertNotNull(Validadores.vigencia(ahora - 1, ahora))         // ya pasó
        assertNotNull(Validadores.vigencia(ahora, ahora))             // justo ahora no es futuro
        assertNull(Validadores.vigencia(ahora + hora, ahora))         // dentro de 1 hora: válida
        assertNull(Validadores.vigencia(ahora + 7 * dia, ahora))      // límite de 7 días
        assertNotNull(Validadores.vigencia(ahora + 7 * dia + 1, ahora))
    }

    @Test fun fechaYHora_aMillis() {
        val millis = fechaHoraAMillis(LocalDate.of(2030, 1, 15), 18)
        val local = java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        assertEquals(2030, local.year)
        assertEquals(15, local.dayOfMonth)
        assertEquals(18, local.hour)
        assertEquals(0, local.minute)
    }
}
