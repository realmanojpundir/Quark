package com.manojpundir.quark.auth.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.manojpundir.quark.auth.account.AuthRequestSigner
import com.manojpundir.quark.auth.account.YouTubeAccountIdentity
import com.manojpundir.quark.auth.comments.YouTubeCommentAccount
import com.manojpundir.quark.auth.feed.YouTubeAccountFeeds
import com.manojpundir.quark.auth.history.WatchProgressSync
import com.manojpundir.quark.auth.inbox.YouTubeInbox
import com.manojpundir.quark.auth.library.YouTubeLibrary
import com.manojpundir.quark.auth.livechat.YouTubeLiveChatAccount
import com.manojpundir.quark.auth.playback.PremiumAudio
import com.manojpundir.quark.auth.playlists.YouTubePlaylistEditor
import com.manojpundir.quark.auth.session.SessionManager
import com.manojpundir.quark.auth.store.KeystoreSessionStore
import com.manojpundir.quark.auth.sync.YouTubeAccountActions
import com.manojpundir.quark.auth.sync.YouTubeAccountSync
import com.manojpundir.quark.auth.ui.YouTubeAccountPrompts
import com.manojpundir.quark.auth.ui.YouTubeProfileEntry
import com.manojpundir.quark.data.account.AccountActions
import com.manojpundir.quark.data.account.AccountAudio
import com.manojpundir.quark.data.account.AccountFeeds
import com.manojpundir.quark.data.account.AccountIdentity
import com.manojpundir.quark.data.account.AccountInbox
import com.manojpundir.quark.data.account.AccountLibrary
import com.manojpundir.quark.data.account.AccountPlaylists
import com.manojpundir.quark.data.account.AccountSync
import com.manojpundir.quark.data.account.AccountWatch
import com.manojpundir.quark.data.profile.ActiveProfile
import com.manojpundir.quark.data.profile.ProfileFiles
import com.manojpundir.quark.innertube.RequestSigner
import com.manojpundir.quark.ui.components.profiles.AccountPrompts
import com.manojpundir.quark.ui.components.profiles.ProfileSheetEntry
import com.manojpundir.quark.ui.components.shared.CommentAccount
import com.manojpundir.quark.ui.components.videoplayer.sheet.LiveChatAccount
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {
    @Binds
    abstract fun requestSigner(signer: AuthRequestSigner): RequestSigner

    @Binds
    abstract fun profileSheetEntry(entry: YouTubeProfileEntry): ProfileSheetEntry

    @Binds
    abstract fun accountFeeds(feeds: YouTubeAccountFeeds): AccountFeeds

    @Binds
    abstract fun accountActions(actions: YouTubeAccountActions): AccountActions

    @Binds
    abstract fun accountLibrary(library: YouTubeLibrary): AccountLibrary

    @Binds
    abstract fun accountAudio(audio: PremiumAudio): AccountAudio

    @Binds
    abstract fun accountInbox(inbox: YouTubeInbox): AccountInbox

    @Binds
    abstract fun accountPlaylists(editor: YouTubePlaylistEditor): AccountPlaylists

    @Binds
    abstract fun commentAccount(account: YouTubeCommentAccount): CommentAccount

    @Binds
    abstract fun liveChatAccount(account: YouTubeLiveChatAccount): LiveChatAccount

    companion object {
        /** One session per Quark profile, in that profile's never-backed-up folder, under a key only it uses. */
        @Provides
        @Singleton
        fun sessionManager(
            @ApplicationContext context: Context,
        ): SessionManager {
            val profile = ActiveProfile.get(context).id
            val store = KeystoreSessionStore(File(ProfileFiles.noBackupRoot(context), "youtube_session.bin"), "flow_yt_session_v1_$profile")
            return SessionManager(store, epochSeconds = { System.currentTimeMillis() / 1000 })
        }
    }

    @Binds
    abstract fun accountIdentity(identity: YouTubeAccountIdentity): AccountIdentity

    @Binds
    abstract fun accountSync(sync: YouTubeAccountSync): AccountSync

    @Binds
    abstract fun accountPrompts(prompts: YouTubeAccountPrompts): AccountPrompts

    @Binds
    abstract fun accountWatch(progress: WatchProgressSync): AccountWatch
}
