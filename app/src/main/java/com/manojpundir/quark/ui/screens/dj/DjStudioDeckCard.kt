package com.manojpundir.quark.ui.screens.dj

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.manojpundir.quark.R
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.ui.theme.DjStudioColors
import java.util.Random
import kotlin.math.abs

private const val DECK_TAB_VOLUME = "Volume"
private const val DECK_TAB_BASS = "Bass"
private const val DECK_TAB_VOCAL = "Vocal"
private const val DECK_TAB_TREBLE = "Treble"
private const val DECK_TAB_FILTER = "Filter"
private const val DECK_TAB_PITCH = "Pitch"

@Composable
internal fun DiskDeckCard(
    deckNumber: Int,
    queue: List<Video>,
    currentIndex: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    currentPosition: Long,
    duration: Long,
    cueA: Long?,
    cueB: Long?,
    peakLevel: Float,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    bass: Float,
    onBassChange: (Float) -> Unit,
    mid: Float,
    onMidChange: (Float) -> Unit,
    treble: Float,
    onTrebleChange: (Float) -> Unit,
    filter: Float,
    onFilterChange: (Float) -> Unit,
    pitch: Float,
    onPitchChange: (Float) -> Unit,
    bpm: Int,
    onSyncDeck: () -> Unit,
    onBeatJump: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetCueA: () -> Unit,
    onSetCueB: () -> Unit,
    onJumpCueA: () -> Unit,
    onJumpCueB: () -> Unit,
    onResetCueA: () -> Unit,
    onResetCueB: () -> Unit,
    onPitchSpinDown: () -> Unit,
    onPitchSpinUp: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val currentTrack = queue.getOrNull(currentIndex)
    val rotationAngle by
        if (isPlaying) {
            val infiniteTransition = rememberInfiniteTransition(label = "diskRotation")
            infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(4000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "rotation",
            )
        } else {
            remember { mutableFloatStateOf(0f) }
        }

    val isAnyParamModified =
        abs(volume - 0.65f) > 0.01f ||
            abs(bass - 0.5f) > 0.01f ||
            abs(mid - 0.5f) > 0.01f ||
            abs(treble - 0.5f) > 0.01f ||
            abs(filter - 0.5f) > 0.01f ||
            abs(pitch - 1.0f) > 0.01f

    val blinkAlpha by
        if (isAnyParamModified) {
            val blinkTransition = rememberInfiniteTransition(label = "blinkAnimation")
            blinkTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1.0f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(400, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "blink",
            )
        } else {
            remember { mutableFloatStateOf(1.0f) }
        }

    var activeDeckTab by remember { mutableStateOf(DECK_TAB_VOLUME) }

    val currentSliderValue =
        when (activeDeckTab) {
            DECK_TAB_VOLUME -> volume
            DECK_TAB_BASS -> bass
            DECK_TAB_VOCAL -> mid
            DECK_TAB_TREBLE -> treble
            DECK_TAB_FILTER -> filter
            DECK_TAB_PITCH -> ((pitch - 0.84f) / (1.16f - 0.84f)).coerceIn(0f, 1f)
            else -> volume
        }

    val onSliderValueChange: (Float) -> Unit = { newVal ->
        when (activeDeckTab) {
            DECK_TAB_VOLUME -> onVolumeChange(newVal)
            DECK_TAB_BASS -> onBassChange(newVal)
            DECK_TAB_VOCAL -> onMidChange(newVal)
            DECK_TAB_TREBLE -> onTrebleChange(newVal)
            DECK_TAB_FILTER -> onFilterChange(newVal)
            DECK_TAB_PITCH -> onPitchChange(0.84f + newVal * (1.16f - 0.84f))
        }
    }

    Card(
        modifier = modifier,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp, start = 8.dp, end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val deckTabs =
                listOf(
                    DECK_TAB_VOLUME to stringResource(R.string.dj_tab_volume),
                    DECK_TAB_BASS to stringResource(R.string.dj_tab_bass),
                    DECK_TAB_VOCAL to stringResource(R.string.dj_tab_vocal),
                    DECK_TAB_TREBLE to stringResource(R.string.dj_tab_treble),
                    DECK_TAB_FILTER to stringResource(R.string.dj_tab_filter),
                    DECK_TAB_PITCH to stringResource(R.string.dj_tab_pitch),
                )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(deckTabs, key = { it.first }) { (tabKey, tabLabel) ->
                    val isSelected = activeDeckTab == tabKey
                    val isModified =
                        when (tabKey) {
                            DECK_TAB_VOLUME -> abs(volume - 0.65f) > 0.01f
                            DECK_TAB_BASS -> abs(bass - 0.5f) > 0.01f
                            DECK_TAB_VOCAL -> abs(mid - 0.5f) > 0.01f
                            DECK_TAB_TREBLE -> abs(treble - 0.5f) > 0.01f
                            DECK_TAB_FILTER -> abs(filter - 0.5f) > 0.01f
                            DECK_TAB_PITCH -> abs(pitch - 1.0f) > 0.01f
                            else -> false
                        }
                    val selectedContentColor =
                        if (accentColor.luminance() > 0.5f) DjStudioColors.ConsoleBlack else DjStudioColors.ConsoleWhite
                    val textColor =
                        if (isModified) {
                            (if (isSelected) selectedContentColor else DjStudioColors.CueBAccent)
                                .copy(alpha = if (isSelected) 1.0f else blinkAlpha)
                        } else if (isSelected) {
                            selectedContentColor
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                    Surface(
                        onClick = {
                            if (activeDeckTab == tabKey) {
                                when (tabKey) {
                                    DECK_TAB_VOLUME -> onVolumeChange(0.65f)
                                    DECK_TAB_BASS -> onBassChange(0.5f)
                                    DECK_TAB_VOCAL -> onMidChange(0.5f)
                                    DECK_TAB_TREBLE -> onTrebleChange(0.5f)
                                    DECK_TAB_FILTER -> onFilterChange(0.5f)
                                    DECK_TAB_PITCH -> onPitchChange(1.0f)
                                }
                            } else {
                                activeDeckTab = tabKey
                            }
                        },
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.extraSmall,
                        modifier = Modifier.height(24.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            var dragAccumulator by remember { mutableFloatStateOf(0f) }
            var startScrubPos by remember { mutableLongStateOf(0L) }

            val beatJumpScale =
                if (isPlaying && peakLevel > 0.40f) {
                    val peakRatio = ((peakLevel - 0.40f) / 0.80f).coerceIn(0f, 1f)
                    1.0f + (peakRatio * 0.075f)
                } else {
                    1.0f
                }

            val turntableBorderColor =
                if (isPlaying && peakLevel > 0.60f) {
                    lerp(accentColor, DjStudioColors.ConsoleWhite, ((peakLevel - 0.60f) / 0.50f).coerceIn(0f, 0.85f))
                } else {
                    accentColor
                }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (deckNumber == 2) {
                    VerticalPilotLedIndicator(
                        peakLevel = peakLevel,
                        segmentCount = 24,
                        modifier =
                            Modifier
                                .width(18.dp)
                                .height(115.dp),
                    )
                } else {
                    VerticalVolumeSlider(
                        value = currentSliderValue,
                        onValueChange = onSliderValueChange,
                        accentColor = accentColor,
                        modifier =
                            Modifier
                                .width(18.dp)
                                .height(115.dp),
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .size(115.dp)
                            .graphicsLayer(scaleX = beatJumpScale, scaleY = beatJumpScale)
                            .clip(CircleShape)
                            .background(DjStudioColors.ConsoleBlack)
                            .border(
                                4.dp,
                                turntableBorderColor,
                                CircleShape,
                            ).pointerInput(duration) {
                                detectTapGestures(
                                    onTap = {
                                        if (queue.isNotEmpty()) {
                                            onTogglePlay()
                                        }
                                    },
                                )
                            }.pointerInput(duration + 1L) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        dragAccumulator = 0f
                                        startScrubPos = currentPosition
                                    },
                                    onDragEnd = { dragAccumulator = 0f },
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragAccumulator += dragAmount
                                    if (duration > 0L) {
                                        val seekDelta = (dragAccumulator * 120L).toLong()
                                        onSeekTo((startScrubPos + seekDelta).coerceIn(0L, duration))
                                    }
                                }
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!currentTrack?.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model =
                                ImageRequest
                                    .Builder(LocalContext.current)
                                    .data(currentTrack.thumbnailUrl)
                                    .crossfade(true)
                                    .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationZ = if (isPlaying) rotationAngle else 0f },
                        )
                    }

                    Box(
                        modifier =
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(DjStudioColors.ConsoleBlack.copy(alpha = 0.85f))
                                .border(2.dp, DjStudioColors.ConsoleLightGray, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                        )
                    }

                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = accentColor,
                            strokeWidth = 3.dp,
                        )
                    }
                }

                if (deckNumber == 1) {
                    VerticalPilotLedIndicator(
                        peakLevel = peakLevel,
                        segmentCount = 24,
                        modifier =
                            Modifier
                                .width(18.dp)
                                .height(115.dp),
                    )
                } else {
                    VerticalVolumeSlider(
                        value = currentSliderValue,
                        onValueChange = onSliderValueChange,
                        accentColor = accentColor,
                        modifier =
                            Modifier
                                .width(18.dp)
                                .height(115.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.extraSmall,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = stringResource(R.string.dj_bpm_label, bpm),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                val beatMs = (60000.0 / bpm.coerceAtLeast(1)).coerceAtLeast(100.0)
                val currentBeat = if (isPlaying && duration > 0L) (((currentPosition / beatMs) % 4) + 1).toInt() else 0

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                ) {
                    (1..4).forEach { beat ->
                        val isActive = currentBeat == beat
                        Box(
                            modifier =
                                Modifier
                                    .size(width = 14.dp, height = 13.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isActive) accentColor else accentColor.copy(alpha = 0.15f),
                                    ).border(
                                        width = 0.5.dp,
                                        color = if (isActive) DjStudioColors.ConsoleWhite else accentColor.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(2.dp),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = beat.toString(),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                color =
                                    if (isActive) {
                                        if (accentColor.luminance() > 0.5f) DjStudioColors.ConsoleBlack else DjStudioColors.ConsoleWhite
                                    } else {
                                        accentColor.copy(alpha = 0.7f)
                                    },
                            )
                        }
                    }
                }

                Surface(
                    onClick = onSyncDeck,
                    color = accentColor.copy(alpha = 0.18f),
                    shape = MaterialTheme.shapes.extraSmall,
                    border = BorderStroke(1.dp, accentColor),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = stringResource(R.string.dj_sync),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = currentTrack?.title ?: stringResource(R.string.dj_no_track_loaded),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = currentTrack?.channelName ?: stringResource(R.string.dj_select_from_playlist),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WaveformSeekBar(
                    trackId = currentTrack?.id,
                    currentPosition = currentPosition,
                    duration = duration,
                    isPlaying = isPlaying,
                    peakLevel = peakLevel,
                    accentColor = accentColor,
                    onSeekTo = onSeekTo,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDjTimeMs(currentPosition),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                    Text(
                        text = formatDjTimeMs(duration),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            var lastClickA by remember { mutableLongStateOf(0L) }
            var lastClickB by remember { mutableLongStateOf(0L) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onBeatJump(-4) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_beat_jump_back),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onBeatJump(4) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_beat_jump_forward),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastClickA < 350L) {
                            onResetCueA()
                            lastClickA = 0L
                        } else {
                            if (cueA != null) onJumpCueA() else onSetCueA()
                            lastClickA = now
                        }
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (cueA != null) accentColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (cueA != null) accentColor else MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier
                            .weight(1.1f)
                            .height(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (cueA != null) stringResource(R.string.dj_cue_a_set) else stringResource(R.string.dj_cue_a_add),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cueA != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastClickB < 350L) {
                            onResetCueB()
                            lastClickB = 0L
                        } else {
                            if (cueB != null) onJumpCueB() else onSetCueB()
                            lastClickB = now
                        }
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (cueB != null) DjStudioColors.CueBAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (cueB != null) DjStudioColors.CueBAccent else MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier
                            .weight(1.1f)
                            .height(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (cueB != null) stringResource(R.string.dj_cue_b_set) else stringResource(R.string.dj_cue_b_add),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cueB != null) DjStudioColors.CueBAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onPitchSpinDown() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_spin_down_short),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onPitchSpinUp() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_spin_up_short),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
internal fun WaveformSeekBar(
    trackId: String?,
    currentPosition: Long,
    duration: Long,
    isPlaying: Boolean,
    peakLevel: Float,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barCount = 36
    val heights =
        remember(trackId) {
            if (trackId == null) {
                FloatArray(barCount) { 0.25f }
            } else {
                val rnd = Random(trackId.hashCode().toLong())
                FloatArray(barCount) { i ->
                    val posRatio = i.toFloat() / barCount
                    val baseEnergy =
                        when {
                            posRatio < 0.15f -> 0.25f + rnd.nextFloat() * 0.35f
                            posRatio in 0.35f..0.65f -> 0.65f + rnd.nextFloat() * 0.35f
                            posRatio > 0.85f -> 0.2f + rnd.nextFloat() * 0.3f
                            else -> 0.4f + rnd.nextFloat() * 0.45f
                        }
                    baseEnergy.coerceIn(0.18f, 1.0f)
                }
            }
        }

    val progress = if (duration > 0L) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    val peakGlow = peakLevel.coerceIn(0f, 1.0f)
    val gridColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0L) {
                            val tapRatio = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeekTo((tapRatio * duration.toFloat()).toLong())
                        }
                    }
                },
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
        ) {
            val width = size.width
            val height = size.height
            val barWidth = (width / barCount) * 0.65f
            val spacing = (width / barCount) * 0.35f
            val activeWidth = progress * width

            val gridCount = 16
            for (g in 1 until gridCount) {
                val gx = g * (width / gridCount)
                val isMajorBeat = (g % 4 == 0)
                drawLine(
                    color = gridColor.copy(alpha = if (isMajorBeat) 0.25f else 0.10f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, height),
                    strokeWidth = if (isMajorBeat) 1.5f else 0.75f,
                )
            }

            for (i in 0 until barCount) {
                val x = i * (barWidth + spacing)
                val isPlayed = (x + barWidth / 2f) <= activeWidth
                val barHeight = height * heights[i]
                val top = (height - barHeight) / 2f

                val color =
                    if (isPlayed) {
                        if (isPlaying) {
                            if (peakGlow > 0.40f) {
                                val flashRatio = ((peakGlow - 0.40f) / 0.60f).coerceIn(0f, 1f)
                                lerp(accentColor.copy(alpha = 0.85f), accentColor, flashRatio)
                            } else {
                                accentColor.copy(alpha = (0.75f + 0.25f * (peakGlow / 0.40f)).coerceIn(0.75f, 1.0f))
                            }
                        } else {
                            accentColor
                        }
                    } else {
                        val unplayedAlpha = if (isPlaying) (0.20f + 0.15f * peakGlow).coerceIn(0.20f, 0.35f) else 0.22f
                        accentColor.copy(alpha = unplayedAlpha)
                    }

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
            }

            if (duration > 0L) {
                val playheadX = activeWidth.coerceIn(0f, width)
                drawLine(
                    color = DjStudioColors.ConsoleWhite,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, height),
                    strokeWidth = 2.5.dp.toPx(),
                )
            }
        }
    }
}

@Composable
internal fun PilotLedIndicator(
    peakLevel: Float,
    segmentCount: Int = 24,
    modifier: Modifier = Modifier,
) {
    val segmentColors =
        remember(segmentCount) {
            List(segmentCount) { idx ->
                val ratio = (idx + 1).toFloat() / segmentCount.toFloat()
                when {
                    ratio <= 0.32f -> DjStudioColors.LedLow
                    ratio <= 0.75f -> DjStudioColors.LedNormal
                    ratio <= 0.90f -> DjStudioColors.LedWarning
                    else -> DjStudioColors.LedClip
                }
            }
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        segmentColors.forEachIndexed { idx, segmentColor ->
            val threshold = (idx + 1).toFloat() / segmentCount.toFloat()
            val isLit = peakLevel >= threshold
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(11.dp)
                        .padding(horizontal = 0.3.dp)
                        .clip(RoundedCornerShape(0.6.dp))
                        .background(if (isLit) segmentColor else segmentColor.copy(alpha = 0.18f)),
            )
        }
    }
}

@Composable
internal fun VerticalPilotLedIndicator(
    peakLevel: Float,
    segmentCount: Int = 24,
    modifier: Modifier = Modifier,
) {
    val segmentColors =
        remember(segmentCount) {
            List(segmentCount) { idx ->
                val ratio = (idx + 1).toFloat() / segmentCount.toFloat()
                when {
                    ratio <= 0.35f -> DjStudioColors.LedLow
                    ratio <= 0.75f -> DjStudioColors.LedNormal
                    ratio <= 0.90f -> DjStudioColors.LedWarning
                    else -> DjStudioColors.LedClip
                }
            }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(1.0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 3.dp, vertical = 4.dp),
    ) {
        segmentColors.reversed().forEachIndexed { reversedIdx, segmentColor ->
            val idx = segmentCount - 1 - reversedIdx
            val threshold = (idx + 1).toFloat() / segmentCount.toFloat()
            val isLit = peakLevel >= threshold
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(0.8.dp))
                        .background(if (isLit) segmentColor else segmentColor.copy(alpha = 0.15f)),
            )
        }
    }
}

@Composable
internal fun VerticalVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val currentVal by rememberUpdatedState(value)
    val currentOnValChange by rememberUpdatedState(onValueChange)

    Box(
        modifier =
            modifier
                .width(22.dp)
                .height(115.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        currentOnValChange((1.0f - (offset.y / size.height)).coerceIn(0f, 1f))
                    }
                }.pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val heightPx = size.height.toFloat()
                        if (heightPx > 0f) {
                            currentOnValChange((currentVal + (-dragAmount / heightPx)).coerceIn(0f, 1f))
                        }
                    }
                },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .width(5.dp)
                    .fillMaxHeight(0.85f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier =
                    Modifier
                        .width(5.dp)
                        .fillMaxHeight(value.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(accentColor),
            )
        }

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = 2.dp, top = 2.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            val totalH = constraints.maxHeight.toFloat()
            val thumbH = 20.dp
            val density = LocalDensity.current
            val thumbHPx = with(density) { thumbH.toPx() }
            val thumbOffsetY = (1.0f - value.coerceIn(0f, 1f)) * maxOf(0f, totalH - thumbHPx)

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(thumbH)
                        .offset(y = with(density) { thumbOffsetY.toDp() })
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                        .border(1.5.dp, DjStudioColors.ConsoleWhite, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(12.dp)
                            .height(2.5.dp)
                            .background(DjStudioColors.ConsoleBlack),
                )
            }
        }
    }
}

@Composable
internal fun ProHorizontalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    activeBrush: Brush,
    modifier: Modifier = Modifier,
) {
    val currentVal by rememberUpdatedState(value)
    val currentOnValChange by rememberUpdatedState(onValueChange)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        currentOnValChange((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val widthPx = size.width.toFloat()
                        if (widthPx > 0f) {
                            currentOnValChange((currentVal + (dragAmount / widthPx)).coerceIn(0f, 1f))
                        }
                    }
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .height(8.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(activeBrush),
        )

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val totalW = constraints.maxWidth.toFloat()
            val thumbW = 22.dp
            val density = LocalDensity.current
            val thumbWPx = with(density) { thumbW.toPx() }
            val thumbOffsetX = value.coerceIn(0f, 1f) * maxOf(0f, totalW - thumbWPx)

            Box(
                modifier =
                    Modifier
                        .width(thumbW)
                        .fillMaxHeight(0.8f)
                        .offset(x = with(density) { thumbOffsetX.toDp() })
                        .clip(RoundedCornerShape(4.dp))
                        .background(DjStudioColors.ConsoleWhite)
                        .border(1.dp, DjStudioColors.ConsoleDarkGray, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(2.dp)
                            .height(12.dp)
                            .background(DjStudioColors.ConsoleBlack),
                )
            }
        }
    }
}
