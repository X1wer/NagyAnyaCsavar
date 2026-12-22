package hu.ulpifex.nagyanyacsavar.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun NagyAnyaCsavarApp(vm: AppViewModel = viewModel()) {
    val palette = Palettes.of(vm.settings.background)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = palette.isLight
                isAppearanceLightNavigationBars = palette.isLight
            }
        }
    }

    // The size setting scales everything; a very large system font size is capped, because the texts are
    // already large and would push out of the buttons.
    val density = LocalDensity.current
    val scale = vm.settings.size.scale
    val adjusted = remember(density, scale) {
        Density(density.density * scale, density.fontScale.coerceAtMost(1.3f))
    }

    BackHandler(enabled = vm.screen != Screen.HOME) { vm.back() }

    CompositionLocalProvider(LocalDensity provides adjusted) {
        CsavarTheme(palette) {
            Box(Modifier.fillMaxSize().background(palette.background)) {
                when (vm.screen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.LEVELS -> LevelsScreen(vm)
                    Screen.GAME -> GameScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                    Screen.HELP -> HelpScreen(vm)
                }
                vm.unlock?.let { UnlockDialog(vm, it) }
            }
        }
    }
}
