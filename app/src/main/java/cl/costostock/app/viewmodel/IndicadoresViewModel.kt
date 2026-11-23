package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.IndicadoresRepositorio
import cl.costostock.app.data.remote.Indicadores
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Indicadores económicos de la API externa (mindicador.cl). Se cargan al abrir la app y se refrescan
 * cada cierto tiempo; si la API no responde, el valor queda en null y la interfaz simplemente no lo muestra.
 */
class IndicadoresViewModel(private val repo: IndicadoresRepositorio) : ViewModel() {
    private val _indicadores = MutableStateFlow<Indicadores?>(null)
    val indicadores: StateFlow<Indicadores?> = _indicadores.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                val nuevo = repo.obtener()
                if (nuevo != null) _indicadores.value = nuevo
                // Si aún no hay datos se reintenta pronto; si ya hay, se refresca cada 15 minutos.
                delay(if (_indicadores.value == null) REINTENTO_MS else REFRESCO_MS)
            }
        }
    }

    private companion object {
        const val REINTENTO_MS = 30_000L
        const val REFRESCO_MS = 15 * 60_000L
    }
}
