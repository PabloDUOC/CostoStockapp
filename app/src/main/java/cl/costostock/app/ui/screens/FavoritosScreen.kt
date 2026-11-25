package cl.costostock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.data.FavoritoItem
import cl.costostock.app.ui.components.AparicionAnimada
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.Contador
import cl.costostock.app.ui.components.EstadoVacio
import cl.costostock.app.ui.components.EtiquetaDescuento
import cl.costostock.app.ui.components.FotoOferta
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.util.clp
import cl.costostock.app.util.descuentoPorcentaje
import cl.costostock.app.viewmodel.FavoritosViewModel

/** Apartado «Favoritos» del comprador. Los favoritos se guardan solo en el teléfono (Room). */
@Composable
fun FavoritosScreen(vm: FavoritosViewModel, onAbrir: (Long) -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val ahora by vm.ahora.collectAsStateWithLifecycle()

    Pantalla("Mis favoritos") { padding ->
        if (items.isEmpty()) {
            EstadoVacio(
                "Aún no tienes favoritos.\nToca el corazón de un producto para guardarlo aquí.",
                Modifier.padding(padding)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BannerMensaje("Tus favoritos se guardan solo en este teléfono.", error = false)
                }
                itemsIndexed(items, key = { _, it -> it.favorito.ofertaId }) { i, item ->
                    AparicionAnimada(i) {
                        FavoritoCard(item, ahora, onAbrir = onAbrir, onQuitar = { vm.quitar(item.favorito.ofertaId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritoCard(item: FavoritoItem, ahora: Long, onAbrir: (Long) -> Unit, onQuitar: () -> Unit) {
    val f = item.favorito
    val vivo = item.vivo
    // Precio actual del servidor si se pudo consultar; si no, el que se guardó en el teléfono.
    val precioOferta = vivo?.precioOferta ?: f.precioOferta
    val precioOriginal = vivo?.precioOriginal ?: f.precioOriginal
    val enOferta = vivo?.enOferta ?: f.enOferta

    val estado: String? = when {
        !item.consultado -> null
        vivo == null -> "Ya no está publicado"
        vivo.stock <= 0 -> "Agotado"
        vivo.vigenciaMillis != null && vivo.vigenciaMillis <= ahora -> "Oferta vencida"
        else -> null
    }
    val vigencia = if (estado == null) vivo?.vigenciaMillis else null

    Card(onClick = { onAbrir(f.ofertaId) }, modifier = Modifier.fillMaxWidth()) {
        Box {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FotoOferta(f.fotoPath, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        f.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 32.dp)
                    )
                    Text(f.categoria, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(precioOferta.clp(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        if (enOferta) {
                            Text(
                                precioOriginal.clp(), style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            EtiquetaDescuento(descuentoPorcentaje(precioOriginal, precioOferta))
                        }
                    }
                    if (estado != null) {
                        Text(estado, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    } else if (vivo != null) {
                        vigencia?.let { Contador(it, ahora) }
                        Text("Stock: ${vivo.stock}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            // En esta pantalla el corazón siempre está lleno: al tocarlo se quita de favoritos.
            BotonFavorito(esFavorito = true, onClick = onQuitar, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}
