package cl.costostock.ofertas.seed;

import cl.costostock.ofertas.model.Estado;
import cl.costostock.ofertas.model.Oferta;
import cl.costostock.ofertas.repo.OfertaRepository;
import cl.costostock.ofertas.service.Co2;
import cl.costostock.ofertas.service.UsuariosClient;
import cl.costostock.ofertas.service.UsuariosClient.UsuarioInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Catálogo de demostración. Necesita el id del proveedor demo, que vive en usuarios-service, así que
 * espera (en segundo plano) a que ese servicio esté listo. Renueva las ofertas vencidas o agotadas.
 */
@Component
public class SemillaDatos implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SemillaDatos.class);
    private static final String CORREO_PROVEEDOR = "proveedor@demo.cl";

    /** minutos == null: producto sin vencimiento (a precio normal). */
    private record Producto(String titulo, String descripcion, String categoria, int original, int oferta,
                            int stock, double pesoKg, Integer minutos, String direccion,
                            double lat, double lon, String foto) {}

    private static final List<Producto> PRODUCTOS = List.of(
            new Producto("Silla de oficina ergonómica", "Respaldo con soporte lumbar, caja con detalles de embalaje.", "Oficina", 79000, 45000, 8, 14.0, 8, "Av. Providencia 1234, Providencia", -33.4260, -70.6170, "builtin:producto_silla_oficina"),
            new Producto("Pack 4 sillas de comedor", "Madera de pino, stock de temporada anterior.", "Muebles", 120000, 69000, 6, 24.0, 300, "Av. Irarrázaval 2100, Ñuñoa", -33.4540, -70.6040, "builtin:producto_sillas_comedor"),
            new Producto("Mesa de comedor 6 personas", "Tablero de melamina 160x90 cm, desarmable.", "Muebles", 189000, 129000, 3, 38.0, 1440, "Av. Apoquindo 4500, Las Condes", -33.4130, -70.5820, "builtin:producto_mesa_comedor"),
            new Producto("Caja de fideos (12 un.)", "Fideos tallarín 400 g, caja con envase dañado.", "Abarrotes", 9600, 5400, 25, 4.8, 120, "Mercado Central, Santiago Centro", -33.4330, -70.6520, "builtin:producto_fideos"),
            new Producto("Estante metálico 5 repisas", "Resistente hasta 50 kg por repisa.", "Hogar y decoración", 45000, 29000, 10, 12.0, 45, "Av. Pajaritos 3000, Maipú", -33.5100, -70.7580, "builtin:producto_estante"),
            new Producto("Escritorio melamina 120 cm", "Producto a precio normal, sin vencimiento.", "Oficina", 59000, 59000, 5, 22.0, null, "Av. Vicuña Mackenna 800, Santiago Centro", -33.4480, -70.6300, "builtin:producto_escritorio"),
            new Producto("Mesa de centro", "Producto a precio normal, sin vencimiento.", "Muebles", 42000, 42000, 7, 11.0, null, "Av. Los Leones 600, Providencia", -33.4290, -70.6000, "builtin:producto_mesa_centro"),
            new Producto("Arroz grado 1 (saco 10 kg)", "Producto a precio normal, sin vencimiento.", "Abarrotes", 12900, 12900, 30, 10.0, null, "Av. Grecia 1500, Ñuñoa", -33.4650, -70.5800, "builtin:producto_arroz")
    );

    private final OfertaRepository repo;
    private final UsuariosClient usuarios;
    private final boolean sembrar;

    public SemillaDatos(OfertaRepository repo, UsuariosClient usuarios,
                        @Value("${costostock.seed-demo:true}") boolean sembrar) {
        this.repo = repo;
        this.usuarios = usuarios;
        this.sembrar = sembrar;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!sembrar) return;
        Thread hilo = new Thread(this::intentar, "semilla-ofertas");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void intentar() {
        for (int i = 0; i < 60; i++) {
            try {
                UsuarioInfo proveedor = usuarios.porCorreo(CORREO_PROVEEDOR);
                if (proveedor != null) {
                    sembrar(proveedor.id());
                    log.info("Catálogo de demostración listo.");
                    return;
                }
            } catch (Exception e) {
                // usuarios-service aún está arrancando: se reintenta
            }
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("No se pudo cargar el catálogo de demostración: usuarios-service no respondió.");
    }

    private void sembrar(Long proveedorId) {
        long ahora = System.currentTimeMillis();
        for (Producto p : PRODUCTOS) {
            Long vigencia = p.minutos() == null ? null : ahora + p.minutos() * 60_000L;
            Oferta existente = repo.findByTituloAndProveedorId(p.titulo(), proveedorId).orElse(null);
            if (existente == null) {
                Oferta o = new Oferta();
                o.setProveedorId(proveedorId);
                o.setTitulo(p.titulo());
                o.setDescripcion(p.descripcion());
                o.setCategoria(p.categoria());
                o.setPrecioOriginal(p.original());
                o.setPrecioOferta(p.oferta());
                o.setStock(p.stock());
                o.setPesoKg(p.pesoKg());
                o.setFactorCo2(Co2.factor(p.categoria()));
                o.setVigenciaMillis(vigencia);
                o.setDireccion(p.direccion());
                o.setLatitud(p.lat());
                o.setLongitud(p.lon());
                o.setFotoPath(p.foto());
                o.setEnOferta(p.minutos() != null);
                o.setEstado(Estado.APROBADO);
                repo.save(o);
            } else {
                boolean vencida = existente.getVigenciaMillis() != null && existente.getVigenciaMillis() < ahora;
                if (vencida || existente.getStock() == 0 || existente.isEliminada()) {
                    existente.setVigenciaMillis(vigencia);
                    existente.setStock(p.stock());
                    existente.setEliminada(false);
                    repo.save(existente);
                }
            }
        }
    }
}
