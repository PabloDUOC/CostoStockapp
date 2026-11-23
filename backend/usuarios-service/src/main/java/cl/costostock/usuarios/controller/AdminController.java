package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.Dtos.OkResponse;
import cl.costostock.usuarios.dto.Dtos.ResolverRequest;
import cl.costostock.usuarios.dto.Dtos.UsuarioDto;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.security.AuthService;
import cl.costostock.usuarios.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Moderación de proveedores: solo el administrador. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UsuarioService service;
    private final AuthService auth;

    public AdminController(UsuarioService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping("/proveedores-pendientes")
    public List<UsuarioDto> pendientes(HttpServletRequest req) {
        auth.exigir(req, Rol.ADMINISTRADOR);
        return service.proveedoresPendientes();
    }

    @PostMapping("/proveedores/{id}/resolver")
    public OkResponse resolver(HttpServletRequest req, @PathVariable Long id, @RequestBody ResolverRequest body) {
        auth.exigir(req, Rol.ADMINISTRADOR);
        service.resolverProveedor(id, body == null ? null : body.aprobar());
        return new OkResponse(true);
    }
}
