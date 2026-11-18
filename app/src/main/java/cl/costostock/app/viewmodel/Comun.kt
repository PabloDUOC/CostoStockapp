package cl.costostock.app.viewmodel

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Valor de un campo de formulario y si el usuario ya lo editó (para mostrar errores solo entonces). */
data class Campo(val valor: String = "", val tocado: Boolean = false) {
    /** Devuelve el error solo si el campo ya fue tocado. */
    fun visible(error: String?): String? = if (tocado) error else null
}

/** Emite la hora actual cada segundo; alimenta los contadores regresivos (RF-05). */
fun relojCadaSegundo(): Flow<Long> = flow {
    while (true) {
        emit(System.currentTimeMillis())
        delay(1000)
    }
}
