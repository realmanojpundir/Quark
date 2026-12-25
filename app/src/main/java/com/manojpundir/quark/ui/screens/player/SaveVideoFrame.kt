package com.manojpundir.quark.ui.screens.player

import android.content.Context
import android.widget.Toast
import com.manojpundir.quark.R
import com.manojpundir.quark.player.EnhancedPlayerManager
import com.manojpundir.quark.ui.components.videoplayer.surface.FrameCapture
import com.manojpundir.quark.ui.components.videoplayer.surface.VideoFrameSource
import com.manojpundir.quark.ui.components.videoplayer.surface.frameFileName
import com.manojpundir.quark.ui.components.videoplayer.surface.savedFrameSize
import com.manojpundir.quark.utils.savePngToPictures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val FRAME_FOLDER = "Quark"

/** Saves the frame on screen, at the video's resolution, to Pictures/Quark and says how it went. */
internal fun CoroutineScope.saveVideoFrame(
    context: Context,
    source: VideoFrameSource,
    title: String?,
) {
    val player = EnhancedPlayerManager.getInstance().getPlayer()
    val size = player?.videoSize?.let { savedFrameSize(it.width, it.height, it.pixelWidthHeightRatio) }
    val positionMs = player?.currentPosition ?: 0L
    launch(Dispatchers.Main.immediate) {
        val capture = size?.let { (width, height) -> source.capture(width, height) } ?: FrameCapture.NotReady
        val message =
            when (capture) {
                is FrameCapture.Frame -> {
                    val saved = savePngToPictures(context, capture.bitmap, FRAME_FOLDER, frameFileName(title, positionMs))
                    capture.bitmap.recycle()
                    if (saved) R.string.player_frame_saved else R.string.player_frame_save_failed
                }

                FrameCapture.NotReady -> {
                    R.string.player_frame_not_ready
                }

                FrameCapture.Failed -> {
                    R.string.player_frame_save_failed
                }
            }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
