package cl.costostock.ofertas.repo;

import cl.costostock.ofertas.model.Estado;
import cl.costostock.ofertas.model.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OfertaRepository extends JpaRepository<Oferta, Long> {

    /** Catálogo público: aprobadas, con stock y no eliminadas. */
    List<Oferta> findByEstadoAndStockGreaterThanAndEliminadaFalseOrderByIdAsc(Estado estado, int stock);

    List<Oferta> findByEstadoAndEliminadaFalseAndIdIn(Estado estado, Collection<Long> ids);

    List<Oferta> findByProveedorIdAndEliminadaFalseOrderByIdDesc(Long proveedorId);

    List<Oferta> findByEstadoAndEliminadaFalseOrderByIdAsc(Estado estado);

    Optional<Oferta> findByTituloAndProveedorId(String titulo, Long proveedorId);

    /** Todas las ofertas del proveedor, incluso las eliminadas (para sus métricas de venta). */
    List<Oferta> findByProveedorId(Long proveedorId);

    /**
     * RN-01 / RN-03: verifica y descuenta el stock en UNA sola sentencia SQL.
     * Devuelve cuántas filas cambió: 0 significa que no había stock, no está aprobada, venció o fue eliminada.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Oferta o set o.stock = o.stock - :cantidad "
            + "where o.id = :id and o.stock >= :cantidad and o.estado = :aprobado and o.eliminada = false "
            + "and (o.vigenciaMillis is null or o.vigenciaMillis > :ahora)")
    int descontarStock(@Param("id") Long id,
                       @Param("cantidad") int cantidad,
                       @Param("aprobado") Estado aprobado,
                       @Param("ahora") Long ahora);
}
