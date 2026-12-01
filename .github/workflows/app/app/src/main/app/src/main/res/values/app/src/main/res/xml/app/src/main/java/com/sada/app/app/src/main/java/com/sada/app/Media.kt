package com.sada.app

import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AudioPlayer {
    private var player: MediaPlayer? = null
    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId

    fun toggle(rec: Rec) {
        if (_playingId.value == rec.id) {
            stop()
            return
        }
        stop()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(rec.path)
                prepare()
                setOnCompletionListener { stop() }
                start()
            }
            player = mp
            _playingId.value = rec.id
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        player?.let {
            runCatching {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        player = null
        _playingId.value = null
    }
}
