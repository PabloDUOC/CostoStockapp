package cl.costostock.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/** Acceso a la ubicación. Nunca lanza: ante GPS apagado o error entrega null (RNF-10). */
object Ubicacion {
    @SuppressLint("MissingPermission")
    fun actual(context: Context, onResultado: (Location?) -> Unit) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            if (!LocationManagerCompat.isLocationEnabled(lm)) {
                onResultado(null)
                return
            }
            val cliente = LocationServices.getFusedLocationProviderClient(context)
            cliente.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { loc ->
                    if (loc != null) onResultado(loc)
                    else cliente.lastLocation
                        .addOnSuccessListener { onResultado(it) }
                        .addOnFailureListener { onResultado(null) }
                }
                .addOnFailureListener { onResultado(null) }
        } catch (e: Exception) {
            onResultado(null)
        }
    }
}
