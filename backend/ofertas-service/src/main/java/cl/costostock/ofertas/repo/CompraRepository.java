package cl.costostock.ofertas.repo;

import cl.costostock.ofertas.model.Compra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CompraRepository extends JpaRepository<Compra, Long> {
    List<Compra> findByCompradorIdOrderByFechaMillisDesc(Long compradorId);

    List<Compra> findByCompradorId(Long compradorId);

    Optional<Compra> findByIdAndCompradorId(Long id, Long compradorId);

    boolean existsByCodigoVoucher(String codigoVoucher);

    List<Compra> findByOfertaIdIn(Collection<Long> ofertaIds);
}
