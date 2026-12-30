package com.manojpundir.quark.auth.comments

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.manojpundir.quark.auth.account.YouTubeAccounts
import com.manojpundir.quark.auth.session.SessionState
import com.manojpundir.quark.data.model.Comment
import com.manojpundir.quark.di.ApplicationScope
import com.manojpundir.quark.ui.components.shared.CommentAccount
import com.manojpundir.quark.ui.components.shared.CommentComposerEvents
import com.manojpundir.quark.ui.components.shared.CommentComposerTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** Comment likes, replies and new comments as the signed-in YouTube account. */
@Singleton
class YouTubeCommentAccount
    @Inject
    constructor(
        accounts: YouTubeAccounts,
        private val comments: YouTubeComments,
        @ApplicationScope scope: CoroutineScope,
    ) : CommentAccount {
        override val canComment: StateFlow<Boolean> =
            accounts.state
                .map { it is SessionState.Active }
                .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), accounts.state.value is SessionState.Active)

        override suspend fun setLiked(
            comment: Comment,
            liked: Boolean,
        ): Boolean {
            val action = (if (liked) comment.likeAction else comment.unlikeAction) ?: return false
            return comments.perform(action)
        }

        override suspend fun perform(action: String): Boolean = comments.perform(action)

        @Composable
        override fun Composer(
            target: CommentComposerTarget,
            events: CommentComposerEvents,
            modifier: Modifier,
        ) = CommentComposer(target, events, modifier)

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
