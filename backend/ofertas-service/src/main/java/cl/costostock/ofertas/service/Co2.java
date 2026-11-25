package cl.costostock.ofertas.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** Dataset ficticio de factores de emisión (kg de CO2 por kg de producto). RN-05. */
public final class Co2 {
    private Co2() {}

    public static final Map<String, Double> CATEGORIAS = new LinkedHashMap<>();
    static {
        CATEGORIAS.put("Abarrotes", 1.8);
        CATEGORIAS.put("Muebles", 2.6);
        CATEGORIAS.put("Hogar y decoración", 1.5);
        CATEGORIAS.put("Oficina", 1.9);
        CATEGORIAS.put("Electrodomésticos", 3.8);
        CATEGORIAS.put("Ferretería", 2.2);
    }

    public static double factor(String categoria) {
        return CATEGORIAS.getOrDefault(categoria, 1.0);
    }

    /** CO2 evitado = peso por unidad (kg) × cantidad × factor de emisión. */
    public static double evitado(double pesoKg, int cantidad, double factor) {
        return pesoKg * cantidad * factor;
    }
}
