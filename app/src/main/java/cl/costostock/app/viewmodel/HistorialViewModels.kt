package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.CompraDetalle
import cl.costostock.app.data.Repositorio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(repo: Repositorio, session: SessionManager) : ViewModel() {
    private val usuarioId = session.usuario.filterNotNull().map { it.id }

    val compras: StateFlow<List<CompraDetalle>> = usuarioId.flatMapLatest { repo.comprasDe(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val co2Total: StateFlow<Double> = usuarioId.flatMapLatest { repo.co2Total(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
}

class VoucherViewModel(repo: Repositorio, saved: SavedStateHandle) : ViewModel() {
    private val id: Long = saved.get<Long>("id") ?: -1L
    val compra: StateFlow<CompraDetalle?> = repo.compra(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}
