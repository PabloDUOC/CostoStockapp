package cl.costostock.app.data

import androidx.room.withTransaction
import cl.costostock.app.util.Co2
import cl.costostock.app.util.Seguridad
import kotlinx.coroutines.flow.Flow

class CorreoDuplicadoException : Exception("Correo ya registrado")

sealed interface CompraResultado {
    data class Exito(val compraId: Long) : CompraResultado
    data class Error(val mensaje: String) : CompraResultado
}

/** Única fuente de datos de la app; los ViewModels no tocan Room directamente. */
class Repositorio(private val db: AppDatabase) {
    private val usuarios = db.usuarioDao()
    private val ofertas = db.ofertaDao()
    private val compras = db.compraDao()

    // --- Cuentas (RF-01, RF-02, RN-06) ---
    suspend fun registrar(nombre: String, correo: String, password: String, rol: Rol): Usuario {
        val correoNorm = correo.trim().lowercase()
        if (usuarios.porCorreo(correoNorm) != null) throw CorreoDuplicadoException()
        // Los proveedores quedan pendientes hasta que un administrador los apruebe.
        val estado = if (rol == Rol.PROVEEDOR) Estado.PENDIENTE else Estado.APROBADO
        val base = Usuario(nombre = nombre.trim(), correo = correoNorm, passwordHash = Seguridad.hash(password), rol = rol, estado = estado)
        val id = try {
            usuarios.insertar(base)
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            throw CorreoDuplicadoException()
        }
        return base.copy(id = id)
    }

    suspend fun iniciarSesion(correo: String, password: String): Usuario? {
        val u = usuarios.porCorreo(correo.trim().lowercase()) ?: return null
        return if (u.passwordHash == Seguridad.hash(password)) u else null
    }

    // --- Catálogo ---
    fun ofertasConStock(): Flow<List<Oferta>> = ofertas.observarAprobadasConStock()
    fun oferta(id: Long): Flow<Oferta?> = ofertas.observar(id)
    fun ofertasDe(proveedorId: Long): Flow<List<Oferta>> = ofertas.observarDeProveedor(proveedorId)
    fun metricas(proveedorId: Long): Flow<Metricas> = compras.metricasProveedor(proveedorId)
    /** RN-07: solo proveedores aprobados publican; la publicación queda pendiente de revisión. */
    suspend fun publicar(oferta: Oferta): Long {
        val p = usuarios.porId(oferta.proveedorId)
        require(p != null && p.rol == Rol.PROVEEDOR && p.estado == Estado.APROBADO) { "Proveedor no aprobado" }
        return ofertas.insertar(oferta.copy(estado = Estado.PENDIENTE))
    }

    fun usuario(id: Long): Flow<Usuario?> = usuarios.observar(id)

    // --- Moderación del administrador ---
    fun proveedoresPendientes(): Flow<List<Usuario>> = usuarios.observarProveedoresPendientes()
    fun ofertasPendientes(): Flow<List<OfertaPendiente>> = ofertas.observarPendientes()
    suspend fun resolverProveedor(id: Long, aprobar: Boolean) =
        usuarios.cambiarEstado(id, if (aprobar) Estado.APROBADO else Estado.RECHAZADO)
    suspend fun resolverOferta(id: Long, aprobar: Boolean) =
        ofertas.cambiarEstado(id, if (aprobar) Estado.APROBADO else Estado.RECHAZADO)

    // --- Compras ---
    fun comprasDe(compradorId: Long): Flow<List<CompraDetalle>> = compras.observarDeComprador(compradorId)
    fun compra(id: Long): Flow<CompraDetalle?> = compras.observar(id)
    fun co2Total(compradorId: Long): Flow<Double> = compras.co2Total(compradorId)

    /**
     * RF-10 / RNF-08: descuento de stock + registro de la compra en UNA transacción.
     * Si algo falla, no queda ni stock descontado ni compra a medias.
     */
    suspend fun comprar(compradorId: Long, ofertaId: Long, cantidad: Int): CompraResultado {
        val ahora = System.currentTimeMillis()
        return try {
            db.withTransaction {
                val oferta = ofertas.obtener(ofertaId)
                    ?: return@withTransaction CompraResultado.Error("La oferta ya no existe.")
                if (oferta.estado != Estado.APROBADO)
                    return@withTransaction CompraResultado.Error("El producto no está disponible.")
                if (oferta.vigenciaMillis != null && oferta.vigenciaMillis <= ahora)
                    return@withTransaction CompraResultado.Error("La oferta ya venció.")
                if (cantidad < 1)
                    return@withTransaction CompraResultado.Error("Elige al menos 1 unidad.")
                if (ofertas.descontarStock(ofertaId, cantidad, ahora) == 0) {
                    val msg = if (oferta.stock <= 0) "Lo sentimos, el stock se agotó."
                    else "Solo quedan ${oferta.stock} unidades disponibles."
                    return@withTransaction CompraResultado.Error(msg)
                }
                var codigo = Seguridad.codigoVoucher()
                while (compras.contarCodigo(codigo) > 0) codigo = Seguridad.codigoVoucher()
                val id = compras.insertar(
                    Compra(
                        compradorId = compradorId,
                        ofertaId = ofertaId,
                        cantidad = cantidad,
                        total = oferta.precioOferta.toLong() * cantidad,
                        co2Evitado = Co2.evitado(oferta.pesoKg, cantidad, oferta.factorCo2),
                        codigoVoucher = codigo,
                        fechaMillis = ahora
                    )
                )
                CompraResultado.Exito(id)
            }
        } catch (e: Exception) {
            CompraResultado.Error("No se pudo completar la compra. Intenta nuevamente.")
        }
    }

    // --- Catálogo ficticio precargado ---
    suspend fun sembrar() = SemillaDatos.sembrar(usuarios, ofertas)
}
