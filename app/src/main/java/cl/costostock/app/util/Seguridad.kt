package cl.costostock.app.util

import java.security.MessageDigest
import java.security.SecureRandom

object Seguridad {
    private const val SAL = "costostock-academico"
    private const val ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val azar = SecureRandom()

    fun hash(password: String): String =
        MessageDigest.getInstance("SHA-256").digest((SAL + password).toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun codigoVoucher(): String =
        "CS-" + (1..8).map { ALFABETO[azar.nextInt(ALFABETO.length)] }.joinToString("")
}
