package cl.costostock.app.util

/** Dataset ficticio de factores de emisión (kg de CO₂ por kg de producto). RN-05. */
object Co2 {
    val categorias: Map<String, Double> = linkedMapOf(
        "Abarrotes" to 1.8,
        "Muebles" to 2.6,
        "Hogar y decoración" to 1.5,
        "Oficina" to 1.9,
        "Electrodomésticos" to 3.8,
        "Ferretería" to 2.2
    )

    fun factor(categoria: String): Double = categorias[categoria] ?: 1.0

    /** CO₂ evitado = peso por unidad (kg) × cantidad × factor de emisión. */
    fun evitado(pesoKg: Double, cantidad: Int, factor: Double): Double = pesoKg * cantidad * factor
}
