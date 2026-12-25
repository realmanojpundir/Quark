package com.manojpundir.quark.widget.core

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import com.manojpundir.quark.BuildConfig
import com.manojpundir.quark.R
import com.manojpundir.quark.widget.core.theme.lastWidgetPreviewStamp
import com.manojpundir.quark.widget.core.theme.lastWidgetThemeSignature
import com.manojpundir.quark.widget.core.theme.widgetThemeSignatureFlow
import com.manojpundir.quark.widget.core.theme.writeWidgetPreviewStamp
import com.manojpundir.quark.widget.core.theme.writeWidgetThemeSignature
import com.manojpundir.quark.widget.downloads.DownloadsWidget
import com.manojpundir.quark.widget.downloads.DownloadsWidgetReceiver
import com.manojpundir.quark.widget.nowplaying.NowPlayingWidget
import com.manojpundir.quark.widget.nowplaying.NowPlayingWidgetReceiver
import com.manojpundir.quark.widget.onrepeat.OnRepeatWidget
import com.manojpundir.quark.widget.onrepeat.OnRepeatWidgetReceiver
import com.manojpundir.quark.widget.playlist.PlaylistWidget
import com.manojpundir.quark.widget.playlist.PlaylistWidgetReceiver
import com.manojpundir.quark.widget.quickactions.QuickActionsWidget
import com.manojpundir.quark.widget.quickactions.QuickActionsWidgetReceiver
import com.manojpundir.quark.widget.recent.RecentlyPlayedWidget
import com.manojpundir.quark.widget.recent.RecentlyPlayedWidgetReceiver
import com.manojpundir.quark.widget.recognize.RecognizeWidget
import com.manojpundir.quark.widget.recognize.RecognizeWidgetReceiver
import com.manojpundir.quark.widget.turntable.TurntableWidget
import com.manojpundir.quark.widget.turntable.TurntableWidgetReceiver
import com.manojpundir.quark.widget.week.WeekWidget
import com.manojpundir.quark.widget.week.WeekWidgetReceiver
import kotlin.reflect.KClass

/** Registry of every Quark widget: re-renders them on theme changes, publishes previews, lists them in Settings. */
object QuarkWidgets {
    /**
     * Re-renders every placed widget whenever the app's palette actually changes.
     *
     * The baseline is persisted rather than positional. Glance turns each `updateAll` into one
     * `SessionWorker` per placed instance, and a session lives about fifty seconds registering a
     * global snapshot write observer that taxes every frame the app draws in that window — so a
     * launch that re-renders widgets for nothing is expensive, and ten to twenty of them was the
     * measured cost of a `drop(1)` that could only ever mean "first value I have seen this
     * process", never "same as last time".
     *
     * Persisting it also closes the opposite hole: a theme change made while this Activity is not
     * alive (the TV appearance settings) used to be swallowed by that same `drop(1)`.
     */
    suspend fun observeThemeChanges(context: Context) {
        val appContext = context.applicationContext
        var lastSignature = appContext.lastWidgetThemeSignature()
        widgetThemeSignatureFlow(appContext).collect { signature ->
            val persisted = signature.persistedForm()
            publishPreviewsIfStale(appContext, persisted)
            if (persisted == lastSignature) return@collect
            lastSignature = persisted
            appContext.writeWidgetThemeSignature(persisted)
            updateAll(appContext)
        }
    }

    suspend fun updateAll(
        context: Context,
        except: Set<KClass<out GlanceAppWidget>> = emptySet(),
    ) {
        catalog.map { it.widget() }.filterNot { it::class in except }.forEach { it.updateAll(context) }
    }

    /**
     * Re-renders the picker previews (Android 15+) after an update or a palette change. The platform
     * rate-limits the call, so it runs once per version and theme, never on every launch.
     */
    private suspend fun publishPreviewsIfStale(
        context: Context,
        themeSignature: String,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val stamp = "${BuildConfig.VERSION_CODE}|$themeSignature"
        if (context.lastWidgetPreviewStamp() == stamp) return
        val manager = GlanceAppWidgetManager(context)
        // Some profiles, such as a Private Space, reject our own providers as invalid (#1357), and
        // Glance passes that binder exception straight through.
        val published =
            try {
                catalog.all { entry ->
                    manager.setWidgetPreviews(entry.receiver) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
                }
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Widget previews rejected: ${e.message}")
                false
            }
        Log.i(TAG, "Widget previews published: $published")
        if (published) context.writeWidgetPreviewStamp(stamp)
    }

    private const val TAG = "QuarkWidgets"

    val catalog: List<QuarkWidgetEntry> =
        listOf(
            QuarkWidgetEntry(
                id = "now_playing",
                receiver = NowPlayingWidgetReceiver::class,
                widget = ::NowPlayingWidget,
                label = R.string.widget_now_playing_label,
                description = R.string.widget_now_playing_description,
                icon = R.drawable.ic_widget_music,
            ),
            QuarkWidgetEntry(
                id = "turntable",
                receiver = TurntableWidgetReceiver::class,
                widget = ::TurntableWidget,
                label = R.string.widget_turntable_label,
                description = R.string.widget_turntable_description,
                icon = R.drawable.ic_music_note,
            ),
            QuarkWidgetEntry(
                id = "on_repeat",
                receiver = OnRepeatWidgetReceiver::class,
                widget = ::OnRepeatWidget,
                label = R.string.widget_on_repeat_label,
                description = R.string.widget_on_repeat_description,
                icon = R.drawable.ic_repeat,
            ),
            QuarkWidgetEntry(
                id = "playlist",
                receiver = PlaylistWidgetReceiver::class,
                widget = ::PlaylistWidget,
                label = R.string.widget_playlist_label,
                description = R.string.widget_playlist_description,
                icon = R.drawable.ic_widget_library,
            ),
            QuarkWidgetEntry(
                id = "week",
                receiver = WeekWidgetReceiver::class,
                widget = ::WeekWidget,
                label = R.string.widget_week_label,
                description = R.string.widget_week_description,
                icon = R.drawable.ic_widget_history,
            ),
            QuarkWidgetEntry(
                id = "continue_watching",
                receiver = RecentlyPlayedWidgetReceiver::class,
                widget = ::RecentlyPlayedWidget,
                label = R.string.widget_recently_played_label,
                description = R.string.widget_recently_played_description,
                icon = R.drawable.ic_widget_history,
            ),
            QuarkWidgetEntry(
                id = "downloads",
                receiver = DownloadsWidgetReceiver::class,
                widget = ::DownloadsWidget,
                label = R.string.widget_downloads_label,
                description = R.string.widget_downloads_description,
                icon = R.drawable.ic_widget_download,
            ),
            QuarkWidgetEntry(
                id = "quick_actions",
                receiver = QuickActionsWidgetReceiver::class,
                widget = ::QuickActionsWidget,
                label = R.string.widget_quick_actions_label,
                description = R.string.widget_quick_actions_description,
                icon = R.drawable.ic_widget_search,
            ),
            QuarkWidgetEntry(
                id = "recognize",
                receiver = RecognizeWidgetReceiver::class,
                widget = ::RecognizeWidget,
                label = R.string.widget_recognize_label,
                description = R.string.widget_recognize_description,
                icon = R.drawable.ic_widget_mic,
            ),
        )
}

/** One widget as Settings lists it: what to pin, and how to describe it. */
class QuarkWidgetEntry(
    val id: String,
    val receiver: KClass<out GlanceAppWidgetReceiver>,
    val widget: () -> GlanceAppWidget,
    @StringRes val label: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int,
)
