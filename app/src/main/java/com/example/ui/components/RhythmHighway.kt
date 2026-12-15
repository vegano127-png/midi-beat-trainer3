package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.midi.MidiMessageParser
import com.example.rhythm.ActiveFallingNote
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.JudgmentFeedback
import com.example.rhythm.JudgmentType
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCoral
import com.example.ui.theme.LedCyan
import com.example.ui.theme.LedLime
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun RhythmHighway(
    isPlaying: Boolean,
    isCountIn: Boolean,
    isCustomChartMode: Boolean,
    isAutoPlayEnabled: Boolean,
    chartElapsedMs: Long,
    chartDurationMs: Long,
    fallingNotes: List<ActiveFallingNote>,
    lastJudgment: JudgmentFeedback?,
    modifier: Modifier = Modifier
) {
    val hitLineFraction = 0.80f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioObsidian, StudioPanel)
                )
            )
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .testTag("rhythm_highway")
    ) {
        val laneWidth = maxWidth / 4f
        val highwayHeightPx = constraints.maxHeight.toFloat()
        val hitLineYPx = highwayHeightPx * hitLineFraction

        // Lane dividers + glowing hit-zone line
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colW = size.width / 4f
            for (c in 1..3) {
                val x = colW * c
                drawLine(
                    color = StudioBorder.copy(alpha = 0.55f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val hitY = size.height * hitLineFraction
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        LedCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startY = hitY - 14.dp.toPx(),
                    endY = hitY + 14.dp.toPx()
                ),
                topLeft = Offset(0f, hitY - 14.dp.toPx()),
                size = Size(size.width, 28.dp.toPx())
            )

            drawLine(
                color = LedCyan.copy(alpha = 0.85f),
                start = Offset(8.dp.toPx(), hitY),
                end = Offset(size.width - 8.dp.toPx(), hitY),
                strokeWidth = 2.dp.toPx()
            )

            for (c in 0..3) {
                val receptorW = colW - 14.dp.toPx()
                val receptorH = 12.dp.toPx()
                val left = c * colW + 7.dp.toPx()
                drawRoundRect(
                    color = StudioBorder,
                    topLeft = Offset(left, hitY - receptorH / 2f),
                    size = Size(receptorW, receptorH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        // Custom chart top progress strip
        if (isCustomChartMode && isPlaying && chartDurationMs > 0L) {
            val fraction = (chartElapsedMs.toFloat() / chartDurationMs.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .align(Alignment.TopStart)
                    .background(LedCyan)
            )
        }

        // Falling Note Blocks aligned directly above each of the 4 pad columns
        fallingNotes.forEach { note ->
            val padSpec = DrumPadCatalog.pads.getOrNull(note.padIndex) ?: return@forEach
            val noteY = (note.progress * hitLineYPx).roundToInt() - 32
            val label = if (!note.soundName.isNullOrBlank()) {
                val stem = note.soundName.substringAfterLast('/').substringBeforeLast('.')
                val friendly = formatBuiltInNoteStem(stem)
                "${padSpec.padNumber}·$friendly"
            } else {
                "${padSpec.padNumber}·${padSpec.shortName}"
            }

            Box(
                modifier = Modifier
                    .width(laneWidth)
                    .offset {
                        IntOffset(
                            x = (padSpec.column * laneWidth.toPx()).roundToInt(),
                            y = noteY
                        )
                    }
                    .padding(horizontal = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(padSpec.accentColor.copy(alpha = 0.24f))
                        .border(1.5.dp, padSpec.accentColor, RoundedCornerShape(7.dp))
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isCustomChartMode && isAutoPlayEnabled) {
            Text(
                text = "자동 재생",
                style = MaterialTheme.typography.labelSmall,
                color = LedCyan,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioObsidian.copy(alpha = 0.85f))
                    .border(1.dp, LedCyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }

        // Idle or Count-In hint
        if (!isPlaying) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.highway_idle_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.highway_idle_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else if (isCountIn && fallingNotes.isEmpty()) {
            Text(
                text = stringResource(R.string.highway_count_in),
                style = MaterialTheme.typography.labelLarge,
                color = LedAmber,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioObsidian.copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // Animated Judgment Feedback Banner
        if (lastJudgment != null) {
            AnimatedContent(
                targetState = lastJudgment,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith fadeOut() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .testTag("judgment_banner"),
                label = "judgment"
            ) { judgment ->
                val color = when (judgment.type) {
                    JudgmentType.PERFECT -> LedLime
                    JudgmentType.GOOD -> LedCyan
                    JudgmentType.MISS -> LedCoral
                }
                val offsetText = judgment.deltaMs?.let { ms ->
                    if (ms >= 0) " +${ms}ms" else " ${ms}ms"
                }.orEmpty()

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioObsidian.copy(alpha = 0.88f))
                        .border(1.dp, color.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${judgment.type.label}$offsetText",
                        style = MaterialTheme.typography.labelLarge,
                        color = color
                    )
                }
            }
        }
    }
}

private fun formatBuiltInNoteStem(stem: String): String {
    val lower = stem.lowercase()
    return when {
        lower.startsWith("piano_") -> {
            val midi = lower.removePrefix("piano_").toIntOrNull()
            if (midi != null) "피아노 ${MidiMessageParser.noteName(midi)}" else stem
        }
        lower.startsWith("cello_") -> {
            val midi = lower.removePrefix("cello_").toIntOrNull()
            if (midi != null) "첼로 ${MidiMessageParser.noteName(midi)}" else stem
        }
        lower.startsWith("bass_") -> {
            val midi = lower.removePrefix("bass_").toIntOrNull()
            if (midi != null) "베이스 ${MidiMessageParser.noteName(midi)}" else stem
        }
        lower == "drum_kick" -> "킥"
        lower == "drum_rim" -> "림샷"
        lower == "drum_snare" -> "스네어"
        lower == "drum_clap" -> "클랩"
        lower == "drum_chh" -> "닫힌햇"
        lower == "drum_ohh" -> "열린햇"
        lower == "drum_crash" -> "크래시"
        else -> stem
    }
}
