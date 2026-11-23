package cl.costostock.usuarios.seed;

import cl.costostock.usuarios.model.Estado;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import cl.costostock.usuarios.repo.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** Cuentas de demostración y administrador inicial (se crean solo si no existen). */
@Component
public class SemillaDatos implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SemillaDatos.class);
    public static final String PASSWORD_DEMO = "demo123";

    private final UsuarioRepository repo;
    private final boolean sembrarDemo;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminNombre;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    public SemillaDatos(UsuarioRepository repo,
                        @Value("${costostock.seed-demo:true}") boolean sembrarDemo,
                        @Value("${costostock.admin-email:}") String adminEmail,
                        @Value("${costostock.admin-password:}") String adminPassword,
                        @Value("${costostock.admin-nombre:Administrador}") String adminNombre) {
        this.repo = repo;
        this.sembrarDemo = sembrarDemo;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminNombre = adminNombre;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (sembrarDemo) {
            // El orden fija los ids 1, 2 y 3 (igual que la versión anterior de la app).
            crear("Camila Comprador", "comprador@demo.cl", PASSWORD_DEMO, Rol.COMPRADOR);
            crear("Administrador", "admin@demo.cl", PASSWORD_DEMO, Rol.ADMINISTRADOR);
            crear("Muebles y Abarrotes Don Pedro", "proveedor@demo.cl", PASSWORD_DEMO, Rol.PROVEEDOR);
            log.info("Cuentas de demostración listas (clave {}).", PASSWORD_DEMO);
        }
        if (!adminEmail.isBlank() && adminPassword.length() >= 8) {
            crear(adminNombre, adminEmail, adminPassword, Rol.ADMINISTRADOR);
            log.info("Administrador configurado: {}", adminEmail);
        }
    }

    private void crear(String nombre, String correo, String password, Rol rol) {
        String c = correo.trim().toLowerCase();
        if (repo.existsByCorreo(c)) return;
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(c);
        u.setPasswordHash(bcrypt.encode(password));
        u.setRol(rol);
        u.setEstado(Estado.APROBADO);
        repo.save(u);
    }
}
