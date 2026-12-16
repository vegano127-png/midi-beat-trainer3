package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import kotlin.math.abs
import kotlin.math.roundToInt

private val HighContrastColumnColors = listOf(
    Color(0xFFFFFFFF), // Column 0: Crisp White
    Color(0xFF00F0FF), // Column 1: Electric Cyan
    Color(0xFFFFE600), // Column 2: Vivid Yellow
    Color(0xFF7BFF4F)  // Column 3: Neon Lime
)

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
    hasBgmNotes: Boolean = false,
    isBgaEnabled: Boolean = true,
    bgaBrightness: Float = 0.5f,
    activeBgaImages: List<ImageBitmap> = emptyList(),
    activeBgaVideoPath: String? = null,
    modifier: Modifier = Modifier
) {
    val hitLineFraction = 0.80f
    val showBgaLayer = isCustomChartMode && isBgaEnabled && (activeBgaImages.isNotEmpty() || activeBgaVideoPath != null)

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

        // Lane dividers + high-visibility glowing hit-zone line & receptors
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

            val hitY = size.height * hitLineFraction
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        LedCyan.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    startY = hitY - 18.dp.toPx(),
                    endY = hitY + 18.dp.toPx()
                ),
                topLeft = Offset(0f, hitY - 18.dp.toPx()),
                size = Size(size.width, 36.dp.toPx())
            )

            // Thick glowing cyan bar + crisp bright white core line
            drawLine(
                color = LedCyan,
                start = Offset(6.dp.toPx(), hitY),
                end = Offset(size.width - 6.dp.toPx(), hitY),
                strokeWidth = 4.dp.toPx()
            )
            drawLine(
                color = Color.White,
                start = Offset(8.dp.toPx(), hitY),
                end = Offset(size.width - 8.dp.toPx(), hitY),
                strokeWidth = 1.6.dp.toPx()
            )

            for (c in 0..3) {
                val receptorW = colW - 14.dp.toPx()
                val receptorH = 14.dp.toPx()
                val left = c * colW + 7.dp.toPx()
                val laneColor = HighContrastColumnColors[c % HighContrastColumnColors.size]
                drawRoundRect(
                    color = Color(0xFF0A0E16).copy(alpha = 0.72f),
                    topLeft = Offset(left, hitY - receptorH / 2f),
                    size = Size(receptorW, receptorH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawRoundRect(
                    color = laneColor.copy(alpha = 0.85f),
                    topLeft = Offset(left, hitY - receptorH / 2f),
                    size = Size(receptorW, receptorH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 1.8.dp.toPx())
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

        // Falling Note Blocks with fixed bright contrasting colors, crisp borders, and drop shadows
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
            val brightBorderColor = HighContrastColumnColors[padSpec.column % HighContrastColumnColors.size]

            Box(
                modifier = Modifier
                    .width(laneWidth)
                    .offset {
                        IntOffset(
                            x = (padSpec.column * laneWidth.toPx()).roundToInt(),
                            y = noteY
                        )
                    }
                    .padding(horizontal = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A0E16).copy(alpha = 0.92f))
                        .background(brightBorderColor.copy(alpha = 0.24f))
                        .border(2.2.dp, brightBorderColor, RoundedCornerShape(8.dp))
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            shadow = Shadow(
                                color = Color.Black,
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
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
                modifier = Modifier
                    .align(Alignment.Center)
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
