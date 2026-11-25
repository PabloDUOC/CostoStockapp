package cl.costostock.usuarios.service;

import cl.costostock.usuarios.dto.Dtos.ActualizarPerfilRequest;
import cl.costostock.usuarios.dto.Dtos.AuthResponse;
import cl.costostock.usuarios.dto.Dtos.LoginRequest;
import cl.costostock.usuarios.dto.Dtos.RegistroRequest;
import cl.costostock.usuarios.dto.Dtos.UsuarioDto;
import cl.costostock.usuarios.error.ApiException;
import cl.costostock.usuarios.model.Estado;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repo.UsuarioRepository;
import cl.costostock.usuarios.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class UsuarioService {
    private static final Pattern CORREO = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UsuarioRepository repo;
    private final JwtService jwt;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository repo, JwtService jwt) {
        this.repo = repo;
        this.jwt = jwt;
    }

    // ---- Cuentas (RF-01, RF-02, RN-06) ----

    @Transactional
    public AuthResponse registrar(RegistroRequest r) {
        if (r == null || r.nombre() == null || r.nombre().trim().length() < 3)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Nombre inválido (mínimo 3 caracteres).");
        if (r.correo() == null || !CORREO.matcher(r.correo().trim()).matches())
            throw new ApiException(HttpStatus.BAD_REQUEST, "Formato de correo inválido.");
        validarPassword(r.password());
        // El administrador no se puede crear desde la app: solo con las variables ADMIN_EMAIL / ADMIN_PASSWORD.
        Rol rol;
        if ("COMPRADOR".equals(r.rol())) rol = Rol.COMPRADOR;
        else if ("PROVEEDOR".equals(r.rol())) rol = Rol.PROVEEDOR;
        else throw new ApiException(HttpStatus.BAD_REQUEST, "Rol inválido.");

        String correo = r.correo().trim().toLowerCase();
        if (repo.existsByCorreo(correo))
            throw new ApiException(HttpStatus.CONFLICT, "Correo ya registrado", "CORREO_DUPLICADO");

        Usuario u = new Usuario();
        u.setNombre(r.nombre().trim());
        u.setCorreo(correo);
        u.setPasswordHash(bcrypt.encode(r.password()));
        u.setRol(rol);
        // Los proveedores deben ser aprobados por un administrador antes de publicar.
        u.setEstado(rol == Rol.PROVEEDOR ? Estado.PENDIENTE : Estado.APROBADO);
        u = repo.saveAndFlush(u);
        return new AuthResponse(jwt.crear(u), UsuarioDto.de(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(LoginRequest r) {
        if (r == null || r.correo() == null || r.password() == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Faltan datos.");
        Usuario u = repo.findByCorreo(r.correo().trim().toLowerCase()).orElse(null);
        if (u == null || !bcrypt.matches(r.password(), u.getPasswordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        return new AuthResponse(jwt.crear(u), UsuarioDto.de(u));
    }

    @Transactional(readOnly = true)
    public UsuarioDto obtener(Long id) {
        return UsuarioDto.de(buscar(id));
    }

    /** UPDATE del perfil: cambia el nombre y, si se envía la contraseña actual, también la contraseña. */
    @Transactional
    public UsuarioDto actualizarPerfil(Long id, ActualizarPerfilRequest r) {
        if (r == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Faltan datos.");
        Usuario u = buscar(id);
        if (r.nombre() != null) {
            if (r.nombre().trim().length() < 3)
                throw new ApiException(HttpStatus.BAD_REQUEST, "Nombre inválido (mínimo 3 caracteres).");
            u.setNombre(r.nombre().trim());
        }
        if (r.passwordNueva() != null && !r.passwordNueva().isEmpty()) {
            validarPassword(r.passwordNueva());
            if (r.passwordActual() == null || !bcrypt.matches(r.passwordActual(), u.getPasswordHash()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta.");
            u.setPasswordHash(bcrypt.encode(r.passwordNueva()));
        }
        return UsuarioDto.de(repo.save(u));
    }

    // ---- Moderación (administrador) ----

    @Transactional(readOnly = true)
    public List<UsuarioDto> proveedoresPendientes() {
        return repo.findByRolAndEstadoOrderByIdAsc(Rol.PROVEEDOR, Estado.PENDIENTE).stream().map(UsuarioDto::de).toList();
    }

    @Transactional
    public void resolverProveedor(Long id, Boolean aprobar) {
        if (aprobar == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Indica aprobar: true o false.");
        Usuario u = repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No encontrado."));
        if (u.getRol() != Rol.PROVEEDOR) throw new ApiException(HttpStatus.NOT_FOUND, "No encontrado.");
        u.setEstado(aprobar ? Estado.APROBADO : Estado.RECHAZADO);
        repo.save(u);
    }

    // ---- Consultas internas (las usa ofertas-service) ----

    @Transactional(readOnly = true)
    public List<UsuarioDto> variosPorId(String ids) {
        List<Long> lista = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(s -> s.matches("\\d{1,18}"))
                .map(Long::valueOf)
                .toList();
        return repo.findAllById(lista).stream().map(UsuarioDto::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto porCorreo(String correo) {
        return repo.findByCorreo(correo.trim().toLowerCase()).map(UsuarioDto::de)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No encontrado."));
    }

    private Usuario buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El usuario no existe."));
    }

    private static void validarPassword(String p) {
        if (p == null || p.length() < 6)
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 6 caracteres.");
    }
}
