package cl.costostock.ofertas.controller;

import cl.costostock.ofertas.dto.Dtos.IdResponse;
import cl.costostock.ofertas.dto.Dtos.MetricasDto;
import cl.costostock.ofertas.dto.Dtos.OfertaDto;
import cl.costostock.ofertas.dto.Dtos.OfertaPendienteDto;
import cl.costostock.ofertas.dto.Dtos.OkResponse;
import cl.costostock.ofertas.dto.Dtos.PublicarRequest;
import cl.costostock.ofertas.dto.Dtos.ResolverRequest;
import cl.costostock.ofertas.model.Rol;
import cl.costostock.ofertas.security.AuthService;
import cl.costostock.ofertas.service.OfertaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OfertaController {
    private final OfertaService service;
    private final AuthService auth;

    public OfertaController(OfertaService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping("/ofertas/salud")
    public Map<String, Object> salud() {
        return Map.of("ok", true, "servicio", "ofertas", "hora", System.currentTimeMillis());
    }

    // ---- Catálogo público (sin cuenta) ----

    @GetMapping("/ofertas")
    public List<OfertaDto> listar(@RequestParam(required = false) String ids) {
        return ids == null ? service.catalogo() : service.porIds(ids);
    }

    @GetMapping("/ofertas/{id}")
    public OfertaDto uno(HttpServletRequest req, @PathVariable Long id) {
        return service.obtener(id, auth.opcional(req));
    }

    // ---- CRUD del proveedor ----

    @PostMapping("/ofertas")
    public ResponseEntity<IdResponse> crear(HttpServletRequest req, @RequestBody PublicarRequest body) {
        Long id = service.publicar(auth.exigir(req, Rol.PROVEEDOR).id(), body);
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PutMapping("/ofertas/{id}")
    public OfertaDto editar(HttpServletRequest req, @PathVariable Long id, @RequestBody PublicarRequest body) {
        return service.actualizar(id, auth.exigir(req, Rol.PROVEEDOR).id(), body);
    }

    @DeleteMapping("/ofertas/{id}")
    public OkResponse eliminar(HttpServletRequest req, @PathVariable Long id) {
        service.eliminar(id, auth.exigir(req, Rol.PROVEEDOR, Rol.ADMINISTRADOR));
        return new OkResponse(true);
    }

    @GetMapping("/mis-ofertas")
    public List<OfertaDto> misOfertas(HttpServletRequest req) {
        return service.deProveedor(auth.exigir(req, Rol.PROVEEDOR).id());
    }

    @GetMapping("/mis-metricas")
    public MetricasDto misMetricas(HttpServletRequest req) {
        return service.metricas(auth.exigir(req, Rol.PROVEEDOR).id());
    }

    // ---- Moderación de publicaciones (administrador) ----

    @GetMapping("/admin/ofertas-pendientes")
    public List<OfertaPendienteDto> pendientes(HttpServletRequest req) {
        auth.exigir(req, Rol.ADMINISTRADOR);
        return service.pendientes();
    }

    @PostMapping("/admin/ofertas/{id}/resolver")
    public OkResponse resolver(HttpServletRequest req, @PathVariable Long id, @RequestBody ResolverRequest body) {
        auth.exigir(req, Rol.ADMINISTRADOR);
        service.resolver(id, body == null ? null : body.aprobar());
        return new OkResponse(true);
    }
}
