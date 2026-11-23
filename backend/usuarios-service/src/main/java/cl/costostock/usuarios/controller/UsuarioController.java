package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.Dtos.ActualizarPerfilRequest;
import cl.costostock.usuarios.dto.Dtos.UsuarioDto;
import cl.costostock.usuarios.security.AuthService;
import cl.costostock.usuarios.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;
    private final AuthService auth;

    public UsuarioController(UsuarioService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    /** Comprobación rápida de que el servicio está vivo. */
    @GetMapping("/salud")
    public Map<String, Object> salud() {
        return Map.of("ok", true, "servicio", "usuarios", "hora", System.currentTimeMillis());
    }

    @GetMapping("/me")
    public UsuarioDto yo(HttpServletRequest req) {
        return service.obtener(auth.exigir(req).id());
    }

    @PutMapping("/me")
    public UsuarioDto actualizar(HttpServletRequest req, @RequestBody ActualizarPerfilRequest body) {
        return service.actualizarPerfil(auth.exigir(req).id(), body);
    }
}
