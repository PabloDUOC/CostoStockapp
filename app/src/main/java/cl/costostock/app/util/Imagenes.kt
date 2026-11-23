package cl.costostock.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object Imagenes {
    /**
     * Lee la foto tomada con la cámara, corrige su rotación, la reduce (máx. [maxLado] px) y la
     * entrega como JPEG en base64 para subirla al servidor sin gastar datos de más.
     * Devuelve null si el archivo no existe o no se puede leer.
     */
    fun jpegBase64(ruta: String, maxLado: Int = 1280, calidad: Int = 80): String? {
        val archivo = File(ruta)
        if (!archivo.exists() || archivo.length() == 0L) return null
        return try {
            val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(ruta, limites)
            var muestreo = 1
            while (limites.outWidth / muestreo > maxLado * 2 || limites.outHeight / muestreo > maxLado * 2) muestreo *= 2
            val original = BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = muestreo })
                ?: return null

            val grados = when (ExifInterface(ruta).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val escala = maxLado.toFloat() / max(original.width, original.height)
            val matriz = Matrix().apply {
                if (escala < 1f) postScale(escala, escala)
                if (grados != 0f) postRotate(grados)
            }
            val final = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
            val salida = ByteArrayOutputStream()
            final.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
            if (final !== original) final.recycle()
            original.recycle()
            Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }
}
