package cl.costostock.app.util

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {
    @Test fun obligatorio() {
        assertEquals("Ingresa tu nombre", Validadores.obligatorio("  ", "tu nombre"))
        assertNull(Validadores.obligatorio("x", "tu nombre"))
    }

    @Test fun nombre() {
        assertNotNull(Validadores.nombre(""))
        assertNotNull(Validadores.nombre("ab"))
        assertNull(Validadores.nombre("Ana"))
    }

    @Test fun correo() {
        assertNotNull(Validadores.correo(""))
        assertNotNull(Validadores.correo("sin-arroba"))
        assertNotNull(Validadores.correo("a@b"))
        assertNull(Validadores.correo(" ana@x.cl "))
    }

    @Test fun password() {
        assertNotNull(Validadores.password(""))
        assertNotNull(Validadores.password("12345"))
        assertNull(Validadores.password("123456"))
    }

    @Test fun confirmacion() {
        assertNotNull(Validadores.confirmacion("abc123", ""))
        assertNotNull(Validadores.confirmacion("abc123", "otra"))
        assertNull(Validadores.confirmacion("abc123", "abc123"))
    }

    @Test fun tituloDescripcionDireccion() {
        assertNotNull(Validadores.titulo(" "))
        assertNotNull(Validadores.titulo("ab"))
        assertNull(Validadores.titulo("Silla"))
        assertNotNull(Validadores.descripcion(""))
        assertNotNull(Validadores.descripcion("corta"))
        assertNull(Validadores.descripcion("Una descripción suficiente"))
        assertNotNull(Validadores.direccion(""))
        assertNotNull(Validadores.direccion("abc"))
        assertNull(Validadores.direccion("Av. Siempre Viva 1"))
    }

    @Test fun precioOriginal() {
        assertNotNull(Validadores.precioOriginal(""))
        assertNotNull(Validadores.precioOriginal("12.5"))
        assertNotNull(Validadores.precioOriginal("0"))
        assertNull(Validadores.precioOriginal("1000"))
    }

    @Test fun precioOferta() {
        assertNotNull(Validadores.precioOferta("", "1000"))
        assertNotNull(Validadores.precioOferta("abc", "1000"))
        assertNotNull(Validadores.precioOferta("0", "1000"))
        assertNotNull(Validadores.precioOferta("1000", "1000"))
        assertNull(Validadores.precioOferta("500", "1000"))
        // si el precio original aún no es un número válido, no se compara
        assertNull(Validadores.precioOferta("500", ""))
    }

    @Test fun stock() {
        assertNotNull(Validadores.stock(""))
        assertNotNull(Validadores.stock("x"))
        assertNotNull(Validadores.stock("0"))
        assertNull(Validadores.stock("3"))
    }

    @Test fun peso() {
        assertNotNull(Validadores.peso(""))
        assertNotNull(Validadores.peso("abc"))
        assertNotNull(Validadores.peso("0"))
        assertNull(Validadores.peso("1,5"))
        assertNull(Validadores.peso("2.25"))
    }

    @Test fun vigencia() {
        val ahora = 1_000_000_000_000L
        val dia = 86_400_000L
        assertEquals("Elige la fecha de término", Validadores.vigencia(null, ahora))
        assertNotNull(Validadores.vigencia(ahora - 1, ahora))
        assertNull(Validadores.vigencia(ahora + dia, ahora))
        assertNotNull(Validadores.vigencia(ahora + 8 * dia, ahora))
        // sin indicar "ahora" usa la hora del sistema
        assertNull(Validadores.vigencia(System.currentTimeMillis() + dia))
    }

    @Test fun tarjeta() {
        assertNotNull(Validadores.tarjeta(""))
        assertNotNull(Validadores.tarjeta("1234"))
        assertNull(Validadores.tarjeta("4111 1111 1111 1111"))
    }

    @Test fun vencimiento() {
        val hoy = YearMonth.of(2026, 10)
        assertNotNull(Validadores.vencimiento("", hoy))
        assertNotNull(Validadores.vencimiento("1226", hoy))
        assertNotNull(Validadores.vencimiento("13/30", hoy))
        assertEquals("Tarjeta vencida", Validadores.vencimiento("09/26", hoy))
        assertNull(Validadores.vencimiento("10/26", hoy))
        assertNull(Validadores.vencimiento("12/99"))
    }

    @Test fun cvv() {
        assertNotNull(Validadores.cvv(""))
        assertNotNull(Validadores.cvv("12"))
        assertNotNull(Validadores.cvv("12345"))
        assertNotNull(Validadores.cvv("12a"))
        assertNull(Validadores.cvv("123"))
        assertNull(Validadores.cvv("1234"))
    }

    @Test fun cantidad() {
        assertNotNull(Validadores.cantidad(0, 5))
        assertNotNull(Validadores.cantidad(6, 5))
        assertNull(Validadores.cantidad(1, 5))
        assertNull(Validadores.cantidad(5, 5))
    }
}
