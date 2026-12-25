package com.manojpundir.quark.ui.screens.dj

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.manojpundir.quark.data.local.dao.DownloadDao
import com.manojpundir.quark.data.local.entity.DownloadFileType
import com.manojpundir.quark.data.local.entity.DownloadItemStatus
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.music.YouTubeMusicService
import com.manojpundir.quark.data.music.model.toVideo
import com.manojpundir.quark.data.repository.YouTubeRepository
import com.manojpundir.quark.data.video.downloader.request.toDownloadRequest
import com.manojpundir.quark.data.video.downloader.work.DownloadController
import com.manojpundir.quark.di.MusicCache
import com.manojpundir.quark.player.datasource.YouTubeHttpDataSource
import com.manojpundir.quark.player.stream.InnerTubeVideoStreamExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Collections
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(UnstableApi::class)
@HiltViewModel
class DjStudioViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val youtubeRepository: YouTubeRepository,
        private val downloadDao: DownloadDao,
        private val downloadController: DownloadController,
        private val djStudioStore: DjStudioStore,
        @param:MusicCache private val musicCache: SimpleCache,
    ) : ViewModel() {
        private val json = Json { ignoreUnknownKeys = true }
        private val httpDataSourceFactory = YouTubeHttpDataSource.Factory()
        private val cacheDataSourceFactory =
            CacheDataSource
                .Factory()
                .setCache(musicCache)
                .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, httpDataSourceFactory))
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val customFxList = mutableStateListOf<CustomDjFx>().apply { addAll(PRESET_ASSET_FX_LIST) }
        val downloadingVideoIds = mutableStateListOf<String>()
        val cachedVideoIds = mutableStateListOf<String>()
        private val cachingJobMap = ConcurrentHashMap<String, Job>()

        val playerDisk1: ExoPlayer =
            ExoPlayer
                .Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
                .build()

        val playerDisk2: ExoPlayer =
            ExoPlayer
                .Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
                .build()

        val disk1Queue = mutableStateListOf<Video>()
        val disk2Queue = mutableStateListOf<Video>()

        val currentDisk1Index = mutableIntStateOf(0)
        val currentDisk2Index = mutableIntStateOf(0)

        val isPlayingDisk1 = mutableStateOf(false)
        val isPlayingDisk2 = mutableStateOf(false)
        val isLoadingDisk1 = mutableStateOf(false)
        val isLoadingDisk2 = mutableStateOf(false)
        val currentPositionDisk1 = mutableLongStateOf(0L)
        val durationDisk1 = mutableLongStateOf(0L)
        val currentPositionDisk2 = mutableLongStateOf(0L)
        val durationDisk2 = mutableLongStateOf(0L)

        val volume1 = mutableFloatStateOf(0.65f)
        val volume2 = mutableFloatStateOf(0.65f)
        val masterVolume = mutableFloatStateOf(0.30f)
        val fxVolume = mutableFloatStateOf(0.80f)
        val crossfader = mutableFloatStateOf(0.5f)

        private val activeAudioTracks = Collections.synchronizedSet(HashSet<AudioTrack>())
        private val activeMediaPlayers = Collections.synchronizedSet(HashSet<MediaPlayer>())

        val audioPeakDisk1 = mutableFloatStateOf(0.0f)
        val audioPeakDisk2 = mutableFloatStateOf(0.0f)
        val masterAudioPeak = mutableFloatStateOf(0.0f)

        val autoPlayDisk1 = mutableStateOf(true)
        val autoPlayDisk2 = mutableStateOf(true)

        val pitchDisk1 = mutableFloatStateOf(1.0f)
        val pitchDisk2 = mutableFloatStateOf(1.0f)

        val bassDisk1 = mutableFloatStateOf(0.5f)
        val midDisk1 = mutableFloatStateOf(0.5f)
        val trebleDisk1 = mutableFloatStateOf(0.5f)
        val filterDisk1 = mutableFloatStateOf(0.5f)
        val bassDisk2 = mutableFloatStateOf(0.5f)
        val midDisk2 = mutableFloatStateOf(0.5f)
        val trebleDisk2 = mutableFloatStateOf(0.5f)
        val filterDisk2 = mutableFloatStateOf(0.5f)

        private var equalizerDisk1: Equalizer? = null
        private var equalizerDisk2: Equalizer? = null
        private var envReverbDisk1: EnvironmentalReverb? = null
        private var envReverbDisk2: EnvironmentalReverb? = null
        private var presetReverbDisk1: PresetReverb? = null
        private var presetReverbDisk2: PresetReverb? = null
        private var visualizerDisk1: Visualizer? = null
        private var visualizerDisk2: Visualizer? = null
        private var pan8dJob: Job? = null
        private var flangerJob: Job? = null

        val selectedTrendingPreset = mutableStateOf("Normal")
        val selectedEffectPreset = mutableStateOf("Normal")
        val selectedEqPreset = mutableStateOf("Flat")
        val is8dActive = mutableStateOf(false)
        val isFlangerActive = mutableStateOf(false)
        val isMasterMuted = mutableStateOf(false)
        private var lastMasterVolume = 0.30f

        val cueADisk1 = mutableStateOf<Long?>(null)
        val cueBDisk1 = mutableStateOf<Long?>(null)
        val cueADisk2 = mutableStateOf<Long?>(null)
        val cueBDisk2 = mutableStateOf<Long?>(null)

        val activeLoopDisk1 = mutableStateOf<Int?>(null)
        val activeLoopDisk2 = mutableStateOf<Int?>(null)
        val loopStartMsDisk1 = mutableLongStateOf(0L)
        val loopStartMsDisk2 = mutableLongStateOf(0L)

        val searchQuery = mutableStateOf("")
        val searchResults = mutableStateListOf<Video>()
        val isLoadingSearch = mutableStateOf(false)
        val isLoadingMoreSearch = mutableStateOf(false)
        private var nextContinuationToken: String? = null
        private var currentSearchQuery = ""
        val hasMoreSearchResults: Boolean
            get() = nextContinuationToken != null

        val snackbarMessage = mutableStateOf<String?>(null)

        val isAutomixActive = mutableStateOf(false)
        val isAutoCrossfading = mutableStateOf(false)
        private var autoCrossfadeJob: Job? = null

        val localTracks = mutableStateListOf<Video>()
        val localSearchQuery = mutableStateOf("")
        val isLoadingLocalTracks = mutableStateOf(false)
        val localTrackUris = ConcurrentHashMap<String, String>()

        private var searchJob: Job? = null
        private var lastPeakDisk1 = 0.0f
        private var lastPeakDisk2 = 0.0f
        private var wasDeck1AutoPausedByFader = false
        private var wasDeck2AutoPausedByFader = false

        init {
            updateVolumeLevels()
            setupPlayerListeners()
            loadDefaultMainTracks()
            restoreSavedQueues()
            restoreCustomFxList()
            scanDeviceTracks()
            startPositionTracker()
            observeDownloads()
        }

        fun toggleMasterMute() {
            if (isMasterMuted.value) {
                isMasterMuted.value = false
                masterVolume.floatValue = if (lastMasterVolume > 0f) lastMasterVolume else 0.50f
                snackbarMessage.value = "Master Output Unmuted 🔊"
            } else {
                lastMasterVolume = if (masterVolume.floatValue > 0f) masterVolume.floatValue else 0.50f
                isMasterMuted.value = true
                masterVolume.floatValue = 0.0f
                snackbarMessage.value = "Master Output Muted 🔇"
            }
            updateVolumeLevels()
        }

        fun onLocalSearchQueryChanged(query: String) {
            localSearchQuery.value = query
        }

        private fun getLocalAudioDirectories(): List<File> {
            val dirs = mutableListOf<File>()
            try {
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                dirs.add(File(musicDir, "Quark"))
                dirs.add(musicDir)
            } catch (_: Exception) {
            }
            try {
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dirs.add(File(downloadDir, "Quark"))
            } catch (_: Exception) {
            }
            try {
                context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let {
                    dirs.add(File(it, "Quark"))
                    dirs.add(it)
                }
            } catch (_: Exception) {
            }
            return dirs.distinct()
        }

        fun scanDeviceTracks() {
            viewModelScope.launch(Dispatchers.IO) {
                withContext(Dispatchers.Main) {
                    isLoadingLocalTracks.value = true
                }
                try {
                    val scannedList = mutableListOf<Video>()
                    val scannedIds = mutableSetOf<String>()
                    val scannedPaths = mutableSetOf<String>()

                    fun normalizedPath(file: File): String =
                        runCatching { file.canonicalPath }.getOrElse { file.absolutePath }.lowercase()

                    try {
                        val completedDownloads =
                            downloadDao
                                .getAllDownloadsWithItemsOnce()
                                .filter { it.overallStatus == DownloadItemStatus.COMPLETED }

                        completedDownloads.forEach { entry ->
                            val audioItem =
                                entry.items.firstOrNull {
                                    it.fileType == DownloadFileType.AUDIO && it.status == DownloadItemStatus.COMPLETED
                                } ?: entry.items.firstOrNull { it.status == DownloadItemStatus.COMPLETED }
                            val path = audioItem?.filePath ?: return@forEach
                            val file = File(path)
                            if (file.exists() && file.length() > 0L) {
                                val videoId = entry.download.videoId
                                val filePathKey = normalizedPath(file)
                                if (scannedIds.add(videoId)) {
                                    scannedPaths.add(filePathKey)
                                    localTrackUris[videoId] = file.toURI().toString()
                                    val existingThumb =
                                        entry.download.thumbnailPath?.takeIf { File(it).exists() }?.let { Uri.fromFile(File(it)).toString() }
                                            ?: entry.download.thumbnailUrl
                                    val thumbUrl =
                                        DjLocalArtworkResolver.getArtworkUriForFile(
                                            context = context,
                                            file = file,
                                            videoId = videoId,
                                            fallbackRemoteUrl = existingThumb,
                                        )
                                    scannedList.add(
                                        Video(
                                            id = videoId,
                                            title = entry.download.title,
                                            channelName = entry.download.uploader.ifBlank { "Quark Downloads" },
                                            channelId = entry.download.channelId,
                                            thumbnailUrl = thumbUrl,
                                            duration = (entry.download.duration / 1000L).toInt(),
                                            viewCount = 0L,
                                            uploadDate = "",
                                            isMusic = true,
                                        ),
                                    )
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error scanning completed downloads from DB", e)
                    }

                    getLocalAudioDirectories().forEach { dir ->
                        try {
                            if (dir.exists() && dir.isDirectory) {
                                dir.listFiles()?.forEach { file ->
                                    val fileName = file.name
                                    val titleName = file.nameWithoutExtension
                                    if (fileName.startsWith(".") || fileName.contains("trashed", ignoreCase = true) ||
                                        titleName.startsWith(".") || titleName.contains("trashed", ignoreCase = true)
                                    ) {
                                        return@forEach
                                    }
                                    val ext = file.extension.lowercase()
                                    if (file.isFile && ext in SUPPORTED_AUDIO_EXTENSIONS) {
                                        val filePathKey = normalizedPath(file)
                                        val videoId = "local_file_${filePathKey.hashCode()}"
                                        if (scannedPaths.add(filePathKey) && scannedIds.add(videoId)) {
                                            localTrackUris[videoId] = file.toURI().toString()
                                            val thumbUrl =
                                                DjLocalArtworkResolver.getArtworkUriForFile(
                                                    context = context,
                                                    file = file,
                                                )
                                            scannedList.add(
                                                Video(
                                                    id = videoId,
                                                    title = titleName,
                                                    channelName = dir.name.ifBlank { "Local Music" },
                                                    channelId = "",
                                                    thumbnailUrl = thumbUrl,
                                                    duration = 0,
                                                    viewCount = 0L,
                                                    uploadDate = "",
                                                    isMusic = true,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error scanning directory ${dir.absolutePath}", e)
                        }
                    }

                    try {
                        val projection =
                            arrayOf(
                                MediaStore.Audio.Media._ID,
                                MediaStore.Audio.Media.TITLE,
                                MediaStore.Audio.Media.ARTIST,
                                MediaStore.Audio.Media.DATA,
                                MediaStore.Audio.Media.DURATION,
                            )
                        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
                        context.contentResolver
                            .query(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                                projection,
                                selection,
                                null,
                                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
                            )?.use { cursor ->
                                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)

                                while (cursor.moveToNext()) {
                                    if (dataCol == -1) continue
                                    val path = cursor.getString(dataCol) ?: continue
                                    val file = File(path)
                                    if (!file.exists() || file.length() == 0L) continue

                                    val filePathKey = normalizedPath(file)
                                    val videoId = "local_file_${filePathKey.hashCode()}"
                                    if (scannedPaths.add(filePathKey) && scannedIds.add(videoId)) {
                                        localTrackUris[videoId] = file.toURI().toString()
                                        val titleName =
                                            if (titleCol != -1) {
                                                cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension
                                            } else {
                                                file.nameWithoutExtension
                                            }
                                        val artistName =
                                            if (artistCol != -1) {
                                                cursor.getString(artistCol)?.let {
                                                    if (it == "<unknown>" || it.isBlank()) "Local Music" else it
                                                } ?: "Local Music"
                                            } else {
                                                "Local Music"
                                            }
                                        val dur = if (durCol != -1) (cursor.getLong(durCol) / 1000L).toInt() else 0
                                        val thumbUrl =
                                            DjLocalArtworkResolver.getArtworkUriForFile(
                                                context = context,
                                                file = file,
                                            )
                                        scannedList.add(
                                            Video(
                                                id = videoId,
                                                title = titleName,
                                                channelName = artistName,
                                                channelId = "",
                                                thumbnailUrl = thumbUrl,
                                                duration = dur,
                                                viewCount = 0L,
                                                uploadDate = "",
                                                isMusic = true,
                                            ),
                                        )
                                    }
                                }
                            }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error querying MediaStore audio", e)
                    }

                    withContext(Dispatchers.Main) {
                        localTracks.clear()
                        localTracks.addAll(scannedList)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error scanning local tracks", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isLoadingLocalTracks.value = false
                    }
                }
            }
        }

        private fun observeDownloads() {
            viewModelScope.launch {
                try {
                    downloadDao.getAllDownloadsWithItems().collect { downloads ->
                        val activeIds =
                            downloads
                                .filter { entry ->
                                    entry.items.any {
                                        it.status == DownloadItemStatus.DOWNLOADING || it.status == DownloadItemStatus.PENDING
                                    }
                                }.map { it.download.videoId }

                        val completedIds =
                            downloads
                                .filter { entry ->
                                    entry.items.isNotEmpty() && entry.items.all { it.status == DownloadItemStatus.COMPLETED }
                                }.map { it.download.videoId }

                        withContext(Dispatchers.Main) {
                            downloadingVideoIds.clear()
                            downloadingVideoIds.addAll(activeIds)
                            cachedVideoIds.clear()
                            cachedVideoIds.addAll(completedIds)
                            val thumbById =
                                downloads
                                    .filter { entry ->
                                        entry.items.isNotEmpty() && entry.items.all { it.status == DownloadItemStatus.COMPLETED }
                                    }.mapNotNull { entry ->
                                        val thumbPath = entry.download.thumbnailPath?.takeIf { File(it).exists() } ?: return@mapNotNull null
                                        entry.download.videoId to Uri.fromFile(File(thumbPath)).toString()
                                    }.toMap()
                            if (thumbById.isNotEmpty()) {
                                disk1Queue.forEachIndexed { idx, track ->
                                    val localThumb = thumbById[track.id]
                                    if (localThumb != null && track.thumbnailUrl != localThumb) {
                                        disk1Queue[idx] = track.copy(thumbnailUrl = localThumb)
                                    }
                                }
                                disk2Queue.forEachIndexed { idx, track ->
                                    val localThumb = thumbById[track.id]
                                    if (localThumb != null && track.thumbnailUrl != localThumb) {
                                        disk2Queue[idx] = track.copy(thumbnailUrl = localThumb)
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error observing downloads", e)
                }
            }
        }

        private fun restoreSavedQueues() {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val json1 = djStudioStore.getDisk1QueueJson()
                    if (!json1.isNullOrEmpty()) {
                        val items1 = json.decodeFromString(ListSerializer(DjVideoSnapshot.serializer()), json1)
                        if (items1.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                disk1Queue.clear()
                                disk1Queue.addAll(items1.map { it.toVideo() })
                            }
                        }
                    }

                    val json2 = djStudioStore.getDisk2QueueJson()
                    if (!json2.isNullOrEmpty()) {
                        val items2 = json.decodeFromString(ListSerializer(DjVideoSnapshot.serializer()), json2)
                        if (items2.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                disk2Queue.clear()
                                disk2Queue.addAll(items2.map { it.toVideo() })
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error restoring DJ queues", e)
                }
            }
        }

        private fun persistQueues() {
            val snapshot1 = disk1Queue.map { it.toDjSnapshot() }
            val snapshot2 = disk2Queue.map { it.toDjSnapshot() }
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val json1 = json.encodeToString(ListSerializer(DjVideoSnapshot.serializer()), snapshot1)
                    val json2 = json.encodeToString(ListSerializer(DjVideoSnapshot.serializer()), snapshot2)
                    djStudioStore.saveQueues(json1, json2)
                } catch (e: Exception) {
                    Log.e(TAG, "Error persisting DJ queues", e)
                }
            }
        }

        private fun startPositionTracker() {
            viewModelScope.launch {
                val rnd = Random()
                while (true) {
                    if (playerDisk1.isPlaying) {
                        val ms = playerDisk1.currentPosition.coerceAtLeast(0L)
                        currentPositionDisk1.longValue = ms
                        durationDisk1.longValue = playerDisk1.duration.coerceAtLeast(0L)

                        val track = disk1Queue.getOrNull(currentDisk1Index.intValue)
                        val hash = abs((track?.id ?: "disk1").hashCode())
                        val bpm = 124 + (hash % 24)
                        val beatMs = 60000.0 / bpm
                        val phase = (ms % beatMs) / beatMs
                        val kick = if (phase < 0.20) (1.0 - (phase / 0.20)).toFloat() else 0.08f
                        val snarePhase = ((ms + beatMs / 2) % beatMs) / beatMs
                        val snare = if (snarePhase < 0.15) 0.65f else 0.0f
                        val hiHatJitter = rnd.nextFloat() * 0.18f
                        val trackGain = 0.70f + (hash % 35) / 100f
                        val instantPeak = (trackGain * (0.18f + 0.72f * kick + 0.30f * snare + hiHatJitter)).coerceIn(0.12f, 1.30f)

                        if (visualizerDisk1 == null) {
                            lastPeakDisk1 =
                                if (instantPeak > lastPeakDisk1) {
                                    instantPeak
                                } else {
                                    lastPeakDisk1 * 0.76f + instantPeak * 0.24f
                                }
                            audioPeakDisk1.floatValue = lastPeakDisk1
                        }

                        val loopBeats1 = activeLoopDisk1.value
                        if (loopBeats1 != null && durationDisk1.longValue > 0L) {
                            val loopDurationMs = ((60000.0 / bpm) * loopBeats1).toLong()
                            val startMs = loopStartMsDisk1.longValue
                            val endMs = startMs + loopDurationMs
                            if (ms >= endMs) {
                                playerDisk1.seekTo(startMs)
                            }
                        }
                    } else {
                        lastPeakDisk1 *= 0.70f
                        audioPeakDisk1.floatValue = lastPeakDisk1
                    }

                    if (playerDisk2.isPlaying) {
                        val ms = playerDisk2.currentPosition.coerceAtLeast(0L)
                        currentPositionDisk2.longValue = ms
                        durationDisk2.longValue = playerDisk2.duration.coerceAtLeast(0L)

                        val track = disk2Queue.getOrNull(currentDisk2Index.intValue)
                        val hash = abs((track?.id ?: "disk2").hashCode())
                        val bpm = 126 + (hash % 22)
                        val beatMs = 60000.0 / bpm
                        val phase = (ms % beatMs) / beatMs
                        val kick = if (phase < 0.20) (1.0 - (phase / 0.20)).toFloat() else 0.08f
                        val snarePhase = ((ms + beatMs / 2) % beatMs) / beatMs
                        val snare = if (snarePhase < 0.15) 0.65f else 0.0f
                        val hiHatJitter = rnd.nextFloat() * 0.18f
                        val trackGain = 0.70f + (hash % 35) / 100f
                        val instantPeak = (trackGain * (0.18f + 0.72f * kick + 0.30f * snare + hiHatJitter)).coerceIn(0.12f, 1.30f)

                        if (visualizerDisk2 == null) {
                            lastPeakDisk2 =
                                if (instantPeak > lastPeakDisk2) {
                                    instantPeak
                                } else {
                                    lastPeakDisk2 * 0.76f + instantPeak * 0.24f
                                }
                            audioPeakDisk2.floatValue = lastPeakDisk2
                        }

                        val loopBeats2 = activeLoopDisk2.value
                        if (loopBeats2 != null && durationDisk2.longValue > 0L) {
                            val loopDurationMs = ((60000.0 / bpm) * loopBeats2).toLong()
                            val startMs = loopStartMsDisk2.longValue
                            val endMs = startMs + loopDurationMs
                            if (ms >= endMs) {
                                playerDisk2.seekTo(startMs)
                            }
                        }
                    } else {
                        lastPeakDisk2 *= 0.70f
                        audioPeakDisk2.floatValue = lastPeakDisk2
                    }

                    val cf = crossfader.floatValue
                    val factor1 = if (cf <= 0.5f) 1.0f else (1.0f - cf) * 2.0f
                    val factor2 = if (cf >= 0.5f) 1.0f else cf * 2.0f
                    val p1 = audioPeakDisk1.floatValue * volume1.floatValue * factor1
                    val p2 = audioPeakDisk2.floatValue * volume2.floatValue * factor2
                    masterAudioPeak.floatValue = ((p1 + p2) * masterVolume.floatValue).coerceIn(0f, 1.3f)

                    if (isAutomixActive.value && !isAutoCrossfading.value) {
                        if (isPlayingDisk1.value && crossfader.floatValue < 0.5f) {
                            val dur = durationDisk1.longValue
                            val pos = currentPositionDisk1.longValue
                            val rem = dur - pos
                            if (dur > 15000L && rem in 1000L..10000L) {
                                startSmoothCrossfade(1.0f, 8000L)
                            }
                        } else if (isPlayingDisk2.value && crossfader.floatValue > 0.5f) {
                            val dur = durationDisk2.longValue
                            val pos = currentPositionDisk2.longValue
                            val rem = dur - pos
                            if (dur > 15000L && rem in 1000L..10000L) {
                                startSmoothCrossfade(0.0f, 8000L)
                            }
                        }
                    }

                    delay(if (playerDisk1.isPlaying || playerDisk2.isPlaying) 45L else 150L)
                }
            }
        }

        private fun attachHardwareEffects(
            deckNumber: Int,
            audioSessionId: Int,
        ) {
            if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
            try {
                val eq = Equalizer(0, audioSessionId).apply { enabled = true }
                val env = EnvironmentalReverb(0, audioSessionId).apply { enabled = true }
                val pRev = PresetReverb(0, audioSessionId).apply { enabled = true }
                if (deckNumber == 1) {
                    equalizerDisk1?.release()
                    equalizerDisk1 = eq
                    applyEqDisk1()
                    envReverbDisk1?.release()
                    envReverbDisk1 = env
                    presetReverbDisk1?.release()
                    presetReverbDisk1 = pRev
                } else {
                    equalizerDisk2?.release()
                    equalizerDisk2 = eq
                    applyEqDisk2()
                    envReverbDisk2?.release()
                    envReverbDisk2 = env
                    presetReverbDisk2?.release()
                    presetReverbDisk2 = pRev
                }
                applyEffectPreset(selectedEffectPreset.value)

                try {
                    if (deckNumber == 1) visualizerDisk1?.release() else visualizerDisk2?.release()
                    val vis = Visualizer(audioSessionId)
                    val captureRange = Visualizer.getCaptureSizeRange()
                    vis.captureSize = captureRange[1]
                    vis.setDataCaptureListener(
                        object : Visualizer.OnDataCaptureListener {
                            override fun onWaveFormDataCapture(
                                v: Visualizer?,
                                waveform: ByteArray?,
                                samplingRate: Int,
                            ) = Unit

                            override fun onFftDataCapture(
                                v: Visualizer?,
                                fft: ByteArray?,
                                samplingRate: Int,
                            ) {
                                val isPlaying = if (deckNumber == 1) playerDisk1.isPlaying else playerDisk2.isPlaying
                                if (fft != null && isPlaying && fft.size >= 10) {
                                    var subBassSum = 0.0
                                    val bassBinCount = 4
                                    for (i in 1..bassBinCount) {
                                        val r = fft[2 * i].toInt()
                                        val im = fft[2 * i + 1].toInt()
                                        subBassSum += sqrt((r * r + im * im).toDouble())
                                    }
                                    val pureBassPeak = (subBassSum / (bassBinCount * 14.0)).toFloat().coerceIn(0.0f, 1.5f)
                                    if (deckNumber == 1) {
                                        lastPeakDisk1 =
                                            if (pureBassPeak > lastPeakDisk1) {
                                                pureBassPeak
                                            } else {
                                                lastPeakDisk1 * 0.65f + pureBassPeak * 0.35f
                                            }
                                        audioPeakDisk1.floatValue = lastPeakDisk1
                                    } else {
                                        lastPeakDisk2 =
                                            if (pureBassPeak > lastPeakDisk2) {
                                                pureBassPeak
                                            } else {
                                                lastPeakDisk2 * 0.65f + pureBassPeak * 0.35f
                                            }
                                        audioPeakDisk2.floatValue = lastPeakDisk2
                                    }
                                }
                            }
                        },
                        Visualizer.getMaxCaptureRate() / 2,
                        false,
                        true,
                    )
                    vis.enabled = true
                    if (deckNumber == 1) visualizerDisk1 = vis else visualizerDisk2 = vis
                } catch (e: Exception) {
                    Log.w(TAG, "Visualizer fallback Deck $deckNumber: ${e.message}")
                    if (deckNumber == 1) visualizerDisk1 = null else visualizerDisk2 = null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error attaching hardware FX Deck $deckNumber", e)
            }
        }

        private fun setupPlayerListeners() {
            playerDisk1.addListener(
                object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        isPlayingDisk1.value = isPlaying
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED && autoPlayDisk1.value) {
                            playNextDisk1Track()
                        }
                    }

                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        attachHardwareEffects(1, audioSessionId)
                    }
                },
            )

            playerDisk2.addListener(
                object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        isPlayingDisk2.value = isPlaying
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED && autoPlayDisk2.value) {
                            playNextDisk2Track()
                        }
                    }

                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        attachHardwareEffects(2, audioSessionId)
                    }
                },
            )
        }

        fun applyTrendingPreset(presetName: String) {
            selectedTrendingPreset.value = presetName
            pan8dJob?.cancel()
            is8dActive.value = false
            flangerJob?.cancel()
            isFlangerActive.value = false

            when (presetName) {
                "Flanger / Phaser" -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    isFlangerActive.value = true
                    startFlangerSweepEngine()
                    snackbarMessage.value = "Trending: Jet-Plane Flanger / Phaser Active ✈️🌀"
                }

                "Slowed + Reverb" -> {
                    setPitchDisk1(0.85f)
                    setPitchDisk2(0.85f)
                    setEqDisk1(0.80f, 0.50f, 0.35f)
                    setEqDisk2(0.80f, 0.50f, 0.35f)
                    applyEffectPreset("Concert Hall")
                    snackbarMessage.value = "Trending: Slowed + Reverb Activated"
                }

                "Nightcore" -> {
                    setPitchDisk1(1.16f)
                    setPitchDisk2(1.16f)
                    setEqDisk1(0.45f, 0.55f, 0.85f)
                    setEqDisk2(0.45f, 0.55f, 0.85f)
                    applyEffectPreset("Normal")
                    snackbarMessage.value = "Trending: Nightcore Activated"
                }

                "Lo-Fi" -> {
                    setPitchDisk1(0.92f)
                    setPitchDisk2(0.92f)
                    setEqDisk1(0.80f, 0.65f, 0.20f)
                    setEqDisk2(0.80f, 0.65f, 0.20f)
                    applyEffectPreset("Studio")
                    snackbarMessage.value = "Trending: Lo-Fi Chill Hop Activated"
                }

                "8D Audio" -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    setEqDisk1(0.60f, 0.50f, 0.70f)
                    setEqDisk2(0.60f, 0.50f, 0.70f)
                    applyEffectPreset("Stadium")
                    is8dActive.value = true
                    start8dPanEngine()
                    snackbarMessage.value = "Trending: 8D Audio Spatial Panning Active 🎧"
                }

                "Echo Effect" -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    setEqDisk1(0.65f, 0.75f, 0.95f)
                    setEqDisk2(0.65f, 0.75f, 0.95f)
                    listOf(envReverbDisk1, envReverbDisk2).forEach { env ->
                        try {
                            env?.let {
                                it.enabled = true
                                it.roomLevel = 0
                                it.decayTime = 6500
                                it.reverbLevel = 1800
                                it.reverbDelay = 120
                            }
                        } catch (_: Exception) {
                        }
                    }
                    listOf(presetReverbDisk1, presetReverbDisk2).forEach { pRev ->
                        try {
                            pRev?.let {
                                it.preset = PresetReverb.PRESET_LARGEROOM
                                it.enabled = true
                            }
                        } catch (_: Exception) {
                        }
                    }
                    snackbarMessage.value = "Trending: Intense DJ Echo Delay Activated 🔊🔁💥"
                }

                "Delay" -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    setEqDisk1(0.50f, 0.60f, 0.80f)
                    setEqDisk2(0.50f, 0.60f, 0.80f)
                    applyEffectPreset("Stadium")
                    snackbarMessage.value = "Trending: Stereo Delay Effect Activated ⏱️"
                }

                "Reverb" -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    setEqDisk1(0.75f, 0.50f, 0.70f)
                    setEqDisk2(0.75f, 0.50f, 0.70f)
                    applyEffectPreset("Concert Hall")
                    snackbarMessage.value = "Trending: Classic Reverb Activated 🏛️"
                }

                else -> {
                    setPitchDisk1(1.0f)
                    setPitchDisk2(1.0f)
                    resetEqDisk1()
                    resetEqDisk2()
                    applyEffectPreset("Normal")
                    snackbarMessage.value = "Trending: Normal Audio Reset"
                }
            }
        }

        private fun startFlangerSweepEngine() {
            flangerJob?.cancel()
            flangerJob =
                viewModelScope.launch {
                    val startTime = System.currentTimeMillis()
                    while (isFlangerActive.value) {
                        val elapsed = System.currentTimeMillis() - startTime
                        val phase = (elapsed % 3500L) / 3500.0 * 2.0 * PI
                        val lfo = ((1.0 + sin(phase)) / 2.0).toFloat()
                        val trebleSweep = 0.50f + lfo * 0.48f
                        val midSweep = 0.40f + (1.0f - lfo) * 0.35f
                        val delayMs = (15 + (lfo * 70)).toInt()
                        val revLvl = (-200 + (lfo * 1400)).toInt().toShort()

                        setEqDisk1(0.65f, midSweep, trebleSweep)
                        setEqDisk2(0.65f, midSweep, trebleSweep)

                        listOf(envReverbDisk1, envReverbDisk2).forEach { env ->
                            try {
                                env?.let {
                                    it.enabled = true
                                    it.roomLevel = 0
                                    it.decayTime = 1200
                                    it.reverbLevel = revLvl
                                    it.reverbDelay = delayMs
                                }
                            } catch (_: Exception) {
                            }
                        }
                        delay(40L)
                    }
                }
        }

        private fun start8dPanEngine() {
            pan8dJob?.cancel()
            pan8dJob =
                viewModelScope.launch {
                    val startTime = System.currentTimeMillis()
                    while (is8dActive.value) {
                        val elapsed = System.currentTimeMillis() - startTime
                        val phase = (elapsed % 6000L) / 6000.0 * 2.0 * PI
                        val panMod = 0.65f + (0.35f * sin(phase).toFloat())
                        val cf = crossfader.floatValue
                        val cfGain1 = cos(cf * PI / 2.0).toFloat()
                        val cfGain2 = sin(cf * PI / 2.0).toFloat()
                        val mVol = masterVolume.floatValue
                        playerDisk1.volume = (mVol * volume1.floatValue * cfGain1 * panMod).coerceIn(0f, 1f)
                        playerDisk2.volume = (mVol * volume2.floatValue * cfGain2 * panMod).coerceIn(0f, 1f)
                        delay(50L)
                    }
                }
        }

        fun applyEffectPreset(presetName: String) {
            selectedEffectPreset.value = presetName
            val isNone = presetName == "Normal"
            var roomLvl: Short = -1000
            var decayMs = 100
            var revLvl: Short = -2000
            var delayMs = 0

            when (presetName) {
                "Room" -> {
                    roomLvl = -400
                    decayMs = 800
                    revLvl = -200
                    delayMs = 10
                }

                "Stage" -> {
                    roomLvl = -200
                    decayMs = 1800
                    revLvl = 400
                    delayMs = 25
                }

                "Tile Room" -> {
                    roomLvl = -100
                    decayMs = 1200
                    revLvl = 500
                    delayMs = 15
                }

                "Studio" -> {
                    roomLvl = -800
                    decayMs = 500
                    revLvl = -600
                    delayMs = 10
                }

                "Concert Hall" -> {
                    roomLvl = 0
                    decayMs = 3800
                    revLvl = 800
                    delayMs = 40
                }

                "Cathedral" -> {
                    roomLvl = 0
                    decayMs = 7500
                    revLvl = 1200
                    delayMs = 60
                }

                "Stadium" -> {
                    roomLvl = 0
                    decayMs = 5000
                    revLvl = 1000
                    delayMs = 80
                }

                "Tunnel" -> {
                    roomLvl = -200
                    decayMs = 4500
                    revLvl = 900
                    delayMs = 50
                }
            }

            listOf(envReverbDisk1, envReverbDisk2).forEach { env ->
                try {
                    env?.let {
                        if (isNone) {
                            it.enabled = false
                        } else {
                            it.enabled = true
                            it.roomLevel = roomLvl
                            it.decayTime = decayMs
                            it.reverbLevel = revLvl
                            if (delayMs > 0) it.reverbDelay = delayMs
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "EnvReverb error: $presetName", e)
                }
            }

            val presetId: Short =
                when (presetName) {
                    "Room" -> PresetReverb.PRESET_SMALLROOM
                    "Stage" -> PresetReverb.PRESET_MEDIUMROOM
                    "Tile Room" -> PresetReverb.PRESET_PLATE
                    "Studio" -> PresetReverb.PRESET_SMALLROOM
                    "Concert Hall" -> PresetReverb.PRESET_LARGEHALL
                    "Cathedral" -> PresetReverb.PRESET_LARGEROOM
                    "Stadium" -> PresetReverb.PRESET_LARGEROOM
                    "Tunnel" -> PresetReverb.PRESET_MEDIUMHALL
                    else -> PresetReverb.PRESET_NONE
                }

            listOf(presetReverbDisk1, presetReverbDisk2).forEach { pRev ->
                try {
                    pRev?.let {
                        it.preset = presetId
                        it.enabled = !isNone
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "PresetReverb error: $presetName", e)
                }
            }
        }

        fun updateVolumeLevels() {
            val cf = crossfader.floatValue.coerceIn(0f, 1f)
            val cfGain1 = cos(cf * PI / 2.0).toFloat()
            val cfGain2 = sin(cf * PI / 2.0).toFloat()
            val mVol = masterVolume.floatValue.coerceIn(0f, 1f)
            val v1 = volume1.floatValue.coerceIn(0f, 1f)
            val v2 = volume2.floatValue.coerceIn(0f, 1f)
            playerDisk1.volume = (mVol * v1 * cfGain1).coerceIn(0.0f, 1.0f)
            playerDisk2.volume = (mVol * v2 * cfGain2).coerceIn(0.0f, 1.0f)
        }

        fun setPitchDisk1(pitch: Float) {
            val clamped = pitch.coerceIn(0.84f, 1.16f)
            pitchDisk1.floatValue = clamped
            playerDisk1.playbackParameters = PlaybackParameters(clamped)
        }

        fun setPitchDisk2(pitch: Float) {
            val clamped = pitch.coerceIn(0.84f, 1.16f)
            pitchDisk2.floatValue = clamped
            playerDisk2.playbackParameters = PlaybackParameters(clamped)
        }

        fun resetPitchDisk1() = setPitchDisk1(1.0f)

        fun resetPitchDisk2() = setPitchDisk2(1.0f)

        fun applyEqPreset(
            presetName: String,
            bass: Float,
            mid: Float,
            treble: Float,
        ) {
            selectedEqPreset.value = presetName
            setEqDisk1(bass, mid, treble, isPreset = true)
            setEqDisk2(bass, mid, treble, isPreset = true)
        }

        fun setEqDisk1(
            bass: Float,
            mid: Float,
            treble: Float,
            isPreset: Boolean = false,
        ) {
            if (!isPreset) selectedEqPreset.value = "Custom"
            bassDisk1.floatValue = bass.coerceIn(0.0f, 1.0f)
            midDisk1.floatValue = mid.coerceIn(0.0f, 1.0f)
            trebleDisk1.floatValue = treble.coerceIn(0.0f, 1.0f)
            applyEqDisk1()
        }

        fun setEqDisk2(
            bass: Float,
            mid: Float,
            treble: Float,
            isPreset: Boolean = false,
        ) {
            if (!isPreset) selectedEqPreset.value = "Custom"
            bassDisk2.floatValue = bass.coerceIn(0.0f, 1.0f)
            midDisk2.floatValue = mid.coerceIn(0.0f, 1.0f)
            trebleDisk2.floatValue = treble.coerceIn(0.0f, 1.0f)
            applyEqDisk2()
        }

        fun resetEqDisk1() = applyEqPreset("Flat", 0.5f, 0.5f, 0.5f)

        fun resetEqDisk2() = applyEqPreset("Flat", 0.5f, 0.5f, 0.5f)

        private fun applyEqDisk1() =
            applyDeckEq(
                equalizerDisk1,
                filterDisk1.floatValue,
                bassDisk1.floatValue,
                midDisk1.floatValue,
                trebleDisk1.floatValue,
                1,
            )

        private fun applyEqDisk2() =
            applyDeckEq(
                equalizerDisk2,
                filterDisk2.floatValue,
                bassDisk2.floatValue,
                midDisk2.floatValue,
                trebleDisk2.floatValue,
                2,
            )

        private fun applyDeckEq(
            eq: Equalizer?,
            filter: Float,
            bass: Float,
            mid: Float,
            treble: Float,
            deckNumber: Int,
        ) {
            eq ?: return
            try {
                if (!eq.enabled) eq.enabled = true
                val minMb = eq.bandLevelRange[0]
                val maxMb = eq.bandLevelRange[1]
                val numBands = eq.numberOfBands.toInt()

                val effectiveBass = if (filter > 0.5f) bass * ((1.0f - filter) / 0.5f) else bass
                val effectiveMid =
                    when {
                        filter < 0.5f -> mid * (filter / 0.5f)
                        filter > 0.5f -> mid * ((1.0f - filter) / 0.5f)
                        else -> mid
                    }
                val effectiveTreble = if (filter < 0.5f) treble * (filter / 0.5f) else treble

                val mbBass = calculateMbLevel(effectiveBass, minMb, maxMb)
                val mbMid = calculateMbLevel(effectiveMid, minMb, maxMb)
                val mbTreble = calculateMbLevel(effectiveTreble, minMb, maxMb)

                for (b in 0 until numBands) {
                    val band = b.toShort()
                    val freq = eq.getCenterFreq(band)
                    when {
                        freq <= 350000 -> eq.setBandLevel(band, mbBass)
                        freq in 350001..3500000 -> eq.setBandLevel(band, mbMid)
                        else -> eq.setBandLevel(band, mbTreble)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error applying EQ Deck $deckNumber", e)
            }
        }

        private fun calculateMbLevel(
            normValue: Float,
            minMb: Short,
            maxMb: Short,
        ): Short {
            val clamped = normValue.coerceIn(0.0f, 1.0f)
            val level =
                if (clamped <= 0.5f) {
                    val ratio = clamped / 0.5f
                    minMb.toInt() + ((0 - minMb.toInt()) * ratio).toInt()
                } else {
                    val ratio = (clamped - 0.5f) / 0.5f
                    (maxMb.toInt() * ratio).toInt()
                }
            return level.coerceIn(minMb.toInt(), maxMb.toInt()).toShort()
        }

        fun setHotCueA(diskNumber: Int) {
            val pos = if (diskNumber == 1) playerDisk1.currentPosition else playerDisk2.currentPosition
            if (diskNumber == 1) cueADisk1.value = pos else cueADisk2.value = pos
            snackbarMessage.value = "Deck $diskNumber Cue A Set at ${formatDjTimeMs(pos)}"
        }

        fun setHotCueB(diskNumber: Int) {
            val pos = if (diskNumber == 1) playerDisk1.currentPosition else playerDisk2.currentPosition
            if (diskNumber == 1) cueBDisk1.value = pos else cueBDisk2.value = pos
            snackbarMessage.value = "Deck $diskNumber Cue B Set at ${formatDjTimeMs(pos)}"
        }

        fun jumpToCueA(diskNumber: Int) {
            val cue = if (diskNumber == 1) cueADisk1.value else cueADisk2.value
            if (cue != null) {
                if (diskNumber == 1) seekToDisk1(cue) else seekToDisk2(cue)
                snackbarMessage.value = "Jumped to Deck $diskNumber Cue A"
            } else {
                snackbarMessage.value = "Cue A not set"
            }
        }

        fun jumpToCueB(diskNumber: Int) {
            val cue = if (diskNumber == 1) cueBDisk1.value else cueBDisk2.value
            if (cue != null) {
                if (diskNumber == 1) seekToDisk1(cue) else seekToDisk2(cue)
                snackbarMessage.value = "Jumped to Deck $diskNumber Cue B"
            } else {
                snackbarMessage.value = "Cue B not set"
            }
        }

        fun resetHotCueA(diskNumber: Int) {
            if (diskNumber == 1) cueADisk1.value = null else cueADisk2.value = null
            snackbarMessage.value = "Deck $diskNumber Cue A Reset"
        }

        fun resetHotCueB(diskNumber: Int) {
            if (diskNumber == 1) cueBDisk1.value = null else cueBDisk2.value = null
            snackbarMessage.value = "Deck $diskNumber Cue B Reset"
        }

        fun applyPitchSpinDown(deckNumber: Int) {
            viewModelScope.launch {
                val player = if (deckNumber == 1) playerDisk1 else playerDisk2
                if (!player.isPlaying) return@launch
                val startVol = player.volume
                val steps = 25
                val durationMs = 1500L
                val stepDelay = durationMs / steps
                for (i in 1..steps) {
                    val ratio = i.toFloat() / steps
                    val currentPitch = (1.0f - (ratio * 0.8f)).coerceAtLeast(0.15f)
                    val currentVol = startVol * (1.0f - ratio)
                    player.playbackParameters = PlaybackParameters(currentPitch)
                    player.volume = currentVol
                    delay(stepDelay)
                }
                player.pause()
                val restoredPitch = if (deckNumber == 1) pitchDisk1.floatValue else pitchDisk2.floatValue
                player.playbackParameters = PlaybackParameters(restoredPitch)
                updateVolumeLevels()
                snackbarMessage.value = "Deck $deckNumber Turntable Spin-Down Complete"
            }
        }

        fun applyPitchSpinUp(deckNumber: Int) {
            viewModelScope.launch {
                val player = if (deckNumber == 1) playerDisk1 else playerDisk2
                val targetVol = player.volume
                player.volume = 0f
                player.playbackParameters = PlaybackParameters(0.2f)
                player.play()
                val steps = 25
                val durationMs = 1200L
                val stepDelay = durationMs / steps
                val targetPitch = if (deckNumber == 1) pitchDisk1.floatValue else pitchDisk2.floatValue
                for (i in 1..steps) {
                    val ratio = i.toFloat() / steps
                    val currentPitch = 0.2f + (targetPitch - 0.2f) * ratio
                    val currentVol = targetVol * ratio
                    player.playbackParameters = PlaybackParameters(currentPitch)
                    player.volume = currentVol
                    delay(stepDelay)
                }
                player.playbackParameters = PlaybackParameters(targetPitch)
                updateVolumeLevels()
                snackbarMessage.value = "Deck $deckNumber Turntable Spin-Up Complete"
            }
        }

        fun toggleBeatLoopDisk1(beats: Int) {
            if (activeLoopDisk1.value == beats) {
                activeLoopDisk1.value = null
                snackbarMessage.value = "Deck 1 Loop Off"
            } else {
                activeLoopDisk1.value = beats
                loopStartMsDisk1.longValue = playerDisk1.currentPosition
                snackbarMessage.value = "Deck 1 $beats-Beat Loop Active"
            }
        }

        fun toggleBeatLoopDisk2(beats: Int) {
            if (activeLoopDisk2.value == beats) {
                activeLoopDisk2.value = null
                snackbarMessage.value = "Deck 2 Loop Off"
            } else {
                activeLoopDisk2.value = beats
                loopStartMsDisk2.longValue = playerDisk2.currentPosition
                snackbarMessage.value = "Deck 2 $beats-Beat Loop Active"
            }
        }

        fun triggerFx(fxType: DjFxType) {
            snackbarMessage.value = "FX Triggered: ${fxType.iconEmoji} ${fxType.displayName}"
            playSynthesizedFxSound(fxType)
        }

        private fun playSynthesizedFxSound(fxType: DjFxType) {
            viewModelScope.launch(Dispatchers.IO) {
                var audioTrack: AudioTrack? = null
                try {
                    val sampleRate = 44100
                    val samples = generatePcmWave(fxType, sampleRate)
                    val track =
                        AudioTrack
                            .Builder()
                            .setAudioAttributes(
                                AudioAttributes
                                    .Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            ).setAudioFormat(
                                AudioFormat
                                    .Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(sampleRate)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build(),
                            ).setBufferSizeInBytes(samples.size * 2)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build()
                    audioTrack = track
                    val vol = fxVolume.floatValue.coerceIn(0f, 1f)
                    track.setVolume(vol)
                    track.write(samples, 0, samples.size)
                    track.play()
                    activeAudioTracks.add(track)
                    delay((samples.size * 1000L / sampleRate) + 200L)
                    activeAudioTracks.remove(track)
                    track.stop()
                    track.release()
                } catch (e: Exception) {
                    audioTrack?.let {
                        activeAudioTracks.remove(it)
                        try {
                            it.stop()
                            it.release()
                        } catch (_: Exception) {
                        }
                    }
                    Log.e(TAG, "Error playing synthesized FX", e)
                }
            }
        }

        private fun generatePcmWave(
            fxType: DjFxType,
            sampleRate: Int,
        ): ShortArray {
            val rnd = Random()
            return when (fxType) {
                DjFxType.AIRHORN -> {
                    val durationSec = 0.95
                    val totalSamples = (sampleRate * durationSec).toInt()
                    ShortArray(totalSamples) { i ->
                        val t = i.toDouble() / sampleRate
                        val burstIndex = (t * 4.5).toInt()
                        if ((t * 4.5 - burstIndex) < 0.72) {
                            val sample1 = sin(2.0 * PI * 466.16 * t)
                            val sample2 = sin(2.0 * PI * 554.37 * t)
                            val sq1 = if (sample1 > 0) 0.65 else -0.65
                            val env = 1.0 - (t % 0.22) / 0.22
                            ((sq1 + sample2 * 0.35) * env * 28000).toInt().coerceIn(-32767, 32767).toShort()
                        } else {
                            0
                        }
                    }
                }

                DjFxType.SCRATCH -> {
                    val durationSec = 0.65
                    val totalSamples = (sampleRate * durationSec).toInt()
                    var phase = 0.0
                    ShortArray(totalSamples) { i ->
                        val t = i.toDouble() / durationSec
                        val freq = if (t < 0.45) 1500.0 * (1.0 - t * 1.5) else 250.0 + (t - 0.45) * 2400.0
                        phase += 2.0 * PI * freq / sampleRate
                        val tone = sin(phase)
                        val noise = (rnd.nextDouble() * 2.0 - 1.0) * 0.45
                        val env = sin(t * PI)
                        ((tone * 0.55 + noise) * env * 27000).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }

                DjFxType.SIREN -> {
                    val durationSec = 1.25
                    val totalSamples = (sampleRate * durationSec).toInt()
                    var phase = 0.0
                    ShortArray(totalSamples) { i ->
                        val t = i.toDouble() / sampleRate
                        val lfo = (sin(2.0 * PI * 2.8 * t) + 1.0) / 2.0
                        val freq = 580.0 + lfo * 800.0
                        phase += 2.0 * PI * freq / sampleRate
                        val sq = if (sin(phase) > 0) 0.7 else -0.7
                        (sq * 25000).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }

                DjFxType.DROP -> {
                    val durationSec = 1.3
                    val totalSamples = (sampleRate * durationSec).toInt()
                    var phase = 0.0
                    ShortArray(totalSamples) { i ->
                        val t = i.toDouble() / durationSec
                        val freq = 190.0 * exp(-3.8 * t) + 30.0
                        phase += 2.0 * PI * freq / sampleRate
                        val env = exp(-2.0 * t)
                        (sin(phase) * env * 31500).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }

                DjFxType.APPLAUSE -> {
                    val durationSec = 1.1
                    val totalSamples = (sampleRate * durationSec).toInt()
                    ShortArray(totalSamples) { i ->
                        val t = i.toDouble() / sampleRate
                        val clapEnv = if (sin(2.0 * PI * 20.0 * t) > 0.35) 1.0 else 0.18
                        val noise = rnd.nextDouble() * 2.0 - 1.0
                        val fade = 1.0 - t / durationSec
                        (noise * clapEnv * fade * 24000).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }
            }
        }

        fun setMasterVolume(vol: Float) {
            masterVolume.floatValue = vol.coerceIn(0f, 1f)
            if (isMasterMuted.value && vol > 0f) {
                isMasterMuted.value = false
            }
            updateVolumeLevels()
        }

        fun setFxVolume(vol: Float) {
            val clampedVol = vol.coerceIn(0f, 1f)
            fxVolume.floatValue = clampedVol
            synchronized(activeMediaPlayers) {
                activeMediaPlayers.forEach { mp ->
                    try {
                        mp.setVolume(clampedVol, clampedVol)
                    } catch (_: Exception) {
                    }
                }
            }
            synchronized(activeAudioTracks) {
                activeAudioTracks.forEach { track ->
                    try {
                        track.setVolume(clampedVol)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        fun setVolume1(vol: Float) {
            volume1.floatValue = vol.coerceIn(0f, 1f)
            updateVolumeLevels()
        }

        fun setVolume2(vol: Float) {
            volume2.floatValue = vol.coerceIn(0f, 1f)
            updateVolumeLevels()
        }

        fun setFilterDisk1(f: Float) {
            filterDisk1.floatValue = f.coerceIn(0f, 1f)
            applyEqDisk1()
        }

        fun setFilterDisk2(f: Float) {
            filterDisk2.floatValue = f.coerceIn(0f, 1f)
            applyEqDisk2()
        }

        fun getBpmDisk1(): Int {
            val baseBpm = estimateTrackBaseBpm(disk1Queue.getOrNull(currentDisk1Index.intValue)?.id, "disk1", 1)
            return (baseBpm * pitchDisk1.floatValue).toInt()
        }

        fun getBpmDisk2(): Int {
            val baseBpm = estimateTrackBaseBpm(disk2Queue.getOrNull(currentDisk2Index.intValue)?.id, "disk2", 2)
            return (baseBpm * pitchDisk2.floatValue).toInt()
        }

        fun syncDeck1ToDeck2() {
            val baseBpm1 = estimateTrackBaseBpm(disk1Queue.getOrNull(currentDisk1Index.intValue)?.id, "disk1", 1)
            val targetBpm = getBpmDisk2()
            setPitchDisk1((targetBpm.toFloat() / baseBpm1.toFloat()).coerceIn(0.84f, 1.16f))
            snackbarMessage.value = "Deck 1 Synced to Deck 2 ($targetBpm BPM) ⚡"
        }

        fun syncDeck2ToDeck1() {
            val baseBpm2 = estimateTrackBaseBpm(disk2Queue.getOrNull(currentDisk2Index.intValue)?.id, "disk2", 2)
            val targetBpm = getBpmDisk1()
            setPitchDisk2((targetBpm.toFloat() / baseBpm2.toFloat()).coerceIn(0.84f, 1.16f))
            snackbarMessage.value = "Deck 2 Synced to Deck 1 ($targetBpm BPM) ⚡"
        }

        fun beatJumpDisk1(beatsDelta: Int) {
            val bpm = estimateTrackBaseBpm(disk1Queue.getOrNull(currentDisk1Index.intValue)?.id, "disk1", 1)
            val beatMs = (60000.0 / bpm * beatsDelta).toLong()
            val newPos = (playerDisk1.currentPosition + beatMs).coerceIn(0L, playerDisk1.duration.coerceAtLeast(0L))
            playerDisk1.seekTo(newPos)
            currentPositionDisk1.longValue = newPos
            snackbarMessage.value = "Deck 1 Jumped ${if (beatsDelta > 0) "+$beatsDelta" else "$beatsDelta"} Beats ⏭"
        }

        fun beatJumpDisk2(beatsDelta: Int) {
            val bpm = estimateTrackBaseBpm(disk2Queue.getOrNull(currentDisk2Index.intValue)?.id, "disk2", 2)
            val beatMs = (60000.0 / bpm * beatsDelta).toLong()
            val newPos = (playerDisk2.currentPosition + beatMs).coerceIn(0L, playerDisk2.duration.coerceAtLeast(0L))
            playerDisk2.seekTo(newPos)
            currentPositionDisk2.longValue = newPos
            snackbarMessage.value = "Deck 2 Jumped ${if (beatsDelta > 0) "+$beatsDelta" else "$beatsDelta"} Beats ⏭"
        }

        fun clearQueue(deckNumber: Int) {
            viewModelScope.launch(Dispatchers.Main) {
                if (deckNumber == 1) {
                    disk1Queue.clear()
                    currentDisk1Index.intValue = 0
                    try {
                        playerDisk1.stop()
                        playerDisk1.clearMediaItems()
                    } catch (_: Exception) {
                    }
                    persistQueues()
                    snackbarMessage.value = "Deck 1 Queue Cleared"
                } else {
                    disk2Queue.clear()
                    currentDisk2Index.intValue = 0
                    try {
                        playerDisk2.stop()
                        playerDisk2.clearMediaItems()
                    } catch (_: Exception) {
                    }
                    persistQueues()
                    snackbarMessage.value = "Deck 2 Queue Cleared"
                }
            }
        }

        fun toggleAutomix() {
            isAutomixActive.value = !isAutomixActive.value
            snackbarMessage.value = if (isAutomixActive.value) "🤖 AI Automix Mode Enabled" else "AI Automix Mode Disabled"
        }

        fun triggerManualAutoCrossfade(durationMs: Long = 6000L) {
            if (isAutoCrossfading.value) return
            val targetCf = if (crossfader.floatValue < 0.5f) 1.0f else 0.0f
            startSmoothCrossfade(targetCf, durationMs)
        }

        private fun startSmoothCrossfade(
            targetCf: Float,
            durationMs: Long,
        ) {
            autoCrossfadeJob?.cancel()
            autoCrossfadeJob =
                viewModelScope.launch {
                    isAutoCrossfading.value = true
                    val startCf = crossfader.floatValue
                    val steps = (durationMs / 30L).toInt().coerceAtLeast(1)

                    if (targetCf > 0.5f) {
                        if (!isPlayingDisk2.value) {
                            if (disk2Queue.isEmpty() && disk1Queue.size > 1) {
                                disk1Queue.getOrNull(currentDisk1Index.intValue + 1)?.let { disk2Queue.add(it) }
                            }
                            if (disk2Queue.isNotEmpty()) {
                                if (playerDisk2.mediaItemCount == 0) {
                                    loadAndPlayDisk2(currentDisk2Index.intValue)
                                } else {
                                    playerDisk2.play()
                                }
                            }
                        }
                    } else {
                        if (!isPlayingDisk1.value) {
                            if (disk1Queue.isEmpty() && disk2Queue.size > 1) {
                                disk2Queue.getOrNull(currentDisk2Index.intValue + 1)?.let { disk1Queue.add(it) }
                            }
                            if (disk1Queue.isNotEmpty()) {
                                if (playerDisk1.mediaItemCount == 0) {
                                    loadAndPlayDisk1(currentDisk1Index.intValue)
                                } else {
                                    playerDisk1.play()
                                }
                            }
                        }
                    }

                    for (i in 1..steps) {
                        val progress = i.toFloat() / steps
                        val smoothProgress = (1.0 - cos(progress * PI)).toFloat() / 2.0f
                        setCrossfader(startCf + (targetCf - startCf) * smoothProgress)
                        delay(30L)
                    }

                    setCrossfader(targetCf)
                    isAutoCrossfading.value = false

                    if (targetCf >= 0.95f && isPlayingDisk1.value) {
                        playerDisk1.pause()
                    } else if (targetCf <= 0.05f && isPlayingDisk2.value) {
                        playerDisk2.pause()
                    }
                }
        }

        fun setCrossfader(cf: Float) {
            val clamped = cf.coerceIn(0f, 1f)
            crossfader.floatValue = clamped
            updateVolumeLevels()

            if (clamped <= 0.005f) {
                if (playerDisk2.isPlaying) {
                    wasDeck2AutoPausedByFader = true
                    playerDisk2.pause()
                }
            } else if (clamped > 0.005f && wasDeck2AutoPausedByFader) {
                wasDeck2AutoPausedByFader = false
                if (!playerDisk2.isPlaying && disk2Queue.isNotEmpty()) {
                    if (playerDisk2.playbackState == Player.STATE_ENDED) playerDisk2.seekTo(0)
                    if (playerDisk2.mediaItemCount == 0) {
                        loadAndPlayDisk2(currentDisk2Index.intValue)
                    } else {
                        playerDisk2.play()
                    }
                }
            }

            if (clamped >= 0.995f) {
                if (playerDisk1.isPlaying) {
                    wasDeck1AutoPausedByFader = true
                    playerDisk1.pause()
                }
            } else if (clamped < 0.995f && wasDeck1AutoPausedByFader) {
                wasDeck1AutoPausedByFader = false
                if (!playerDisk1.isPlaying && disk1Queue.isNotEmpty()) {
                    if (playerDisk1.playbackState == Player.STATE_ENDED) playerDisk1.seekTo(0)
                    if (playerDisk1.mediaItemCount == 0) {
                        loadAndPlayDisk1(currentDisk1Index.intValue)
                    } else {
                        playerDisk1.play()
                    }
                }
            }
        }

        fun seekToDisk1(positionMs: Long) {
            playerDisk1.seekTo(positionMs)
            currentPositionDisk1.longValue = positionMs
        }

        fun seekToDisk2(positionMs: Long) {
            playerDisk2.seekTo(positionMs)
            currentPositionDisk2.longValue = positionMs
        }

        fun addToDisk1(video: Video): Boolean {
            disk1Queue.add(video)
            persistQueues()
            triggerBackgroundCache(video)
            triggerPermanentDownload(video)
            if (disk1Queue.size == 1) {
                loadAndPlayDisk1(0)
            } else {
                snackbarMessage.value = "Added to Deck 1 Queue: ${video.title}"
            }
            return true
        }

        fun addToDisk2(video: Video): Boolean {
            disk2Queue.add(video)
            persistQueues()
            triggerBackgroundCache(video)
            triggerPermanentDownload(video)
            if (disk2Queue.size == 1) {
                loadAndPlayDisk2(0)
            } else {
                snackbarMessage.value = "Added to Deck 2 Queue: ${video.title}"
            }
            return true
        }

        fun toggleDisk1(video: Video) {
            val existingIndex = disk1Queue.indexOfFirst { it.id == video.id }
            if (existingIndex != -1) {
                removeFromDisk1(existingIndex)
                snackbarMessage.value = "Removed from Deck 1: ${video.title}"
            } else {
                addToDisk1(video)
            }
        }

        fun toggleDisk2(video: Video) {
            val existingIndex = disk2Queue.indexOfFirst { it.id == video.id }
            if (existingIndex != -1) {
                removeFromDisk2(existingIndex)
                snackbarMessage.value = "Removed from Deck 2: ${video.title}"
            } else {
                addToDisk2(video)
            }
        }

        fun moveTrackFromDeck1ToDeck2(index: Int) {
            if (index in disk1Queue.indices) {
                val video = disk1Queue[index]
                removeFromDisk1(index)
                addToDisk2(video)
                snackbarMessage.value = "Sent to Deck 2: ${video.title}"
            }
        }

        fun moveTrackFromDeck2ToDeck1(index: Int) {
            if (index in disk2Queue.indices) {
                val video = disk2Queue[index]
                removeFromDisk2(index)
                addToDisk1(video)
                snackbarMessage.value = "Sent to Deck 1: ${video.title}"
            }
        }

        fun isTrackDownloading(videoId: String): Boolean = downloadingVideoIds.contains(videoId)

        fun isTrackCached(videoId: String): Boolean = cachedVideoIds.contains(videoId)

        fun triggerPermanentDownload(video: Video) {
            if (video.id.startsWith("local_")) return
            val effectiveThumb =
                video.thumbnailUrl.ifBlank {
                    "https://i.ytimg.com/vi/${video.id}/hqdefault.jpg"
                }
            val musicVideo =
                video.copy(
                    isMusic = true,
                    thumbnailUrl = effectiveThumb,
                )
            downloadController.submit(musicVideo.toDownloadRequest(audioOnly = true))
            snackbarMessage.value = "Downloading audio to Music/Quark: ${video.title} 📥"
        }

        private suspend fun resolveDirectAudioUrl(videoId: String): String? {
            val extraction =
                InnerTubeVideoStreamExtractor.extract(
                    videoId = videoId,
                    audioOnly = true,
                    sabrPlayable = false,
                ) ?: return null
            val playableAudio = extraction.audioFormats.filter { !it.url.isNullOrBlank() }
            val preferred =
                playableAudio
                    .filter { it.mimeType.contains("mp4", ignoreCase = true) || it.mimeType.contains("m4a", ignoreCase = true) }
                    .maxByOrNull { it.averageBitrate ?: it.bitrate }
                    ?: playableAudio.maxByOrNull { it.averageBitrate ?: it.bitrate }
            return preferred?.url ?: extraction.videoFormats.firstOrNull { !it.url.isNullOrBlank() }?.url
        }

        fun triggerBackgroundCache(video: Video) {
            if (video.id.startsWith("local_") || cachingJobMap.containsKey(video.id) || cachedVideoIds.contains(video.id)) return
            val job =
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        withContext(Dispatchers.Main) {
                            if (!downloadingVideoIds.contains(video.id)) {
                                downloadingVideoIds.add(video.id)
                            }
                        }
                        val streamUrl = resolveDirectAudioUrl(video.id) ?: return@launch
                        val cacheDataSource =
                            CacheDataSource
                                .Factory()
                                .setCache(musicCache)
                                .setUpstreamDataSourceFactory(httpDataSourceFactory)
                                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
                                .createDataSource()
                        val dataSpec = DataSpec(Uri.parse(streamUrl))
                        CacheWriter(cacheDataSource, dataSpec, null) { _, _, _ -> }.cache()
                        withContext(Dispatchers.Main) {
                            if (!cachedVideoIds.contains(video.id)) {
                                cachedVideoIds.add(video.id)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Background cache skipped for ${video.id}: ${e.message}")
                    } finally {
                        cachingJobMap.remove(video.id)
                        withContext(Dispatchers.Main) {
                            downloadingVideoIds.remove(video.id)
                        }
                    }
                }
            cachingJobMap[video.id] = job
        }

        fun moveUpDisk1(index: Int) {
            if (index > 0 && index < disk1Queue.size) {
                val item = disk1Queue.removeAt(index)
                disk1Queue.add(index - 1, item)
                if (currentDisk1Index.intValue == index) {
                    currentDisk1Index.intValue = index - 1
                } else if (currentDisk1Index.intValue == index - 1) {
                    currentDisk1Index.intValue = index
                }
                persistQueues()
            }
        }

        fun moveDownDisk1(index: Int) {
            if (index >= 0 && index < disk1Queue.size - 1) {
                val item = disk1Queue.removeAt(index)
                disk1Queue.add(index + 1, item)
                if (currentDisk1Index.intValue == index) {
                    currentDisk1Index.intValue = index + 1
                } else if (currentDisk1Index.intValue == index + 1) {
                    currentDisk1Index.intValue = index
                }
                persistQueues()
            }
        }

        fun removeFromDisk1(index: Int) {
            if (index in disk1Queue.indices) {
                disk1Queue.removeAt(index)
                persistQueues()
                if (disk1Queue.isEmpty()) {
                    playerDisk1.stop()
                    playerDisk1.clearMediaItems()
                    currentDisk1Index.intValue = 0
                } else if (index < currentDisk1Index.intValue) {
                    currentDisk1Index.intValue--
                } else if (index == currentDisk1Index.intValue) {
                    loadAndPlayDisk1(currentDisk1Index.intValue.coerceAtMost(disk1Queue.size - 1))
                }
            }
        }

        fun moveUpDisk2(index: Int) {
            if (index > 0 && index < disk2Queue.size) {
                val item = disk2Queue.removeAt(index)
                disk2Queue.add(index - 1, item)
                if (currentDisk2Index.intValue == index) {
                    currentDisk2Index.intValue = index - 1
                } else if (currentDisk2Index.intValue == index - 1) {
                    currentDisk2Index.intValue = index
                }
                persistQueues()
            }
        }

        fun moveDownDisk2(index: Int) {
            if (index >= 0 && index < disk2Queue.size - 1) {
                val item = disk2Queue.removeAt(index)
                disk2Queue.add(index + 1, item)
                if (currentDisk2Index.intValue == index) {
                    currentDisk2Index.intValue = index + 1
                } else if (currentDisk2Index.intValue == index + 1) {
                    currentDisk2Index.intValue = index
                }
                persistQueues()
            }
        }

        fun removeFromDisk2(index: Int) {
            if (index in disk2Queue.indices) {
                disk2Queue.removeAt(index)
                persistQueues()
                if (disk2Queue.isEmpty()) {
                    playerDisk2.stop()
                    playerDisk2.clearMediaItems()
                    currentDisk2Index.intValue = 0
                } else if (index < currentDisk2Index.intValue) {
                    currentDisk2Index.intValue--
                } else if (index == currentDisk2Index.intValue) {
                    loadAndPlayDisk2(currentDisk2Index.intValue.coerceAtMost(disk2Queue.size - 1))
                }
            }
        }

        fun loadAndPlayDisk1(index: Int) = loadAndPlayDeck(1, index)

        fun loadAndPlayDisk2(index: Int) = loadAndPlayDeck(2, index)

        private fun loadAndPlayDeck(
            deckNumber: Int,
            index: Int,
        ) {
            val queue = if (deckNumber == 1) disk1Queue else disk2Queue
            if (index !in queue.indices) return
            val video = queue[index]
            val player = if (deckNumber == 1) playerDisk1 else playerDisk2
            val loadingState = if (deckNumber == 1) isLoadingDisk1 else isLoadingDisk2
            val indexState = if (deckNumber == 1) currentDisk1Index else currentDisk2Index

            indexState.intValue = index
            loadingState.value = true

            viewModelScope.launch {
                try {
                    val downloaded = withContext(Dispatchers.IO) { downloadDao.getDownloadWithItems(video.id) }
                    val audioPath =
                        downloaded
                            ?.items
                            ?.firstOrNull { it.fileType == DownloadFileType.AUDIO && it.status == DownloadItemStatus.COMPLETED }
                            ?.filePath
                            ?: downloaded?.primaryFilePath
                    val downloadedFile = audioPath?.let { File(it) }?.takeIf { it.exists() }
                    val localUriStr = localTrackUris[video.id]
                    val localFileForArt =
                        downloadedFile
                            ?: localUriStr
                                ?.takeIf { it.startsWith("file://") }
                                ?.let { Uri.parse(it).path?.let(::File) }
                                ?.takeIf { it.exists() }
                    val savedThumbFallback =
                        downloaded
                            ?.download
                            ?.thumbnailPath
                            ?.takeIf { File(it).exists() }
                            ?.let { Uri.fromFile(File(it)).toString() }
                            ?: video.thumbnailUrl.ifBlank {
                                if (!video.id.startsWith("local_")) "https://i.ytimg.com/vi/${video.id}/hqdefault.jpg" else ""
                            }
                    val resolvedArtworkUri =
                        if (localFileForArt != null) {
                            withContext(Dispatchers.IO) {
                                DjLocalArtworkResolver.getArtworkUriForFile(
                                    context = context,
                                    file = localFileForArt,
                                    videoId = video.id.takeUnless { it.startsWith("local_") },
                                    fallbackRemoteUrl = savedThumbFallback,
                                )
                            }
                        } else {
                            savedThumbFallback
                        }

                    if (resolvedArtworkUri.isNotBlank() && video.thumbnailUrl != resolvedArtworkUri) {
                        withContext(Dispatchers.Main) {
                            if (index in queue.indices && queue[index].id == video.id) {
                                queue[index] = queue[index].copy(thumbnailUrl = resolvedArtworkUri)
                            }
                        }
                    }

                    val playUri =
                        when {
                            downloadedFile != null -> Uri.fromFile(downloadedFile)
                            localUriStr != null -> Uri.parse(localUriStr)
                            video.id.startsWith("local_") -> {
                                val rawId = video.id.removePrefix("local_").toLongOrNull() ?: return@launch
                                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, rawId)
                            }
                            else -> {
                                val streamUrl = resolveDirectAudioUrl(video.id)
                                if (streamUrl == null) {
                                    snackbarMessage.value = "Stream unavailable for ${video.title}"
                                    return@launch
                                }
                                Uri.parse(streamUrl)
                            }
                        }

                    val mediaItem =
                        MediaItem
                            .Builder()
                            .setUri(playUri)
                            .setMediaId(video.id)
                            .setMediaMetadata(
                                MediaMetadata
                                    .Builder()
                                    .setTitle(video.title)
                                    .setArtist(video.channelName)
                                    .setArtworkUri(resolvedArtworkUri.takeIf { it.isNotBlank() }?.let(Uri::parse))
                                    .build(),
                            ).build()

                    withContext(Dispatchers.Main) {
                        player.setMediaItem(mediaItem)
                        player.prepare()
                        player.play()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading Deck $deckNumber stream", e)
                    snackbarMessage.value = "Failed to load track on Deck $deckNumber"
                } finally {
                    loadingState.value = false
                }
            }
        }

        fun loadAndPlayTrackToDeck(video: Video) {
            val targetDeck = if (!isPlayingDisk1.value) 1 else if (!isPlayingDisk2.value) 2 else 1
            if (targetDeck == 1) {
                var index = disk1Queue.indexOfFirst { it.id == video.id }
                if (index == -1) {
                    disk1Queue.add(video)
                    index = disk1Queue.size - 1
                }
                currentDisk1Index.intValue = index
                persistQueues()
                triggerBackgroundCache(video)
                loadAndPlayDisk1(index)
                snackbarMessage.value = "Playing on Deck 1"
            } else {
                var index = disk2Queue.indexOfFirst { it.id == video.id }
                if (index == -1) {
                    disk2Queue.add(video)
                    index = disk2Queue.size - 1
                }
                currentDisk2Index.intValue = index
                persistQueues()
                triggerBackgroundCache(video)
                loadAndPlayDisk2(index)
                snackbarMessage.value = "Playing on Deck 2"
            }
        }

        fun togglePlayDisk1() {
            wasDeck1AutoPausedByFader = false
            if (playerDisk1.isPlaying) {
                playerDisk1.pause()
            } else {
                if (playerDisk1.playbackState == Player.STATE_ENDED) playerDisk1.seekTo(0)
                if (disk1Queue.isNotEmpty() && playerDisk1.mediaItemCount == 0) {
                    loadAndPlayDisk1(currentDisk1Index.intValue)
                } else {
                    playerDisk1.play()
                }
            }
        }

        fun togglePlayDisk2() {
            wasDeck2AutoPausedByFader = false
            if (playerDisk2.isPlaying) {
                playerDisk2.pause()
            } else {
                if (playerDisk2.playbackState == Player.STATE_ENDED) playerDisk2.seekTo(0)
                if (disk2Queue.isNotEmpty() && playerDisk2.mediaItemCount == 0) {
                    loadAndPlayDisk2(currentDisk2Index.intValue)
                } else {
                    playerDisk2.play()
                }
            }
        }

        fun playNextDisk1Track() {
            if (disk1Queue.isNotEmpty()) {
                loadAndPlayDisk1((currentDisk1Index.intValue + 1) % disk1Queue.size)
            }
        }

        fun playNextDisk2Track() {
            if (disk2Queue.isNotEmpty()) {
                loadAndPlayDisk2((currentDisk2Index.intValue + 1) % disk2Queue.size)
            }
        }

        fun onSearchQueryChanged(query: String) {
            searchQuery.value = query
            searchJob?.cancel()
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                nextContinuationToken = null
                currentSearchQuery = ""
                loadDefaultMainTracks()
                return
            }
            if (trimmed.length >= 2) {
                searchJob =
                    viewModelScope.launch {
                        delay(350)
                        isLoadingSearch.value = true
                        nextContinuationToken = null
                        currentSearchQuery = trimmed
                        try {
                            val result = youtubeRepository.searchVideoPage(trimmed)
                            result.onSuccess { (videos, continuation) ->
                                searchResults.clear()
                                searchResults.addAll(videos)
                                nextContinuationToken = continuation
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Search error", e)
                        } finally {
                            isLoadingSearch.value = false
                        }
                    }
            }
        }

        fun loadMoreSearch() {
            val token = nextContinuationToken ?: return
            if (isLoadingSearch.value || isLoadingMoreSearch.value) return
            val query = currentSearchQuery
            if (query.isEmpty()) return

            viewModelScope.launch {
                isLoadingMoreSearch.value = true
                try {
                    val result = youtubeRepository.searchVideoPage(query = query, continuation = token)
                    result.onSuccess { (videos, nextToken) ->
                        searchResults.addAll(videos)
                        nextContinuationToken = nextToken
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Load more search error", e)
                } finally {
                    isLoadingMoreSearch.value = false
                }
            }
        }

        private fun loadDefaultMainTracks() {
            viewModelScope.launch {
                isLoadingSearch.value = true
                try {
                    val trendingTracks = YouTubeMusicService.fetchTrendingMusic(limit = 30)
                    val videos =
                        if (trendingTracks.isNotEmpty()) {
                            trendingTracks.map { it.toVideo() }
                        } else {
                            youtubeRepository.searchVideos("trending songs official audio").first
                        }
                    searchResults.clear()
                    searchResults.addAll(videos)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading default DJ tracks", e)
                } finally {
                    isLoadingSearch.value = false
                }
            }
        }

        fun clearSnackbar() {
            snackbarMessage.value = null
        }

        fun addCustomFx(
            context: Context,
            uri: Uri,
        ) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    } catch (_: Exception) {
                    }
                    var fileName = "Custom FX"
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIdx != -1) {
                                fileName = cursor.getString(nameIdx) ?: fileName
                            }
                        }
                    }
                    val cleanName = fileName.replace(FX_EXTENSION_REGEX, "")
                    val newFx =
                        CustomDjFx(
                            id = "fx_${System.currentTimeMillis()}",
                            name = cleanName,
                            uriString = uri.toString(),
                        )
                    withContext(Dispatchers.Main) {
                        customFxList.add(newFx)
                        snackbarMessage.value = "Custom FX Added: $cleanName 🎵"
                    }
                    saveCustomFxList()
                } catch (e: Exception) {
                    Log.e(TAG, "Error adding custom FX", e)
                }
            }
        }

        fun deleteCustomFx(id: String) {
            val fx = customFxList.find { it.id == id }
            if (fx != null) {
                customFxList.remove(fx)
                snackbarMessage.value = "Removed FX: ${fx.name}"
                saveCustomFxList()
            }
        }

        fun playCustomFx(
            context: Context,
            customFx: CustomDjFx,
        ) {
            viewModelScope.launch(Dispatchers.Main) {
                var mediaPlayer: MediaPlayer? = null
                try {
                    val mpInstance =
                        MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes
                                    .Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            )
                            if (customFx.uriString.startsWith("asset://")) {
                                val assetPath = customFx.uriString.removePrefix("asset://")
                                val afd = context.assets.openFd(assetPath)
                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                            } else {
                                setDataSource(context, Uri.parse(customFx.uriString))
                            }
                            prepare()
                            val vol = fxVolume.floatValue.coerceIn(0f, 1f)
                            setVolume(vol, vol)
                            start()
                        }
                    mediaPlayer = mpInstance
                    activeMediaPlayers.add(mpInstance)
                    mpInstance.setOnCompletionListener { mp ->
                        activeMediaPlayers.remove(mp)
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                    snackbarMessage.value = "Playing FX: ${customFx.name} 🔊"
                } catch (e: Exception) {
                    mediaPlayer?.let { mp ->
                        activeMediaPlayers.remove(mp)
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                    Log.e(TAG, "Error playing custom FX: ${customFx.name}", e)
                    snackbarMessage.value = "Error playing custom FX file"
                }
            }
        }

        private fun saveCustomFxList() {
            val snapshot = customFxList.toList()
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val encoded = json.encodeToString(ListSerializer(CustomDjFx.serializer()), snapshot)
                    djStudioStore.saveCustomFxJson(encoded)
                } catch (e: Exception) {
                    Log.e(TAG, "Error saving custom FX list", e)
                }
            }
        }

        private fun restoreCustomFxList() {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val savedJson = djStudioStore.getCustomFxJson()
                    val loadedList = mutableListOf<CustomDjFx>()
                    if (!savedJson.isNullOrEmpty()) {
                        loadedList.addAll(json.decodeFromString(ListSerializer(CustomDjFx.serializer()), savedJson))
                    }
                    PRESET_ASSET_FX_LIST.forEach { preset ->
                        if (loadedList.none { it.id == preset.id }) {
                            loadedList.add(preset)
                        }
                    }
                    val updatedJson = json.encodeToString(ListSerializer(CustomDjFx.serializer()), loadedList)
                    djStudioStore.saveCustomFxJson(updatedJson)
                    withContext(Dispatchers.Main) {
                        customFxList.clear()
                        customFxList.addAll(loadedList)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error restoring custom FX list", e)
                    withContext(Dispatchers.Main) {
                        customFxList.clear()
                        customFxList.addAll(PRESET_ASSET_FX_LIST)
                    }
                }
            }
        }

        override fun onCleared() {
            pan8dJob?.cancel()
            flangerJob?.cancel()
            autoCrossfadeJob?.cancel()
            searchJob?.cancel()
            cachingJobMap.values.forEach { it.cancel() }
            cachingJobMap.clear()
            try {
                visualizerDisk1?.release()
            } catch (_: Exception) {
            }
            try {
                visualizerDisk2?.release()
            } catch (_: Exception) {
            }
            synchronized(activeAudioTracks) {
                activeAudioTracks.forEach {
                    try {
                        it.stop()
                        it.release()
                    } catch (_: Exception) {
                    }
                }
                activeAudioTracks.clear()
            }
            synchronized(activeMediaPlayers) {
                activeMediaPlayers.forEach {
                    try {
                        it.stop()
                        it.release()
                    } catch (_: Exception) {
                    }
                }
                activeMediaPlayers.clear()
            }
            try {
                equalizerDisk1?.release()
            } catch (_: Exception) {
            }
            try {
                equalizerDisk2?.release()
            } catch (_: Exception) {
            }
            try {
                envReverbDisk1?.release()
            } catch (_: Exception) {
            }
            try {
                envReverbDisk2?.release()
            } catch (_: Exception) {
            }
            try {
                presetReverbDisk1?.release()
            } catch (_: Exception) {
            }
            try {
                presetReverbDisk2?.release()
            } catch (_: Exception) {
            }
            playerDisk1.release()
            playerDisk2.release()
        }

        private companion object {
            const val TAG = "DjStudioViewModel"
            val SUPPORTED_AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "aac", "flac", "ogg")
            val FX_EXTENSION_REGEX = Regex("\\.(mp3|wav|m4a|aac|ogg)$", RegexOption.IGNORE_CASE)
        }
    }
