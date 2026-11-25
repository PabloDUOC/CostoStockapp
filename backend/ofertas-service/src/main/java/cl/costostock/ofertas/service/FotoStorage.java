package cl.costostock.ofertas.service;

import cl.costostock.ofertas.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.Base64;

/** Guarda las fotos que sube el proveedor y entrega su ruta pública (/uploads/xxx.jpg). */
@Component
public class FotoStorage {
    private static final int MAX_BYTES = 6 * 1024 * 1024;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final Path directorio;

    public FotoStorage(@Value("${costostock.uploads-dir}") String ruta) {
        this.directorio = Paths.get(ruta).toAbsolutePath().normalize();
        try {
            Files.createDirectories(directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta de fotos: " + directorio, e);
        }
    }

    public Path getDirectorio() {
        return directorio;
    }

    /** Devuelve la ruta pública de la foto, o null si no se envió ninguna. */
    public String guardar(String base64) {
        if (base64 == null || base64.isBlank()) return null;
        String limpio = base64.replaceFirst("^data:image/\\w+;base64,", "");
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(limpio);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Foto inválida.");
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES)
            throw new ApiException(HttpStatus.BAD_REQUEST, "La foto es demasiado grande (máx. 6 MB).");
        boolean jpeg = bytes.length > 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
        boolean png = bytes.length > 4 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        if (!jpeg && !png) throw new ApiException(HttpStatus.BAD_REQUEST, "La foto debe ser JPG o PNG.");

        byte[] azar = new byte[12];
        ALEATORIO.nextBytes(azar);
        StringBuilder nombre = new StringBuilder();
        for (byte b : azar) nombre.append(String.format("%02x", b));
        nombre.append(png ? ".png" : ".jpg");
        try {
            Files.write(directorio.resolve(nombre.toString()), bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return "/uploads/" + nombre;
    }
}
