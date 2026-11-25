package cl.costostock.ofertas.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Co2Test {
    @Test
    void co2EvitadoEsPesoPorCantidadPorFactor() {
        assertEquals(53.2, Co2.evitado(14.0, 2, 1.9), 1e-9);
    }

    @Test
    void categoriaDesconocidaUsaFactorPorDefecto() {
        assertEquals(1.0, Co2.factor("Inventada"), 1e-9);
        assertEquals(2.6, Co2.factor("Muebles"), 1e-9);
    }

    @Test
    void codigoVoucherTieneFormatoYSinCaracteresConfusos() {
        for (int i = 0; i < 200; i++) {
            String c = CodigoVoucher.generar();
            assertTrue(c.matches("^CS-[A-HJ-NP-Z2-9]{8}$"), c);
        }
    }
}
