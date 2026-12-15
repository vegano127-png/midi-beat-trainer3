package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.midi.MidiMessageParser
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.DrumPadSpec
import com.example.rhythm.PadVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPadIdle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DrumPadGrid(
    padStates: Map<Int, PadVisualState>,
    learningPadIndex: Int?,
    onPadDown: (Int) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rows = DrumPadCatalog.displayGridOrder.chunked(4)
    val gap = if (compact) 5.dp else 8.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        rows.forEach { rowPads ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                rowPads.forEach { pad ->
                    val state = padStates[pad.index] ?: PadVisualState(assignedMidiNote = pad.defaultMidiNote)
                    DrumPadTile(
                        pad = pad,
                        state = state,
                        isLearning = learningPadIndex == pad.index,
                        compact = compact,
                        onPadDown = { onPadDown(pad.index) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun DrumPadTile(
    pad: DrumPadSpec,
    state: PadVisualState,
    isLearning: Boolean,
    compact: Boolean,
    onPadDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (state.isLit) 0.96f else 1f,
        animationSpec = tween(durationMillis = 55),
        label = "padScale"
    )

    val targetBorderColor = when {
        isLearning -> LedAmber
        state.isLit -> pad.accentColor
        state.isUpcomingCue -> pad.accentColor.copy(alpha = 0.88f)
        else -> StudioBorder
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 65),
        label = "padBorder"
    )

    val fillBrush = when {
        state.isLit -> Brush.radialGradient(
            colors = listOf(
                pad.accentColor.copy(alpha = (0.45f + 0.45f * state.intensity).coerceAtMost(0.9f)),
                pad.accentColor.copy(alpha = 0.22f)
            )
        )
        state.isUpcomingCue -> Brush.verticalGradient(
            colors = listOf(
                pad.accentColor.copy(alpha = 0.16f),
                StudioPadIdle
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                StudioPadIdle,
                StudioObsidian.copy(alpha = 0.92f)
            )
        )
    }

    val currentOnPadDown by rememberUpdatedState(onPadDown)
    val cdText = "${pad.padNumber}번 패드 ${pad.fullName}, MIDI 노트 ${state.assignedMidiNote}"

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
            .background(fillBrush)
            .border(
                width = if (state.isLit || isLearning || state.isUpcomingCue) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(if (compact) 8.dp else 10.dp)
            )
            .pointerInput(pad.index) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    currentOnPadDown()
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cdText
                onClick {
                    currentOnPadDown()
                    true
                }
            }
            .padding(if (compact) 5.dp else 7.dp)
            .testTag("drum_pad_${pad.index}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top LED strip + Pad #
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(if (compact) 2.5.dp else 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (state.isLit || state.isUpcomingCue) pad.accentColor
                            else pad.accentColor.copy(alpha = 0.45f)
                        )
                )
                Text(
                    text = "${pad.padNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 9.sp else 10.sp
                    ),
                    color = if (state.isLit) TextPrimary else TextMuted
                )
            }

            // Center Voice Label
            Text(
                text = if (isLearning) "입력 대기…" else pad.shortName,
                style = if (compact) {
                    MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp)
                } else {
                    MaterialTheme.typography.titleSmall
                },
                fontWeight = FontWeight.Bold,
                color = if (isLearning) LedAmber else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Bottom MIDI Note tag (omitted in super-tight spaces or concise in compact)
            if (!compact) {
                Text(
                    text = "노트 ${state.assignedMidiNote}·${MidiMessageParser.noteName(state.assignedMidiNote)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isLit) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
