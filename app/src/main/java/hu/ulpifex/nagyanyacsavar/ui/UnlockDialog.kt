package hu.ulpifex.nagyanyacsavar.ui

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import hu.ulpifex.nagyanyacsavar.R
import hu.ulpifex.nagyanyacsavar.data.Purchase
import hu.ulpifex.nagyanyacsavar.data.Unlocker
import java.text.NumberFormat

/** The panel about new levels: the big Yes / No question for a Sétapont point, or why nothing more opens. */
@Composable
fun UnlockDialog(vm: AppViewModel, prompt: UnlockPrompt) {
    // The dialog has its own window: the size setting (density) and the colours are handed over explicitly.
    val density = LocalDensity.current
    val palette = LocalPalette.current
    val waiting = prompt == UnlockPrompt.Waiting
    Dialog(
        onDismissRequest = vm::dismissUnlock,
        properties = DialogProperties(
            dismissOnBackPress = !waiting,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        CompositionLocalProvider(LocalDensity provides density) {
            CsavarTheme(palette) { Panel(vm, prompt) }
        }
    }
}

@Composable
private fun Panel(vm: AppViewModel, prompt: UnlockPrompt) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(p.bar)
            .border(3.dp, p.secondaryBorder, shape)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.unlock_title),
            color = p.primary,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        when (prompt) {
            UnlockPrompt.Waiting -> {
                PanelText(stringResource(R.string.unlock_wait), bold = true)
                Spacer(Modifier.height(8.dp))
            }
            is UnlockPrompt.Ask -> {
                PanelText(
                    stringResource(R.string.unlock_ask, prompt.last - prompt.first + 1, prompt.first, prompt.last),
                    bold = true,
                )
                PanelText(
                    stringResource(R.string.unlock_cost) + " " +
                        pluralStringResource(R.plurals.unlock_balance, prompt.balance, prompt.balance)
                )
                BigButton(stringResource(R.string.unlock_yes), vm::confirmUnlock, icon = Icons.Filled.Check, minHeight = 96.dp)
                BigButton(stringResource(R.string.unlock_no), vm::dismissUnlock, primary = false, icon = Icons.Filled.Close)
            }
            UnlockPrompt.NoMoreToday -> {
                PanelText(stringResource(R.string.unlock_no_more_today, Unlocker.FREE_PER_DAY), bold = true)
                PanelText(stringResource(R.string.unlock_setapont_hint))
                PanelText(stringResource(R.string.unlock_replay))
                OkButton(vm)
            }
            is UnlockPrompt.NotEnoughPoints -> {
                PanelText(stringResource(R.string.unlock_not_enough), bold = true)
                if (prompt.stepsToNextPoint > 0) {
                    // Grouped like in Sétapont ("1 000").
                    val steps = NumberFormat.getIntegerInstance().format(prompt.stepsToNextPoint)
                    PanelText(pluralStringResource(R.plurals.unlock_steps_to_next, prompt.stepsToNextPoint, steps))
                }
                PanelText(stringResource(R.string.unlock_replay))
                OpenSetapontButton(vm)
                OkButton(vm)
            }
            is UnlockPrompt.Opened -> {
                PanelText(stringResource(R.string.unlock_opened, prompt.first, prompt.last), bold = true)
                PanelText(pointsLeft(prompt.balance))
                OkButton(vm)
            }
            is UnlockPrompt.Failed -> {
                PanelText(
                    stringResource(
                        when (prompt.outcome) {
                            Purchase.NotEnoughPoints -> R.string.unlock_not_enough
                            Purchase.Unavailable -> R.string.unlock_unavailable
                            Purchase.TryLater -> R.string.unlock_try_later
                            else -> R.string.unlock_failed
                        }
                    ),
                    bold = true,
                )
                PanelText(stringResource(R.string.unlock_replay))
                OkButton(vm)
            }
        }
    }
}

/** "3 points left", or that none is left. */
@Composable
fun pointsLeft(balance: Int): String =
    if (balance > 0) pluralStringResource(R.plurals.unlock_points_left, balance, balance)
    else stringResource(R.string.unlock_points_none)

@Composable
private fun PanelText(text: String, bold: Boolean = false) {
    Text(
        text,
        color = LocalPalette.current.text,
        fontSize = if (bold) 27.sp else 23.sp,
        lineHeight = if (bold) 34.sp else 30.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OkButton(vm: AppViewModel) {
    BigButton(stringResource(R.string.unlock_ok), vm::dismissUnlock, icon = Icons.Filled.Check)
}

@Composable
private fun OpenSetapontButton(vm: AppViewModel) {
    val context = LocalContext.current
    BigButton(
        stringResource(R.string.unlock_open_setapont),
        onClick = {
            val intent = vm.setapontIntent()
            vm.dismissUnlock()
            if (intent != null) {
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    // Uninstalled meanwhile: the panel is closed, nothing else to do.
                }
            }
        },
        primary = false,
    )
}
