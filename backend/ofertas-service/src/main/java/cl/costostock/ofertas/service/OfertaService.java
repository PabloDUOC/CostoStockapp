package cl.costostock.ofertas.service;

import cl.costostock.ofertas.dto.Dtos.MetricasDto;
import cl.costostock.ofertas.dto.Dtos.OfertaDto;
import cl.costostock.ofertas.dto.Dtos.OfertaPendienteDto;
import cl.costostock.ofertas.dto.Dtos.PublicarRequest;
import cl.costostock.ofertas.error.ApiException;
import cl.costostock.ofertas.model.Compra;
import cl.costostock.ofertas.model.Estado;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.model.Rol;
import cl.costostock.ofertas.repo.CompraRepository;
import cl.costostock.ofertas.repo.OfertaRepository;
import cl.costostock.ofertas.security.AuthService.Sesion;
import cl.costostock.ofertas.service.UsuariosClient.UsuarioInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** CRUD de ofertas, catálogo público y moderación. */
@Service
public class OfertaService {
    private final OfertaRepository ofertas;
    private final CompraRepository compras;
    private final UsuariosClient usuarios;
    private final FotoStorage fotos;
    private final int maxVigenciaDias;

    public OfertaService(OfertaRepository ofertas, CompraRepository compras, UsuariosClient usuarios,
                         FotoStorage fotos, @Value("${costostock.max-vigencia-dias:7}") int maxVigenciaDias) {
        this.ofertas = ofertas;
        this.compras = compras;
        this.usuarios = usuarios;
        this.fotos = fotos;
        this.maxVigenciaDias = maxVigenciaDias;
    }

    // ---- READ ----

    /** Catálogo público: se puede consultar sin cuenta. */
    @Transactional(readOnly = true)
    public List<OfertaDto> catalogo() {
        return ofertas.findByEstadoAndStockGreaterThanAndEliminadaFalseOrderByIdAsc(Estado.APROBADO, 0)
                .stream().map(OfertaDto::de).toList();
    }

    /** Para la lista de favoritos de la app: aprobadas aunque estén agotadas o vencidas. */
    @Transactional(readOnly = true)
    public List<OfertaDto> porIds(String ids) {
        Set<Long> lista = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(s -> s.matches("\\d{1,18}"))
                .map(Long::valueOf)
                .limit(200)
                .collect(Collectors.toSet());
        if (lista.isEmpty()) return List.of();
        return ofertas.findByEstadoAndEliminadaFalseAndIdIn(Estado.APROBADO, lista).stream().map(OfertaDto::de).toList();
    }

    @Transactional(readOnly = true)
    public OfertaDto obtener(Long id, Sesion sesion) {
        Oferta o = ofertas.findById(id).filter(x -> !x.isEliminada())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La oferta no existe."));
        boolean visible = o.getEstado() == Estado.APROBADO
                || (sesion != null && (sesion.rol() == Rol.ADMINISTRADOR || sesion.id().equals(o.getProveedorId())));
        if (!visible) throw new ApiException(HttpStatus.NOT_FOUND, "La oferta no existe.");
        return OfertaDto.de(o);
    }

    @Transactional(readOnly = true)
    public List<OfertaDto> deProveedor(Long proveedorId) {
        return ofertas.findByProveedorIdAndEliminadaFalseOrderByIdDesc(proveedorId).stream().map(OfertaDto::de).toList();
    }

    /** RN-07: solo las ventas de las ofertas del proveedor autenticado. */
    @Transactional(readOnly = true)
    public MetricasDto metricas(Long proveedorId) {
        Set<Long> ids = ofertas.findByProveedorId(proveedorId).stream().map(Oferta::getId).collect(Collectors.toSet());
        if (ids.isEmpty()) return new MetricasDto(0, 0, 0.0);
        List<Compra> ventas = compras.findByOfertaIdIn(ids);
        int unidades = ventas.stream().mapToInt(Compra::getCantidad).sum();
        long ingresos = ventas.stream().mapToLong(Compra::getTotal).sum();
        double co2 = ventas.stream().mapToDouble(Compra::getCo2Evitado).sum();
        return new MetricasDto(unidades, ingresos, co2);
    }

    // ---- CREATE ----

    /** RF-13 / RN-07: solo proveedores aprobados publican; la publicación queda PENDIENTE de revisión. */
    @Transactional
    public Long publicar(Long proveedorId, PublicarRequest r) {
        exigirProveedorAprobado(proveedorId);
        Oferta o = new Oferta();
        o.setProveedorId(proveedorId);
        aplicar(o, r);
        o.setEstado(Estado.PENDIENTE);
        return ofertas.save(o).getId();
    }

    // ---- UPDATE ----

    /** El proveedor edita su propia oferta; al cambiar, vuelve a revisión del administrador. */
    @Transactional
    public OfertaDto actualizar(Long id, Long proveedorId, PublicarRequest r) {
        exigirProveedorAprobado(proveedorId);
        Oferta o = ofertas.findById(id).filter(x -> !x.isEliminada())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La oferta no existe."));
        if (!o.getProveedorId().equals(proveedorId))
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo puedes editar tus propias ofertas.");
        aplicar(o, r);
        o.setEstado(Estado.PENDIENTE);
        return OfertaDto.de(ofertas.save(o));
    }

    // ---- DELETE ----

    /** Eliminación lógica: el proveedor dueño o un administrador. El historial de compras se conserva. */
    @Transactional
    public void eliminar(Long id, Sesion sesion) {
        Oferta o = ofertas.findById(id).filter(x -> !x.isEliminada())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "La oferta no existe."));
        boolean esDueno = sesion.rol() == Rol.PROVEEDOR && sesion.id().equals(o.getProveedorId());
        if (!esDueno && sesion.rol() != Rol.ADMINISTRADOR)
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo puedes eliminar tus propias ofertas.");
        o.setEliminada(true);
        ofertas.save(o);
    }

    // ---- Moderación ----

    @Transactional(readOnly = true)
    public List<OfertaPendienteDto> pendientes() {
        List<Oferta> lista = ofertas.findByEstadoAndEliminadaFalseOrderByIdAsc(Estado.PENDIENTE);
        Map<Long, String> nombres = usuarios.nombres(
                lista.stream().map(Oferta::getProveedorId).collect(Collectors.toSet()));
        return lista.stream()
                .map(o -> new OfertaPendienteDto(OfertaDto.de(o),
                        nombres.getOrDefault(o.getProveedorId(), "Proveedor #" + o.getProveedorId())))
                .toList();
    }

    @Transactional
    public void resolver(Long id, Boolean aprobar) {
        if (aprobar == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Indica aprobar: true o false.");
        Oferta o = ofertas.findById(id).filter(x -> !x.isEliminada())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No encontrado."));
        o.setEstado(aprobar ? Estado.APROBADO : Estado.RECHAZADO);
        ofertas.save(o);
    }

    // ---- Validación compartida por crear y editar ----

    private void exigirProveedorAprobado(Long proveedorId) {
        UsuarioInfo u = usuarios.obtener(proveedorId);
        if (u == null || !"APROBADO".equals(u.estado()))
            throw new ApiException(HttpStatus.FORBIDDEN, "Tu cuenta aún no está aprobada.");
    }

    /** Valida el formulario y copia sus datos a la oferta (las reglas RN-02 y la vigencia máxima). */
    void aplicar(Oferta o, PublicarRequest r) {
        if (r == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Faltan datos.");
        String titulo = texto(r.titulo(), 3, "Título inválido (mínimo 3 caracteres).");
        String descripcion = texto(r.descripcion(), 10, "Descripción inválida (mínimo 10 caracteres).");
        String direccion = texto(r.direccion(), 5, "Dirección inválida (mínimo 5 caracteres).");
        if (r.categoria() == null || !Co2.CATEGORIAS.containsKey(r.categoria()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Categoría inválida.");
        if (r.precioOriginal() == null || r.precioOriginal() <= 0)
            throw new ApiException(HttpStatus.BAD_REQUEST, "El precio original debe ser mayor que 0.");
        if (r.stock() == null || r.stock() < 1)
            throw new ApiException(HttpStatus.BAD_REQUEST, "El stock debe ser al menos 1.");
        if (r.pesoKg() == null || !(r.pesoKg() > 0))
            throw new ApiException(HttpStatus.BAD_REQUEST, "El peso debe ser mayor que 0.");

        boolean enOferta = r.enOferta() == null || r.enOferta();
        int precioOferta = r.precioOriginal();
        Long vigencia = null;
        if (enOferta) {
            // RN-02: el precio de oferta debe ser mayor que 0 y menor que el original.
            if (r.precioOferta() == null || r.precioOferta() <= 0 || r.precioOferta() >= r.precioOriginal())
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "El precio de oferta debe ser mayor que 0 y menor que el precio original.");
            precioOferta = r.precioOferta();
            long ahora = System.currentTimeMillis();
            if (r.vigenciaMillis() == null || r.vigenciaMillis() <= ahora)
                throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha y hora de término deben ser futuras.");
            if (r.vigenciaMillis() > ahora + maxVigenciaDias * 86_400_000L)
                throw new ApiException(HttpStatus.BAD_REQUEST, "La vigencia máxima es de " + maxVigenciaDias + " días.");
            vigencia = r.vigenciaMillis();
        }

        o.setTitulo(titulo);
        o.setDescripcion(descripcion);
        o.setDireccion(direccion);
        o.setCategoria(r.categoria());
        o.setFactorCo2(Co2.factor(r.categoria()));
        o.setPrecioOriginal(r.precioOriginal());
        o.setPrecioOferta(precioOferta);
        o.setStock(r.stock());
        o.setPesoKg(r.pesoKg());
        o.setEnOferta(enOferta);
        o.setVigenciaMillis(vigencia);
        o.setLatitud(r.latitud());
        o.setLongitud(r.longitud());
        String foto = fotos.guardar(r.fotoBase64());
        if (foto != null) o.setFotoPath(foto); // si no se envía foto nueva, se conserva la anterior
    }

    private static String texto(String v, int min, String mensaje) {
        if (v == null || v.trim().length() < min) throw new ApiException(HttpStatus.BAD_REQUEST, mensaje);
        return v.trim();
    }
}
