package com.manojpundir.quark

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.compose.material3.ExperimentalMaterial3Api
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dagger.hilt.android.HiltAndroidApp
import com.manojpundir.quark.applock.AppLock
import com.manojpundir.quark.data.account.AccountAudio
import com.manojpundir.quark.data.account.AccountSync
import com.manojpundir.quark.data.contentfilter.MembersOnlyFilter
import com.manojpundir.quark.data.contentfilter.aislist.AiListRepository
import com.manojpundir.quark.data.local.PlayerPreferences
import com.manojpundir.quark.data.local.SubscriptionRepository
import com.manojpundir.quark.data.music.MusicCache
import com.manojpundir.quark.data.profile.ActiveProfile
import com.manojpundir.quark.data.profile.PendingSlice
import com.manojpundir.quark.data.profile.PendingWatchLater
import com.manojpundir.quark.data.profile.PostSwitchWork
import com.manojpundir.quark.data.profile.ProfileFiles
import com.manojpundir.quark.data.profile.ProfileSlices
import com.manojpundir.quark.data.profile.ProfileWebView
import com.manojpundir.quark.data.profile.ProfileWorkReconciler
import com.manojpundir.quark.data.recommendation.QuarkNeuroEngine
import com.manojpundir.quark.data.repository.YouTubePlaylistRepository
import com.manojpundir.quark.data.repository.YouTubeRepository
import com.manojpundir.quark.data.video.downloader.collection.PlaylistDownloadFollower
import com.manojpundir.quark.discord.DiscordPresenceRuntime
import com.manojpundir.quark.innertube.ChannelBrowseCache
import com.manojpundir.quark.innertube.InnerTubeBodyGate
import com.manojpundir.quark.innertube.RequestSigner
import com.manojpundir.quark.innertube.YouTube
import com.manojpundir.quark.network.AppProxyManager
import com.manojpundir.quark.network.VpnStateMonitor
import com.manojpundir.quark.notification.AutoBackupWorker
import com.manojpundir.quark.notification.BackgroundCheckScheduler
import com.manojpundir.quark.notification.BreakReminderTimer
import com.manojpundir.quark.notification.DailyLimitGuard
import com.manojpundir.quark.notification.NotificationHelper
import com.manojpundir.quark.platform.memory.DeviceTier
import com.manojpundir.quark.platform.memory.HeapSampler
import com.manojpundir.quark.player.CloseApp
import com.manojpundir.quark.player.GlobalPlayerState
import com.manojpundir.quark.player.SleepTimerManager
import com.manojpundir.quark.player.stream.AccountStreams
import com.manojpundir.quark.player.stream.StreamClientChoice
import com.manojpundir.quark.sync2.service.LinkedCatchUp
import com.manojpundir.quark.sync2.service.LinkedForeground
import com.manojpundir.quark.sync2.service.LinkedProfiles
import com.manojpundir.quark.sync2.service.LinkedSync
import com.manojpundir.quark.sync2.service.syncAtStart
import com.manojpundir.quark.ui.screens.home.HomeFeedLanguageReset
import com.manojpundir.quark.utils.ActivityCreationBreadcrumbs
import com.manojpundir.quark.utils.AppLanguageManager
import com.manojpundir.quark.utils.QuarkCrashHandler
import com.manojpundir.quark.utils.NetworkState
import com.manojpundir.quark.utils.PerformanceDispatcher
import com.manojpundir.quark.utils.cipher.PipePipeNsigDecoder
import com.manojpundir.quark.utils.contentYouTubeLocale
import com.manojpundir.quark.utils.potoken.VisitorIdentityStore
import com.manojpundir.quark.utils.potoken.WebPoTokenSession
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.util.Locale
import java.util.Optional
import javax.inject.Inject

@HiltAndroidApp
class QuarkApplication :
    Application(),
    SingletonImageLoader.Factory {
    @Inject
    lateinit var imageLoader: ImageLoader

    @Inject
    lateinit var requestSigner: Optional<RequestSigner>

    @Inject
    lateinit var accountSync: Optional<AccountSync>

    @Inject
    lateinit var accountAudio: Optional<AccountAudio>

    @Inject
    lateinit var okHttpClient: OkHttpClient

    @Inject
    lateinit var playlistRepository: YouTubePlaylistRepository

    @Inject
    lateinit var vpnStateMonitor: VpnStateMonitor

    @Inject
    lateinit var visitorIdentityStore: VisitorIdentityStore

    @Inject
    internal lateinit var homeFeedLanguageReset: HomeFeedLanguageReset

    @Inject
    lateinit var profileWorkReconciler: ProfileWorkReconciler

    @Inject
    lateinit var postSwitchWork: PostSwitchWork

    @Inject
    lateinit var profileSlices: dagger.Lazy<ProfileSlices>

    @Inject
    lateinit var pendingWatchLater: PendingWatchLater

    @Inject
    lateinit var closeApp: dagger.Lazy<CloseApp>

    @Inject
    lateinit var linkedForeground: LinkedForeground

    @Inject
    lateinit var breakReminderTimer: BreakReminderTimer

    @Inject
    lateinit var dailyLimitGuard: DailyLimitGuard

    @Inject
    lateinit var appLock: AppLock

    @Inject
    lateinit var linkedProfiles: dagger.Lazy<LinkedProfiles>

    @Inject
    lateinit var linkedSync: dagger.Lazy<LinkedSync>

    @Inject
    lateinit var aiList: AiListRepository

    @Inject
    lateinit var membersOnlyFilter: MembersOnlyFilter

    @Inject
    lateinit var playlistDownloadFollower: PlaylistDownloadFollower

    @Inject
    lateinit var heapSampler: HeapSampler

    @Inject
    lateinit var deviceTier: DeviceTier

    @Inject
    lateinit var youTubeRepository: dagger.Lazy<YouTubeRepository>

    @Inject
    lateinit var subscriptionRepository: dagger.Lazy<SubscriptionRepository>

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    companion object {
        private const val TAG = "QuarkApplication"
        lateinit var appContext: Context
            private set
    }

    override fun attachBaseContext(base: Context) {
        ActiveProfile.attach(base)
        super.attachBaseContext(AppLanguageManager.wrapContext(base, AppLanguageManager.resolveLanguageTag(base)))
    }

    @OptIn(ExperimentalCoroutinesApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate() {
        ProfileWebView.applySuffix(this)
        super.onCreate()
        // A sheet re-anchored mid-animation (a menu that became shorter than half the window) throws
        // AnchoredDraggableUninitializedException with this on; off, M3 places it a frame later (#2065).
        ComposeMaterial3Flags.isAnchoredDraggableComponentsStrictOffsetCheckEnabled = false
        appContext = applicationContext
        linkedForeground.install()
        breakReminderTimer.install()
        dailyLimitGuard.install()
        appLock.install()
        playlistDownloadFollower.install()
        accountSync.ifPresent(AccountSync::install)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Left by the InnerTube HTTP cache of older builds; nothing writes to it any more.
            cacheDir.resolve("innertube_http_cache").deleteRecursively()
        }

        DiscordPresenceRuntime.initialize(this, okHttpClient)

        val playerPreferences = PlayerPreferences(this)

        // Install crash handler for real-time monitoring
        QuarkCrashHandler.install(this)
        registerActivityLifecycleCallbacks(ActivityCreationBreadcrumbs())
        heapSampler.install()
        YouTube.limitResponsesInFlight(InnerTubeBodyGate.permitsFor(deviceTier.isSmallHeap))
        YouTube.requestSigner = requestSigner.orElse(null)
        AccountStreams.source = accountAudio.orElse(null)
        if (deviceTier.isSmallHeap) YouTube.limitChannelBrowseChars(ChannelBrowseCache.SMALL_HEAP_MAX_CHARS)

        try {
            com.manojpundir.quark.utils.cipher.CipherDeobfuscator
                .initialize(this)
            Log.d(TAG, "CipherDeobfuscator initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize CipherDeobfuscator", e)
        }

        PipePipeNsigDecoder.initialize(this)

        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
        Log.d(TAG, "Notification channels created")

        /*
        try {
            // Initialize YoutubeDL
            com.yausername.youtubedl_android.YoutubeDL.getInstance().init(this)
            Log.d(TAG, "YoutubeDL initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize YoutubeDL", e)
        }
         */

        PendingSlice.start(ProfileFiles.noBackupRoot(this), CoroutineScope(SupervisorJob() + Dispatchers.IO)) { file ->
            profileSlices.get().applyPending(file)
        }
        LinkedCatchUp.start(CoroutineScope(SupervisorJob() + Dispatchers.IO)) {
            PendingSlice.await()
            pendingWatchLater.apply()
            if (syncAtStart(linkedProfiles.get().catchingUp(), linkedSync.get().lastRunUnfinished())) linkedSync.get().syncNow()
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            QuarkNeuroEngine.getInstance(this@QuarkApplication).apply {
                aiListMatcher = aiList::currentMatcher
                hidesMembersOnly = membersOnlyFilter::current
            }
            launch { profileWorkReconciler.reconcile() }
            launch { AutoBackupWorker.keepScheduled(this@QuarkApplication) }
            launch { postSwitchWork.runIfSwitched() }
            BackgroundCheckScheduler.follow(this@QuarkApplication, playerPreferences, subscriptionRepository.get().getAllSubscriptions())
        }
        SleepTimerManager.attachExitCallback {
            val logFailure = CoroutineExceptionHandler { _, e -> Log.e(TAG, "Close app did not finish", e) }
            CoroutineScope(SupervisorJob() + Dispatchers.Main + logFailure).launch { closeApp.get().run() }
        }

        val warmups = StartupWarmups(this) { repairSubscriptionAvatars(playerPreferences) }
        warmups.startWithFirstActivity()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.proxyConfig
                .distinctUntilChanged()
                .flatMapLatest { config ->
                    if (config.watchesVpn()) {
                        vpnStateMonitor.vpnActive().map { vpnActive -> config to vpnActive }
                    } else {
                        flowOf(config to false)
                    }
                }.collectLatest { (proxyConfig, vpnActive) ->
                    applyProxyConfig(proxyConfig, vpnActive)
                    warmups.onProxyApplied()
                }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.meteredWifiAsMobile.distinctUntilChanged().collect(NetworkState::setMeteredWifiIsMobile)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.streamClient.distinctUntilChanged().collect(StreamClientChoice::set)
        }

        YouTube.onVisitorDataChanged = visitorIdentityStore::save
        WebPoTokenSession.bindIdentityStore(visitorIdentityStore)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                visitorIdentityStore.restore()?.let { restored ->
                    YouTube.visitorData = restored
                    Log.d(TAG, "visitorData restored")
                }
            } catch (e: Exception) {
                Log.w(TAG, "visitorData restore error: ${e.message}")
            }
            warmups.onIdentityRestored()
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AppLanguageManager.appliedLanguage.filterNotNull().collect { tag ->
                if (playerPreferences.appLanguage.first() != tag) playerPreferences.setAppLanguage(tag)
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(
                AppLanguageManager.appliedLanguage.filterNotNull(),
                playerPreferences.contentLanguage,
                playerPreferences.trendingRegion,
            ) { appLanguage, contentLanguage, region ->
                contentYouTubeLocale(appLanguage, contentLanguage, region, AppLanguageManager.deviceLocale(this@QuarkApplication))
            }.distinctUntilChanged().collectLatest { newLocale ->
                YouTube.locale = newLocale
                Log.d(TAG, "Dynamic YouTube Locale updated: gl=${newLocale.gl}, hl=${newLocale.hl}")
                homeFeedLanguageReset.onContentLanguage(newLocale.hl)
            }
        }
    }

    /** One channel page per subscription whose stored avatar cannot be shown. */
    private suspend fun repairSubscriptionAvatars(playerPreferences: PlayerPreferences) {
        try {
            val youtubeRepository = YouTubeRepository.getInstance(playerPreferences)
            val repaired =
                subscriptionRepository.get().repairVideoThumbnailSubscriptions { channelId ->
                    // Startup's own fetches hold the InnerTube connections for a while; nothing waits on this.
                    withTimeoutOrNull(20_000L) {
                        youtubeRepository.fetchChannelAvatarById(channelId)
                    }.orEmpty()
                }
            if (repaired > 0) {
                Log.i(TAG, "Repaired $repaired subscription thumbnails")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Subscription thumbnail repair failed: ${e.message}")
        }
    }

    private fun applyProxyConfig(
        config: com.manojpundir.quark.network.AppProxyConfig,
        vpnActive: Boolean,
    ) {
        AppProxyManager.update(config, vpnActive)
        YouTube.proxy = AppProxyManager.currentProxy()
        YouTube.proxyAuth = AppProxyManager.currentHttpProxyAuthorizationHeader()
    }

    override fun onTerminate() {
        DiscordPresenceRuntime.shutdown()
        super.onTerminate()
        // Clean up performance dispatcher resources
        PerformanceDispatcher.shutdown()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        QuarkCrashHandler.recordPhase("memory", "QuarkApplication.onLowMemory")
        releaseVolatileMemory()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        QuarkCrashHandler.recordPhase("memory", "QuarkApplication.onTrimMemory level=$level")
        if (AppMemoryTrim.releasesRefetchableCaches(level)) {
            releaseRefetchableCaches()
        }
        if (AppMemoryTrim.releasesVolatileMemory(level)) {
            releaseVolatileMemory()
        }
        if (AppMemoryTrim.releasesChannelPages(level)) YouTube.trimMemory()
    }

    private fun releaseRefetchableCaches() {
        if (::youTubeRepository.isInitialized) {
            youTubeRepository.get().trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { MusicCache.clearAll() }
    }

    private fun releaseVolatileMemory() {
        if (::playlistRepository.isInitialized) playlistRepository.trimMemory()
        if (::youTubeRepository.isInitialized) {
            val repository = youTubeRepository.get()
            repository.trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
            repository.trimMetadataCaches()
        }
    }
}
