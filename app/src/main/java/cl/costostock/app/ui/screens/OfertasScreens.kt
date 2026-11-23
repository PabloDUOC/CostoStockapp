package cl.costostock.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
//import androidx.compose.foundation.text.style.TextDecoration
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.data.Oferta
import cl.costostock.app.data.remote.Indicadores
import cl.costostock.app.ui.components.AparicionAnimada
import cl.costostock.app.ui.components.AvisoRetiro
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.BotonAnimado
import cl.costostock.app.ui.components.Contador
import cl.costostock.app.ui.components.Dato
import cl.costostock.app.ui.components.EstadoVacio
import cl.costostock.app.ui.components.EtiquetaDescuento
import cl.costostock.app.ui.components.IndicadoresResumen
import cl.costostock.app.ui.components.FotoOferta
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.ui.components.PrecioEnDolares
import cl.costostock.app.ui.components.PERMISOS_UBICACION
import cl.costostock.app.ui.components.rememberSolicitudPermiso
import cl.costostock.app.util.Co2
import cl.costostock.app.util.Ubicacion
import cl.costostock.app.util.clp
import cl.costostock.app.util.descuentoPorcentaje
import cl.costostock.app.util.distanciaTexto
import cl.costostock.app.util.kgCo2
import cl.costostock.app.viewmodel.DetalleViewModel
import cl.costostock.app.viewmodel.OfertaItem
import cl.costostock.app.viewmodel.OfertasViewModel

@Composable
fun OfertasScreen(
    vm: OfertasViewModel,
    onAbrir: (Long) -> Unit,
    esInvitado: Boolean = false,
    onIngresar: () -> Unit = {},
    indicadores: Indicadores? = null
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val favoritos by vm.favoritos.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val f = ui.filtros

    fun obtenerUbicacion() {
        Ubicacion.actual(context) { loc ->
            if (loc != null) vm.ubicacionObtenida(loc.latitude, loc.longitude)
            else vm.ubicacionNoDisponible("No pudimos obtener tu ubicación. Activa el GPS e inténtalo de nuevo.")
        }
    }

    val pedirUbicacion = rememberSolicitudPermiso(
        permisos = PERMISOS_UBICACION,
        titulo = "Ofertas cerca de ti",
        explicacion = "Usamos tu ubicación solo para calcular la distancia a cada punto de retiro y ordenar las ofertas por cercanía.",
        onConcedido = ::obtenerUbicacion,
        onDenegado = { vm.ubicacionNoDisponible("Sin permiso de ubicación: mostramos las ofertas ordenadas por tiempo restante.") }
    )

    Pantalla("Productos disponibles") { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(300.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Dato de la API externa (mindicador.cl): solo se muestra si la API respondió.
                    IndicadoresResumen(indicadores)
                    OutlinedTextField(
                        value = f.busqueda, onValueChange = vm::buscar, singleLine = true,
                        label = { Text("Buscar por nombre") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (f.busqueda.isNotEmpty()) IconButton(onClick = { vm.buscar("") }) {
                                Icon(Icons.Default.Clear, "Borrar búsqueda")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(selected = f.categoria == null, onClick = { vm.categoria(null) }, label = { Text("Todas") })
                        }
                        items(Co2.categorias.keys.toList()) { cat ->
                            FilterChip(selected = f.categoria == cat, onClick = { vm.categoria(cat) }, label = { Text(cat) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = f.soloOfertas, onClick = { vm.soloOfertas(!f.soloOfertas) }, label = { Text("Solo ofertas") })
                    FilterChip(
                        selected = f.ordenarPorCercania,
                        onClick = { if (f.ordenarPorCercania) vm.desactivarCercania() else pedirUbicacion() },
                        label = { Text("Ordenar por cercanía") },
                        leadingIcon = { Icon(Icons.Default.NearMe, null, Modifier.size(18.dp)) }
                    )
                    }
                    f.mensaje?.let {
                        BannerMensaje(it, error = false, modifier = Modifier.clickable { vm.cerrarMensaje() })
                    }
                }
            }
            if (ui.cargando) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                    }
                }
            } else if (ui.items.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EstadoVacio("No hay productos disponibles que coincidan con tu búsqueda.", Modifier.height(200.dp))
                }
            } else {
                itemsIndexed(ui.items, key = { _, it -> it.oferta.id }) { i, item ->
                    AparicionAnimada(i) {
                        OfertaCard(
                            item, ui.ahora, onAbrir,
                            esFavorito = item.oferta.id in favoritos,
                            // Los favoritos son del comprador: un visitante pasa primero por el login.
                            onFavorito = { if (esInvitado) onIngresar() else vm.alternarFavorito(item.oferta) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OfertaCard(
    item: OfertaItem,
    ahora: Long,
    onAbrir: (Long) -> Unit,
    esFavorito: Boolean = false,
    onFavorito: () -> Unit = {}
) {
    val o = item.oferta
    Card(onClick = { onAbrir(o.id) }, modifier = Modifier.fillMaxWidth()) {
      Box {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FotoOferta(o.fotoPath, Modifier.size(96.dp).clipMedium())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(o.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 32.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(o.precioOferta.clp(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (o.enOferta) {
                        Text(
                            o.precioOriginal.clp(), style = MaterialTheme.typography.bodySmall,
                            textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EtiquetaDescuento(descuentoPorcentaje(o.precioOriginal, o.precioOferta))
                    }
                }
                o.vigenciaMillis?.let { Contador(it, ahora) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Stock: ${o.stock}", style = MaterialTheme.typography.bodySmall)
                    item.distanciaKm?.let {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp))
                        Text(distanciaTexto(it), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        BotonFavorito(esFavorito, onFavorito, Modifier.align(Alignment.TopEnd))
      }
    }
}

/** Corazón para guardar o quitar un producto de los favoritos del comprador. */
@Composable
fun BotonFavorito(esFavorito: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (esFavorito) "Quitar de favoritos" else "Agregar a favoritos",
            tint = if (esFavorito) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DetalleOfertaScreen(
    vm: DetalleViewModel,
    onVolver: () -> Unit,
    onComprar: (Long) -> Unit,
    esInvitado: Boolean = false,
    onIngresar: () -> Unit = {},
    indicadores: Indicadores? = null
) {
    val oferta by vm.oferta.collectAsStateWithLifecycle()
    val esFavorito by vm.esFavorito.collectAsStateWithLifecycle()
    val ahora by vm.ahora.collectAsStateWithLifecycle()
    Pantalla("Detalle del producto", onBack = onVolver) { padding ->
        val o: Oferta? = oferta
        if (o == null) {
            EstadoVacio("Este producto no está disponible.", Modifier.padding(padding))
        } else {
            val vigencia = o.vigenciaMillis
            val disponible = o.stock > 0 && (vigencia == null || vigencia > ahora)
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FotoOferta(o.fotoPath, Modifier.fillMaxWidth().height(220.dp))
                Column(Modifier.widthIn(max = 600.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(o.titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                        BotonFavorito(esFavorito, onClick = { if (esInvitado) onIngresar() else vm.alternarFavorito() })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(o.precioOferta.clp(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        if (o.enOferta) {
                            Text(o.precioOriginal.clp(), textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            EtiquetaDescuento(descuentoPorcentaje(o.precioOriginal, o.precioOferta))
                        }
                    }
                    PrecioEnDolares(o.precioOferta, indicadores)
                    if (vigencia != null) Contador(vigencia, ahora)
                    Text(o.descripcion, style = MaterialTheme.typography.bodyLarge)
                    Dato("Categoría", o.categoria)
                    Dato("Unidades disponibles", o.stock.toString())
                    Dato("Punto de retiro", o.direccion)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Eco, null, tint = MaterialTheme.colorScheme.primary)
                        Dato("CO₂ estimado evitado por unidad", Co2.evitado(o.pesoKg, 1, o.factorCo2).kgCo2(), Modifier.padding(start = 8.dp))
                    }
                    AvisoRetiro()
                    Spacer(Modifier.height(8.dp))
                    if (disponible) {
                        if (esInvitado) {
                            BannerMensaje(
                                "Puedes explorar sin cuenta. Para comprar necesitas iniciar sesión o registrarte.",
                                error = false
                            )
                        }
                        BotonAnimado(if (esInvitado) "Iniciar sesión para comprar" else "Comprar", { onComprar(o.id) })
                    } else BannerMensaje("Este producto ya no está disponible (sin stock o vencido).")
                }
            }
        }
    }
}

private fun Modifier.clipMedium(): Modifier = this.then(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)))
