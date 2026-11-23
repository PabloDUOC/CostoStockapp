package cl.costostock.app.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

// ---------------------------------------------------------------------------------------------
// API EXTERNA: mindicador.cl (indicadores económicos de Chile: dólar, UF y euro).
// Es un servicio de terceros, público y sin clave. Va en su propio cliente Retrofit para no
// mezclarse con los microservicios propios (y para no enviarle nunca el token de sesión).
// ---------------------------------------------------------------------------------------------

/** Un indicador, por ejemplo el dólar observado: { "codigo": "dolar", "unidad_medida": "Pesos", "valor": 912.5 }. */
data class Indicador(
    val codigo: String?,
    val nombre: String?,
    @SerializedName("unidad_medida") val unidadMedida: String?,
    val fecha: String?,
    val valor: Double?
)

/** Respuesta de GET https://mindicador.cl/api con los indicadores del día. */
data class Indicadores(
    val fecha: String?,
    val uf: Indicador?,
    val dolar: Indicador?,
    val euro: Indicador?
)

interface IndicadoresApi {
    @GET("api")
    suspend fun indicadores(): Indicadores
}

object IndicadoresFactory {
    const val URL_BASE = "https://mindicador.cl/"

    fun crear(): IndicadoresApi {
        val http = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IndicadoresApi::class.java)
    }
}
