package com.manojpundir.quark.di

import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.manojpundir.quark.data.account.AccountActions
import com.manojpundir.quark.data.account.AccountAudio
import com.manojpundir.quark.data.account.AccountFeeds
import com.manojpundir.quark.data.account.AccountIdentity
import com.manojpundir.quark.data.account.AccountInbox
import com.manojpundir.quark.data.account.AccountLibrary
import com.manojpundir.quark.data.account.AccountPlaylists
import com.manojpundir.quark.data.account.AccountSync
import com.manojpundir.quark.data.account.AccountWatch
import com.manojpundir.quark.innertube.RequestSigner
import com.manojpundir.quark.ui.components.profiles.AccountPrompts
import com.manojpundir.quark.ui.components.profiles.ProfileSheetEntry
import com.manojpundir.quark.ui.components.shared.CommentAccount
import com.manojpundir.quark.ui.components.videoplayer.sheet.LiveChatAccount

/** Hooks a build with sign-in fills. Every other build binds none of them, and each caller treats that as absent. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AccountSeamsModule {
    @BindsOptionalOf
    abstract fun requestSigner(): RequestSigner

    @BindsOptionalOf
    abstract fun profileSheetEntry(): ProfileSheetEntry

    @BindsOptionalOf
    abstract fun accountFeeds(): AccountFeeds

    @BindsOptionalOf
    abstract fun accountActions(): AccountActions

    @BindsOptionalOf
    abstract fun accountLibrary(): AccountLibrary

    @BindsOptionalOf
    abstract fun accountAudio(): AccountAudio

    @BindsOptionalOf
    abstract fun accountInbox(): AccountInbox

    @BindsOptionalOf
    abstract fun accountPlaylists(): AccountPlaylists

    @BindsOptionalOf
    abstract fun commentAccount(): CommentAccount

    @BindsOptionalOf
    abstract fun liveChatAccount(): LiveChatAccount

    @BindsOptionalOf
    abstract fun accountIdentity(): AccountIdentity

    @BindsOptionalOf
    abstract fun accountSync(): AccountSync

    @BindsOptionalOf
    abstract fun accountPrompts(): AccountPrompts

    @BindsOptionalOf
    abstract fun accountWatch(): AccountWatch
}
