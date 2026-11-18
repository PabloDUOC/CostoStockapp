package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.CompraResultado
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import cl.costostock.app.util.Co2
import cl.costostock.app.util.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PagoForm(
    val cantidad: Int = 1,
    val tarjeta: Campo = Campo(),
    val vencimiento: Campo = Campo(),
    val cvv: Campo = Campo(),
    val aceptaRetiro: Boolean = false,
    val procesando: Boolean = false,
    val error: String? = null,
    val compraId: Long? = null
)

data class CompraUi(val oferta: Oferta? = null, val form: PagoForm = PagoForm()) {
    val errCantidad get() = oferta?.let { Validadores.cantidad(form.cantidad, it.stock) }
    val errTarjeta get() = form.tarjeta.visible(Validadores.tarjeta(form.tarjeta.valor))
    val errVenc get() = form.vencimiento.visible(Validadores.vencimiento(form.vencimiento.valor))
    val errCvv get() = form.cvv.visible(Validadores.cvv(form.cvv.valor))
    val total: Long get() = (oferta?.precioOferta ?: 0).toLong() * form.cantidad
    val co2: Double get() = oferta?.let { Co2.evitado(it.pesoKg, form.cantidad, it.factorCo2) } ?: 0.0
    val valido get() = oferta != null && errCantidad == null && form.aceptaRetiro &&
        Validadores.tarjeta(form.tarjeta.valor) == null &&
        Validadores.vencimiento(form.vencimiento.valor) == null &&
        Validadores.cvv(form.cvv.valor) == null
}

class CompraViewModel(
    private val repo: Repositorio,
    private val session: SessionManager,
    saved: SavedStateHandle
) : ViewModel() {
    private val ofertaId: Long = saved.get<Long>("id") ?: -1L
    private val form = MutableStateFlow(PagoForm())

    val ui: StateFlow<CompraUi> = combine(repo.oferta(ofertaId), form) { o, f -> CompraUi(o, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompraUi())

    fun cambiarCantidad(delta: Int) {
        val stock = ui.value.oferta?.stock ?: return
        form.update { it.copy(cantidad = (it.cantidad + delta).coerceIn(1, maxOf(stock, 1)), error = null) }
    }

    fun tarjeta(v: String) = form.update {
        it.copy(tarjeta = Campo(v.filter(Char::isDigit).take(16), true), error = null)
    }

    fun vencimiento(v: String) = form.update {
        val d = v.filter(Char::isDigit).take(4)
        val texto = if (d.length > 2) d.substring(0, 2) + "/" + d.substring(2) else d
        it.copy(vencimiento = Campo(texto, true), error = null)
    }

    fun cvv(v: String) = form.update { it.copy(cvv = Campo(v.filter(Char::isDigit).take(4), true), error = null) }

    fun aceptarRetiro(v: Boolean) = form.update { it.copy(aceptaRetiro = v) }

    fun pagar() {
        val estado = ui.value
        val usuario = session.usuario.value ?: return
        if (!estado.valido || estado.form.procesando) return
        viewModelScope.launch {
            form.update { it.copy(procesando = true, error = null) }
            kotlinx.coroutines.delay(900) // simula el procesamiento del pago
            when (val r = repo.comprar(usuario.id, ofertaId, estado.form.cantidad)) {
                is CompraResultado.Exito -> form.update { it.copy(procesando = false, compraId = r.compraId) }
                is CompraResultado.Error -> form.update { it.copy(procesando = false, error = r.mensaje) }
            }
        }
    }
}
