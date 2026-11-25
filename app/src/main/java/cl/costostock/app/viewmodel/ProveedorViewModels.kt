package cl.costostock.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.costostock.app.SessionManager
import cl.costostock.app.data.Estado
import cl.costostock.app.data.Metricas
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Repositorio
import cl.costostock.app.util.Co2
import cl.costostock.app.util.Validadores
import cl.costostock.app.util.fechaHoraAMillis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MisOfertasViewModel(private val repo: Repositorio, session: SessionManager) : ViewModel() {
    private val proveedorId = session.usuario.filterNotNull().map { it.id }

    val ofertas: StateFlow<List<Oferta>> = proveedorId.flatMapLatest { repo.ofertasDe(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metricas: StateFlow<Metricas> = proveedorId.flatMapLatest { repo.metricas(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Metricas(0, 0, 0.0))

    /** Estado de aprobación del proveedor, en vivo (cambia cuando el administrador lo resuelve). */
    val estadoProveedor: StateFlow<Estado?> = proveedorId.flatMapLatest { id -> repo.usuario(id).map { it?.estado } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ahora: StateFlow<Long> = relojCadaSegundo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    private val _mensaje = MutableStateFlow<String?>(null)
    /** Resultado de la última acción (por ejemplo, si no se pudo eliminar). */
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()
    fun cerrarMensaje() = _mensaje.update { null }

    /** DELETE de una de mis ofertas. */
    fun eliminar(id: Long) {
        viewModelScope.launch {
            try {
                repo.eliminarOferta(id)
                _mensaje.value = "Producto eliminado"
            } catch (e: Exception) {
                _mensaje.value = e.message ?: "No se pudo eliminar el producto"
            }
        }
    }
}

data class PublicarUi(
    val enOferta: Boolean = true,
    val titulo: Campo = Campo(),
    val descripcion: Campo = Campo(),
    val categoria: String = Co2.categorias.keys.first(),
    val precioOriginal: Campo = Campo(),
    val precioOferta: Campo = Campo(),
    val stock: Campo = Campo(),
    val peso: Campo = Campo(),
    /** Día en que termina la oferta (se elige en el calendario). */
    val fechaVigencia: LocalDate? = null,
    /** Hora (0-23) en que termina la oferta. */
    val horaVigencia: Int = 18,
    val vigenciaTocada: Boolean = false,
    val direccion: Campo = Campo(),
    val latitud: Double? = null,
    val longitud: Double? = null,
    val fotoPath: String? = null,
    val publicando: Boolean = false,
    val publicada: Boolean = false,
    /** true mientras se carga la oferta que se está editando. */
    val cargando: Boolean = false,
    val mensaje: String? = null
) {
    val errTitulo get() = titulo.visible(Validadores.titulo(titulo.valor))
    val errDescripcion get() = descripcion.visible(Validadores.descripcion(descripcion.valor))
    val errPrecioOriginal get() = precioOriginal.visible(Validadores.precioOriginal(precioOriginal.valor))
    val errPrecioOferta get() = precioOferta.visible(Validadores.precioOferta(precioOferta.valor, precioOriginal.valor))
    val errPrecioNormal get() = precioOriginal.visible(Validadores.precioOriginal(precioOriginal.valor))
    val errStock get() = stock.visible(Validadores.stock(stock.valor))
    val errPeso get() = peso.visible(Validadores.peso(peso.valor))
    /** Momento exacto (milisegundos) en que termina la oferta; null si aún no se elige la fecha. */
    val vigenciaMillis: Long? get() = fechaVigencia?.let { fechaHoraAMillis(it, horaVigencia) }
    val errVigencia: String? get() = if (vigenciaTocada) Validadores.vigencia(vigenciaMillis) else null
    val errDireccion get() = direccion.visible(Validadores.direccion(direccion.valor))

    val valido get() = Validadores.titulo(titulo.valor) == null &&
        Validadores.descripcion(descripcion.valor) == null &&
        Validadores.precioOriginal(precioOriginal.valor) == null &&
        (!enOferta || Validadores.precioOferta(precioOferta.valor, precioOriginal.valor) == null) &&
        Validadores.stock(stock.valor) == null &&
        Validadores.peso(peso.valor) == null &&
        (!enOferta || Validadores.vigencia(vigenciaMillis) == null) &&
        Validadores.direccion(direccion.valor) == null
}

class PublicarViewModel(
    private val repo: Repositorio,
    private val session: SessionManager,
    saved: SavedStateHandle = SavedStateHandle()
) : ViewModel() {
    /** Si la ruta trae un id, el formulario edita esa oferta; si no, crea una nueva. */
    private val ofertaId: Long? = saved.get<Long>("id")
    val esEdicion: Boolean = ofertaId != null

    private val _ui = MutableStateFlow(PublicarUi(cargando = ofertaId != null))

    init {
        if (ofertaId != null) cargarOferta(ofertaId)
    }

    private fun cargarOferta(id: Long) {
        viewModelScope.launch {
            try {
                val o = repo.ofertaUnica(id)
                if (o == null) {
                    _ui.update { it.copy(cargando = false, mensaje = "El producto ya no existe") }
                } else {
                    val fin = o.vigenciaMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
                    _ui.value = PublicarUi(
                        enOferta = o.enOferta,
                        titulo = Campo(o.titulo, true),
                        descripcion = Campo(o.descripcion, true),
                        categoria = o.categoria,
                        precioOriginal = Campo(o.precioOriginal.toString(), true),
                        precioOferta = Campo(if (o.enOferta) o.precioOferta.toString() else "", true),
                        stock = Campo(o.stock.toString(), true),
                        peso = Campo(o.pesoKg.toString(), true),
                        fechaVigencia = fin?.toLocalDate(),
                        horaVigencia = fin?.hour ?: 18,
                        vigenciaTocada = true, // si la fecha ya pasó, se pide elegir una nueva
                        direccion = Campo(o.direccion, true),
                        latitud = o.latitud,
                        longitud = o.longitud,
                        fotoPath = o.fotoPath
                    )
                }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, mensaje = e.message ?: "No se pudo cargar el producto") }
            }
        }
    }

    /** Solo un proveedor aprobado puede publicar (RN-07). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val aprobado: StateFlow<Boolean> = session.usuario.filterNotNull()
        .flatMapLatest { u -> repo.usuario(u.id).map { it?.estado == Estado.APROBADO } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val ui: StateFlow<PublicarUi> = _ui.asStateFlow()

    /** Archivo creado para la foto en curso; se confirma o se borra según el resultado de la cámara. */
    private var fotoPendiente: File? = null

    private fun soloDigitos(v: String) = v.filter(Char::isDigit)
    private fun decimal(v: String) = v.filter { it.isDigit() || it == '.' || it == ',' }

    fun titulo(v: String) = _ui.update { it.copy(titulo = Campo(v, true)) }
    fun descripcion(v: String) = _ui.update { it.copy(descripcion = Campo(v, true)) }
    fun enOferta(v: Boolean) = _ui.update { it.copy(enOferta = v) }
    fun categoria(v: String) = _ui.update { it.copy(categoria = v) }
    fun precioOriginal(v: String) = _ui.update { it.copy(precioOriginal = Campo(soloDigitos(v), true)) }
    fun precioOferta(v: String) = _ui.update { it.copy(precioOferta = Campo(soloDigitos(v), true)) }
    fun stock(v: String) = _ui.update { it.copy(stock = Campo(soloDigitos(v), true)) }
    fun peso(v: String) = _ui.update { it.copy(peso = Campo(decimal(v), true)) }
    fun fechaVigencia(d: LocalDate) = _ui.update { it.copy(fechaVigencia = d, vigenciaTocada = true) }
    fun horaVigencia(h: Int) = _ui.update { it.copy(horaVigencia = h.coerceIn(0, 23), vigenciaTocada = true) }
    fun direccion(v: String) = _ui.update { it.copy(direccion = Campo(v, true)) }
    fun cerrarMensaje() = _ui.update { it.copy(mensaje = null) }

    // ---- Foto (RF-14) ----
    fun prepararFoto(archivo: File) { fotoPendiente = archivo }

    fun resultadoFoto(exito: Boolean) {
        val f = fotoPendiente
        fotoPendiente = null
        if (exito && f != null && f.exists() && f.length() > 0) {
            _ui.value.fotoPath?.let { File(it).delete() }
            _ui.update { it.copy(fotoPath = f.absolutePath) }
        } else {
            f?.delete()
        }
    }

    fun avisar(texto: String) = _ui.update { it.copy(mensaje = texto) }

    // ---- Ubicación (RF-15) ----
    fun ubicacionObtenida(lat: Double, lon: Double) = _ui.update {
        val dir = if (it.direccion.valor.isBlank())
            Campo(String.format(java.util.Locale.US, "Ubicación actual (%.5f, %.5f)", lat, lon), true)
        else it.direccion
        it.copy(latitud = lat, longitud = lon, direccion = dir, mensaje = "Ubicación de retiro guardada")
    }

    fun ubicacionNoDisponible(texto: String) = _ui.update { it.copy(mensaje = texto) }

    // ---- Publicar (RF-13) ----
    fun publicar() {
        val s = _ui.value
        val usuario = session.usuario.value ?: return
        if (!s.valido || s.publicando || s.cargando || !aprobado.value) return
        viewModelScope.launch {
            _ui.update { it.copy(publicando = true) }
            try {
                val oferta =
                    Oferta(
                        proveedorId = usuario.id,
                        titulo = s.titulo.valor.trim(),
                        descripcion = s.descripcion.valor.trim(),
                        categoria = s.categoria,
                        precioOriginal = s.precioOriginal.valor.toInt(),
                        precioOferta = if (s.enOferta) s.precioOferta.valor.toInt() else s.precioOriginal.valor.toInt(),
                        stock = s.stock.valor.toInt(),
                        pesoKg = s.peso.valor.replace(',', '.').toDouble(),
                        factorCo2 = Co2.factor(s.categoria),
                        vigenciaMillis = if (s.enOferta) s.vigenciaMillis else null,
                        direccion = s.direccion.valor.trim(),
                        latitud = s.latitud,
                        longitud = s.longitud,
                        fotoPath = s.fotoPath,
                        enOferta = s.enOferta
                    )
                if (ofertaId == null) repo.publicar(oferta) else repo.actualizarOferta(ofertaId, oferta)
                _ui.value = PublicarUi(enOferta = s.enOferta, publicada = true)
            } catch (e: Exception) {
                _ui.update { it.copy(publicando = false, mensaje = e.message ?: "No se pudo publicar la oferta") }
            }
        }
    }

    fun publicadaVista() = _ui.update { it.copy(publicada = false) }
}
