package com.manojpundir.quark.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.manojpundir.quark.data.local.SavedShorts
import com.manojpundir.quark.data.model.Video
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val SHARING_TIMEOUT_MS = 5_000L

@HiltViewModel
class SavedShortsViewModel
    @Inject
    constructor(
        private val saved: SavedShorts,
    ) : ViewModel() {
        val savedShorts: StateFlow<List<Video>> =
            saved.videos
                .map { shorts -> shorts.filterNot { it.isMusic } }
                .distinctUntilChanged()
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(stopTimeoutMillis = SHARING_TIMEOUT_MS),
                    emptyList(),
                )

        fun loadMore() = saved.loadMore()
    }
