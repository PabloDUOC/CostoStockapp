package cl.costostock.app.data

import cl.costostock.app.data.remote.Indicadores
import cl.costostock.app.data.remote.IndicadoresApi
import kotlinx.coroutines.CancellationException

/**
 * Consulta la API externa de indicadores económicos. Guarda el último resultado en memoria durante
 * [vigenciaCacheMs] para no llamar a la API en cada pantalla, y si la API falla devuelve lo último que
 * se obtuvo (o null). Nunca lanza errores: la app debe funcionar igual sin este dato.
 */
class IndicadoresRepositorio(
    private val api: IndicadoresApi,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val vigenciaCacheMs: Long = 30 * 60_000L
) {
    private var cache: Indicadores? = null
    private var cacheDesdeMs: Long = 0L

    suspend fun obtener(): Indicadores? {
        val ahora = reloj()
        val guardado = cache
        if (guardado != null && ahora - cacheDesdeMs < vigenciaCacheMs) return guardado
        return try {
            val nuevo = api.indicadores()
            cache = nuevo
            cacheDesdeMs = ahora
            nuevo
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            guardado // sin conexión o API caída: se usa el último valor conocido, si existe
        }
    }
}
