package cl.costostock.usuarios.dto;

import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;

/** Cuerpos de las peticiones y respuestas de la API (los nombres coinciden con los de la app Android). */
public final class Dtos {
    private Dtos() {}

    public record RegistroRequest(String nombre, String correo, String password, String rol) {}

    public record LoginRequest(String correo, String password) {}

    /** Para cambiar el nombre y, opcionalmente, la contraseña (hay que enviar la actual). */
    public record ActualizarPerfilRequest(String nombre, String passwordActual, String passwordNueva) {}

    public record ResolverRequest(Boolean aprobar) {}

    public record UsuarioDto(Long id, String nombre, String correo, Rol rol, String estado) {
        public static UsuarioDto de(Usuario u) {
            return new UsuarioDto(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.getEstado().name());
        }
    }

    public record AuthResponse(String token, UsuarioDto usuario) {}

    public record OkResponse(boolean ok) {}
}
