package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import cl.costostock.app.util.distanciaKm
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfertaItem(val oferta: Oferta, val distanciaKm: Double?)

data class Filtros(
    val busqueda: String = "",
    val categoria: String? = null,
    val soloOfertas: Boolean = false,
    val ordenarPorCercania: Boolean = false,
    val ubicacion: Pair<Double, Double>? = null,
    val mensaje: String? = null
)

data class OfertasUi(
    val cargando: Boolean = true,
    val items: List<OfertaItem> = emptyList(),
    val ahora: Long = System.currentTimeMillis(),
    val filtros: Filtros = Filtros()
)

class OfertasViewModel(private val repo: Repositorio, private val session: SessionManager) : ViewModel() {
    private val filtros = MutableStateFlow(Filtros())

    /** Ids de los productos que el comprador en sesión guardó como favoritos (base local). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val favoritos: StateFlow<Set<Long>> = session.usuario
        .flatMapLatest { u -> if (u == null) flowOf(emptySet<Long>()) else repo.favoritosIds(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun alternarFavorito(oferta: Oferta) {
        val usuario = session.usuario.value ?: return
        viewModelScope.launch { repo.alternarFavorito(usuario.id, oferta) }
    }

    val ui: StateFlow<OfertasUi> = combine(repo.ofertasConStock(), relojCadaSegundo(), filtros) { lista, ahora, f ->
        val q = f.busqueda.trim()
        val items = lista.asSequence()
            .filter { it.stock > 0 && (it.vigenciaMillis == null || it.vigenciaMillis > ahora) } // RN-01 (se oculta al llegar a cero)
            .filter { !f.soloOfertas || it.enOferta }
            .filter { q.isEmpty() || it.titulo.contains(q, ignoreCase = true) }  // RF-08
            .filter { f.categoria == null || it.categoria == f.categoria }
            .map { o ->
                val d = f.ubicacion?.let { (lat, lon) ->
                    if (o.latitud != null && o.longitud != null) distanciaKm(lat, lon, o.latitud, o.longitud) else null
                }
                OfertaItem(o, d)
            }
            .toList()
        val ordenados = if (f.ordenarPorCercania && f.ubicacion != null)
            items.sortedBy { it.distanciaKm ?: Double.MAX_VALUE }               // RF-07
        else items.sortedBy { it.oferta.vigenciaMillis ?: Long.MAX_VALUE }
        OfertasUi(false, ordenados, ahora, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfertasUi())

    fun buscar(v: String) = filtros.update { it.copy(busqueda = v) }
    fun soloOfertas(v: Boolean) = filtros.update { it.copy(soloOfertas = v) }
    fun categoria(c: String?) = filtros.update { it.copy(categoria = c) }
    fun ubicacionObtenida(lat: Double, lon: Double) =
        filtros.update { it.copy(ubicacion = lat to lon, ordenarPorCercania = true, mensaje = null) }
    fun ubicacionNoDisponible(motivo: String) =
        filtros.update { it.copy(ordenarPorCercania = false, mensaje = motivo) }
    fun desactivarCercania() = filtros.update { it.copy(ordenarPorCercania = false) }
    fun cerrarMensaje() = filtros.update { it.copy(mensaje = null) }
}
