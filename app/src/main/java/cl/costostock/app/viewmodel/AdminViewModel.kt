package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.OfertaPendiente
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Moderación: el administrador aprueba o rechaza proveedores y publicaciones. */
class AdminViewModel(private val repo: Repositorio) : ViewModel() {
    val proveedores: StateFlow<List<Usuario>> = repo.proveedoresPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ofertas: StateFlow<List<OfertaPendiente>> = repo.ofertasPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    /** Mensaje cuando el servidor no responde o rechaza la acción. */
    val error: StateFlow<String?> = _error.asStateFlow()
    fun cerrarError() = _error.update { null }

    fun resolverProveedor(id: Long, aprobar: Boolean) = viewModelScope.launch {
        try { repo.resolverProveedor(id, aprobar) } catch (e: Exception) { _error.value = e.message }
    }

    fun resolverOferta(id: Long, aprobar: Boolean) = viewModelScope.launch {
        try { repo.resolverOferta(id, aprobar) } catch (e: Exception) { _error.value = e.message }
    }
}
