package cl.costostock.app.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.costostock.app.CostoStockApp

private fun CreationExtras.app(): CostoStockApp = this[APPLICATION_KEY] as CostoStockApp

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { AuthViewModel(app().repositorio, app().session) }
        initializer { OfertasViewModel(app().repositorio, app().session) }
        initializer { DetalleViewModel(app().repositorio, app().session, createSavedStateHandle()) }
        initializer { FavoritosViewModel(app().repositorio, app().session) }
        initializer { CompraViewModel(app().repositorio, app().session, createSavedStateHandle()) }
        initializer { VoucherViewModel(app().repositorio, createSavedStateHandle()) }
        initializer { HistorialViewModel(app().repositorio, app().session) }
        initializer { MisOfertasViewModel(app().repositorio, app().session) }
        initializer { PublicarViewModel(app().repositorio, app().session, createSavedStateHandle()) }
        initializer { PerfilViewModel(app().repositorio, app().session) }
        initializer { AdminViewModel(app().repositorio) }
        initializer { IndicadoresViewModel(app().indicadores) }
    }
}
