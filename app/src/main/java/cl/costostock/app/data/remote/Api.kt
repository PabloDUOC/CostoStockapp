package cl.costostock.app.data.remote

import cl.costostock.app.BuildConfig
import cl.costostock.app.data.CompraDetalle
import cl.costostock.app.data.Metricas
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.OfertaPendiente
import cl.costostock.app.data.Rol
import cl.costostock.app.data.Usuario
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// ---- Cuerpos de las peticiones y respuestas del servidor ----
data class RegistroRequest(val nombre: String, val correo: String, val password: String, val rol: Rol)
data class LoginRequest(val correo: String, val password: String)
data class AuthResponse(val token: String, val usuario: Usuario)

data class PublicarRequest(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stock: Int,
    val pesoKg: Double,
    val vigenciaMillis: Long?,
    val direccion: String,
    val latitud: Double?,
    val longitud: Double?,
    val enOferta: Boolean,
    /** Foto en base64 (JPEG reducido). El servidor la guarda y devuelve su ruta. */
    val fotoBase64: String?
)
data class IdResponse(val id: Long)

/** Cambia el nombre y, si se envía la contraseña actual, también la contraseña. */
data class ActualizarPerfilRequest(val nombre: String, val passwordActual: String?, val passwordNueva: String?)

data class ResolverRequest(val aprobar: Boolean)
data class OkResponse(val ok: Boolean)

data class CompraRequest(val ofertaId: Long, val cantidad: Int)
data class CompraCreada(val compraId: Long)
data class Co2Respuesta(val total: Double)

/** Errores del servidor: {"mensaje": "...", "codigo": "..."} */
data class ErrorApi(val mensaje: String?, val codigo: String?)

/** Endpoints de los microservicios Spring Boot (carpeta backend/), detrás de un gateway nginx en AWS EC2. */
interface ApiService {
    @POST("api/auth/registro") suspend fun registro(@Body cuerpo: RegistroRequest): AuthResponse
    @POST("api/auth/login") suspend fun login(@Body cuerpo: LoginRequest): AuthResponse
    @GET("api/usuarios/me") suspend fun yo(): Usuario
    @PUT("api/usuarios/me") suspend fun actualizarPerfil(@Body cuerpo: ActualizarPerfilRequest): Usuario

    @GET("api/ofertas") suspend fun ofertas(): List<Oferta>
    @GET("api/ofertas") suspend fun ofertasPorIds(@Query("ids") ids: String): List<Oferta>
    @GET("api/ofertas/{id}") suspend fun oferta(@Path("id") id: Long): Oferta

    @GET("api/mis-ofertas") suspend fun misOfertas(): List<Oferta>
    @GET("api/mis-metricas") suspend fun misMetricas(): Metricas
    @POST("api/ofertas") suspend fun publicar(@Body cuerpo: PublicarRequest): IdResponse
    @PUT("api/ofertas/{id}") suspend fun actualizarOferta(@Path("id") id: Long, @Body cuerpo: PublicarRequest): Oferta
    @DELETE("api/ofertas/{id}") suspend fun eliminarOferta(@Path("id") id: Long): OkResponse

    @GET("api/admin/proveedores-pendientes") suspend fun proveedoresPendientes(): List<Usuario>
    @GET("api/admin/ofertas-pendientes") suspend fun ofertasPendientes(): List<OfertaPendiente>
    @POST("api/admin/proveedores/{id}/resolver")
    suspend fun resolverProveedor(@Path("id") id: Long, @Body cuerpo: ResolverRequest): OkResponse
    @POST("api/admin/ofertas/{id}/resolver")
    suspend fun resolverOferta(@Path("id") id: Long, @Body cuerpo: ResolverRequest): OkResponse

    @POST("api/compras") suspend fun comprar(@Body cuerpo: CompraRequest): CompraCreada
    @GET("api/compras") suspend fun compras(): List<CompraDetalle>
    @GET("api/compras/{id}") suspend fun compra(@Path("id") id: Long): CompraDetalle
    @GET("api/compras/co2-total") suspend fun co2Total(): Co2Respuesta
}

/** Token de sesión (JWT). Vive en memoria, igual que la sesión (RF-02). */
class TokenStore {
    @Volatile var token: String? = null
}

object ApiFactory {
    fun crear(tokens: TokenStore): ApiService {
        val http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val token = tokens.token
                val peticion = if (token != null)
                    original.newBuilder().header("Authorization", "Bearer $token").build()
                else original
                chain.proceed(peticion)
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    /** Convierte la ruta de una foto del servidor ("/uploads/x.jpg") en una URL completa. */
    fun urlAbsoluta(ruta: String): String = BuildConfig.API_URL.trimEnd('/') + ruta
}
