package hu.ulpifex.nagyanyacsavar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ulpifex.nagyanyacsavar.R
import hu.ulpifex.nagyanyacsavar.data.Background
import hu.ulpifex.nagyanyacsavar.data.UiSize
import hu.ulpifex.nagyanyacsavar.game.Levels

@Composable
fun HomeScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BoltPicture(listOf(0, 1, 2, 3), vm.settings.symbols, Modifier.size(width = 130.dp, height = 170.dp))
        BasicText(
            stringResource(R.string.app_name),
            style = TextStyle(color = p.text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 46.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
        BigButton(
            text = stringResource(if (vm.hasGameInProgress) R.string.continue_game else R.string.play),
            subtitle = stringResource(R.string.level_n, vm.nextLevel),
            onClick = vm::continueGame,
            icon = Icons.Filled.PlayArrow,
            minHeight = 108.dp,
        )
        BigButton(stringResource(R.string.levels), { vm.open(Screen.LEVELS) }, primary = false,
            icon = Icons.AutoMirrored.Filled.List)
        BigButton(stringResource(R.string.settings), { vm.open(Screen.SETTINGS) }, primary = false,
            icon = Icons.Filled.Settings)
        BigButton(stringResource(R.string.help), { vm.open(Screen.HELP) }, primary = false, icon = Icons.Filled.Info)
    }
}

/** One bolt with the given nuts on it (bottom first), as on the board. */
@Composable
fun BoltPicture(nuts: List<Int>, symbols: Boolean, modifier: Modifier) {
    val halo = LocalPalette.current.halo
    Canvas(modifier) {
        val capacity = nuts.size
        val units = 0.3f + capacity + 0.45f + 0.1f
        val h = minOf(size.height / units, size.width / (BoardGeometry.NUT_ASPECT * 1.12f))
        val w = h * BoardGeometry.NUT_ASPECT
        val cx = size.width / 2
        val shaftTop = (size.height - units * h) / 2
        val base = shaftTop + h * (0.3f + capacity)
        drawBolt(cx, shaftTop, base, w, h)
        nuts.forEachIndexed { k, color ->
            drawNut(NutStyles.of(color), Offset(cx - w / 2, base - h * (k + 1)), w, h, symbols, halo)
        }
    }
}

@Composable
fun LevelsScreen(vm: AppViewModel) {
    val count = maxOf(Levels.LISTED, vm.unlocked + 10).let { (it + 2) / 3 * 3 }
    val state = rememberLazyGridState(initialFirstVisibleItemIndex = (vm.nextLevel - 7).coerceAtLeast(0))
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.levels), vm::back)
        Text(
            if (vm.freeLeft > 0) pluralStringResource(R.plurals.levels_free_left, vm.freeLeft, vm.freeLeft)
            else stringResource(R.string.levels_free_none),
            color = LocalPalette.current.text,
            fontSize = 21.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = state,
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(count) { i ->
                val level = i + 1
                LevelCell(
                    level = level,
                    unlocked = level <= vm.unlocked,
                    // The first locked level can be opened from here (free today, or for a Sétapont point).
                    openable = level == vm.unlocked + 1,
                    done = level in vm.completed,
                    current = level == vm.nextLevel,
                    onClick = { vm.playLevel(level) },
                )
            }
        }
    }
}

@Composable
private fun LevelCell(
    level: Int,
    unlocked: Boolean,
    openable: Boolean,
    done: Boolean,
    current: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val background = when {
        done -> p.done
        unlocked -> p.primary
        else -> p.locked
    }
    val foreground = when {
        done -> p.onDone
        unlocked -> p.onPrimary
        else -> p.text.copy(alpha = 0.65f)
    }
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(
                when {
                    current -> 5.dp
                    openable -> 4.dp
                    else -> 0.dp
                },
                when {
                    current -> p.text
                    openable -> p.primary
                    else -> Color.Transparent
                },
                shape,
            )
            .clickable(enabled = unlocked || openable, role = Role.Button, onClick = onClick),
    ) {
        Text(
            level.toString(),
            color = foreground,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
        )
        if (done) {
            Icon(
                Icons.Filled.Check, stringResource(R.string.level_done), tint = foreground,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp),
            )
        }
        if (!unlocked) {
            Icon(
                Icons.Filled.Lock,
                stringResource(if (openable) R.string.level_openable else R.string.level_locked),
                tint = foreground,
                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp).size(24.dp),
            )
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s = vm.settings
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.settings), vm::back)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SectionTitle(stringResource(R.string.size_title))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UiSize.entries.forEach { size ->
                    SizeChoice(size, s.size == size, { vm.updateSettings(s.copy(size = size)) }, Modifier.weight(1f))
                }
            }
            ToggleRow(stringResource(R.string.symbols_title), stringResource(R.string.symbols_desc), s.symbols) {
                vm.updateSettings(s.copy(symbols = it))
            }
            ToggleRow(stringResource(R.string.targets_title), stringResource(R.string.targets_desc), s.showTargets) {
                vm.updateSettings(s.copy(showTargets = it))
            }
            ToggleRow(stringResource(R.string.sound_title), null, s.sound) { vm.updateSettings(s.copy(sound = it)) }
            ToggleRow(stringResource(R.string.vibration_title), null, s.vibration) {
                vm.updateSettings(s.copy(vibration = it))
            }
            SectionTitle(stringResource(R.string.background_title))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Background.entries.forEach { bg ->
                    BackgroundChoice(bg, s.background == bg, { vm.updateSettings(s.copy(background = bg)) }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = LocalPalette.current.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun SizeChoice(size: UiSize, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .heightIn(min = 96.dp)
            .clip(shape)
            .border(if (selected) 6.dp else 2.dp, if (selected) p.select else p.secondaryBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Aa", color = p.text, fontSize = (26 * size.scale).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(
            stringResource(
                when (size) {
                    UiSize.SMALLER -> R.string.size_smaller
                    UiSize.NORMAL -> R.string.size_normal
                    UiSize.LARGER -> R.string.size_larger
                }
            ),
            color = p.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun ToggleRow(title: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(shape)
            .border(2.dp, p.secondaryBorder, shape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            if (description != null) {
                Text(description, color = p.dimText, fontSize = 18.sp, lineHeight = 23.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.scale(1.35f).padding(horizontal = 8.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onPrimary,
                checkedTrackColor = p.primary,
                checkedBorderColor = p.secondaryBorder,
                uncheckedThumbColor = p.text,
                uncheckedTrackColor = p.bar,
                uncheckedBorderColor = p.secondaryBorder,
            ),
        )
    }
}

@Composable
private fun BackgroundChoice(bg: Background, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val sample = Palettes.of(bg)
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(76.dp)
            .clip(shape)
            .background(sample.background)
            .border(if (selected) 6.dp else 2.dp, if (selected) p.select else p.secondaryBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) Icon(Icons.Filled.Check, null, tint = sample.text, modifier = Modifier.size(24.dp))
            Text(
                stringResource(
                    when (bg) {
                        Background.BLUE -> R.string.bg_blue
                        Background.DARK -> R.string.bg_dark
                        Background.LIGHT -> R.string.bg_light
                    }
                ),
                color = sample.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun HelpScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        ScreenHeader(stringResource(R.string.help), vm::back)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HelpText(R.string.help_1)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                val picture = Modifier.weight(1f).height(120.dp)
                BoltPicture(listOf(1, 0, 1, 0), vm.settings.symbols, picture)
                BoltPicture(listOf(0, 1, 0, 1), vm.settings.symbols, picture)
                Text("→", color = p.text, fontSize = 36.sp, modifier = Modifier.padding(bottom = 36.dp))
                BoltPicture(listOf(0, 0, 0, 0), vm.settings.symbols, picture)
                BoltPicture(listOf(1, 1, 1, 1), vm.settings.symbols, picture)
            }
            HelpText(R.string.help_2)
            HelpText(R.string.help_3)
            HelpText(R.string.help_4)
            HelpText(R.string.help_5)
            HelpText(R.string.help_6)
            HelpText(R.string.help_7)
            HelpText(R.string.help_8)
            HelpText(R.string.help_9)
            SectionTitle(stringResource(R.string.help_colors))
            NutStyles.all.forEachIndexed { color, style ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(width = 80.dp, height = 50.dp)) {
                        drawNut(style, Offset(0f, 0f), size.width, size.height, true, p.halo)
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        stringResource(R.string.nut_name, stringResource(style.colorName), stringResource(style.symbolName)),
                        color = p.text,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (color == NutStyles.all.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HelpText(id: Int) {
    Text(stringResource(id), color = LocalPalette.current.text, fontSize = 23.sp, lineHeight = 31.sp)
}
