package cl.costostock.ofertas.dto;

import cl.costostock.ofertas.model.Compra;
import cl.costostock.ofertas.model.Oferta;

/** Cuerpos de las peticiones y respuestas de la API (los nombres coinciden con los de la app Android). */
public final class Dtos {
    private Dtos() {}

    public record OfertaDto(Long id, Long proveedorId, String titulo, String descripcion, String categoria,
                            int precioOriginal, int precioOferta, int stock, double pesoKg, double factorCo2,
                            Long vigenciaMillis, String direccion, Double latitud, Double longitud,
                            String fotoPath, boolean enOferta, String estado) {
        public static OfertaDto de(Oferta o) {
            return new OfertaDto(o.getId(), o.getProveedorId(), o.getTitulo(), o.getDescripcion(), o.getCategoria(),
                    o.getPrecioOriginal(), o.getPrecioOferta(), o.getStock(), o.getPesoKg(), o.getFactorCo2(),
                    o.getVigenciaMillis(), o.getDireccion(), o.getLatitud(), o.getLongitud(),
                    o.getFotoPath(), o.isEnOferta(), o.getEstado().name());
        }
    }

    /** Crear o editar una oferta. Los campos pueden venir nulos: se validan en OfertaService. */
    public record PublicarRequest(String titulo, String descripcion, String categoria,
                                  Integer precioOriginal, Integer precioOferta, Integer stock, Double pesoKg,
                                  Long vigenciaMillis, String direccion, Double latitud, Double longitud,
                                  Boolean enOferta, String fotoBase64) {}

    public record IdResponse(Long id) {}

    public record OkResponse(boolean ok) {}

    public record ResolverRequest(Boolean aprobar) {}

    public record OfertaPendienteDto(OfertaDto oferta, String proveedorNombre) {}

    public record MetricasDto(int unidades, long ingresos, double co2) {}

    public record CompraRequest(Long ofertaId, Integer cantidad) {}

    public record CompraCreada(Long compraId) {}

    public record Co2Respuesta(double total) {}

    public record CompraDto(Long id, Long compradorId, Long ofertaId, int cantidad, long total,
                            double co2Evitado, String codigoVoucher, long fechaMillis) {
        public static CompraDto de(Compra c) {
            return new CompraDto(c.getId(), c.getCompradorId(), c.getOfertaId(), c.getCantidad(), c.getTotal(),
                    c.getCo2Evitado(), c.getCodigoVoucher(), c.getFechaMillis());
        }
    }

    public record CompraDetalleDto(CompraDto compra, String titulo, String direccion) {}
}
