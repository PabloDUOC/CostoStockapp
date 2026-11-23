package cl.costostock.usuarios.repo;

import cl.costostock.usuarios.model.Estado;
import cl.costostock.usuarios.model.Rol;
import cl.costostock.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    List<Usuario> findByRolAndEstadoOrderByIdAsc(Rol rol, Estado estado);
}
