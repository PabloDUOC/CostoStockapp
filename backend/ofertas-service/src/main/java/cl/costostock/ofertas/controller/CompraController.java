package cl.costostock.ofertas.controller;

import cl.costostock.ofertas.dto.Dtos.CompraCreada;
import cl.costostock.ofertas.dto.Dtos.CompraDetalleDto;
import cl.costostock.ofertas.dto.Dtos.CompraRequest;
import cl.costostock.ofertas.dto.Dtos.Co2Respuesta;
import cl.costostock.ofertas.error.ApiException;
import cl.costostock.ofertas.model.Rol;
import cl.costostock.ofertas.security.AuthService;
import cl.costostock.ofertas.service.CompraService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/compras")
public class CompraController {
    private final CompraService service;
    private final AuthService auth;

    public CompraController(CompraService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @PostMapping
    public ResponseEntity<CompraCreada> comprar(HttpServletRequest req, @RequestBody CompraRequest body) {
        if (body == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Datos de compra inválidos.");
        Long id = service.comprar(auth.exigir(req, Rol.COMPRADOR).id(), body.ofertaId(), body.cantidad());
        return ResponseEntity.status(HttpStatus.CREATED).body(new CompraCreada(id));
    }

    @GetMapping
    public List<CompraDetalleDto> historial(HttpServletRequest req) {
        return service.historial(auth.exigir(req, Rol.COMPRADOR).id());
    }

    @GetMapping("/co2-total")
    public Co2Respuesta co2Total(HttpServletRequest req) {
        return new Co2Respuesta(service.co2Total(auth.exigir(req, Rol.COMPRADOR).id()));
    }

    @GetMapping("/{id}")
    public CompraDetalleDto detalle(HttpServletRequest req, @PathVariable Long id) {
        return service.detalle(id, auth.exigir(req, Rol.COMPRADOR).id());
    }
}
