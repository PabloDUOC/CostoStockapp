package cl.costostock.ofertas.service;

import cl.costostock.ofertas.dto.Dtos.CompraDetalleDto;
import cl.costostock.ofertas.dto.Dtos.CompraDto;
import cl.costostock.ofertas.error.ApiException;
import cl.costostock.ofertas.model.Compra;
import cl.costostock.ofertas.model.Estado;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repo.CompraRepository;
import cl.costostock.ofertas.repo.OfertaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CompraService {
    private final OfertaRepository ofertas;
    private final CompraRepository compras;

    public CompraService(OfertaRepository ofertas, CompraRepository compras) {
        this.ofertas = ofertas;
        this.compras = compras;
    }

    /**
     * RF-10 / RNF-08: el descuento de stock y el registro de la compra ocurren en UNA transacción.
     * Si algo falla, se revierte todo (no queda stock descontado sin compra).
     */
    @Transactional
    public Long comprar(Long compradorId, Long ofertaId, Integer cantidad) {
        if (ofertaId == null || cantidad == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Datos de compra inválidos.");
        if (cantidad < 1) throw new ApiException(HttpStatus.BAD_REQUEST, "Elige al menos 1 unidad.");

        Oferta o = ofertas.findById(ofertaId).filter(x -> !x.isEliminada())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La oferta ya no existe."));
        long ahora = System.currentTimeMillis();
        if (o.getEstado() != Estado.APROBADO) throw new ApiException(HttpStatus.CONFLICT, "El producto no está disponible.");
        if (o.getVigenciaMillis() != null && o.getVigenciaMillis() <= ahora)
            throw new ApiException(HttpStatus.CONFLICT, "La oferta ya venció.");

        // RN-01 / RN-03: verifica y descuenta en una sola sentencia (evita vender la misma unidad dos veces).
        int filas = ofertas.descontarStock(ofertaId, cantidad, Estado.APROBADO, ahora);
        if (filas == 0) {
            throw new ApiException(HttpStatus.CONFLICT, o.getStock() <= 0
                    ? "Lo sentimos, el stock se agotó."
                    : "Solo quedan " + o.getStock() + " unidades disponibles.");
        }

        String codigo = CodigoVoucher.generar(); // RN-04
        while (compras.existsByCodigoVoucher(codigo)) codigo = CodigoVoucher.generar();

        Compra c = new Compra();
        c.setCompradorId(compradorId);
        c.setOfertaId(ofertaId);
        c.setCantidad(cantidad);
        c.setTotal((long) o.getPrecioOferta() * cantidad);
        c.setCo2Evitado(Co2.evitado(o.getPesoKg(), cantidad, o.getFactorCo2()));
        c.setCodigoVoucher(codigo);
        c.setFechaMillis(ahora);
        return compras.save(c).getId();
    }

    @Transactional(readOnly = true)
    public List<CompraDetalleDto> historial(Long compradorId) {
        List<Compra> lista = compras.findByCompradorIdOrderByFechaMillisDesc(compradorId);
        Map<Long, Oferta> porId = ofertasDe(lista);
        return lista.stream().map(c -> detalle(c, porId.get(c.getOfertaId()))).toList();
    }

    @Transactional(readOnly = true)
    public CompraDetalleDto detalle(Long id, Long compradorId) {
        Compra c = compras.findByIdAndCompradorId(id, compradorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Compra no encontrada."));
        return detalle(c, ofertas.findById(c.getOfertaId()).orElse(null));
    }

    @Transactional(readOnly = true)
    public double co2Total(Long compradorId) {
        return compras.findByCompradorId(compradorId).stream().mapToDouble(Compra::getCo2Evitado).sum();
    }

    private Map<Long, Oferta> ofertasDe(List<Compra> lista) {
        List<Long> ids = lista.stream().map(Compra::getOfertaId).distinct().toList();
        return ofertas.findAllById(ids).stream().collect(Collectors.toMap(Oferta::getId, Function.identity()));
    }

    private static CompraDetalleDto detalle(Compra c, Oferta o) {
        return new CompraDetalleDto(CompraDto.de(c),
                o != null ? o.getTitulo() : "Producto eliminado",
                o != null ? o.getDireccion() : "");
    }
}
