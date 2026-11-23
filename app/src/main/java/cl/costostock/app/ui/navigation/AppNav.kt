package cl.costostock.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.costostock.app.CostoStockApp
import cl.costostock.app.data.Rol
import cl.costostock.app.ui.screens.CompraScreen
import cl.costostock.app.ui.screens.ModeracionScreen
import cl.costostock.app.ui.screens.DetalleOfertaScreen
import cl.costostock.app.ui.screens.FavoritosScreen
import cl.costostock.app.ui.screens.HistorialScreen
import cl.costostock.app.ui.screens.LoginScreen
import cl.costostock.app.ui.screens.MisOfertasScreen
import cl.costostock.app.ui.screens.OfertasScreen
import cl.costostock.app.ui.screens.PerfilScreen
import cl.costostock.app.ui.screens.PublicarScreen
import cl.costostock.app.ui.screens.RegistroScreen
import cl.costostock.app.ui.screens.VoucherScreen
import cl.costostock.app.viewmodel.AppViewModelProvider
import cl.costostock.app.viewmodel.IndicadoresViewModel

object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val OFERTAS = "ofertas"
    const val HISTORIAL = "historial"
    const val FAVORITOS = "favoritos"
    const val PERFIL = "perfil"
    const val MIS_OFERTAS = "mis_ofertas"
    const val PUBLICAR = "publicar"
    const val EDITAR = "editar/{id}"
    const val MODERACION = "moderacion"
    const val DETALLE = "detalle/{id}"
    const val COMPRA = "compra/{id}"
    const val VOUCHER = "voucher/{id}"
    fun detalle(id: Long) = "detalle/$id"
    fun compra(id: Long) = "compra/$id"
    fun editar(id: Long) = "editar/$id"
    fun voucher(id: Long) = "voucher/$id"
}

private data class Tab(val ruta: String, val titulo: String, val icono: ImageVector)

// Visitante (sin cuenta): puede explorar el catálogo y entrar cuando quiera.
private val tabsInvitado = listOf(
    Tab(Rutas.OFERTAS, "Productos", Icons.Default.LocalOffer),
    Tab(Rutas.LOGIN, "Ingresar", Icons.Default.AccountCircle)
)

private val tabsComprador = listOf(
    Tab(Rutas.OFERTAS, "Productos", Icons.Default.LocalOffer),
    Tab(Rutas.FAVORITOS, "Favoritos", Icons.Default.Favorite),
    Tab(Rutas.HISTORIAL, "Historial", Icons.Default.History),
    Tab(Rutas.PERFIL, "Perfil", Icons.Default.AccountCircle)
)
private val tabsProveedor = listOf(
    Tab(Rutas.MIS_OFERTAS, "Mis productos", Icons.Default.Storefront),
    Tab(Rutas.PUBLICAR, "Publicar", Icons.Default.AddCircle),
    Tab(Rutas.PERFIL, "Perfil", Icons.Default.AccountCircle)
)

private val tabsAdmin = listOf(
    Tab(Rutas.MODERACION, "Moderación", Icons.Default.VerifiedUser),
    Tab(Rutas.PERFIL, "Perfil", Icons.Default.AccountCircle)
)

@Composable
fun AppNav() {
    val app = LocalContext.current.applicationContext as CostoStockApp
    val usuario by app.session.usuario.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route

    val tabs = when (usuario?.rol) {
        null -> tabsInvitado
        Rol.PROVEEDOR -> tabsProveedor
        Rol.ADMINISTRADOR -> tabsAdmin
        Rol.COMPRADOR -> tabsComprador
    }
    val mostrarBarra = tabs.any { it.ruta == rutaActual }

    // Indicadores económicos de la API externa (mindicador.cl); se cargan una sola vez para toda la app.
    val indicadoresVm: IndicadoresViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val indicadores by indicadoresVm.indicadores.collectAsStateWithLifecycle()

    // Producto que el visitante quería comprar: al iniciar sesión se le devuelve a esa compra.
    var compraPendiente by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(rutaActual, usuario?.id) {
        // Si el visitante vuelve a explorar el catálogo, se descarta la compra pendiente.
        if (usuario == null && rutaActual == Rutas.OFERTAS) compraPendiente = null
    }

    // Reacciona a inicio / cierre de sesión. Se guarda el último usuario atendido para
    // no reiniciar la navegación al rotar la pantalla (RNF-05).
    var ultimoId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(usuario?.id) {
        val u = usuario
        if (u?.id == ultimoId) return@LaunchedEffect
        ultimoId = u?.id
        if (u == null) {
            // Al cerrar sesión se vuelve al catálogo público, no al login.
            compraPendiente = null
            nav.navigate(Rutas.OFERTAS) { popUpTo(nav.graph.id) { inclusive = true } }
        } else {
            val pendiente = compraPendiente
            compraPendiente = null
            val inicio = when (u.rol) {
                Rol.PROVEEDOR -> Rutas.MIS_OFERTAS
                Rol.ADMINISTRADOR -> Rutas.MODERACION
                Rol.COMPRADOR -> Rutas.OFERTAS
            }
            nav.navigate(inicio) { popUpTo(nav.graph.id) { inclusive = true } }
            // Si venía desde "Comprar", lo dejamos en el producto y en el pago.
            if (pendiente != null && u.rol == Rol.COMPRADOR) {
                nav.navigate(Rutas.detalle(pendiente))
                nav.navigate(Rutas.compra(pendiente))
            }
        }
    }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(visible = mostrarBarra, enter = fadeIn() + slideInHorizontally { it / 4 }, exit = fadeOut()) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = rutaActual == t.ruta,
                            onClick = { irATab(nav, t.ruta) },
                            icon = { Icon(t.icono, contentDescription = t.titulo) },
                            label = { Text(t.titulo) }
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = Rutas.OFERTAS,
            modifier = Modifier
                .padding(bottom = inner.calculateBottomPadding())
                .then(if (mostrarBarra) Modifier else Modifier.navigationBarsPadding()),
            enterTransition = { slideInHorizontally { it / 5 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { it / 5 } + fadeOut() }
        ) {
            composable(Rutas.LOGIN) {
                val vm: cl.costostock.app.viewmodel.AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
                LoginScreen(
                    vm,
                    onRegistro = { nav.navigate(Rutas.REGISTRO) },
                    onExplorar = { irATab(nav, Rutas.OFERTAS) },
                    desdeCompra = compraPendiente != null
                )
            }
            composable(Rutas.REGISTRO) {
                val vm: cl.costostock.app.viewmodel.AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
                RegistroScreen(vm, onVolver = { nav.navigateUp() })
            }
            composable(Rutas.OFERTAS) {
                OfertasScreen(
                    viewModel(factory = AppViewModelProvider.Factory),
                    onAbrir = { nav.navigate(Rutas.detalle(it)) },
                    esInvitado = usuario == null,
                    onIngresar = { nav.navigate(Rutas.LOGIN) },
                    indicadores = indicadores
                )
            }
            composable(Rutas.DETALLE, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                DetalleOfertaScreen(
                    viewModel(factory = AppViewModelProvider.Factory),
                    onVolver = { nav.navigateUp() },
                    esInvitado = usuario == null,
                    onIngresar = { nav.navigate(Rutas.LOGIN) },
                    indicadores = indicadores,
                    onComprar = { id ->
                        if (usuario == null) {
                            // Para comprar hay que tener cuenta: se redirige al login.
                            compraPendiente = id
                            nav.navigate(Rutas.LOGIN)
                        } else {
                            nav.navigate(Rutas.compra(id))
                        }
                    }
                )
            }
            composable(Rutas.COMPRA, arguments = listOf(navArgument("id") { type = NavType.LongType })) { destinoEntrada ->
                if (usuario == null) {
                    // Red de seguridad: sin sesión no se puede abrir el pago.
                    val id = destinoEntrada.arguments?.getLong("id")
                    LaunchedEffect(Unit) {
                        compraPendiente = id
                        nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.OFERTAS) }
                    }
                } else {
                    CompraScreen(
                        viewModel(factory = AppViewModelProvider.Factory),
                        onVolver = { nav.navigateUp() },
                        onCompraExitosa = { compraId ->
                            nav.navigate(Rutas.voucher(compraId)) { popUpTo(Rutas.OFERTAS) }
                        }
                    )
                }
            }
            composable(Rutas.VOUCHER, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                VoucherScreen(viewModel(factory = AppViewModelProvider.Factory), onVolver = {
                    if (!nav.popBackStack()) irATab(nav, Rutas.OFERTAS)
                })
            }
            composable(Rutas.FAVORITOS) {
                FavoritosScreen(
                    viewModel(factory = AppViewModelProvider.Factory),
                    onAbrir = { nav.navigate(Rutas.detalle(it)) }
                )
            }
            composable(Rutas.HISTORIAL) {
                HistorialScreen(viewModel(factory = AppViewModelProvider.Factory), onAbrirVoucher = { nav.navigate(Rutas.voucher(it)) })
            }
            composable(Rutas.MIS_OFERTAS) {
                MisOfertasScreen(
                    viewModel(factory = AppViewModelProvider.Factory),
                    onEditar = { nav.navigate(Rutas.editar(it)) }
                )
            }
            composable(Rutas.EDITAR, arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                PublicarScreen(
                    viewModel(factory = AppViewModelProvider.Factory),
                    onPublicada = { nav.popBackStack() },
                    onVolver = { nav.navigateUp() }
                )
            }
            composable(Rutas.MODERACION) { ModeracionScreen(viewModel(factory = AppViewModelProvider.Factory)) }
            composable(Rutas.PUBLICAR) {
                PublicarScreen(viewModel(factory = AppViewModelProvider.Factory), onPublicada = { irATab(nav, Rutas.MIS_OFERTAS) })
            }
            composable(Rutas.PERFIL) {
                PerfilScreen(viewModel(factory = AppViewModelProvider.Factory), onCerrarSesion = { app.session.cerrar() })
            }
        }
    }
}

private fun irATab(nav: NavHostController, ruta: String) {
    nav.navigate(ruta) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
