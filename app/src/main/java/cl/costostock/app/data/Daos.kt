package cl.costostock.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(usuario: Usuario): Long

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun porCorreo(correo: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun porId(id: Long): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observar(id: Long): Flow<Usuario?>

    @Query("SELECT * FROM usuarios WHERE rol = 'PROVEEDOR' AND estado = 'PENDIENTE' ORDER BY id")
    fun observarProveedoresPendientes(): Flow<List<Usuario>>

    @Query("UPDATE usuarios SET estado = :estado WHERE id = :id")
    suspend fun cambiarEstado(id: Long, estado: Estado)
}

@Dao
interface OfertaDao {
    @Query("SELECT * FROM ofertas WHERE stock > 0 AND estado = 'APROBADO'")
    fun observarAprobadasConStock(): Flow<List<Oferta>>

    @Query(
        "SELECT o.*, u.nombre AS proveedorNombre FROM ofertas o " +
            "INNER JOIN usuarios u ON u.id = o.proveedorId WHERE o.estado = 'PENDIENTE' ORDER BY o.id"
    )
    fun observarPendientes(): Flow<List<OfertaPendiente>>

    @Query("UPDATE ofertas SET estado = :estado WHERE id = :id")
    suspend fun cambiarEstado(id: Long, estado: Estado)

    @Query("SELECT * FROM ofertas WHERE id = :id")
    fun observar(id: Long): Flow<Oferta?>

    @Query("SELECT * FROM ofertas WHERE id = :id")
    suspend fun obtener(id: Long): Oferta?

    @Query("SELECT * FROM ofertas WHERE proveedorId = :proveedorId ORDER BY id DESC")
    fun observarDeProveedor(proveedorId: Long): Flow<List<Oferta>>

    @Query("SELECT * FROM ofertas WHERE titulo = :titulo AND proveedorId = :proveedorId LIMIT 1")
    suspend fun buscar(titulo: String, proveedorId: Long): Oferta?

    @Insert
    suspend fun insertar(oferta: Oferta): Long

    @Update
    suspend fun actualizar(oferta: Oferta)

    /** Descuenta stock solo si alcanza, está aprobada y sigue vigente (RN-01, RN-03). Devuelve filas afectadas. */
    @Query(
        "UPDATE ofertas SET stock = stock - :cantidad " +
            "WHERE id = :id AND stock >= :cantidad AND estado = 'APROBADO' " +
            "AND (vigenciaMillis IS NULL OR vigenciaMillis > :ahora)"
    )
    suspend fun descontarStock(id: Long, cantidad: Int, ahora: Long): Int
}

@Dao
interface CompraDao {
    @Insert
    suspend fun insertar(compra: Compra): Long

    @Query("SELECT COUNT(*) FROM compras WHERE codigoVoucher = :codigo")
    suspend fun contarCodigo(codigo: String): Int

    @Query(
        "SELECT c.*, o.titulo AS titulo, o.direccion AS direccion FROM compras c " +
            "INNER JOIN ofertas o ON o.id = c.ofertaId " +
            "WHERE c.compradorId = :compradorId ORDER BY c.fechaMillis DESC"
    )
    fun observarDeComprador(compradorId: Long): Flow<List<CompraDetalle>>

    @Query(
        "SELECT c.*, o.titulo AS titulo, o.direccion AS direccion FROM compras c " +
            "INNER JOIN ofertas o ON o.id = c.ofertaId WHERE c.id = :id"
    )
    fun observar(id: Long): Flow<CompraDetalle?>

    @Query("SELECT COALESCE(SUM(co2Evitado), 0.0) FROM compras WHERE compradorId = :compradorId")
    fun co2Total(compradorId: Long): Flow<Double>

    /** RN-07: métricas solo de las ofertas del proveedor indicado. */
    @Query(
        "SELECT COALESCE(SUM(c.cantidad), 0) AS unidades, " +
            "COALESCE(SUM(c.total), 0) AS ingresos, " +
            "COALESCE(SUM(c.co2Evitado), 0.0) AS co2 " +
            "FROM compras c INNER JOIN ofertas o ON o.id = c.ofertaId WHERE o.proveedorId = :proveedorId"
    )
    fun metricasProveedor(proveedorId: Long): Flow<Metricas>
}
