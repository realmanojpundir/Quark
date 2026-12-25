package com.manojpundir.quark.ui.screens.dj

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.manojpundir.quark.R
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.ui.theme.DjStudioColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun MasterCrossfaderConsoleCard(
    masterVolume: Float,
    crossfader: Float,
    masterPeak: Float,
    onMasterVolumeChange: (Float) -> Unit,
    onCrossfaderChange: (Float) -> Unit,
    isMasterMuted: Boolean,
    onToggleMasterMute: () -> Unit,
    isAutomixActive: Boolean,
    onToggleAutomix: () -> Unit,
    isAutoCrossfading: Boolean,
    onTriggerAutoCrossfade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleMasterMute() }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = if (isMasterMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = stringResource(R.string.dj_mute_master),
                        tint = if (isMasterMuted) DjStudioColors.ConsoleRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dj_master),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isMasterMuted) DjStudioColors.ConsoleRed else MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                PilotLedIndicator(
                    peakLevel = if (isMasterMuted) 0f else masterPeak,
                    segmentCount = 52,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${(masterVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            ProHorizontalSlider(
                value = masterVolume,
                onValueChange = onMasterVolumeChange,
                activeBrush =
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.primary,
                        ),
                    ),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            val disk1Color = DjStudioColors.Deck1Accent
            val disk2Color = DjStudioColors.Deck2Accent
            val crossfaderColor = lerp(disk1Color, disk2Color, crossfader)
            val pct1 = (cos(crossfader * PI / 2.0) * 100).toInt()
            val pct2 = (sin(crossfader * PI / 2.0) * 100).toInt()

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.dj_deck_1_pct, pct1),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = disk1Color,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = isAutomixActive,
                            onClick = onToggleAutomix,
                            label = {
                                Text(
                                    text =
                                        if (isAutomixActive) {
                                            stringResource(R.string.dj_automix_on)
                                        } else {
                                            stringResource(R.string.dj_automix_off)
                                        },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            colors =
                                FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(24.dp),
                        )

                        Button(
                            onClick = onTriggerAutoCrossfade,
                            enabled = !isAutoCrossfading,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = DjStudioColors.AutoFadeButton,
                                    contentColor = DjStudioColors.ConsoleBlack,
                                ),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.height(24.dp),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text =
                                    if (isAutoCrossfading) {
                                        stringResource(R.string.dj_fading)
                                    } else {
                                        stringResource(R.string.dj_auto_fade)
                                    },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.dj_deck_2_pct, pct2),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = disk2Color,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                ProHorizontalSlider(
                    value = crossfader,
                    onValueChange = onCrossfaderChange,
                    activeBrush = SolidColor(crossfaderColor),
                )
            }
        }
    }
}

@Composable
internal fun PresetsAndFxCard(
    fxVolume: Float,
    onFxVolumeChange: (Float) -> Unit,
    selectedTrendingPreset: String,
    onApplyTrendingPreset: (String) -> Unit,
    selectedEqPreset: String,
    onApplyEqPreset: (String, Float, Float, Float) -> Unit,
    customFxList: List<CustomDjFx>,
    onAddCustomFx: () -> Unit,
    onPlayCustomFx: (CustomDjFx) -> Unit,
    onDeleteCustomFx: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.dj_eq_presets), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(DJ_EQ_PRESETS, key = { it.name }) { preset ->
                    FilterChip(
                        selected = selectedEqPreset == preset.name,
                        onClick = { onApplyEqPreset(preset.name, preset.bass, preset.mid, preset.treble) },
                        label = { Text(preset.name, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(8.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Text(stringResource(R.string.dj_trending_presets), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(TRENDING_PRESETS, key = { it }) { preset ->
                    FilterChip(
                        selected = selectedTrendingPreset == preset,
                        onClick = { onApplyTrendingPreset(preset) },
                        label = { Text(preset, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(8.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (fxVolume == 0f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.dj_fx_vol, (fxVolume * 100).toInt()),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    ProHorizontalSlider(
                        value = fxVolume,
                        onValueChange = onFxVolumeChange,
                        activeBrush =
                            Brush.horizontalGradient(
                                listOf(DjStudioColors.FxVolumeStart, DjStudioColors.FxVolumeEnd),
                            ),
                        modifier = Modifier.weight(1f),
                    )
                }

                Button(
                    onClick = onAddCustomFx,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.dj_upload_fx), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (customFxList.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_no_custom_fx),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    customFxList.chunked(4).forEach { rowFxList ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowFxList.forEach { customFx ->
                                Card(
                                    onClick = { onPlayCustomFx(customFx) },
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors =
                                        CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ),
                                    border =
                                        BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        ),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        IconButton(
                                            onClick = { onDeleteCustomFx(customFx.id) },
                                            modifier =
                                                Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                                    .padding(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.dj_delete_fx),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }

                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = customFx.name,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            repeat(4 - rowFxList.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DeckQueueCard(
    deckNumber: Int,
    queue: List<Video>,
    currentIndex: Int,
    isTrackDownloading: (String) -> Boolean,
    onPlayTrack: (Int) -> Unit,
    onLongClickTrack: (Int) -> Unit,
    onClearQueue: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val hasDownloading = queue.any { isTrackDownloading(it.id) }
    val blinkAlpha by
        if (hasDownloading) {
            val infiniteTransition = rememberInfiniteTransition(label = "BlinkTransition")
            infiniteTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = 0.15f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 450, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "BlinkAlpha",
            )
        } else {
            remember { mutableFloatStateOf(1.0f) }
        }

    var lastTapTime by remember { mutableLongStateOf(0L) }
    var tapCount by remember { mutableIntStateOf(0) }

    Card(
        modifier = modifier,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dj_deck_queue_title, deckNumber),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier =
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTime < 500) {
                                        tapCount++
                                        if (tapCount >= 3) {
                                            tapCount = 0
                                            onClearQueue()
                                        }
                                    } else {
                                        tapCount = 1
                                    }
                                    lastTapTime = now
                                },
                            )
                        },
                )
                Surface(
                    color = accentColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dj_tracks_count, queue.size),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                }
            }

            if (queue.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_queue_empty_multiline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
            } else {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue, key = { index, video -> "${video.id}_$index" }) { index, video ->
                        val isCurrent = index == currentIndex
                        val isDownloading = isTrackDownloading(video.id)
                        val currentAlpha = if (isDownloading) blinkAlpha else 1.0f
                        val playingLightColor =
                            if (accentColor == DjStudioColors.Deck1Accent) {
                                DjStudioColors.Deck1PlayingText
                            } else {
                                DjStudioColors.Deck2PlayingText
                            }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isCurrent) {
                                            accentColor.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                        },
                                    ).combinedClickable(
                                        onClick = { onPlayTrack(index) },
                                        onLongClick = { onLongClickTrack(index) },
                                    ).padding(6.dp)
                                    .alpha(currentAlpha),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl.ifBlank { null },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color =
                                        if (isCurrent) {
                                            playingLightColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                        },
                                )
                                if (video.channelName.isNotBlank()) {
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
