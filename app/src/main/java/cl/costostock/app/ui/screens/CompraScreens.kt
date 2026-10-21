package cl.costostock.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.ui.components.AparicionAnimada
import cl.costostock.app.ui.components.AvisoRetiro
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.BotonAnimado
import cl.costostock.app.ui.components.CampoValidado
import cl.costostock.app.ui.components.Dato
import cl.costostock.app.ui.components.EstadoVacio
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.util.clp
import cl.costostock.app.util.fechaHora
import cl.costostock.app.util.kgCo2
import cl.costostock.app.viewmodel.CompraViewModel
import cl.costostock.app.viewmodel.HistorialViewModel
import cl.costostock.app.viewmodel.VoucherViewModel

@Composable
fun CompraScreen(vm: CompraViewModel, onVolver: () -> Unit, onCompraExitosa: (Long) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val o = ui.oferta
    val f = ui.form

    LaunchedEffect(f.compraId) { f.compraId?.let(onCompraExitosa) }

    Pantalla("Compra simulada", onBack = onVolver) { padding ->
        if (o == null) {
            EstadoVacio("La oferta no está disponible.", Modifier.padding(padding))
            return@Pantalla
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(o.titulo, style = MaterialTheme.typography.titleLarge)
                Text("${o.precioOferta.clp()} por unidad · stock ${o.stock}", style = MaterialTheme.typography.bodyMedium)

                // Selector de cantidad (RF-09)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Cantidad", style = MaterialTheme.typography.titleMedium)
                    FilledTonalIconButton(onClick = { vm.cambiarCantidad(-1) }, enabled = f.cantidad > 1) {
                        Icon(Icons.Default.Remove, "Menos")
                    }
                    Text(f.cantidad.toString(), style = MaterialTheme.typography.headlineSmall)
                    FilledTonalIconButton(onClick = { vm.cambiarCantidad(1) }, enabled = f.cantidad < o.stock) {
                        Icon(Icons.Default.Add, "Más")
                    }
                }
                ui.errCantidad?.let { BannerMensaje(it) }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Total: ${ui.total.clp()}", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Eco, null, Modifier.size(18.dp))
                            Text(" CO₂ que evitarás: ${ui.co2.kgCo2()}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Text("Pago ficticio (no uses datos reales)", style = MaterialTheme.typography.labelLarge)
                CampoValidado(f.tarjeta.valor, vm::tarjeta, "Número de tarjeta (16 dígitos)", Icons.Default.CreditCard, ui.errTarjeta, teclado = KeyboardType.Number)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoValidado(f.vencimiento.valor, vm::vencimiento, "Vence (MM/AA)", Icons.Default.DateRange, ui.errVenc, Modifier.weight(1f), KeyboardType.Number)
                    CampoValidado(f.cvv.valor, vm::cvv, "CVV", Icons.Default.Lock, ui.errCvv, Modifier.weight(1f), KeyboardType.NumberPassword, esPassword = true)
                }
                AvisoRetiro()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = f.aceptaRetiro, onCheckedChange = vm::aceptarRetiro)
                    Text("Entiendo que debo retirar el producto personalmente en ${o.direccion}.", style = MaterialTheme.typography.bodyMedium)
                }
                f.error?.let { BannerMensaje(it) }
                BotonAnimado("Pagar ${ui.total.clp()}", vm::pagar, habilitado = ui.valido, cargando = f.procesando)
            }
        }
    }
}

@Composable
fun VoucherScreen(vm: VoucherViewModel, onVolver: () -> Unit) {
    val detalle by vm.compra.collectAsStateWithLifecycle()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val escala by animateFloatAsState(
        if (visible) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "checkVoucher"
    )
    Pantalla("Tu voucher", onBack = onVolver) { padding ->
        val d = detalle
        if (d == null) {
            EstadoVacio("Voucher no encontrado.", Modifier.padding(padding))
        } else {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp).scale(escala))
                Text("¡Compra exitosa!", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Card(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Código de retiro", style = MaterialTheme.typography.labelMedium)
                        Text(
                            d.compra.codigoVoucher, style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Dato("Producto", d.titulo)
                        Dato("Cantidad", d.compra.cantidad.toString())
                        Dato("Total pagado", d.compra.total.clp())
                        Dato("Punto de retiro", d.direccion)
                        Dato("Fecha", fechaHora(d.compra.fechaMillis))
                        Dato("CO₂ evitado", d.compra.co2Evitado.kgCo2())
                    }
                }
                Spacer(Modifier.height(12.dp))
                AvisoRetiro(Modifier.widthIn(max = 520.dp))
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = onVolver, modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) { Text("Volver") }
            }
        }
    }
}

@Composable
fun HistorialScreen(vm: HistorialViewModel, onAbrirVoucher: (Long) -> Unit) {
    val compras by vm.compras.collectAsStateWithLifecycle()
    val co2 by vm.co2Total.collectAsStateWithLifecycle()
    val co2Animado by animateFloatAsState(co2.toFloat(), label = "co2Total")
    Pantalla("Historial e impacto") { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.Eco, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("CO₂ evitado en total", style = MaterialTheme.typography.labelLarge)
                            Text(co2Animado.toDouble().kgCo2(), style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                }
            }
            if (compras.isEmpty()) {
                item { EstadoVacio("Aún no tienes compras. ¡Encuentra una oferta y empieza a sumar impacto!", Modifier.height(240.dp)) }
            }
            itemsIndexed(compras, key = { _, c -> c.compra.id }) { i, c ->
                AparicionAnimada(i) {
                    Card(onClick = { onAbrirVoucher(c.compra.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(c.titulo, style = MaterialTheme.typography.titleMedium)
                            Text("${c.compra.cantidad} u. · ${c.compra.total.clp()} · ${fechaHora(c.compra.fechaMillis)}", style = MaterialTheme.typography.bodyMedium)
                            Text("CO₂ evitado: ${c.compra.co2Evitado.kgCo2()} · ${c.compra.codigoVoucher}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
