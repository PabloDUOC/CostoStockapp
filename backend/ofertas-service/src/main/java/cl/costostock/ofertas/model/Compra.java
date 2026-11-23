package cl.costostock.ofertas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "compras",
        uniqueConstraints = @UniqueConstraint(name = "uk_compras_voucher", columnNames = "codigo_voucher"),
        indexes = {
                @Index(name = "idx_compras_comprador", columnList = "comprador_id"),
                @Index(name = "idx_compras_oferta", columnList = "oferta_id")
        })
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id del comprador en usuarios-service. */
    @Column(name = "comprador_id", nullable = false)
    private Long compradorId;

    @Column(name = "oferta_id", nullable = false)
    private Long ofertaId;

    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false)
    private long total;

    @Column(name = "co2_evitado", nullable = false)
    private double co2Evitado;

    /** RN-04: cada compra tiene un código de voucher irrepetible. */
    @Column(name = "codigo_voucher", nullable = false, length = 20)
    private String codigoVoucher;

    @Column(name = "fecha_millis", nullable = false)
    private long fechaMillis;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCompradorId() { return compradorId; }
    public void setCompradorId(Long compradorId) { this.compradorId = compradorId; }
    public Long getOfertaId() { return ofertaId; }
    public void setOfertaId(Long ofertaId) { this.ofertaId = ofertaId; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public double getCo2Evitado() { return co2Evitado; }
    public void setCo2Evitado(double co2Evitado) { this.co2Evitado = co2Evitado; }
    public String getCodigoVoucher() { return codigoVoucher; }
    public void setCodigoVoucher(String codigoVoucher) { this.codigoVoucher = codigoVoucher; }
    public long getFechaMillis() { return fechaMillis; }
    public void setFechaMillis(long fechaMillis) { this.fechaMillis = fechaMillis; }
}
