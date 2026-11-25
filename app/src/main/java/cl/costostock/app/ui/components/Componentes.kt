package cl.costostock.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import cl.costostock.app.util.tiempoRestante
import cl.costostock.app.util.usd
import cl.costostock.app.util.clpADolares
import cl.costostock.app.util.pesosConDecimales
import cl.costostock.app.data.remote.ApiFactory
import cl.costostock.app.data.remote.Indicadores
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File

/** Estructura común de pantalla: barra superior con "volver" opcional + snackbars. RNF-03/04. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(
    titulo: String,
    onBack: (() -> Unit)? = null,
    snackbar: SnackbarHostState? = null,
    acciones: @Composable () -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = { acciones() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { snackbar?.let { SnackbarHost(it) } },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        content = contenido
    )
}

/** Campo con ícono, mensaje y símbolo de error (RF-17, IE 2.1.2). */
@Composable
fun CampoValidado(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    modifier: Modifier = Modifier,
    teclado: KeyboardType = KeyboardType.Text,
    esPassword: Boolean = false,
    lineas: Int = 1,
    sufijo: String? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (error != null) {
                    Icon(
                        Icons.Default.Error, contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                if (esPassword) {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                        )
                    }
                }
            }
        },
        suffix = if (sufijo != null) { { Text(sufijo) } } else null,
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        singleLine = lineas == 1,
        minLines = lineas,
        keyboardOptions = KeyboardOptions(keyboardType = if (esPassword) KeyboardType.Password else teclado),
        visualTransformation = if (esPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier.fillMaxWidth()
    )
}

/** Botón con retroalimentación visual: se encoge al presionar y muestra progreso (RNF-06). */
@Composable
fun BotonAnimado(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.95f else 1f, label = "escalaBoton")
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        interactionSource = interaccion,
        modifier = modifier.fillMaxWidth().scale(escala)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp), strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(texto)
        }
    }
}

/** Aparición animada escalonada para elementos de una lista (RNF-06). */
@Composable
fun AparicionAnimada(indice: Int, contenido: @Composable () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(minOf(indice, 8) * 60L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 })
    ) { contenido() }
}

/** Contador regresivo (RF-05): cambia de color con menos de 10 minutos. */
@Composable
fun Contador(vigenciaMillis: Long, ahora: Long, modifier: Modifier = Modifier) {
    val restante = vigenciaMillis - ahora
    val urgente = restante < 10 * 60_000
    val color by animateColorAsState(
        if (urgente) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        label = "colorContador"
    )
    val escala by animateFloatAsState(if (urgente && (restante / 1000) % 2 == 0L) 1.06f else 1f, label = "pulso")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.scale(escala).semantics { contentDescription = "Tiempo restante ${tiempoRestante(restante)}" }
    ) {
        Icon(Icons.Default.Timer, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            " " + tiempoRestante(restante),
            color = color,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun FotoOferta(fotoPath: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val recurso = remember(fotoPath, context) {
        fotoPath?.takeIf { it.startsWith("builtin:") }?.removePrefix("builtin:")?.let {
            context.resources.getIdentifier(it, "drawable", context.packageName)
        } ?: 0
    }
    // Foto subida al servidor ("/uploads/x.jpg"): se descarga con Coil desde la URL del servidor.
    val urlServidor = remember(fotoPath) {
        fotoPath?.takeIf { it.startsWith("/uploads/") }?.let { ApiFactory.urlAbsoluta(it) }
    }
    // Foto local (recién tomada con la cámara, antes de publicarla).
    val archivo = remember(fotoPath) {
        fotoPath?.takeIf { !it.startsWith("builtin:") && !it.startsWith("/uploads/") }?.let(::File)
    }
    when {
        recurso != 0 -> Image(
            painter = painterResource(recurso), contentDescription = "Foto del producto",
            contentScale = ContentScale.Crop, modifier = modifier
        )
        urlServidor != null -> AsyncImage(
            model = urlServidor, contentDescription = "Foto del producto",
            contentScale = ContentScale.Crop, modifier = modifier
        )
        archivo?.exists() == true -> AsyncImage(
            model = archivo, contentDescription = "Foto del producto",
            contentScale = ContentScale.Crop, modifier = modifier
        )
        else -> Box(
            modifier.background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Eco, contentDescription = "Sin foto",
                tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
fun EtiquetaDescuento(porcentaje: Int) {
    Surface(color = MaterialTheme.colorScheme.secondary, shape = MaterialTheme.shapes.small) {
        Text(
            "-$porcentaje%", color = MaterialTheme.colorScheme.onSecondary,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun EstadoVacio(texto: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(texto, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun BannerMensaje(texto: String, error: Boolean = true, modifier: Modifier = Modifier) {
    val fondo = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val frente = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(color = fondo, shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (error) Icon(Icons.Default.Error, contentDescription = null, tint = frente)
            Text(texto, color = frente, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun Dato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Recordatorio: la app solo intermedia; el comprador retira el producto (no hay reparto). */
@Composable
fun AvisoRetiro(modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Text(
                "Costo Stock es un intermediario y no realiza reparto. Debes retirar el producto en persona en el punto de retiro indicado, presentando tu voucher.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}


/** Indicadores económicos de la API externa (dólar, UF, euro). Si no hay datos, no muestra nada. */
@Composable
fun IndicadoresResumen(indicadores: Indicadores?, modifier: Modifier = Modifier) {
    val dolar = indicadores?.dolar?.valor
    val uf = indicadores?.uf?.valor
    val euro = indicadores?.euro?.valor
    if (dolar == null && uf == null && euro == null) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Indicadores de hoy", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                dolar?.let { Text("Dólar ${pesosConDecimales(it)}", style = MaterialTheme.typography.bodySmall) }
                euro?.let { Text("Euro ${pesosConDecimales(it)}", style = MaterialTheme.typography.bodySmall) }
                uf?.let { Text("UF ${pesosConDecimales(it)}", style = MaterialTheme.typography.bodySmall) }
            }
            Text("Fuente: mindicador.cl", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Precio aproximado en dólares usando el valor del día de la API externa. */
@Composable
fun PrecioEnDolares(precioPesos: Int, indicadores: Indicadores?, modifier: Modifier = Modifier) {
    val dolar = indicadores?.dolar?.valor
    val equivalente = clpADolares(precioPesos, dolar) ?: return
    Text(
        "≈ ${usd(equivalente)} (dólar observado ${pesosConDecimales(dolar ?: return)})",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
