package cl.costostock.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta tomada de la web costostock.cl: naranja de marca, cabecera crema y fondo gris cálido.
private val NaranjaMarca = Color(0xFFEA6F0A)     // botones, badges y degradado del destacado
private val CremaCabecera = Color(0xFFF9ECE2)    // barra superior y menú de la web
private val CremaSuave = Color(0xFFF8E7D8)       // chip de la sección activa
private val FondoPagina = Color(0xFFF8F6F3)      // fondo general de la web
private val TextoOscuro = Color(0xFF1F1A17)

private val Claro = lightColorScheme(
    primary = NaranjaMarca, onPrimary = Color.White,
    primaryContainer = CremaCabecera, onPrimaryContainer = Color(0xFF4A2200),
    secondary = Color(0xFFB85600), onSecondary = Color.White,
    secondaryContainer = CremaSuave, onSecondaryContainer = Color(0xFF4A2200),
    tertiary = Color(0xFF6B4E3D), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1E4D8), onTertiaryContainer = Color(0xFF2B1A0E),
    error = Color(0xFFC62828), onError = Color.White,
    errorContainer = Color(0xFFFFDAD4), onErrorContainer = Color(0xFF410002),
    background = FondoPagina, onBackground = TextoOscuro,
    surface = FondoPagina, onSurface = TextoOscuro,
    surfaceVariant = Color(0xFFF1E6DC), onSurfaceVariant = Color(0xFF5C4A3E),
    outline = Color(0xFFB59F8F), outlineVariant = Color(0xFFE3D3C5),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBF8F5),
    surfaceContainer = Color(0xFFF6EEE7),
    surfaceContainerHigh = Color(0xFFF3EAE1),
    surfaceContainerHighest = Color(0xFFF0E6DC)
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFFF9A4D), onPrimary = Color(0xFF4A2300),
    primaryContainer = Color(0xFF7A3A00), onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFFFB77A), onSecondary = Color(0xFF4A2500),
    secondaryContainer = Color(0xFF5E3000), onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFFD9B8A3), onTertiary = Color(0xFF3B2314),
    tertiaryContainer = Color(0xFF52392B), onTertiaryContainer = Color(0xFFF1E4D8),
    background = Color(0xFF1C1410), onBackground = Color(0xFFEDE0D6),
    surface = Color(0xFF1C1410), onSurface = Color(0xFFEDE0D6),
    surfaceVariant = Color(0xFF4E4036), onSurfaceVariant = Color(0xFFD5C3B6),
    outline = Color(0xFF9D8B7E), outlineVariant = Color(0xFF4E4036),
    surfaceContainerLowest = Color(0xFF140E0A),
    surfaceContainerLow = Color(0xFF1E1712),
    surfaceContainer = Color(0xFF241B15),
    surfaceContainerHigh = Color(0xFF2E241D),
    surfaceContainerHighest = Color(0xFF392E26)
)

@Composable
fun CostoStockTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, content = content)
}
