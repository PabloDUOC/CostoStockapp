package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetalleViewModel(
    private val repo: Repositorio,
    private val session: SessionManager,
    saved: SavedStateHandle
) : ViewModel() {
    private val id: Long = saved.get<Long>("id") ?: -1L
    val oferta: StateFlow<Oferta?> = repo.oferta(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val ahora: StateFlow<Long> = relojCadaSegundo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    /** true si el comprador en sesión tiene este producto en sus favoritos (base local). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val esFavorito: StateFlow<Boolean> = session.usuario
        .flatMapLatest { u -> if (u == null) flowOf(emptySet<Long>()) else repo.favoritosIds(u.id) }
        .map { id in it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun alternarFavorito() {
        val usuario = session.usuario.value ?: return
        val o = oferta.value ?: return
        viewModelScope.launch { repo.alternarFavorito(usuario.id, o) }
    }
}
