package cl.costostock.ofertas.service;

import java.security.SecureRandom;

/** Genera códigos como CS-7K2M9QXA (sin I, O, 0 ni 1 para que no se confundan). */
public final class CodigoVoucher {
    private CodigoVoucher() {}

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static String generar() {
        StringBuilder sb = new StringBuilder("CS-");
        for (int i = 0; i < 8; i++) sb.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
        return sb.toString();
    }
}
