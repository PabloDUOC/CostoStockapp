package cl.costostock.usuarios.controller;

import cl.costostock.usuarios.dto.Dtos.UsuarioDto;
import cl.costostock.usuarios.error.ApiException;
import cl.costostock.usuarios.service.UsuarioService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Comunicación entre microservicios. NO se expone a internet (nginx solo publica /api/...) y además
 * exige la cabecera X-Internal-Key.
 */
@RestController
@RequestMapping("/internal/usuarios")
public class InternalController {
    private final UsuarioService service;
    private final String claveInterna;

    public InternalController(UsuarioService service, @Value("${costostock.internal-key}") String claveInterna) {
        this.service = service;
        this.claveInterna = claveInterna;
    }

    @GetMapping("/{id}")
    public UsuarioDto uno(@PathVariable Long id,
                          @RequestHeader(value = "X-Internal-Key", required = false) String clave) {
        verificar(clave);
        return service.obtener(id);
    }

    @GetMapping
    public List<UsuarioDto> varios(@RequestParam String ids,
                                   @RequestHeader(value = "X-Internal-Key", required = false) String clave) {
        verificar(clave);
        return service.variosPorId(ids);
    }

    @GetMapping("/por-correo")
    public UsuarioDto porCorreo(@RequestParam String correo,
                                @RequestHeader(value = "X-Internal-Key", required = false) String clave) {
        verificar(clave);
        return service.porCorreo(correo);
    }

    private void verificar(String clave) {
        if (clave == null || !clave.equals(claveInterna))
            throw new ApiException(HttpStatus.FORBIDDEN, "Acceso restringido.");
    }
}
