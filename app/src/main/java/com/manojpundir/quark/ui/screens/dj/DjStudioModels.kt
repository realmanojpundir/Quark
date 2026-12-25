package com.manojpundir.quark.ui.screens.dj

import com.manojpundir.quark.data.model.Video
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs

@Serializable
data class CustomDjFx(
    val id: String,
    val name: String,
    val uriString: String,
)

@Serializable
data class DjVideoSnapshot(
    val id: String,
    val title: String,
    val channelName: String,
    val channelId: String = "",
    val thumbnailUrl: String = "",
    val duration: Int = 0,
    val viewCount: Long = 0L,
    val uploadDate: String = "",
)

fun Video.toDjSnapshot(): DjVideoSnapshot =
    DjVideoSnapshot(
        id = id,
        title = title,
        channelName = channelName,
        channelId = channelId,
        thumbnailUrl = thumbnailUrl,
        duration = duration,
        viewCount = viewCount,
        uploadDate = uploadDate,
    )

fun DjVideoSnapshot.toVideo(): Video =
    Video(
        id = id,
        title = title,
        channelName = channelName,
        channelId = channelId,
        thumbnailUrl = thumbnailUrl,
        duration = duration,
        viewCount = viewCount,
        uploadDate = uploadDate,
        isMusic = true,
    )

enum class DjFxType(
    val displayName: String,
    val iconEmoji: String,
) {
    AIRHORN("Airhorn", "🎺"),
    SCRATCH("Scratch", "🎧"),
    SIREN("DJ Siren", "🚨"),
    DROP("Beat Drop", "💣"),
    APPLAUSE("Applause", "👏"),
}

data class DjEqPreset(
    val name: String,
    val bass: Float,
    val mid: Float,
    val treble: Float,
)

data class TrackOptionTarget(
    val deckNumber: Int,
    val index: Int,
    val video: Video,
)

val DJ_EQ_PRESETS =
    listOf(
        DjEqPreset("Flat", 0.5f, 0.5f, 0.5f),
        DjEqPreset("Bass Boost", 0.95f, 0.5f, 0.6f),
        DjEqPreset("Vocal Cut", 0.1f, 0.95f, 0.45f),
        DjEqPreset("Bass Kill", 0.0f, 0.75f, 0.75f),
        DjEqPreset("Club Mix", 0.85f, 0.4f, 0.85f),
        DjEqPreset("Treble Boost", 0.4f, 0.5f, 0.90f),
    )

val TRENDING_PRESETS =
    listOf(
        "Normal",
        "Flanger / Phaser",
        "Slowed + Reverb",
        "Nightcore",
        "Lo-Fi",
        "8D Audio",
        "Echo Effect",
        "Delay",
        "Reverb",
    )

val PRESET_ASSET_FX_LIST =
    listOf(
        CustomDjFx(id = "preset_gun_shot", name = "Gun Shot", uriString = "asset://fx/Gun Shot.mp3"),
        CustomDjFx(id = "preset_ak_firing", name = "AK Firing", uriString = "asset://fx/AK Firing.mp3"),
        CustomDjFx(id = "preset_bass_test", name = "Bass Test", uriString = "asset://fx/Bass Test.mp3"),
        CustomDjFx(id = "preset_cock_shot", name = "Cock Shot", uriString = "asset://fx/Cock Shot.mp3"),
        CustomDjFx(id = "preset_explosion", name = "Explosion", uriString = "asset://fx/Explosion.mp3"),
        CustomDjFx(id = "preset_rifle_shot", name = "Rifle Shot", uriString = "asset://fx/Rifle Shot.mp3"),
        CustomDjFx(id = "preset_broken_glass", name = "Broken Glass", uriString = "asset://fx/Broken Glass.mp3"),
        CustomDjFx(id = "preset_broken_glass_1", name = "Broken Glass 1", uriString = "asset://fx/Broken Glass 1.mp3"),
    )

fun formatDjTimeMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun estimateTrackBaseBpm(
    trackId: String?,
    fallbackKey: String,
    deckNumber: Int,
): Int {
    val hash = abs((trackId ?: fallbackKey).hashCode())
    return if (deckNumber == 1) 126 + (hash % 22) else 126 + (hash % 22)
}
