package cl.costostock.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Rol { COMPRADOR, PROVEEDOR, ADMINISTRADOR }

/** Estado de aprobación (lo decide el administrador). */
enum class Estado { PENDIENTE, APROBADO, RECHAZADO }

@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val passwordHash: String,
    val rol: Rol,
    val estado: Estado = Estado.APROBADO
)

@Entity(
    tableName = "ofertas",
    foreignKeys = [ForeignKey(
        entity = Usuario::class,
        parentColumns = ["id"],
        childColumns = ["proveedorId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("proveedorId")]
)
data class Oferta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val fotoPath: String?,
    /** true = oferta con precio rebajado y tiempo limitado; false = producto a precio normal. */
    val enOferta: Boolean = true,
    val estado: Estado = Estado.PENDIENTE
)

@Entity(
    tableName = "compras",
    foreignKeys = [
        ForeignKey(Usuario::class, ["id"], ["compradorId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Oferta::class, ["id"], ["ofertaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [
        Index("compradorId"),
        Index("ofertaId"),
        Index(value = ["codigoVoucher"], unique = true) // RN-04: código irrepetible
    ]
)
data class Compra(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    @Embedded val compra: Compra,
    val titulo: String,
    val direccion: String
)

data class OfertaPendiente(
    @Embedded val oferta: Oferta,
    val proveedorNombre: String
)

data class Metricas(val unidades: Int, val ingresos: Long, val co2: Double)
