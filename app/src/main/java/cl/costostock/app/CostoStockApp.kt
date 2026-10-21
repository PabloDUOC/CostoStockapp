package cl.costostock.app

import android.app.Application
import cl.costostock.app.data.AppDatabase
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Sesión en memoria: se mantiene mientras la app está abierta (RF-02). */
class SessionManager {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()
    fun iniciar(u: Usuario) { _usuario.value = u }
    fun cerrar() { _usuario.value = null }
}

class CostoStockApp : Application() {
    lateinit var repositorio: Repositorio
        private set
    val session = SessionManager()

    override fun onCreate() {
        super.onCreate()
        repositorio = Repositorio(AppDatabase.obtener(this))
        CoroutineScope(Dispatchers.IO).launch { repositorio.sembrar() }
    }
}
