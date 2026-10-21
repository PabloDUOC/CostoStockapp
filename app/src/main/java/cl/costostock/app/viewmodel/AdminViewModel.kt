package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.OfertaPendiente
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Usuario
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Moderación: el administrador aprueba o rechaza proveedores y publicaciones. */
class AdminViewModel(private val repo: Repositorio) : ViewModel() {
    val proveedores: StateFlow<List<Usuario>> = repo.proveedoresPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ofertas: StateFlow<List<OfertaPendiente>> = repo.ofertasPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun resolverProveedor(id: Long, aprobar: Boolean) = viewModelScope.launch { repo.resolverProveedor(id, aprobar) }
    fun resolverOferta(id: Long, aprobar: Boolean) = viewModelScope.launch { repo.resolverOferta(id, aprobar) }
}
