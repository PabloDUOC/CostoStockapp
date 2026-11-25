package cl.costostock.usuarios.security;

import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

/** Crea y valida los tokens de sesión (JWT firmado con HS256). ofertas-service valida con el mismo secreto. */
@Component
public class JwtService {
    private final SecretKey clave;
    private final long duracionMs;

    public JwtService(@Value("${costostock.jwt.secret}") String secreto,
                      @Value("${costostock.jwt.ttl-days:30}") long dias) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracionMs = dias * 24L * 60L * 60L * 1000L;
    }

    public String crear(Usuario u) {
        long ahora = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("rol", u.getRol().name())
                .issuedAt(new Date(ahora))
                .expiration(new Date(ahora + duracionMs))
                .signWith(clave)
                .compact();
    }

    /** Devuelve los datos del token, o vacío si es inválido o expiró. */
    public Optional<Claims> leer(String token) {
        try {
            return Optional.of(Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static Rol rolDe(Claims claims) {
        return Rol.valueOf(claims.get("rol", String.class));
    }
}
