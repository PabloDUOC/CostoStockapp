package cl.costostock.app

import cl.costostock.app.data.Estado
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.Rol
import cl.costostock.app.data.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Reemplaza el hilo principal de Android (Dispatchers.Main) por uno de pruebas, para que el viewModelScope
 * de los ViewModels funcione en el JVM. Con UnconfinedTestDispatcher las corrutinas se ejecutan al instante.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Suscribe un colector a un StateFlow (los que usan stateIn/WhileSubscribed solo trabajan mientras alguien los observa). */
fun <T> StateFlow<T>.activar(): Job = CoroutineScope(Dispatchers.Unconfined).launch { collect { } }

/** Ejecuta [bloque] y devuelve la excepción de tipo E que debía lanzar; si no la lanza, la prueba falla. */
inline fun <reified E : Throwable> fallo(bloque: () -> Unit): E {
    try {
        bloque()
    } catch (e: Throwable) {
        if (e is E) return e
        throw e
    }
    throw AssertionError("Se esperaba ${E::class.simpleName}, pero no se lanzó ninguna excepción")
}

/** Datos de ejemplo para las pruebas. */
object Datos {
    fun usuario(id: Long = 1, rol: Rol = Rol.COMPRADOR, estado: Estado = Estado.APROBADO) =
        Usuario(id = id, nombre = "Ana Pérez", correo = "ana@x.cl", rol = rol, estado = estado)

    fun oferta(
        id: Long = 1,
        titulo: String = "Silla de oficina",
        categoria: String = "Oficina",
        stock: Int = 5,
        vigenciaMillis: Long? = System.currentTimeMillis() + 3_600_000L,
        enOferta: Boolean = true,
        latitud: Double? = -33.45,
        longitud: Double? = -70.66,
        precioOriginal: Int = 10_000,
        precioOferta: Int = 6_000,
        estado: Estado = Estado.APROBADO
    ) = Oferta(
        id = id, proveedorId = 3, titulo = titulo, descripcion = "Descripción de prueba larga", categoria = categoria,
        precioOriginal = precioOriginal, precioOferta = precioOferta, stock = stock, pesoKg = 2.0, factorCo2 = 1.9,
        vigenciaMillis = vigenciaMillis, direccion = "Av. Siempre Viva 123", latitud = latitud, longitud = longitud,
        fotoPath = null, enOferta = enOferta, estado = estado
    )
}
