package cl.costostock.app.data

import cl.costostock.app.util.Co2
import cl.costostock.app.util.Seguridad

/** Catálogo ficticio (solo datos de prueba). Las ofertas vencidas se renuevan al abrir la app. */
object SemillaDatos {
    const val CORREO_COMPRADOR = "comprador@demo.cl"
    const val CORREO_PROVEEDOR = "proveedor@demo.cl"
    const val CORREO_ADMIN = "admin@demo.cl"
    const val PASSWORD_DEMO = "demo123"

    /** minutos == null → producto sin vencimiento (fuera de oferta: oferta == original). */
    private data class Def(
        val titulo: String, val desc: String, val cat: String, val original: Int, val oferta: Int,
        val stock: Int, val peso: Double, val minutos: Long?, val dir: String, val lat: Double, val lon: Double,
        val fotoPath: String
    ) { val enOferta get() = minutos != null }

    private val defs = listOf(
        Def("Silla de oficina ergonómica", "Respaldo con soporte lumbar, caja con detalles de embalaje.", "Oficina", 79000, 45000, 8, 14.0, 8, "Av. Providencia 1234, Providencia", -33.4260, -70.6170, "builtin:producto_silla_oficina"),
        Def("Pack 4 sillas de comedor", "Madera de pino, stock de temporada anterior.", "Muebles", 120000, 69000, 6, 24.0, 300, "Av. Irarrázaval 2100, Ñuñoa", -33.4540, -70.6040, "builtin:producto_sillas_comedor"),
        Def("Mesa de comedor 6 personas", "Tablero de melamina 160x90 cm, desarmable.", "Muebles", 189000, 129000, 3, 38.0, 1440, "Av. Apoquindo 4500, Las Condes", -33.4130, -70.5820, "builtin:producto_mesa_comedor"),
        Def("Caja de fideos (12 un.)", "Fideos tallarín 400 g, caja con envase dañado.", "Abarrotes", 9600, 5400, 25, 4.8, 120, "Mercado Central, Santiago Centro", -33.4330, -70.6520, "builtin:producto_fideos"),
        Def("Estante metálico 5 repisas", "Resistente hasta 50 kg por repisa.", "Hogar y decoración", 45000, 29000, 10, 12.0, 45, "Av. Pajaritos 3000, Maipú", -33.5100, -70.7580, "builtin:producto_estante"),
        Def("Escritorio melamina 120 cm", "Producto a precio normal, sin vencimiento.", "Oficina", 59000, 59000, 5, 22.0, null, "Av. Vicuña Mackenna 800, Santiago Centro", -33.4480, -70.6300, "builtin:producto_escritorio"),
        Def("Mesa de centro", "Producto a precio normal, sin vencimiento.", "Muebles", 42000, 42000, 7, 11.0, null, "Av. Los Leones 600, Providencia", -33.4290, -70.6000, "builtin:producto_mesa_centro"),
        Def("Arroz grado 1 (saco 10 kg)", "Producto a precio normal, sin vencimiento.", "Abarrotes", 12900, 12900, 30, 10.0, null, "Av. Grecia 1500, Ñuñoa", -33.4650, -70.5800, "builtin:producto_arroz")
    )

    suspend fun sembrar(usuarios: UsuarioDao, ofertas: OfertaDao) {
        val ahora = System.currentTimeMillis()
        if (usuarios.porCorreo(CORREO_COMPRADOR) == null)
            usuarios.insertar(Usuario(nombre = "Camila Comprador", correo = CORREO_COMPRADOR, passwordHash = Seguridad.hash(PASSWORD_DEMO), rol = Rol.COMPRADOR))
        if (usuarios.porCorreo(CORREO_ADMIN) == null)
            usuarios.insertar(Usuario(nombre = "Administrador", correo = CORREO_ADMIN, passwordHash = Seguridad.hash(PASSWORD_DEMO), rol = Rol.ADMINISTRADOR))
        val proveedorId = usuarios.porCorreo(CORREO_PROVEEDOR)?.id
            ?: usuarios.insertar(Usuario(nombre = "Muebles y Abarrotes Don Pedro", correo = CORREO_PROVEEDOR, passwordHash = Seguridad.hash(PASSWORD_DEMO), rol = Rol.PROVEEDOR))

        for (d in defs) {
            val vigencia = d.minutos?.let { ahora + it * 60_000 }
            val existente = ofertas.buscar(d.titulo, proveedorId)
            if (existente == null) {
                ofertas.insertar(
                    Oferta(
                        proveedorId = proveedorId, titulo = d.titulo, descripcion = d.desc, categoria = d.cat,
                        precioOriginal = d.original, precioOferta = d.oferta, stock = d.stock, pesoKg = d.peso,
                        factorCo2 = Co2.factor(d.cat), vigenciaMillis = vigencia, direccion = d.dir,
                        latitud = d.lat, longitud = d.lon, fotoPath = d.fotoPath,
                        enOferta = d.enOferta, estado = Estado.APROBADO
                    )
                )
            } else {
                val vencida = existente.vigenciaMillis != null && existente.vigenciaMillis < ahora
                val renovar = vencida || existente.stock == 0
                val fotoPath = existente.fotoPath ?: d.fotoPath
                if (renovar || fotoPath != existente.fotoPath) {
                    ofertas.actualizar(
                        existente.copy(
                            vigenciaMillis = if (renovar) vigencia else existente.vigenciaMillis,
                            stock = if (renovar) d.stock else existente.stock,
                            fotoPath = fotoPath
                        )
                    )
                }
            }
        }
    }
}
