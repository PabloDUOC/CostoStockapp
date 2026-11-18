package cl.costostock.app.util

import java.time.YearMonth

/**
 * Reglas de validación puras (sin dependencias de Android ni de la UI). RF-17.
 * Cada función devuelve el mensaje de error o null si el valor es válido.
 */
object Validadores {
    private val regexCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun obligatorio(v: String, campo: String): String? =
        if (v.isBlank()) "Ingresa $campo" else null

    fun nombre(v: String): String? = when {
        v.isBlank() -> "Ingresa tu nombre"
        v.trim().length < 3 -> "Mínimo 3 caracteres"
        else -> null
    }

    fun correo(v: String): String? = when {
        v.isBlank() -> "Ingresa tu correo"
        !regexCorreo.matches(v.trim()) -> "Formato de correo inválido"
        else -> null
    }

    fun password(v: String): String? = when {
        v.isEmpty() -> "Ingresa una contraseña"
        v.length < 6 -> "Mínimo 6 caracteres"
        else -> null
    }

    fun confirmacion(password: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Confirma tu contraseña"
        confirmacion != password -> "Las contraseñas no coinciden"
        else -> null
    }

    fun titulo(v: String): String? = when {
        v.isBlank() -> "Ingresa un título"
        v.trim().length < 3 -> "Mínimo 3 caracteres"
        else -> null
    }

    fun descripcion(v: String): String? = when {
        v.isBlank() -> "Ingresa una descripción"
        v.trim().length < 10 -> "Mínimo 10 caracteres"
        else -> null
    }

    fun direccion(v: String): String? = when {
        v.isBlank() -> "Ingresa la dirección de retiro"
        v.trim().length < 5 -> "Dirección demasiado corta"
        else -> null
    }

    fun precioOriginal(v: String): String? {
        if (v.isBlank()) return "Ingresa el precio original"
        val n = v.toIntOrNull() ?: return "Debe ser un número entero"
        return if (n <= 0) "El precio debe ser mayor que 0" else null
    }

    /** RN-02: mayor que 0 y menor que el precio original. */
    fun precioOferta(v: String, original: String): String? {
        if (v.isBlank()) return "Ingresa el precio de oferta"
        val n = v.toIntOrNull() ?: return "Debe ser un número entero"
        if (n <= 0) return "El precio debe ser mayor que 0"
        val o = original.toIntOrNull()
        return if (o != null && n >= o) "Debe ser menor que el precio original" else null
    }

    fun stock(v: String): String? {
        if (v.isBlank()) return "Ingresa el stock"
        val n = v.toIntOrNull() ?: return "Debe ser un número entero"
        return if (n < 1) "El stock debe ser al menos 1" else null
    }

    fun peso(v: String): String? {
        if (v.isBlank()) return "Ingresa el peso por unidad"
        val n = v.replace(',', '.').toDoubleOrNull() ?: return "Número inválido"
        return if (n <= 0) "El peso debe ser mayor que 0" else null
    }

    /** Vigencia máxima permitida desde el momento de publicar. */
    const val MAX_VIGENCIA_DIAS = 7

    /** La oferta termina en una fecha y hora futuras (máximo [MAX_VIGENCIA_DIAS] días desde ahora). */
    fun vigencia(finMillis: Long?, ahora: Long = System.currentTimeMillis()): String? {
        if (finMillis == null) return "Elige la fecha de término"
        if (finMillis <= ahora) return "La fecha y hora deben ser futuras"
        if (finMillis > ahora + MAX_VIGENCIA_DIAS * 86_400_000L) return "Máximo $MAX_VIGENCIA_DIAS días desde hoy"
        return null
    }

    fun tarjeta(v: String): String? {
        val d = v.filter { it.isDigit() }
        return when {
            d.isEmpty() -> "Ingresa el número de tarjeta"
            d.length != 16 -> "Debe tener 16 dígitos"
            else -> null
        }
    }

    /** Formato MM/AA, no vencida. */
    fun vencimiento(v: String, hoy: YearMonth = YearMonth.now()): String? {
        if (v.isBlank()) return "Ingresa el vencimiento"
        val m = Regex("^(0[1-9]|1[0-2])/(\\d{2})$").matchEntire(v) ?: return "Usa el formato MM/AA"
        val fecha = YearMonth.of(2000 + m.groupValues[2].toInt(), m.groupValues[1].toInt())
        return if (fecha.isBefore(hoy)) "Tarjeta vencida" else null
    }

    fun cvv(v: String): String? = when {
        v.isEmpty() -> "Ingresa el código"
        v.length !in 3..4 || !v.all { it.isDigit() } -> "3 o 4 dígitos"
        else -> null
    }

    /** RN-03: entre 1 y el stock disponible. */
    fun cantidad(cantidad: Int, stock: Int): String? = when {
        cantidad < 1 -> "Mínimo 1 unidad"
        cantidad > stock -> "Máximo $stock unidades"
        else -> null
    }
}
