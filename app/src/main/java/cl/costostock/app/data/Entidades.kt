package cl.costostock.app.data

import androidx.room.Entity

enum class Rol { COMPRADOR, PROVEEDOR, ADMINISTRADOR }

/** Estado de aprobación (lo decide el administrador). */
enum class Estado { PENDIENTE, APROBADO, RECHAZADO }

// ---------------------------------------------------------------------------------------------
// Modelos que vienen del servidor (AWS EC2). Son clases simples: la base de datos de usuarios,
// ofertas y compras vive en el servidor; en el teléfono solo se guardan los favoritos (Room).
// ---------------------------------------------------------------------------------------------

data class Usuario(
    val id: Long = 0,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val estado: Estado = Estado.APROBADO
)

data class Oferta(
    val id: Long = 0,
    val proveedorId: Long,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val pesoKg: Double,
    val factorCo2: Double,
    /** null = producto sin fecha de vencimiento (publicación fuera de oferta). */
    val vigenciaMillis: Long?,
    val direccion: String,
    val latitud: Double?,
    val longitud: Double?,
    /** Ruta de la foto: archivo local (al publicar), "/uploads/..." (servidor) o "builtin:..." (catálogo de demo). */
    val fotoPath: String?,
    /** true = oferta con precio rebajado y tiempo limitado; false = producto a precio normal. */
    val enOferta: Boolean = true,
    val estado: Estado = Estado.PENDIENTE
)

data class Compra(
    val id: Long = 0,
    val compradorId: Long,
    val ofertaId: Long,
    val cantidad: Int,
    val total: Long,
    val co2Evitado: Double,
    val codigoVoucher: String,
    val fechaMillis: Long
)

/** Compra con datos de la oferta para el historial y el voucher. */
data class CompraDetalle(
    val compra: Compra,
    val titulo: String,
    val direccion: String
)

data class OfertaPendiente(
    val oferta: Oferta,
    val proveedorNombre: String
)

data class Metricas(val unidades: Int, val ingresos: Long, val co2: Double)

// ---------------------------------------------------------------------------------------------
// Única tabla local (Room): favoritos del comprador. Se guarda una copia de los datos básicos del
// producto para poder mostrar la lista aunque no haya conexión con el servidor.
// ---------------------------------------------------------------------------------------------

@Entity(tableName = "favoritos", primaryKeys = ["usuarioId", "ofertaId"])
data class Favorito(
    val usuarioId: Long,
    val ofertaId: Long,
    val titulo: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val enOferta: Boolean,
    val fotoPath: String?,
    val fechaMillis: Long
)

/** Un favorito junto con el estado actual del producto en el servidor (null = aún no se sabe). */
data class FavoritoItem(
    val favorito: Favorito,
    val vivo: Oferta?,
    /** true si ya se consultó al servidor; si vivo es null y consultado es true, el producto ya no está publicado. */
    val consultado: Boolean
)
