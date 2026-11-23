package cl.costostock.ofertas.service;

import cl.costostock.ofertas.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Cliente REST hacia usuarios-service (comunicación entre microservicios, red interna de Docker). */
@Component
public class UsuariosClient {

    /** Datos que expone usuarios-service de una cuenta. */
    public record UsuarioInfo(Long id, String nombre, String correo, String rol, String estado) {}

    private final RestClient http;

    public UsuariosClient(@Value("${costostock.usuarios-url}") String url,
                          @Value("${costostock.internal-key}") String claveInterna) {
        this.http = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("X-Internal-Key", claveInterna)
                .build();
    }

    /** Devuelve la cuenta o null si no existe. Lanza 503 si usuarios-service no responde. */
    public UsuarioInfo obtener(Long id) {
        try {
            return http.get().uri("/internal/usuarios/{id}", id).retrieve().body(UsuarioInfo.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw noDisponible();
        }
    }

    public UsuarioInfo porCorreo(String correo) {
        try {
            return http.get().uri("/internal/usuarios/por-correo?correo={c}", correo).retrieve().body(UsuarioInfo.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw noDisponible();
        }
    }

    /** Nombres de varias cuentas (id -> nombre). Si falla el servicio, devuelve un mapa vacío. */
    public Map<Long, String> nombres(Collection<Long> ids) {
        Map<Long, String> resultado = new HashMap<>();
        if (ids.isEmpty()) return resultado;
        String lista = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
        try {
            UsuarioInfo[] r = http.get().uri("/internal/usuarios?ids={ids}", lista).retrieve().body(UsuarioInfo[].class);
            if (r != null) for (UsuarioInfo u : r) resultado.put(u.id(), u.nombre());
        } catch (RestClientException e) {
            // se mostrará «Proveedor #id» en lugar del nombre
        }
        return resultado;
    }

    private static ApiException noDisponible() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de usuarios no está disponible.");
    }
}
