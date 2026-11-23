package cl.costostock.ofertas.service;

import cl.costostock.ofertas.dto.Dtos.PublicarRequest;
import cl.costostock.ofertas.error.ApiException;
import cl.costostock.ofertas.repo.CompraRepository;
import cl.costostock.ofertas.repo.OfertaRepository;
import cl.costostock.ofertas.service.UsuariosClient.UsuarioInfo;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Reglas de negocio de las ofertas, con repositorios y cliente de usuarios simulados (mocks). */
class OfertaServiceTest {
    private final OfertaRepository ofertas = Mockito.mock(OfertaRepository.class);
    private final CompraRepository compras = Mockito.mock(CompraRepository.class);
    private final UsuariosClient usuarios = Mockito.mock(UsuariosClient.class);
    private final FotoStorage fotos = Mockito.mock(FotoStorage.class);
    private final OfertaService service = new OfertaService(ofertas, compras, usuarios, fotos, 7);

    private static PublicarRequest oferta(Integer original, Integer oferta, Long vigencia) {
        return new PublicarRequest("Silla nueva", "Silla de oficina en excelente estado", "Oficina",
                original, oferta, 5, 10.0, vigencia, "Av. Siempre Viva 123", null, null, true, null);
    }

    private void proveedor(String estado) {
        when(usuarios.obtener(1L)).thenReturn(new UsuarioInfo(1L, "Pedro", "p@x.cl", "PROVEEDOR", estado));
    }

    @Test
    void proveedorPendienteNoPuedePublicar() {
        proveedor("PENDIENTE");
        ApiException e = assertThrows(ApiException.class,
                () -> service.publicar(1L, oferta(1000, 500, System.currentTimeMillis() + 3_600_000L)));
        assertEquals(403, e.getStatus().value());
    }

    @Test
    void precioDeOfertaDebeSerMenorQueElOriginal() {
        proveedor("APROBADO");
        assertThrows(ApiException.class,
                () -> service.publicar(1L, oferta(1000, 1000, System.currentTimeMillis() + 3_600_000L)));
    }

    @Test
    void fechaDeTerminoDebeSerFuturaYMaximo7Dias() {
        proveedor("APROBADO");
        assertThrows(ApiException.class, () -> service.publicar(1L, oferta(1000, 500, System.currentTimeMillis() - 1000)));
        assertThrows(ApiException.class,
                () -> service.publicar(1L, oferta(1000, 500, System.currentTimeMillis() + 8L * 86_400_000L)));
    }

    @Test
    void publicacionValidaQuedaPendiente() {
        proveedor("APROBADO");
        when(ofertas.save(any())).thenAnswer(i -> {
            var o = (cl.costostock.ofertas.model.Oferta) i.getArgument(0);
            o.setId(42L);
            return o;
        });
        Long id = service.publicar(1L, oferta(1000, 500, System.currentTimeMillis() + 3_600_000L));
        assertEquals(42L, id);
    }
}
