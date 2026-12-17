package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import com.example.rhythm.JudgmentType
import com.example.rhythm.PadVisualState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCoral
import com.example.ui.theme.LedCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPadIdle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun DrumPadGrid(
    padStates: Map<Int, PadVisualState>,
    learningPadIndex: Int?,
    onPadDown: (Int) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rows = DrumPadCatalog.displayGridOrder.chunked(4)
    val gap = if (compact) 4.dp else 8.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 6.dp else 16.dp),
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
    val padColor = pad.accentColor
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(state.flashBurstId, state.lastJudgmentType) {
        if (state.flashBurstId > 0L && state.lastJudgmentType != null) {
            val duration = when (state.lastJudgmentType) {
                JudgmentType.PERFECT -> 260
                JudgmentType.GOOD -> 160
                JudgmentType.MISS -> 210
            }
            burstProgress.snapTo(1f)
            burstProgress.animateTo(0f, animationSpec = tween(durationMillis = duration))
        } else {
            burstProgress.snapTo(0f)
        }
    }

    val burstT = burstProgress.value
    val isPerfectFlash = state.lastJudgmentType == JudgmentType.PERFECT && (state.isLit || burstT > 0.01f)
    val isGoodFlash = state.lastJudgmentType == JudgmentType.GOOD && (state.isLit || burstT > 0.01f)
    val isMissFlash = state.lastJudgmentType == JudgmentType.MISS && (state.isLit || burstT > 0.01f)

    val streakBoost = (1f + (state.flashCombo - 1).coerceAtLeast(0) * 0.14f).coerceIn(1f, 2.3f)
    val padStrobeColor = when (((1f - burstT) * 10f).toInt() % 3) {
        0 -> Color(0xFF00E5FF)
        1 -> Color.White
        else -> Color(0xFFFFE57F)
    }

    val baseScale by animateFloatAsState(
        targetValue = when {
            isPerfectFlash -> 1.03f
            state.isLit && !isMissFlash -> 0.95f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 55),
        label = "padScale"
    )
    val effectiveScale = baseScale + if (isPerfectFlash) 0.045f * burstT else 0f

    val targetBorderColor = when {
        isLearning -> LedAmber
        isPerfectFlash -> padStrobeColor
        isMissFlash -> Color(0xFFB91C1C)
        isGoodFlash -> LedCyan.copy(alpha = 0.78f)
        state.isLit -> Color.White
        state.isUpcomingCue -> padColor
        else -> padColor.copy(alpha = 0.84f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 65),
        label = "padBorder"
    )

    val fillBrush = when {
        isPerfectFlash -> Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.58f + 0.25f * burstT).coerceAtMost(0.94f)),
                padStrobeColor.copy(alpha = (0.45f + 0.22f * burstT).coerceAtMost(0.78f)),
                padColor.copy(alpha = 0.85f)
            )
        )
        isMissFlash -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF450A0A).copy(alpha = 0.92f),
                Color(0xFF22070B)
            )
        )
        isGoodFlash -> Brush.radialGradient(
            colors = listOf(
                LedCyan.copy(alpha = 0.26f),
                padColor.copy(alpha = 0.48f),
                StudioPadIdle
            )
        )
        state.isLit -> Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.35f),
                padColor.copy(alpha = (0.76f + 0.22f * state.intensity).coerceAtMost(0.96f)),
                padColor.copy(alpha = 0.52f)
            )
        )
        state.isUpcomingCue -> Brush.verticalGradient(
            colors = listOf(
                padColor.copy(alpha = 0.46f),
                padColor.copy(alpha = 0.22f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                padColor.copy(alpha = 0.28f),
                padColor.copy(alpha = 0.12f)
            )
        )
    }

    val isBrightLit = isPerfectFlash || (state.isLit && !isMissFlash && padColor.luminance() > 0.36f)
    val labelTextColor = when {
        isLearning -> LedAmber
        isMissFlash -> LedCoral.copy(alpha = 0.92f)
        isBrightLit -> Color(0xFF0B0D12)
        else -> TextPrimary
    }

    val currentOnPadDown by rememberUpdatedState(onPadDown)
    val cdText = "${pad.column + 1}열 ${pad.padNumber}번 패드 ${pad.fullName} ${pad.colorName}, MIDI 노트 ${state.assignedMidiNote}"

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = effectiveScale
                scaleY = effectiveScale
            }
            .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
            .background(StudioObsidian)
            .background(fillBrush)
            .border(
                width = when {
                    isPerfectFlash -> (2.8f + 1.2f * burstT).dp
                    isMissFlash -> 2.2.dp
                    state.isLit -> 2.5.dp
                    isLearning || state.isUpcomingCue -> 2.2.dp
                    else -> 1.5.dp
                },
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
            .testTag("drum_pad_${pad.index}")
    ) {
        if (burstT > 0.01f && state.lastJudgmentType != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxDim = max(size.width, size.height)
                val expand = 1f - burstT

                when (state.lastJudgmentType) {
                    JudgmentType.PERFECT -> {
                        val glowRadius = maxDim * (0.48f + 0.42f * expand) * (0.85f + 0.18f * streakBoost)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (0.76f * burstT).coerceIn(0f, 1f)),
                                    padStrobeColor.copy(alpha = (0.52f * burstT).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = glowRadius.coerceAtLeast(1f)
                            ),
                            radius = glowRadius,
                            center = center
                        )
                        drawCircle(
                            color = padStrobeColor.copy(alpha = (0.88f * burstT).coerceIn(0f, 1f)),
                            radius = maxDim * (0.22f + 0.45f * expand),
                            center = center,
                            style = Stroke(width = (3.dp.toPx() * burstT).coerceAtLeast(1f))
                        )
                        val rayCount = (8 + (state.flashCombo - 1).coerceAtLeast(0)).coerceIn(8, 16)
                        val rayLen = maxDim * (0.28f + 0.26f * expand) * (0.78f + 0.18f * streakBoost)
                        for (i in 0 until rayCount) {
                            val angleRad = (2.0 * PI * i / rayCount) + expand * 0.45
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val inner = Offset(center.x + cosA * 4.dp.toPx(), center.y + sinA * 4.dp.toPx())
                            val outer = Offset(center.x + cosA * rayLen, center.y + sinA * rayLen)
                            drawLine(
                                color = Color.White.copy(alpha = (0.92f * burstT).coerceIn(0f, 1f)),
                                start = inner,
                                end = outer,
                                strokeWidth = (2.2.dp.toPx() * burstT).coerceAtLeast(1f)
                            )
                            if (state.flashCombo >= 2 || i % 2 == 0) {
                                drawCircle(
                                    color = padStrobeColor.copy(alpha = (0.95f * burstT).coerceIn(0f, 1f)),
                                    radius = (2.6.dp.toPx() * burstT).coerceAtLeast(1f),
                                    center = outer
                                )
                            }
                        }
                    }
                    JudgmentType.GOOD -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LedCyan.copy(alpha = 0.30f * burstT),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = (maxDim * 0.65f).coerceAtLeast(1f)
                            ),
                            radius = maxDim * 0.65f,
                            center = center
                        )
                    }
                    JudgmentType.MISS -> {
                        drawRect(
                            color = Color(0xFF991B1B).copy(alpha = 0.45f * burstT)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 3.dp else 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top color indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 3.dp else 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isPerfectFlash -> Color.White
                            isMissFlash -> Color(0xFFDC2626)
                            state.isLit -> Color.White
                            else -> padColor
                        }
                    )
            )

            // Centered pad number (1..16 without P prefix)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (isBrightLit) {
                                Color.White.copy(alpha = 0.76f)
                            } else {
                                Color(0xFF05080E).copy(alpha = 0.84f)
                            }
                        )
                        .border(
                            width = 1.2.dp,
                            color = if (isBrightLit) Color(0xFF0B0F17) else padColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(7.dp)
                        )
                        .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 1.dp else 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${pad.padNumber}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compact) 18.sp else 24.sp,
                            lineHeight = if (compact) 20.sp else 26.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = when {
                            isLearning -> LedAmber
                            isMissFlash -> LedCoral
                            isBrightLit -> Color(0xFF090D14)
                            else -> Color.White
                        },
                        maxLines = 1
                    )
                }
            }

            // Instrument short name centered below pad number
            Text(
                text = if (isLearning) "대기…" else pad.shortName,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp)
                } else {
                    MaterialTheme.typography.labelMedium
                },
                fontWeight = FontWeight.ExtraBold,
                color = labelTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!compact) {
                Text(
                    text = "${pad.colorName} · 노트 ${state.assignedMidiNote}·${MidiMessageParser.noteName(state.assignedMidiNote)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBrightLit) Color(0xFF1A1F2B) else if (isMissFlash) LedCoral else if (state.isLit) Color.White else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
