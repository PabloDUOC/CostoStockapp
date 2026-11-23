package cl.costostock.app.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.costostock.app.data.Estado
import cl.costostock.app.data.Oferta
import cl.costostock.app.ui.components.AparicionAnimada
import cl.costostock.app.ui.components.AvisoRetiro
import cl.costostock.app.ui.components.BannerMensaje
import cl.costostock.app.ui.components.BotonAnimado
import cl.costostock.app.ui.components.CampoValidado
import cl.costostock.app.ui.components.Contador
import cl.costostock.app.ui.components.EstadoVacio
import cl.costostock.app.ui.components.FotoOferta
import cl.costostock.app.ui.components.PERMISOS_CAMARA
import cl.costostock.app.ui.components.PERMISOS_UBICACION
import cl.costostock.app.ui.components.Pantalla
import cl.costostock.app.ui.components.rememberSolicitudPermiso
import cl.costostock.app.util.Co2
import cl.costostock.app.util.Ubicacion
import cl.costostock.app.util.clp
import cl.costostock.app.util.kgCo2
import cl.costostock.app.viewmodel.MisOfertasViewModel
import cl.costostock.app.viewmodel.PublicarViewModel
import cl.costostock.app.util.Validadores
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun MisOfertasScreen(vm: MisOfertasViewModel, onEditar: (Long) -> Unit = {}) {
    val ofertas by vm.ofertas.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var porEliminar by remember { mutableStateOf<Oferta?>(null) }

    LaunchedEffect(mensaje) {
        mensaje?.let { snackbar.showSnackbar(it); vm.cerrarMensaje() }
    }
    porEliminar?.let { o ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar producto?") },
            text = { Text("«${o.titulo}» dejará de mostrarse a los compradores. Tu historial de ventas se conserva.") },
            confirmButton = { TextButton(onClick = { vm.eliminar(o.id); porEliminar = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
    val m by vm.metricas.collectAsStateWithLifecycle()
    val ahora by vm.ahora.collectAsStateWithLifecycle()
    val estadoProveedor by vm.estadoProveedor.collectAsStateWithLifecycle()
    Pantalla("Mis productos", snackbar = snackbar) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (estadoProveedor) {
                Estado.PENDIENTE -> item { BannerMensaje("Tu cuenta está pendiente de aprobación. Podrás publicar cuando un administrador la apruebe.", error = false) }
                Estado.RECHAZADO -> item { BannerMensaje("Tu cuenta de proveedor fue rechazada por el administrador.") }
                else -> {}
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metrica("Unidades vendidas", m.unidades.toString(), Modifier.weight(1f))
                    Metrica("Ingresos", m.ingresos.clp(), Modifier.weight(1f))
                    Metrica("CO₂ evitado", m.co2.kgCo2(), Modifier.weight(1f))
                }
            }
            if (ofertas.isEmpty()) {
                item { EstadoVacio("Aún no has publicado productos. Usa la pestaña Publicar.", Modifier.height(240.dp)) }
            }
            itemsIndexed(ofertas, key = { _, o -> o.id }) { i, o ->
                AparicionAnimada(i) {
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FotoOferta(o.fotoPath, Modifier.size(72.dp).clip(MaterialTheme.shapes.medium))
                            Column(Modifier.weight(1f)) {
                                Text(o.titulo, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (o.enOferta) "${o.precioOferta.clp()} (antes ${o.precioOriginal.clp()})" else "${o.precioOferta.clp()} · precio normal",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text("Stock restante: ${o.stock}", style = MaterialTheme.typography.bodyMedium)
                                val vig = o.vigenciaMillis
                                when {
                                    o.estado == Estado.PENDIENTE -> Text("Pendiente de revisión", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                                    o.estado == Estado.RECHAZADO -> Text("Rechazada por el administrador", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                                    vig == null -> Text("Sin vencimiento", style = MaterialTheme.typography.labelLarge)
                                    vig > ahora -> Contador(vig, ahora)
                                    else -> Text("Vencida", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onEditar(o.id) }) {
                                        Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
                                        Text("  Editar")
                                    }
                                    TextButton(onClick = { porEliminar = o }) {
                                        Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                        Text("  Eliminar", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metrica(titulo: String, valor: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(10.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelSmall)
            Text(valor, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicarScreen(vm: PublicarViewModel, onPublicada: () -> Unit, onVolver: (() -> Unit)? = null) {
    val s by vm.ui.collectAsStateWithLifecycle()
    val aprobado by vm.aprobado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(s.mensaje) {
        s.mensaje?.let { snackbar.showSnackbar(it); vm.cerrarMensaje() }
    }
    LaunchedEffect(s.publicada) {
        if (s.publicada) { vm.publicadaVista(); onPublicada() }
    }

    // --- Cámara (RF-14) ---
    val tomarFoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> vm.resultadoFoto(ok) }
    fun lanzarCamara() {
        try {
            val dir = File(context.filesDir, "fotos").apply { mkdirs() }
            val archivo = File(dir, "oferta_${System.currentTimeMillis()}.jpg")
            vm.prepararFoto(archivo)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
            tomarFoto.launch(uri)
        } catch (e: Exception) {
            vm.avisar("No se pudo abrir la cámara. Puedes publicar sin foto.")
        }
    }
    val pedirCamara = rememberSolicitudPermiso(
        permisos = PERMISOS_CAMARA,
        titulo = "Foto del producto",
        explicacion = "Necesitamos la cámara solo para tomar la foto de tu oferta.",
        onConcedido = { lanzarCamara() },
        onDenegado = { vm.avisar("Sin permiso de cámara: puedes publicar la oferta sin foto.") }
    )
    val hayCamara = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }

    // --- Ubicación (RF-15) ---
    val pedirUbicacion = rememberSolicitudPermiso(
        permisos = PERMISOS_UBICACION,
        titulo = "Punto de retiro",
        explicacion = "Usaremos tu ubicación actual solo para guardar las coordenadas del punto de retiro.",
        onConcedido = {
            Ubicacion.actual(context) { loc ->
                if (loc != null) vm.ubicacionObtenida(loc.latitude, loc.longitude)
                else vm.ubicacionNoDisponible("No pudimos obtener la ubicación (¿GPS apagado?). Ingresa la dirección a mano.")
            }
        },
        onDenegado = { vm.ubicacionNoDisponible("Sin permiso de ubicación: ingresa la dirección de retiro a mano.") }
    )

    Pantalla(if (vm.esEdicion) "Editar producto" else "Publicar producto", onBack = onVolver, snackbar = snackbar) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!aprobado) BannerMensaje("Tu cuenta aún no está aprobada: no puedes publicar hasta que un administrador la apruebe.")
                if (vm.esEdicion) BannerMensaje("Al guardar los cambios, el producto vuelve a revisión del administrador.", error = false)
                if (s.cargando) Text("Cargando producto…", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Switch(checked = s.enOferta, onCheckedChange = vm::enOferta)
                    Column {
                        Text(if (s.enOferta) "Es una oferta" else "Producto a precio normal", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (s.enOferta) "Precio rebajado y por tiempo limitado" else "Sin descuento ni vencimiento",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                CampoValidado(s.titulo.valor, vm::titulo, "Título", Icons.Default.Title, s.errTitulo)
                CampoValidado(s.descripcion.valor, vm::descripcion, "Descripción", Icons.Default.Description, s.errDescripcion, lineas = 3)

                var abierto by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
                    OutlinedTextField(
                        value = s.categoria, onValueChange = {}, readOnly = true, label = { Text("Categoría") },
                        leadingIcon = { Icon(Icons.Default.LocalOffer, null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                        Co2.categorias.keys.forEach { c ->
                            DropdownMenuItem(text = { Text(c) }, onClick = { vm.categoria(c); abierto = false })
                        }
                    }
                }

                if (s.enOferta) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoValidado(s.precioOriginal.valor, vm::precioOriginal, "Precio original", Icons.Default.AttachMoney, s.errPrecioOriginal, Modifier.weight(1f), KeyboardType.Number)
                        CampoValidado(s.precioOferta.valor, vm::precioOferta, "Precio oferta", Icons.Default.AttachMoney, s.errPrecioOferta, Modifier.weight(1f), KeyboardType.Number)
                    }
                } else {
                    CampoValidado(s.precioOriginal.valor, vm::precioOriginal, "Precio", Icons.Default.AttachMoney, s.errPrecioNormal, teclado = KeyboardType.Number)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoValidado(s.stock.valor, vm::stock, "Stock", Icons.Default.Inventory, s.errStock, Modifier.weight(1f), KeyboardType.Number)
                    CampoValidado(s.peso.valor, vm::peso, "Peso por unidad", Icons.Default.Scale, s.errPeso, Modifier.weight(1f), KeyboardType.Decimal, sufijo = "kg")
                }
                if (s.enOferta) {
                    SelectorVigencia(
                        fecha = s.fechaVigencia, hora = s.horaVigencia, error = s.errVigencia,
                        onFecha = vm::fechaVigencia, onHora = vm::horaVigencia
                    )
                }
                CampoValidado(s.direccion.valor, vm::direccion, "Dirección de retiro (el comprador retira aquí)", Icons.Default.Home, s.errDireccion)

                OutlinedButton(onClick = pedirUbicacion, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.MyLocation, null)
                    Text("  Usar mi ubicación actual")
                }
                if (s.latitud != null && s.longitud != null) {
                    Text(
                        String.format(java.util.Locale.US, "Coordenadas: %.5f, %.5f", s.latitud, s.longitud),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedButton(onClick = { if (hayCamara) pedirCamara() else vm.avisar("Este dispositivo no tiene cámara: publica sin foto.") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PhotoCamera, null)
                    Text(if (s.fotoPath == null) "  Tomar foto del producto" else "  Tomar otra foto")
                }
                if (s.fotoPath != null) {
                    FotoOferta(s.fotoPath, Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium))
                }

                AvisoRetiro(Modifier.padding(top = 8.dp))
                BotonAnimado(if (vm.esEdicion) "Guardar cambios" else "Enviar a revisión", vm::publicar, habilitado = s.valido && aprobado && !s.cargando, cargando = s.publicando, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}


private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Elige hasta cuándo está vigente la oferta: fecha en un calendario y hora en punto (0-23). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorVigencia(
    fecha: LocalDate?,
    hora: Int,
    error: String?,
    onFecha: (LocalDate) -> Unit,
    onHora: (Int) -> Unit
) {
    var verCalendario by remember { mutableStateOf(false) }
    var horasAbiertas by remember { mutableStateOf(false) }
    val textoHora = String.format(java.util.Locale.US, "%02d:00", hora)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Vigencia: hasta cuándo estará disponible la oferta", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { verCalendario = true }, modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Default.CalendarMonth, null)
                Text("  " + (fecha?.format(formatoFecha) ?: "Elegir fecha"))
            }
            ExposedDropdownMenuBox(
                expanded = horasAbiertas, onExpandedChange = { horasAbiertas = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = textoHora, onValueChange = {}, readOnly = true, singleLine = true,
                    label = { Text("Hora") },
                    leadingIcon = { Icon(Icons.Default.Schedule, null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(horasAbiertas) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = horasAbiertas, onDismissRequest = { horasAbiertas = false }) {
                    (0..23).forEach { h ->
                        DropdownMenuItem(
                            text = { Text(String.format(java.util.Locale.US, "%02d:00", h)) },
                            onClick = { onHora(h); horasAbiertas = false }
                        )
                    }
                }
            }
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else if (fecha != null) {
            Text(
                "La oferta termina el ${fecha.format(formatoFecha)} a las $textoHora",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (verCalendario) {
        val hoy = LocalDate.now()
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fecha?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            selectableDates = object : SelectableDates {
                // Solo desde hoy hasta el máximo de días permitido.
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val dia = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !dia.isBefore(hoy) && !dia.isAfter(hoy.plusDays(Validadores.MAX_VIGENCIA_DIAS.toLong()))
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { verCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let {
                        onFecha(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    verCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { verCalendario = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}
