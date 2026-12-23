package id.aniverse.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF07070B)
val Surface = Color(0xFF0E0E14)
val SurfaceElevated = Color(0xFF15151D)
val CardBg = Color(0xFF101017)
val SoftBg = Color(0x0AFFFFFF)
val BorderColor = Color(0x1AFFFFFF)
val BorderSoft = Color(0x0DFFFFFF)

val Rose = Color(0xFFF43F5E)
val RoseGlow = Color(0xFFFB7185)
val RosePale = Color(0xFFFDA4AF)
val RoseBg = Color(0x26F43F5E)
val RoseBorder = Color(0x66FB7185)
val RoseText = Color(0xFFFECDD3)

val Amber = Color(0xFFFCD34D)
val AmberBg = Color(0x1AFBBF24)
val AmberBorder = Color(0x33FBBF24)
val AmberText = Color(0xFFFDE68A)

val TextPrimary = Color(0xFFF4F4F5)
val TextSecondary = Color(0xFFD4D4D8)
val TextMuted = Color(0xFFA1A1AA)
val TextDim = Color(0xFF71717A)
val TextFaint = Color(0xFF52525B)
val PosterBg = Color(0xFF18181B)

private val AniVerseColors = darkColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = RoseBg,
    onPrimaryContainer = RoseText,
    secondary = RoseGlow,
    onSecondary = Color.White,
    background = Bg,
    onBackground = TextPrimary,
    surface = Bg,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderColor,
    error = Color(0xFFF87171),
)

@Composable
fun AniVerseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AniVerseColors, content = content)
}
