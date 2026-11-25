package cl.costostock.ofertas.security;

import cl.costostock.ofertas.error.ApiException;
import cl.costostock.ofertas.model.Rol;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/** Lee el token «Authorization: Bearer ...» y exige el rol que corresponda. */
@Component
public class AuthService {
    public record Sesion(Long id, Rol rol) {}

    private final JwtService jwt;

    public AuthService(JwtService jwt) {
        this.jwt = jwt;
    }

    public Sesion exigir(HttpServletRequest req, Rol... roles) {
        Sesion s = opcional(req);
        if (s == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión.");
        if (roles.length > 0 && Arrays.stream(roles).noneMatch(r -> r == s.rol())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para esta acción.");
        }
        return s;
    }

    public Sesion opcional(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h == null || !h.startsWith("Bearer ")) return null;
        try {
            Claims c = jwt.leer(h.substring(7)).orElse(null);
            if (c == null) return null;
            return new Sesion(Long.valueOf(c.getSubject()), JwtService.rolDe(c));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
