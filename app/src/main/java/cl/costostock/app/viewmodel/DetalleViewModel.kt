package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class DetalleViewModel(repo: Repositorio, saved: SavedStateHandle) : ViewModel() {
    private val id: Long = saved.get<Long>("id") ?: -1L
    val oferta: StateFlow<Oferta?> = repo.oferta(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val ahora: StateFlow<Long> = relojCadaSegundo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())
}
