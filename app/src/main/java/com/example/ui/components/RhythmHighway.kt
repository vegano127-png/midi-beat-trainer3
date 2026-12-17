package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.rhythm.ActiveFallingNote
import com.example.rhythm.DrumPadCatalog
import com.example.rhythm.JudgmentFeedback
import com.example.rhythm.JudgmentType
import com.example.rhythm.PadVisualState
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    padStates: Map<Int, PadVisualState> = emptyMap(),
    hasBgmNotes: Boolean = false,
    isBgaEnabled: Boolean = true,
    bgaBrightness: Float = 0.5f,
    activeBgaImages: List<ImageBitmap> = emptyList(),
    activeBgaVideoPath: String? = null,
    isJp1Mode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hitLineFraction = if (isJp1Mode) 0.91f else 0.89f
    val showBgaLayer = isCustomChartMode && isBgaEnabled && (activeBgaImages.isNotEmpty() || activeBgaVideoPath != null)
    val density = LocalDensity.current

    val burstScope = rememberCoroutineScope()
    val activeLaneBursts = remember { mutableStateListOf<ActiveLaneBurst>() }
    var activeBannerJudgment by remember { mutableStateOf<JudgmentFeedback?>(null) }
    var showBanner by remember { mutableStateOf(false) }
    val bannerPopScale = remember { Animatable(1f) }
    val bannerAlpha = remember { Animatable(0f) }
    val bannerSparkle = remember { Animatable(0f) }

    LaunchedEffect(lastJudgment?.id) {
        val feedback = lastJudgment
        if (feedback == null) {
            activeLaneBursts.clear()
            activeBannerJudgment = null
            showBanner = false
            bannerAlpha.snapTo(0f)
            bannerSparkle.snapTo(0f)
            return@LaunchedEffect
        }

        activeBannerJudgment = feedback
        showBanner = true

        val laneBurst = ActiveLaneBurst(feedback = feedback, progress = Animatable(1f))
        activeLaneBursts.add(laneBurst)
        if (activeLaneBursts.size > 6) {
            activeLaneBursts.removeAt(0)
        }
        burstScope.launch {
            val burstDuration = when (feedback.type) {
                JudgmentType.PERFECT -> 360
                JudgmentType.GOOD -> 200
                JudgmentType.MISS -> 260
            }
            laneBurst.progress.animateTo(0f, animationSpec = tween(durationMillis = burstDuration))
            activeLaneBursts.remove(laneBurst)
        }

        bannerAlpha.snapTo(1f)
        when (feedback.type) {
            JudgmentType.PERFECT -> {
                val streak = feedback.perfectStreak.coerceAtLeast(1)
                val peakScale = (1.16f + (streak - 1).coerceAtMost(8) * 0.045f)
                bannerSparkle.snapTo(1f)
                launch {
                    bannerSparkle.animateTo(0f, animationSpec = tween(durationMillis = 360))
                }
                bannerPopScale.snapTo(0.72f)
                bannerPopScale.animateTo(peakScale, animationSpec = tween(durationMillis = 90))
                bannerPopScale.animateTo(1.0f, animationSpec = tween(durationMillis = 130))
                delay(240L)
                bannerAlpha.animateTo(0f, animationSpec = tween(durationMillis = 200))
            }
            JudgmentType.GOOD -> {
                bannerSparkle.snapTo(0f)
                bannerPopScale.snapTo(0.92f)
                bannerPopScale.animateTo(1.03f, animationSpec = tween(durationMillis = 85))
                bannerPopScale.animateTo(1.0f, animationSpec = tween(durationMillis = 90))
                delay(200L)
                bannerAlpha.animateTo(0f, animationSpec = tween(durationMillis = 180))
            }
            JudgmentType.MISS -> {
                bannerSparkle.snapTo(0f)
                bannerPopScale.snapTo(0.95f)
                bannerPopScale.animateTo(1.0f, animationSpec = tween(durationMillis = 95))
                delay(220L)
                bannerAlpha.animateTo(0f, animationSpec = tween(durationMillis = 200))
            }
        }
        showBanner = false
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isJp1Mode) 4.dp else 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioObsidian, StudioPanel)
                )
            )
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .testTag("rhythm_highway")
    ) {
        val laneWidth = maxWidth / 4f
        val highwayHeightPx = constraints.maxHeight.toFloat()
        val bottomBufferPx = with(density) { (if (isJp1Mode) 26.dp else 24.dp).toPx() }
        val hitLineYPx = minOf(
            highwayHeightPx * hitLineFraction,
            (highwayHeightPx - bottomBufferPx).coerceAtLeast(1f)
        )

        // BGA background layer (Video + stacked image layers 04, 07, 55..60 + adjustable dark scrim)
        if (showBgaLayer) {
            if (activeBgaVideoPath != null) {
                BgaVideoBackground(
                    videoPath = activeBgaVideoPath,
                    isPlaying = isPlaying && !isCountIn,
                    chartElapsedMs = chartElapsedMs,
                    muteAudio = hasBgmNotes,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bga_video_surface")
                )
            }

            activeBgaImages.forEachIndexed { index, bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = "BGA 레이어 ${index + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bga_image_layer_$index")
                )
            }

            val overlayAlpha = (0.85f - bgaBrightness.coerceIn(0f, 1f) * 0.70f).coerceIn(0.15f, 0.90f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = overlayAlpha))
                    .testTag("bga_dark_overlay")
            )
        }

        // Compute each column's judgment line colors dynamically from the closest approaching note(s),
        // falling back to bottom-row pad colors (1, Red family) when idle.
        val columnJudgmentColors: List<List<Color>> = remember(fallingNotes) {
            (0..3).map { col ->
                val notesInCol = fallingNotes
                    .mapNotNull { n ->
                        val spec = DrumPadCatalog.pads.getOrNull(n.padIndex)
                        if (spec != null && spec.column == col) n to spec else null
                    }
                val closest = notesInCol.minByOrNull { abs(it.first.timeUntilHitMs) }
                if (closest == null) {
                    listOf(DrumPadCatalog.padColor(col))
                } else {
                    val closestTime = closest.first.timeUntilHitMs
                    notesInCol
                        .filter { abs(it.first.timeUntilHitMs - closestTime) <= 45.0 }
                        .sortedBy { it.second.index }
                        .map { it.second.accentColor }
                        .distinct()
                }
            }
        }

        // Lane dividers + per-lane pad-colored judgment line & receptors
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colW = size.width / 4f
            for (c in 1..3) {
                val x = colW * c
                drawLine(
                    color = if (showBgaLayer) Color.White.copy(alpha = 0.24f) else StudioBorder.copy(alpha = 0.55f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val hitY = minOf(
                size.height * hitLineFraction,
                (size.height - bottomBufferPx).coerceAtLeast(1f)
            )
            val receptorH = 18.dp.toPx()

            // Beatmania IIDX style vertical Key Beams for pressed/lit pads per column
            for (c in 0..3) {
                val litPads = DrumPadCatalog.pads
                    .filter { it.column == c }
                    .mapNotNull { spec ->
                        val st = padStates[spec.index]
                        if (st != null && st.isLit) spec to st else null
                    }
                if (litPads.isNotEmpty()) {
                    val colLeft = c * colW
                    val bestPair = litPads.maxByOrNull { (_, st) ->
                        when (st.lastJudgmentType) {
                            JudgmentType.PERFECT -> 3
                            JudgmentType.GOOD -> 2
                            null -> 1
                            JudgmentType.MISS -> 0
                        }
                    }!!
                    val beamPad = bestPair.first
                    val beamState = bestPair.second
                    val beamColor = when (beamState.lastJudgmentType) {
                        JudgmentType.PERFECT -> Color(0xFF00E5FF)
                        JudgmentType.MISS -> Color(0xFF991B1B)
                        else -> beamPad.accentColor
                    }
                    val beamTop = when (beamState.lastJudgmentType) {
                        JudgmentType.PERFECT -> 0f
                        JudgmentType.MISS -> hitY * 0.65f
                        else -> hitY * 0.25f
                    }
                    val peakAlpha = when (beamState.lastJudgmentType) {
                        JudgmentType.PERFECT -> 0.42f
                        JudgmentType.MISS -> 0.20f
                        else -> (0.22f + 0.14f * beamState.intensity).coerceAtMost(0.38f)
                    }

                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                beamColor.copy(alpha = peakAlpha * 0.55f),
                                beamColor.copy(alpha = peakAlpha),
                                Color.White.copy(alpha = if (beamState.lastJudgmentType == JudgmentType.MISS) 0.08f else peakAlpha * 0.85f)
                            ),
                            startY = beamTop,
                            endY = hitY
                        ),
                        topLeft = Offset(colLeft + 3.dp.toPx(), beamTop),
                        size = Size(colW - 6.dp.toPx(), (hitY - beamTop).coerceAtLeast(1f))
                    )
                    // Crisp side laser rails for arcade key beam feel
                    val railAlpha = if (beamState.lastJudgmentType == JudgmentType.MISS) 0.18f else 0.52f
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, beamColor.copy(alpha = railAlpha)),
                            startY = beamTop,
                            endY = hitY
                        ),
                        start = Offset(colLeft + 3.dp.toPx(), beamTop),
                        end = Offset(colLeft + 3.dp.toPx(), hitY),
                        strokeWidth = 1.6.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, beamColor.copy(alpha = railAlpha)),
                            startY = beamTop,
                            endY = hitY
                        ),
                        start = Offset(colLeft + colW - 3.dp.toPx(), beamTop),
                        end = Offset(colLeft + colW - 3.dp.toPx(), hitY),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
            }

            for (c in 0..3) {
                val colLeft = c * colW
                val colors = columnJudgmentColors[c]
                val primaryColor = colors.first()

                // Per-lane soft judgment halo matching the active pad color
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        startY = hitY - 20.dp.toPx(),
                        endY = hitY + 20.dp.toPx()
                    ),
                    topLeft = Offset(colLeft, hitY - 20.dp.toPx()),
                    size = Size(colW, 40.dp.toPx())
                )

                // Dark receptor backing
                val receptorW = colW - 12.dp.toPx()
                val receptorLeft = colLeft + 6.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF0A0E16).copy(alpha = 0.78f),
                    topLeft = Offset(receptorLeft, hitY - receptorH / 2f),
                    size = Size(receptorW, receptorH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )

                // Thick per-lane judgment line matching the falling note pad color(s)
                val segPad = 4.dp.toPx()
                val usableW = colW - segPad * 2f
                val segW = usableW / colors.size.coerceAtLeast(1)
                colors.forEachIndexed { segIdx, lanePadColor ->
                    val x0 = colLeft + segPad + segIdx * segW
                    val x1 = x0 + segW
                    drawLine(
                        color = lanePadColor.copy(alpha = 0.36f),
                        start = Offset(x0, hitY),
                        end = Offset(x1, hitY),
                        strokeWidth = 9.dp.toPx()
                    )
                    drawLine(
                        color = lanePadColor,
                        start = Offset(x0, hitY),
                        end = Offset(x1, hitY),
                        strokeWidth = 4.5.dp.toPx()
                    )
                }

                // Receptor outline in active pad color
                drawRoundRect(
                    color = primaryColor.copy(alpha = 0.94f),
                    topLeft = Offset(receptorLeft, hitY - receptorH / 2f),
                    size = Size(receptorW, receptorH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Judgment flash & combo-scaled sparkle bursts at the hit line
            activeLaneBursts.forEach { burstEntry ->
                val burstT = burstEntry.progress.value
                if (burstT <= 0.01f) return@forEach
                val feedback = burstEntry.feedback
                val hitCol = DrumPadCatalog.pads.getOrNull(feedback.padIndex)?.column ?: (feedback.padIndex % 4)
                val hitColLeft = hitCol * colW
                val hitCenter = Offset(hitColLeft + colW / 2f, hitY)
                val expand = 1f - burstT
                val hitPadColor = DrumPadCatalog.padColor(feedback.padIndex)

                when (feedback.type) {
                    JudgmentType.PERFECT -> {
                        val streak = feedback.perfectStreak.coerceAtLeast(1)
                        val streakFactor = (1f + (streak - 1) * 0.16f).coerceIn(1f, 2.6f)
                        val beamHeight = (64.dp.toPx() + 48.dp.toPx() * expand) * (0.80f + 0.35f * streakFactor)
                        val strobeColor = when ((expand * 12f).toInt() % 3) {
                            0 -> Color(0xFF00E5FF)
                            1 -> Color.White
                            else -> Color(0xFFFFE57F)
                        }

                        // Upward Beatmania-style Pika-Great laser beam flare above judgment line
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    strobeColor.copy(alpha = (0.34f * burstT).coerceIn(0f, 1f)),
                                    hitPadColor.copy(alpha = (0.45f * burstT).coerceIn(0f, 1f)),
                                    Color.White.copy(alpha = (0.85f * burstT).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                startY = hitY - beamHeight,
                                endY = hitY + 26.dp.toPx()
                            ),
                            topLeft = Offset(hitColLeft + 2.dp.toPx(), hitY - beamHeight),
                            size = Size(colW - 4.dp.toPx(), beamHeight + 26.dp.toPx())
                        )

                        // Horizontal judgment line laser sweep (Beatmania arcade hit beam)
                        val sweepSpread = (12.dp.toPx() + 20.dp.toPx() * expand) * streakFactor.coerceAtMost(1.8f)
                        drawLine(
                            color = strobeColor.copy(alpha = (0.92f * burstT).coerceIn(0f, 1f)),
                            start = Offset((hitColLeft - sweepSpread).coerceAtLeast(0f), hitY),
                            end = Offset((hitColLeft + colW + sweepSpread).coerceAtMost(size.width), hitY),
                            strokeWidth = (9.dp.toPx() + 3.dp.toPx() * streakFactor) * burstT
                        )
                        drawLine(
                            color = Color.White.copy(alpha = burstT.coerceIn(0f, 1f)),
                            start = Offset(hitColLeft + 2.dp.toPx(), hitY),
                            end = Offset(hitColLeft + colW - 2.dp.toPx(), hitY),
                            strokeWidth = 5.dp.toPx() * burstT
                        )

                        // Radial starburst halo
                        val haloRadius = (colW * 0.56f + colW * 0.44f * expand) * (0.82f + 0.28f * streakFactor)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (0.92f * burstT).coerceIn(0f, 1f)),
                                    strobeColor.copy(alpha = (0.62f * burstT).coerceIn(0f, 1f)),
                                    hitPadColor.copy(alpha = (0.35f * burstT).coerceIn(0f, 1f)),
                                    Color.Transparent
                                ),
                                center = hitCenter,
                                radius = haloRadius.coerceAtLeast(1f)
                            ),
                            radius = haloRadius,
                            center = hitCenter
                        )

                        // Crisp expanding 4-point arcade diamond flare at hitCenter
                        val diamondR = (colW * 0.30f + colW * 0.42f * expand) * (0.85f + 0.20f * streakFactor)
                        val diamondPath = Path().apply {
                            moveTo(hitCenter.x, hitCenter.y - diamondR * 1.15f)
                            lineTo(hitCenter.x + diamondR * 0.28f, hitCenter.y - diamondR * 0.28f)
                            lineTo(hitCenter.x + diamondR * 1.15f, hitCenter.y)
                            lineTo(hitCenter.x + diamondR * 0.28f, hitCenter.y + diamondR * 0.28f)
                            lineTo(hitCenter.x, hitCenter.y + diamondR * 1.15f)
                            lineTo(hitCenter.x - diamondR * 0.28f, hitCenter.y + diamondR * 0.28f)
                            lineTo(hitCenter.x - diamondR * 1.15f, hitCenter.y)
                            lineTo(hitCenter.x - diamondR * 0.28f, hitCenter.y - diamondR * 0.28f)
                            close()
                        }
                        drawPath(
                            path = diamondPath,
                            color = strobeColor.copy(alpha = (0.82f * burstT).coerceIn(0f, 1f))
                        )

                        // Expanding shockwave ring(s)
                        val ringRadius = (12.dp.toPx() + colW * 0.64f * expand) * (0.80f + 0.22f * streakFactor)
                        drawCircle(
                            color = Color.White.copy(alpha = (0.90f * burstT).coerceIn(0f, 1f)),
                            radius = ringRadius,
                            center = hitCenter,
                            style = Stroke(width = (3.dp.toPx() * burstT).coerceAtLeast(1f))
                        )
                        if (streak >= 2) {
                            drawCircle(
                                color = strobeColor.copy(alpha = (0.72f * burstT).coerceIn(0f, 1f)),
                                radius = ringRadius * 1.28f,
                                center = hitCenter,
                                style = Stroke(width = (2.2.dp.toPx() * burstT).coerceAtLeast(1f))
                            )
                        }

                        // Combo-scaled radial sparkle rays & star tips
                        val rayCount = (8 + (streak - 1)).coerceIn(8, 16)
                        val rayLen = (colW * 0.36f + colW * 0.40f * expand) * (0.76f + 0.25f * streakFactor)
                        for (i in 0 until rayCount) {
                            val angle = (2.0 * PI * i / rayCount) + expand * 0.65
                            val cosA = cos(angle).toFloat()
                            val sinA = sin(angle).toFloat()
                            val p0 = Offset(hitCenter.x + cosA * 6.dp.toPx(), hitCenter.y + sinA * 6.dp.toPx())
                            val p1 = Offset(hitCenter.x + cosA * rayLen, hitCenter.y + sinA * rayLen)
                            drawLine(
                                color = Color.White.copy(alpha = (0.92f * burstT).coerceIn(0f, 1f)),
                                start = p0,
                                end = p1,
                                strokeWidth = (2.2.dp.toPx() * burstT).coerceAtLeast(1f)
                            )
                            val dotRadius = (2.4.dp.toPx() + 0.3.dp.toPx() * streak.coerceAtMost(8)) * burstT
                            drawCircle(
                                color = if (i % 2 == 0) strobeColor else Color.White,
                                radius = dotRadius.coerceAtLeast(1f),
                                center = p1,
                                alpha = burstT.coerceIn(0f, 1f)
                            )
                        }
                    }
                    JudgmentType.GOOD -> {
                        // Subtle weak light pulse for GOOD
                        val glowRadius = colW * (0.42f + 0.14f * expand)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LedCyan.copy(alpha = 0.32f * burstT),
                                    Color.Transparent
                                ),
                                center = hitCenter,
                                radius = glowRadius.coerceAtLeast(1f)
                            ),
                            radius = glowRadius,
                            center = hitCenter
                        )
                        drawLine(
                            color = LedCyan.copy(alpha = 0.45f * burstT),
                            start = Offset(hitColLeft + 6.dp.toPx(), hitY),
                            end = Offset(hitColLeft + colW - 6.dp.toPx(), hitY),
                            strokeWidth = 5.dp.toPx() * burstT
                        )
                    }
                    JudgmentType.MISS -> {
                        // Dark crimson flash for MISS
                        drawRect(
                            color = Color(0xFF7F1D1D).copy(alpha = 0.48f * burstT),
                            topLeft = Offset(hitColLeft + 3.dp.toPx(), hitY - receptorH),
                            size = Size(colW - 6.dp.toPx(), receptorH * 2f)
                        )
                        drawLine(
                            color = LedCoral.copy(alpha = 0.65f * burstT),
                            start = Offset(hitColLeft + 4.dp.toPx(), hitY),
                            end = Offset(hitColLeft + colW - 4.dp.toPx(), hitY),
                            strokeWidth = 5.dp.toPx() * burstT
                        )
                    }
                }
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

        // Arrange simultaneous falling notes in the same column side-by-side so each pad color stays visible
        val positionedNotes = remember(fallingNotes) {
            buildPositionedNotes(fallingNotes)
        }

        // Falling Note Blocks colored 1:1 with each target pad, rendered above judgment bar
        // with centered bold white stroked row number (1..4 bottom-to-top) so nothing fades near hitY.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .zIndex(2f)
        ) {
            positionedNotes.forEach { item ->
                val note = item.note
                val padSpec = DrumPadCatalog.pads.getOrNull(note.padIndex) ?: return@forEach
                val noteHeight = when {
                    item.subCount > 1 -> 38.dp
                    isJp1Mode -> 46.dp
                    else -> 42.dp
                }
                val noteHeightPx = with(density) { noteHeight.toPx() }
                val noteY = (note.progress * hitLineYPx - noteHeightPx / 2f).roundToInt()
                val padNumber = padSpec.padNumber
                val padColor = padSpec.accentColor
                val borderColor = if (padColor.luminance() > 0.55f) Color(0xFF0B0F17) else Color.White.copy(alpha = 0.94f)
                val slotWidth = laneWidth / item.subCount.toFloat()

                val badgeSize = when {
                    item.subCount > 1 -> 28.dp
                    isJp1Mode -> 36.dp
                    else -> 32.dp
                }
                val numberFontSize = when {
                    item.subCount > 1 -> 18.sp
                    isJp1Mode -> 25.sp
                    else -> 23.sp
                }
                val numberStrokePx = with(density) { 4.6.dp.toPx() }

                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .height(noteHeight)
                        .offset {
                            IntOffset(
                                x = (padSpec.column * laneWidth.toPx() + item.subIndex * slotWidth.toPx()).roundToInt(),
                                y = noteY
                            )
                        }
                        .padding(horizontal = if (item.subCount > 1) 2.dp else 4.dp)
                        .testTag("falling_note_pad_${padSpec.index}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(9.dp))
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF070A10))
                            .background(padColor)
                            .border(2.dp, borderColor, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Centered row number badge (1..4): semi-transparent dark circle + thick black outline + bright white text
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(CircleShape)
                                .background(Color(0xFF04060A).copy(alpha = 0.84f))
                                .border(1.2.dp, Color.Black.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedNoteText(
                                text = "$padNumber",
                                style = TextStyle(
                                    fontSize = numberFontSize,
                                    lineHeight = numberFontSize,
                                    fontWeight = FontWeight.Black
                                ),
                                strokeWidthPx = numberStrokePx
                            )
                        }
                    }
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
                    .zIndex(4f)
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
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(4f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showBgaLayer) StudioObsidian.copy(alpha = 0.72f) else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.highway_idle_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.highway_idle_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showBgaLayer) TextSecondary else TextMuted,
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
                    .zIndex(4f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioObsidian.copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // Animated Judgment Feedback Banner (pop, sparkle, and fade out)
        val bannerJudgment = activeBannerJudgment
        if (showBanner && bannerJudgment != null && bannerAlpha.value > 0.01f) {
            val isPerfect = bannerJudgment.type == JudgmentType.PERFECT
            val isMiss = bannerJudgment.type == JudgmentType.MISS
            val streak = bannerJudgment.perfectStreak.coerceAtLeast(1)
            val sparkleT = bannerSparkle.value
            val bannerStrobe = when ((sparkleT * 10f).toInt() % 3) {
                0 -> Color(0xFF00E5FF)
                1 -> Color.White
                else -> Color(0xFFFFE57F)
            }
            val color = when (bannerJudgment.type) {
                JudgmentType.PERFECT -> if (sparkleT > 0.05f) bannerStrobe else if (streak >= 3) Color(0xFFFFE57F) else LedLime
                JudgmentType.GOOD -> LedCyan.copy(alpha = 0.88f)
                JudgmentType.MISS -> Color(0xFFEF4444)
            }
            val bgColor = when (bannerJudgment.type) {
                JudgmentType.PERFECT -> Color(0xFF0E1722).copy(alpha = 0.94f)
                JudgmentType.GOOD -> StudioObsidian.copy(alpha = 0.85f)
                JudgmentType.MISS -> Color(0xFF2B090E).copy(alpha = 0.92f)
            }
            val borderColor = when (bannerJudgment.type) {
                JudgmentType.PERFECT -> if (sparkleT > 0.05f) bannerStrobe else Color(0xFFFFF59D)
                JudgmentType.GOOD -> LedCyan.copy(alpha = 0.45f)
                JudgmentType.MISS -> Color(0xFFB91C1C)
            }
            val offsetText = bannerJudgment.deltaMs?.let { ms ->
                if (ms >= 0) " +${ms}ms" else " ${ms}ms"
            }.orEmpty()

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(4f)
                    .padding(top = 10.dp)
                    .graphicsLayer {
                        scaleX = bannerPopScale.value
                        scaleY = bannerPopScale.value
                        alpha = bannerAlpha.value
                    }
                    .testTag("judgment_banner"),
                contentAlignment = Alignment.Center
            ) {
                if (isPerfect && sparkleT > 0.01f) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val starCount = (4 + streak.coerceAtMost(6)).coerceIn(4, 10)
                        val spreadX = size.width * 0.62f + 18.dp.toPx() * (1f - sparkleT)
                        val spreadY = size.height * 0.72f + 10.dp.toPx() * (1f - sparkleT)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        for (i in 0 until starCount) {
                            val angle = (2.0 * PI * i / starCount) + (1f - sparkleT) * 0.5
                            val sx = cx + cos(angle).toFloat() * spreadX
                            val sy = cy + sin(angle).toFloat() * spreadY
                            val starSize = (4.dp.toPx() + 0.5.dp.toPx() * streak.coerceAtMost(6)) * sparkleT
                            val starPath = Path().apply {
                                moveTo(sx, sy - starSize)
                                lineTo(sx + starSize * 0.35f, sy - starSize * 0.35f)
                                lineTo(sx + starSize, sy)
                                lineTo(sx + starSize * 0.35f, sy + starSize * 0.35f)
                                lineTo(sx, sy + starSize)
                                lineTo(sx - starSize * 0.35f, sy + starSize * 0.35f)
                                lineTo(sx - starSize, sy)
                                lineTo(sx - starSize * 0.35f, sy - starSize * 0.35f)
                                close()
                            }
                            drawPath(
                                path = starPath,
                                color = if (i % 2 == 0) Color.White else Color(0xFFFFE57F),
                                alpha = sparkleT.coerceIn(0f, 1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .shadow(
                            elevation = if (isPerfect) (8 + streak.coerceAtMost(8)).dp else 2.dp,
                            shape = RoundedCornerShape(10.dp),
                            ambientColor = color,
                            spotColor = color
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .border(if (isPerfect) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = if (isPerfect) 14.dp else 12.dp, vertical = if (isPerfect) 6.dp else 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${bannerJudgment.type.label}$offsetText",
                        style = (if (isPerfect) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge).copy(
                            shadow = if (isPerfect) {
                                Shadow(
                                    color = color.copy(alpha = 0.85f),
                                    offset = Offset(0f, 0f),
                                    blurRadius = 10f
                                )
                            } else {
                                null
                            }
                        ),
                        fontWeight = if (isPerfect) FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (isPerfect && sparkleT > 0.45f) Color.White else color
                    )
                    if (isPerfect && streak >= 2) {
                        Text(
                            text = "✦ ${streak}연속",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFE57F)
                        )
                    } else if (isMiss) {
                        Text(
                            text = "콤보 초기화",
                            style = MaterialTheme.typography.labelSmall,
                            color = LedCoral.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BgaVideoBackground(
    videoPath: String,
    isPlaying: Boolean,
    chartElapsedMs: Long,
    muteAudio: Boolean,
    modifier: Modifier = Modifier
) {
    var mediaPlayer by remember(videoPath) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(videoPath) { mutableStateOf(false) }

    DisposableEffect(videoPath) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
            }
            runCatching {
                mediaPlayer?.release()
            }
            mediaPlayer = null
            isPrepared = false
        }
    }

    LaunchedEffect(mediaPlayer, isPrepared, isPlaying, chartElapsedMs, muteAudio) {
        val player = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            val vol = if (muteAudio) 0f else 0.85f
            player.setVolume(vol, vol)
            if (isPlaying) {
                val targetPos = chartElapsedMs.toInt().coerceAtLeast(0)
                if (abs(player.currentPosition - targetPos) > 350) {
                    player.seekTo(targetPos)
                }
                if (!player.isPlaying) {
                    player.start()
                }
            } else {
                if (player.isPlaying) {
                    player.pause()
                }
                if (chartElapsedMs == 0L && player.currentPosition > 100) {
                    player.seekTo(0)
                }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextureView(context).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                        val surface = Surface(surfaceTexture)
                        val player = MediaPlayer()
                        mediaPlayer = player
                        runCatching {
                            player.setSurface(surface)
                            player.setDataSource(videoPath)
                            player.isLooping = false
                            val vol = if (muteAudio) 0f else 0.85f
                            player.setVolume(vol, vol)
                            player.setOnVideoSizeChangedListener { _, vw, vh ->
                                applyCenterCropTransform(this@apply, vw, vh)
                            }
                            player.setOnPreparedListener { mp ->
                                isPrepared = true
                                applyCenterCropTransform(this@apply, mp.videoWidth, mp.videoHeight)
                                if (isPlaying) {
                                    mp.seekTo(chartElapsedMs.toInt().coerceAtLeast(0))
                                    mp.start()
                                }
                            }
                            player.setOnErrorListener { _, _, _ -> true }
                            player.prepareAsync()
                        }.onFailure {
                            runCatching { player.release() }
                            mediaPlayer = null
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        mediaPlayer?.let { mp ->
                            if (isPrepared) {
                                applyCenterCropTransform(this@apply, mp.videoWidth, mp.videoHeight)
                            }
                        }
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching { mediaPlayer?.release() }
                        mediaPlayer = null
                        isPrepared = false
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun applyCenterCropTransform(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
    val viewWidth = textureView.width.toFloat()
    val viewHeight = textureView.height.toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val viewRatio = viewWidth / viewHeight
    var scaleX = 1f
    var scaleY = 1f
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
    } else {
        scaleY = viewRatio / videoRatio
    }

    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}

@Composable
private fun OutlinedNoteText(
    text: String,
    style: TextStyle,
    strokeWidthPx: Float
) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = style.copy(
                color = Color(0xFF020408),
                drawStyle = Stroke(
                    width = strokeWidthPx,
                    join = StrokeJoin.Round
                )
            ),
            maxLines = 1
        )
        Text(
            text = text,
            style = style.copy(
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.92f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 2.5f
                )
            ),
            maxLines = 1
        )
    }
}

private data class ActiveLaneBurst(
    val feedback: JudgmentFeedback,
    val progress: Animatable<Float, AnimationVector1D>
)

private data class PositionedFallingNote(
    val note: ActiveFallingNote,
    val subIndex: Int,
    val subCount: Int
)

private fun buildPositionedNotes(notes: List<ActiveFallingNote>): List<PositionedFallingNote> {
    if (notes.isEmpty()) return emptyList()
    val byCol = notes.groupBy { note ->
        DrumPadCatalog.pads.getOrNull(note.padIndex)?.column ?: 0
    }
    val out = ArrayList<PositionedFallingNote>(notes.size)
    byCol.values.forEach { colNotes ->
        val sorted = colNotes.sortedWith(compareBy<ActiveFallingNote> { it.timeUntilHitMs }.thenBy { it.padIndex })
        var i = 0
        while (i < sorted.size) {
            val anchorTime = sorted[i].timeUntilHitMs
            var j = i + 1
            while (j < sorted.size && abs(sorted[j].timeUntilHitMs - anchorTime) <= 40.0) {
                j++
            }
            val group = sorted.subList(i, j).sortedBy { it.padIndex }
            group.forEachIndexed { idx, n ->
                out.add(PositionedFallingNote(note = n, subIndex = idx, subCount = group.size))
            }
            i = j
        }
    }
    return out
}
