package cl.costostock.ofertas.security;

import cl.costostock.ofertas.model.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Valida los tokens que emite usuarios-service (mismo secreto compartido). */
@Component
public class JwtService {
    private final SecretKey clave;

    public JwtService(@Value("${costostock.jwt.secret}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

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
