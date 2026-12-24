package hu.ulpifex.nagyanyacsavar.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import hu.ulpifex.nagyanyacsavar.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(vm: AppViewModel) {
    val p = LocalPalette.current
    val game = vm.game
    val settings = vm.settings
    val haptics = LocalHapticFeedback.current
    val latestSettings by rememberUpdatedState(settings)

    // Slow thinking is fine: the screen must not go dark in the middle of a level.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val lift = remember(game?.lifted) { Animatable(if (game?.lifted == null) 1f else 0f) }
    LaunchedEffect(game?.lifted) { lift.animateTo(1f, tween(140)) }
    val flightSerial = game?.flight?.serial
    val flightAnim = remember(flightSerial) { Animatable(if (flightSerial == null) 1f else 0f) }
    LaunchedEffect(flightSerial) { flightAnim.animateTo(1f, tween(330)) }
    val shake = remember { Animatable(1f) }
    var shakeBolt by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val vibrate = latestSettings.vibration
            when (event) {
                GameEvent.Lifted -> if (vibrate) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                is GameEvent.Placed -> if (vibrate && event.finishedBolt) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                is GameEvent.Refused -> {
                    shakeBolt = event.bolt
                    if (vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    launch {
                        shake.snapTo(0f)
                        shake.animateTo(1f, tween(450))
                    }
                }
            }
        }
    }

    val message = vm.message
    // The time runs only while the board is shown: a message set while the level is being dealt (a free new
    // level, levels opened with a point) must not run out before it could be read.
    val showingBoard = game != null
    LaunchedEffect(message, showingBoard) {
        if (message != null && showingBoard && message.kind != MessageKind.THINKING) {
            // The longer news about new levels and points stays a while longer.
            val unlockNews = message.kind == MessageKind.FREE_LEVEL || message.kind == MessageKind.LEVELS_OPENED
            delay(if (unlockNews) 8000 else 4500)
            vm.clearMessage(message)
        }
    }

    val won = game?.won == true
    var showWin by remember(game?.level) { mutableStateOf(false) }
    LaunchedEffect(won) {
        if (won) {
            delay(900)
            showWin = true
        } else {
            showWin = false
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(p.bar)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarButton(stringResource(R.string.menu), Icons.Filled.Home, vm::back)
            Text(
                stringResource(R.string.level_n, game?.level ?: vm.loadingLevel ?: vm.nextLevel),
                color = p.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }

        if (game == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.loading), color = p.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            return@Column
        }

        val liftedName = game.lifted?.let { bolt ->
            val style = NutStyles.of(game.board.top(bolt) ?: 0)
            stringResource(R.string.nut_name, stringResource(style.colorName), stringResource(style.symbolName))
        }
        InfoLine(
            text = when {
                message != null -> messageText(message)
                won -> stringResource(R.string.info_won)
                game.deadEnd -> stringResource(R.string.info_dead_end)
                game.lifted != null -> stringResource(
                    R.string.info_lifted, game.board.topGroupSize(game.lifted), liftedName.orEmpty(),
                )
                else -> stringResource(
                    R.string.info_done, game.board.completeCount, game.board.colorCount,
                )
            },
            highlighted = message != null || game.deadEnd,
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            BoardView(
                board = game.board,
                lifted = game.lifted,
                hintTarget = game.hintTarget,
                liftProgress = lift.value,
                flight = game.flight,
                flightProgress = flightAnim.value,
                shakeBolt = shakeBolt,
                shakeProgress = shake.value,
                settings = settings,
                onTap = vm::tap,
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp),
            )
            if (won && showWin) WinPanel(game.level, onNext = vm::startNextLevel, onMenu = vm::back)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(p.bar)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionButton(
                stringResource(R.string.action_undo), GameIcons.Undo, vm::undo, Modifier.weight(1f),
                looksEnabled = vm.canUndo, attention = game.deadEnd,
            )
            ActionButton(stringResource(R.string.action_restart), Icons.Filled.Refresh, vm::restart, Modifier.weight(1f))
            ActionButton(stringResource(R.string.action_hint), GameIcons.Bulb, vm::hint, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun messageText(m: Message): String = when (m.kind) {
    MessageKind.EMPTY_SOURCE -> stringResource(R.string.msg_empty_source)
    MessageKind.SOURCE_DONE -> stringResource(R.string.msg_source_done)
    MessageKind.TARGET_FULL -> stringResource(R.string.msg_target_full)
    MessageKind.WRONG_COLOR -> stringResource(R.string.msg_wrong_color)
    MessageKind.NOTHING_TO_UNDO -> stringResource(R.string.msg_nothing_to_undo)
    MessageKind.THINKING -> stringResource(R.string.msg_thinking)
    MessageKind.HINT -> stringResource(R.string.msg_hint)
    MessageKind.HINT_LOST -> stringResource(R.string.msg_hint_lost)
    MessageKind.HINT_UNKNOWN -> stringResource(R.string.msg_hint_unknown)
    MessageKind.BOLT_DONE -> stringResource(R.string.msg_bolt_done)
    MessageKind.RESTARTED -> stringResource(R.string.msg_restarted)
    MessageKind.AT_START -> stringResource(R.string.msg_at_start)
    MessageKind.FREE_LEVEL -> {
        val left = m.args.firstOrNull() ?: 0
        if (left > 0) pluralStringResource(R.plurals.msg_free_level, left, left)
        else stringResource(R.string.msg_free_level_last)
    }
    MessageKind.LEVELS_OPENED ->
        stringResource(R.string.unlock_opened, m.args[0], m.args[1]) + " " + pointsLeft(m.args[2])
}

/**
 * The lines under the top bar: how far the level is, or for a few seconds a message on a bright band. Always as
 * tall as its longest text: the board gets the rest of the screen, and it must not be laid out anew (the bolts
 * jumping from two rows to one) just because a longer text appears. With very large letters the longest texts are
 * drawn a little smaller, so that their end is not cut off.
 */
@Composable
internal fun InfoLine(text: String, highlighted: Boolean) {
    val p = LocalPalette.current
    val textHeight = with(LocalDensity.current) { INFO_FONT_SIZE.toDp() } * (INFO_LINE_HEIGHT * INFO_LINES)
    Box(
        Modifier
            .fillMaxWidth()
            .height(textHeight + 8.dp)
            .background(if (highlighted) p.primary else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (highlighted) p.onPrimary else p.text,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = INFO_FONT_SIZE, stepSize = 1.sp),
            lineHeight = INFO_LINE_HEIGHT.em,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = INFO_LINES,
        )
    }
}

private const val INFO_LINES = 3
private val INFO_FONT_SIZE = 21.sp

/** Relative to the letters: Android enlarges large letters less than small ones, so a height in sp would differ. */
private const val INFO_LINE_HEIGHT = 1.2f

@Composable
private fun ActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    looksEnabled: Boolean = true,
    attention: Boolean = false,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val pulse by rememberInfiniteTransition(label = "attention").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "attentionPulse",
    )
    Column(
        modifier
            .height(90.dp)
            .alpha(if (looksEnabled) 1f else 0.5f)
            .clip(shape)
            .background(p.primary)
            .border(if (attention) 5.dp else 0.dp, if (attention) p.hint.copy(alpha = 0.4f + 0.6f * pulse) else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(38.dp))
        Text(label, color = p.onPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Covers the board and swallows taps, so nothing happens behind the panel. */
@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun WinPanel(level: Int, onNext: () -> Unit, onMenu: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Scrim {
        FallingNuts(Modifier.fillMaxSize())
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .clip(shape)
                .background(p.bar)
                .border(3.dp, p.secondaryBorder, shape)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.win_title), color = p.primary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.win_text, level), color = p.text, fontSize = 28.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            BigButton(stringResource(R.string.next_level), onNext, icon = Icons.Filled.PlayArrow, minHeight = 96.dp)
            BigButton(stringResource(R.string.menu), onMenu, primary = false, icon = Icons.Filled.Home)
        }
    }
}

private class Falling(random: Random) {
    val x = random.nextFloat()
    val start = random.nextFloat()
    val speed = 0.5f + random.nextFloat() * 0.7f
    val sway = random.nextFloat()
    val spin = random.nextFloat() * 2f - 1f
    val color = random.nextInt(NutStyles.all.size)
}

/** The celebration: small nuts tumbling down behind the panel. */
@Composable
private fun FallingNuts(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "falling").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "fallingTime",
    )
    val pieces = remember { List(40) { Falling(Random(it)) } }
    Canvas(modifier) {
        val h = 22.dp.toPx()
        val w = h * BoardGeometry.NUT_ASPECT
        for (piece in pieces) {
            val y = ((piece.start + t * piece.speed) % 1.15f - 0.08f) * size.height
            val x = piece.x * size.width + sin((t * 3f + piece.sway) * 2f * PI).toFloat() * 16.dp.toPx()
            rotate(t * 540f * piece.spin, Offset(x, y)) {
                drawNut(NutStyles.of(piece.color), Offset(x - w / 2, y - h / 2), w, h, false, null)
            }
        }
    }
}
