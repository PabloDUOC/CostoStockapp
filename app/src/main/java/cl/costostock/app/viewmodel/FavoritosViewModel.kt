package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.FavoritoItem
import cl.costostock.app.data.Repositorio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Apartado «Favoritos» del comprador: los datos se guardan en el teléfono (Room). */
class FavoritosViewModel(
    private val repo: Repositorio,
    private val session: SessionManager
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<FavoritoItem>> = session.usuario.filterNotNull()
        .flatMapLatest { u -> repo.favoritos(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ahora: StateFlow<Long> = relojCadaSegundo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    fun quitar(ofertaId: Long) {
        val usuario = session.usuario.value ?: return
        viewModelScope.launch { repo.quitarFavorito(usuario.id, ofertaId) }
    }
}
