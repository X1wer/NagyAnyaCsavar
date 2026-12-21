package hu.ulpifex.nagyanyacsavar.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import hu.ulpifex.nagyanyacsavar.data.Background

/** Every colour of a screen: strong contrasts for weak eyes. */
data class Palette(
    val isLight: Boolean,
    val background: Color,
    val bar: Color,
    val text: Color,
    val dimText: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondaryBorder: Color,
    /** The frame around the lifted nuts. */
    val select: Color,
    /** The hint's frame. */
    val hint: Color,
    /** The arrows over the bolts the lifted nuts may go to. */
    val target: Color,
    val done: Color,
    val onDone: Color,
    val locked: Color,
    /** A light ring around the dark outline of the nuts, so dark nuts stand out from a dark background. */
    val halo: Color?,
)

/** The metal parts and the outlines, the same on every background. */
object Steel {
    val shaft = Color(0xFFC3CDD3)
    val thread = Color(0xFF6F7E88)
    val head = Color(0xFF8FA0AA)
    val outline = Color(0xFF1B1B1B)
}

object Palettes {
    val blue = Palette(
        isLight = false,
        background = Color(0xFF1D3B5A),
        bar = Color(0xFF10243A),
        text = Color.White,
        dimText = Color(0xFFDCE6F0),
        primary = Color(0xFFFFD54F),
        onPrimary = Color(0xFF1B1B1B),
        secondaryBorder = Color.White,
        select = Color(0xFFFFEB3B),
        hint = Color(0xFF00E5FF),
        target = Color(0xFF69F0AE),
        done = Color(0xFF66BB6A),
        onDone = Color(0xFF0B2E13),
        locked = Color(0xFF3C5670),
        halo = Color(0xE6FFFFFF),
    )

    val dark = blue.copy(
        background = Color(0xFF121212),
        bar = Color(0xFF000000),
        dimText = Color(0xFFE0E0E0),
        locked = Color(0xFF424242),
    )

    val light = blue.copy(
        isLight = true,
        background = Color(0xFFEFE6D2),
        bar = Color(0xFFDCCFB4),
        text = Color(0xFF1B1B1B),
        dimText = Color(0xFF3A3A3A),
        primary = Color(0xFF1A3D7C),
        onPrimary = Color.White,
        secondaryBorder = Color(0xFF1B1B1B),
        select = Color(0xFFFF6D00),
        hint = Color(0xFF0057FF),
        target = Color(0xFF00873C),
        done = Color(0xFF2E7D32),
        onDone = Color.White,
        locked = Color(0xFFC4B89F),
        halo = null,
    )

    fun of(background: Background) = when (background) {
        Background.BLUE -> blue
        Background.DARK -> dark
        Background.LIGHT -> light
    }
}

val LocalPalette = staticCompositionLocalOf { Palettes.blue }

@Composable
fun CsavarTheme(palette: Palette, content: @Composable () -> Unit) {
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.background,
            onSurface = palette.text,
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.background,
            onSurface = palette.text,
        )
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
