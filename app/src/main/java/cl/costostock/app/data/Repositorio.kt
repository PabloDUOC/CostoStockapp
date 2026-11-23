package cl.costostock.app.data

import cl.costostock.app.data.remote.ActualizarPerfilRequest
import cl.costostock.app.data.remote.ApiService
import cl.costostock.app.data.remote.CompraRequest
import cl.costostock.app.data.remote.ErrorApi
import cl.costostock.app.data.remote.LoginRequest
import cl.costostock.app.data.remote.PublicarRequest
import cl.costostock.app.data.remote.RegistroRequest
import cl.costostock.app.data.remote.ResolverRequest
import cl.costostock.app.data.remote.TokenStore
import cl.costostock.app.util.Imagenes
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class CorreoDuplicadoException : Exception("Correo ya registrado")

/** No hay conexión con el servidor (sin internet, servidor apagado o URL mal configurada). */
class SinConexionException : Exception("No se pudo conectar con el servidor. Revisa tu conexión a internet.")

/** El servidor respondió con un error; [message] es el texto que puede ver el usuario. */
class ApiException(mensaje: String, val codigoHttp: Int) : Exception(mensaje)

sealed interface CompraResultado {
    data class Exito(val compraId: Long) : CompraResultado
    data class Error(val mensaje: String) : CompraResultado
}

/**
 * Única fuente de datos de la app; los ViewModels no conocen ni Retrofit ni Room.
 *  - Usuarios, ofertas y compras: servidor en AWS EC2 (API REST).
 *  - Favoritos: base de datos local Room (se mantienen en el teléfono).
 *
 * Las lecturas siguen siendo Flow: se consultan al servidor cada [INTERVALO_MS] mientras la pantalla
 * las observa, y de inmediato después de una acción (comprar, publicar, aprobar...).
 */
class Repositorio(
    private val api: ApiService,
    private val tokens: TokenStore,
    private val favoritoDao: FavoritoDao
) {
    private val gson = Gson()
    private val refresco = MutableStateFlow(0)

    /** Fuerza una nueva consulta inmediata de todos los datos que se están observando. */
    fun refrescar() = refresco.update { it + 1 }

    // --- Utilidades de red ---
    private suspend fun <T> llamar(bloque: suspend () -> T): T = try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val texto = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val error = runCatching { gson.fromJson(texto, ErrorApi::class.java) }.getOrNull()
        if (error?.codigo == "CORREO_DUPLICADO") throw CorreoDuplicadoException()
        throw ApiException(error?.mensaje ?: "Error del servidor (${e.code()}).", e.code())
    } catch (e: Exception) {
        throw SinConexionException()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> sondeo(cargar: suspend () -> T): Flow<T> = refresco.flatMapLatest {
        flow {
            while (true) {
                val resultado = try {
                    Result.success(cargar())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e) // sin conexión: se conservan los últimos datos y se reintenta
                }
                if (resultado.isSuccess) emit(resultado.getOrThrow())
                delay(INTERVALO_MS)
            }
        }
    }

    // --- Cuentas (RF-01, RF-02, RN-06) ---
    suspend fun registrar(nombre: String, correo: String, password: String, rol: Rol): Usuario {
        val r = llamar { api.registro(RegistroRequest(nombre.trim(), correo.trim().lowercase(), password, rol)) }
        tokens.token = r.token
        return r.usuario
    }

    /** Devuelve el usuario, o null si el correo o la contraseña son incorrectos. */
    suspend fun iniciarSesion(correo: String, password: String): Usuario? = try {
        val r = llamar { api.login(LoginRequest(correo.trim().lowercase(), password)) }
        tokens.token = r.token
        r.usuario
    } catch (e: ApiException) {
        if (e.codigoHttp == 401) null else throw e
    }

    fun usuario(@Suppress("UNUSED_PARAMETER") id: Long): Flow<Usuario?> = sondeo { api.yo() }

    // --- Catálogo (se puede consultar sin cuenta) ---
    fun ofertasConStock(): Flow<List<Oferta>> = sondeo { api.ofertas() }

    fun oferta(id: Long): Flow<Oferta?> = sondeo {
        try {
            api.oferta(id)
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 404) null else throw e
        }
    }

    /** UPDATE del perfil: nombre y, opcionalmente, contraseña (hay que indicar la actual). */
    suspend fun actualizarPerfil(nombre: String, passwordActual: String?, passwordNueva: String?): Usuario =
        llamar { api.actualizarPerfil(ActualizarPerfilRequest(nombre.trim(), passwordActual, passwordNueva)) }

    // --- Proveedor ---
    fun ofertasDe(@Suppress("UNUSED_PARAMETER") proveedorId: Long): Flow<List<Oferta>> = sondeo { api.misOfertas() }
    fun metricas(@Suppress("UNUSED_PARAMETER") proveedorId: Long): Flow<Metricas> = sondeo { api.misMetricas() }

    /** Datos del formulario de una oferta. La foto solo se envía si es un archivo nuevo del teléfono. */
    private suspend fun cuerpoOferta(oferta: Oferta): PublicarRequest {
        val fotoBase64 = oferta.fotoPath?.let { ruta ->
            withContext(Dispatchers.IO) { Imagenes.jpegBase64(ruta) }
        }
        return PublicarRequest(
            titulo = oferta.titulo, descripcion = oferta.descripcion, categoria = oferta.categoria,
            precioOriginal = oferta.precioOriginal, precioOferta = oferta.precioOferta, stock = oferta.stock,
            pesoKg = oferta.pesoKg, vigenciaMillis = oferta.vigenciaMillis, direccion = oferta.direccion,
            latitud = oferta.latitud, longitud = oferta.longitud, enOferta = oferta.enOferta,
            fotoBase64 = fotoBase64
        )
    }

    /** Consulta puntual de una oferta (para cargar el formulario de edición). */
    suspend fun ofertaUnica(id: Long): Oferta? = try {
        llamar { api.oferta(id) }
    } catch (e: ApiException) {
        if (e.codigoHttp == 404) null else throw e
    }

    /** CREATE. RN-07: solo proveedores aprobados publican; la publicación queda pendiente de revisión. */
    suspend fun publicar(oferta: Oferta): Long {
        val cuerpo = cuerpoOferta(oferta)
        val r = llamar { api.publicar(cuerpo) }
        refrescar()
        return r.id
    }

    /** UPDATE. Al editarla, la oferta vuelve a revisión del administrador. */
    suspend fun actualizarOferta(id: Long, oferta: Oferta) {
        val cuerpo = cuerpoOferta(oferta)
        llamar { api.actualizarOferta(id, cuerpo) }
        refrescar()
    }

    /** DELETE (lógico): la oferta desaparece del catálogo pero el historial de compras se conserva. */
    suspend fun eliminarOferta(id: Long) {
        llamar { api.eliminarOferta(id) }
        refrescar()
    }

    // --- Moderación del administrador ---
    fun proveedoresPendientes(): Flow<List<Usuario>> = sondeo { api.proveedoresPendientes() }
    fun ofertasPendientes(): Flow<List<OfertaPendiente>> = sondeo { api.ofertasPendientes() }

    suspend fun resolverProveedor(id: Long, aprobar: Boolean) {
        llamar { api.resolverProveedor(id, ResolverRequest(aprobar)) }
        refrescar()
    }

    suspend fun resolverOferta(id: Long, aprobar: Boolean) {
        llamar { api.resolverOferta(id, ResolverRequest(aprobar)) }
        refrescar()
    }

    // --- Compras ---
    fun comprasDe(@Suppress("UNUSED_PARAMETER") compradorId: Long): Flow<List<CompraDetalle>> = sondeo { api.compras() }
    fun compra(id: Long): Flow<CompraDetalle?> = sondeo { api.compra(id) }
    fun co2Total(@Suppress("UNUSED_PARAMETER") compradorId: Long): Flow<Double> = sondeo { api.co2Total().total }

    /**
     * RF-10 / RNF-08: el servidor descuenta el stock y registra la compra en UNA transacción.
     * Si algo falla, no queda ni stock descontado ni compra a medias.
     */
    suspend fun comprar(@Suppress("UNUSED_PARAMETER") compradorId: Long, ofertaId: Long, cantidad: Int): CompraResultado =
        try {
            val r = llamar { api.comprar(CompraRequest(ofertaId, cantidad)) }
            refrescar()
            CompraResultado.Exito(r.compraId)
        } catch (e: ApiException) {
            CompraResultado.Error(e.message ?: "No se pudo completar la compra.")
        } catch (e: SinConexionException) {
            CompraResultado.Error(e.message ?: "Sin conexión con el servidor.")
        }

    // --- Favoritos (guardados SOLO en el teléfono, con Room) ---
    fun favoritosIds(usuarioId: Long): Flow<Set<Long>> = favoritoDao.observarIds(usuarioId).map { it.toSet() }

    /** Agrega el producto a favoritos o lo quita si ya estaba. */
    suspend fun alternarFavorito(usuarioId: Long, oferta: Oferta) {
        if (favoritoDao.contar(usuarioId, oferta.id) > 0) {
            favoritoDao.eliminar(usuarioId, oferta.id)
        } else {
            favoritoDao.insertar(
                Favorito(
                    usuarioId = usuarioId, ofertaId = oferta.id, titulo = oferta.titulo, categoria = oferta.categoria,
                    precioOriginal = oferta.precioOriginal, precioOferta = oferta.precioOferta, enOferta = oferta.enOferta,
                    fotoPath = oferta.fotoPath, fechaMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun quitarFavorito(usuarioId: Long, ofertaId: Long) = favoritoDao.eliminar(usuarioId, ofertaId)

    /**
     * Lista de favoritos: se muestra de inmediato desde la base local y, cuando hay conexión,
     * se completa con el stock y la vigencia actuales del servidor.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun favoritos(usuarioId: Long): Flow<List<FavoritoItem>> = favoritoDao.observar(usuarioId).flatMapLatest { lista ->
        if (lista.isEmpty()) {
            flowOf(emptyList())
        } else {
            flow {
                emit(lista.map { FavoritoItem(it, null, false) })
                val ids = lista.joinToString(",") { it.ofertaId.toString() }
                emitAll(
                    sondeo { api.ofertasPorIds(ids) }.map { vivas ->
                        lista.map { f -> FavoritoItem(f, vivas.firstOrNull { it.id == f.ofertaId }, true) }
                    }
                )
            }
        }
    }

    private companion object {
        const val INTERVALO_MS = 5_000L
    }
}
