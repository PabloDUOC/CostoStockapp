package cl.costostock.ofertas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "ofertas", indexes = @Index(name = "idx_ofertas_proveedor", columnList = "proveedor_id"))
public class Oferta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Id del proveedor en usuarios-service (cada microservicio tiene su propia base de datos). */
    @Column(name = "proveedor_id", nullable = false)
    private Long proveedorId;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false, length = 60)
    private String categoria;

    @Column(name = "precio_original", nullable = false)
    private int precioOriginal;

    @Column(name = "precio_oferta", nullable = false)
    private int precioOferta;

    @Column(nullable = false)
    private int stock;

    @Column(name = "peso_kg", nullable = false)
    private double pesoKg;

    @Column(name = "factor_co2", nullable = false)
    private double factorCo2;

    /** null = producto sin fecha de vencimiento (fuera de oferta). */
    @Column(name = "vigencia_millis")
    private Long vigenciaMillis;

    @Column(nullable = false, length = 250)
    private String direccion;

    private Double latitud;

    private Double longitud;

    @Column(name = "foto_path", length = 250)
    private String fotoPath;

    @Column(name = "en_oferta", nullable = false)
    private boolean enOferta = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado = Estado.PENDIENTE;

    /** Eliminación lógica: se conserva para que el historial de compras siga mostrando el producto. */
    @Column(nullable = false)
    private boolean eliminada = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProveedorId() { return proveedorId; }
    public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public int getPrecioOriginal() { return precioOriginal; }
    public void setPrecioOriginal(int precioOriginal) { this.precioOriginal = precioOriginal; }
    public int getPrecioOferta() { return precioOferta; }
    public void setPrecioOferta(int precioOferta) { this.precioOferta = precioOferta; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public double getPesoKg() { return pesoKg; }
    public void setPesoKg(double pesoKg) { this.pesoKg = pesoKg; }
    public double getFactorCo2() { return factorCo2; }
    public void setFactorCo2(double factorCo2) { this.factorCo2 = factorCo2; }
    public Long getVigenciaMillis() { return vigenciaMillis; }
    public void setVigenciaMillis(Long vigenciaMillis) { this.vigenciaMillis = vigenciaMillis; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
    public String getFotoPath() { return fotoPath; }
    public void setFotoPath(String fotoPath) { this.fotoPath = fotoPath; }
    public boolean isEnOferta() { return enOferta; }
    public void setEnOferta(boolean enOferta) { this.enOferta = enOferta; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }
    public boolean isEliminada() { return eliminada; }
    public void setEliminada(boolean eliminada) { this.eliminada = eliminada; }
}
