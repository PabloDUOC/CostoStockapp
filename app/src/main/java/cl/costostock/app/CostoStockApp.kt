package cl.costostock.app

import android.app.Application
import cl.costostock.app.data.AppDatabase
import cl.costostock.app.data.IndicadoresRepositorio
import cl.costostock.app.data.Repositorio
import cl.costostock.app.data.Usuario
import cl.costostock.app.data.remote.ApiFactory
import cl.costostock.app.data.remote.IndicadoresFactory
import cl.costostock.app.data.remote.TokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Sesión en memoria: se mantiene mientras la app está abierta (RF-02). Al cerrarla se descarta el token. */
class SessionManager(private val tokens: TokenStore) {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()
    fun iniciar(u: Usuario) { _usuario.value = u }
    fun cerrar() {
        tokens.token = null
        _usuario.value = null
    }
}

class CostoStockApp : Application() {
    lateinit var repositorio: Repositorio
        private set
    lateinit var session: SessionManager
        private set
    /** Indicadores económicos de la API externa (independiente de los microservicios propios). */
    lateinit var indicadores: IndicadoresRepositorio
        private set

    override fun onCreate() {
        super.onCreate()
        // La base local de versiones anteriores (usuarios, ofertas y compras) ya no se usa: ahora viven en el servidor.
        deleteDatabase(AppDatabase.NOMBRE_ANTIGUO)

        val tokens = TokenStore()
        session = SessionManager(tokens)
        indicadores = IndicadoresRepositorio(IndicadoresFactory.crear())
        repositorio = Repositorio(
            api = ApiFactory.crear(tokens),
            tokens = tokens,
            favoritoDao = AppDatabase.obtener(this).favoritoDao()
        )
    }
}
