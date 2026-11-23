package cl.costostock.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val localeCl = Locale("es", "CL")

fun Long.clp(): String = "$" + NumberFormat.getIntegerInstance(localeCl).format(this)
fun Int.clp(): String = toLong().clp()

fun Double.kgCo2(): String = String.format(localeCl, "%.2f kg CO₂", this)

fun descuentoPorcentaje(original: Int, oferta: Int): Int =
    if (original <= 0) 0 else ((1.0 - oferta.toDouble() / original) * 100).roundToInt()

fun fechaHora(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", localeCl).format(Date(millis))

/** "02:15:09" o "1d 03:00:00". */
fun tiempoRestante(milis: Long): String {
    val total = (milis / 1000).coerceAtLeast(0)
    val d = total / 86_400
    val h = (total % 86_400) / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val hms = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    return if (d > 0) "${d}d $hms" else hms
}

fun distanciaTexto(km: Double): String =
    if (km < 1) "${(km * 1000).roundToInt()} m" else String.format(localeCl, "%.1f km", km)

/** Distancia en km entre dos coordenadas (fórmula de Haversine). */
fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

/** Fecha elegida + hora en punto (0-23) en la zona horaria del teléfono, como milisegundos. */
fun fechaHoraAMillis(fecha: java.time.LocalDate, hora: Int): Long =
    fecha.atTime(hora, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Convierte un precio en pesos a dólares usando el valor del dólar (pesos por dólar). Devuelve null si no es válido. */
fun clpADolares(pesos: Int, valorDolar: Double?): Double? =
    if (valorDolar == null || valorDolar <= 0.0) null else pesos / valorDolar

/** Formato de dólares con coma decimal: «US$ 49,32». */
fun usd(valor: Double): String = String.format(java.util.Locale.forLanguageTag("es-CL"), "US$ %,.2f", valor)

/** Formato de un valor en pesos con decimales, para el valor del dólar o la UF: «$ 912,50». */
fun pesosConDecimales(valor: Double): String = String.format(java.util.Locale.forLanguageTag("es-CL"), "$ %,.2f", valor)
