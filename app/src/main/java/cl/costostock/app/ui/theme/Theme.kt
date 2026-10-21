package cl.costostock.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Verde = Color(0xFF2E7D32)
private val VerdeClaro = Color(0xFFA5D6A7)
private val Naranja = Color(0xFFEF6C00)

private val Claro = lightColorScheme(
    primary = Verde, onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9), onPrimaryContainer = Color(0xFF0B2E0E),
    secondary = Naranja, onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0B2), onSecondaryContainer = Color(0xFF3E1F00),
    tertiary = Color(0xFF00695C), tertiaryContainer = Color(0xFFCCE8E4), onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFF7FBF5), surface = Color(0xFFF7FBF5),
    surfaceVariant = Color(0xFFE3EBE0)
)

private val Oscuro = darkColorScheme(
    primary = VerdeClaro, onPrimary = Color(0xFF0B2E0E),
    primaryContainer = Color(0xFF1B5E20), onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = Color(0xFFFFB74D), onSecondary = Color(0xFF3E1F00),
    secondaryContainer = Color(0xFF7A3E00), onSecondaryContainer = Color(0xFFFFE0B2),
    tertiary = Color(0xFF80CBC4), tertiaryContainer = Color(0xFF00504A), onTertiaryContainer = Color(0xFFCCE8E4),
    background = Color(0xFF101410), surface = Color(0xFF101410),
    surfaceVariant = Color(0xFF2B332A)
)

@Composable
fun CostoStockTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, content = content)
}
