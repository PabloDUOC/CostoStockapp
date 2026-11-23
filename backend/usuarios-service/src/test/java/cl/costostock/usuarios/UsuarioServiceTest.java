package cl.costostock.usuarios;

import cl.costostock.usuarios.dto.Dtos.AuthResponse;
import cl.costostock.usuarios.dto.Dtos.LoginRequest;
import cl.costostock.usuarios.dto.Dtos.RegistroRequest;
import cl.costostock.usuarios.error.ApiException;
import cl.costostock.usuarios.model.Estado;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repo.UsuarioRepository;
import cl.costostock.usuarios.security.JwtService;
import cl.costostock.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de las reglas de cuentas (sin base de datos: el repositorio es un mock). */
class UsuarioServiceTest {
    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres-123";

    private final UsuarioRepository repo = Mockito.mock(UsuarioRepository.class);
    private final UsuarioService service = new UsuarioService(repo, new JwtService(SECRETO, 1));

    @Test
    void proveedorQuedaPendiente() {
        when(repo.existsByCorreo("p@x.cl")).thenReturn(false);
        when(repo.saveAndFlush(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        AuthResponse r = service.registrar(new RegistroRequest("Pedro Pérez", "P@x.cl", "clave123", "PROVEEDOR"));
        assertEquals(Estado.PENDIENTE.name(), r.usuario().estado());
        assertNotNull(r.token());
    }

    @Test
    void noSePuedeRegistrarAdministrador() {
        assertThrows(ApiException.class,
                () -> service.registrar(new RegistroRequest("Hacker", "h@x.cl", "clave123", "ADMINISTRADOR")));
    }

    @Test
    void correoDuplicadoSeRechaza() {
        when(repo.existsByCorreo("a@x.cl")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class,
                () -> service.registrar(new RegistroRequest("Ana Díaz", "a@x.cl", "clave123", "COMPRADOR")));
        assertEquals("CORREO_DUPLICADO", e.getCodigo());
    }

    @Test
    void loginConClaveIncorrectaDa401() {
        when(repo.findByCorreo("a@x.cl")).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class,
                () -> service.iniciarSesion(new LoginRequest("a@x.cl", "mala")));
        assertEquals(401, e.getStatus().value());
    }
}
