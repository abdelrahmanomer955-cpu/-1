package com.sada.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class Rec(
    val id: String,
    val name: String,
    val path: String,
    val durationMs: Long,
    val createdAt: Long,
    val type: String,
    val silent: Boolean = false,
    val audioSourceUsed: String = ""
)

data class RecState(
    val recording: Boolean = false,
    val elapsedMs: Long = 0L,
    val level: Float = 0f,
    val source: String = "",
    val inCall: Boolean = false
)

object Settings {
    var source: String = "AUTO"
    var autoFallback: Boolean = true
    var sampleRate: Int = 16000
    const val SILENT_RMS: Double = 0.003
    var autoRecordCalls: Boolean = true
}

object Repo {
    lateinit var dir: File
    private val _items = MutableStateFlow<List<Rec>>(emptyList())
    val items: StateFlow<List<Rec>> = _items

    fun init(ctx: Context) {
        dir = File(ctx.filesDir, "recordings").apply { mkdirs() }
        loadExisting()
    }

    private fun loadExisting() {
        if (!::dir.isInitialized || !dir.exists()) return
        val list = dir.listFiles { f -> f.isFile && f.extension.equals("wav", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                Rec(
                    id = f.nameWithoutExtension,
                    name = f.nameWithoutExtension,
                    path = f.absolutePath,
                    durationMs = estimateWavDurationMs(f),
                    createdAt = f.lastModified(),
                    type = if (f.name.startsWith("sada_")) "CALL" else "MIC",
                    silent = f.length() <= 44L,
                    audioSourceUsed = Settings.source
                )
            } ?: emptyList()
        _items.value = list
    }

    private fun estimateWavDurationMs(file: File): Long {
        val pcmBytes = (file.length() - 44L).coerceAtLeast(0L)
        val bytesPerSec = Settings.sampleRate * 2L
        return if (bytesPerSec > 0L) (pcmBytes * 1000L) / bytesPerSec else 0L
    }

    fun addAll(newItems: List<Rec>) {
        _items.value = newItems + _items.value
    }

    fun delete(id: String) {
        val target = _items.value.find { it.id == id }
        if (target != null) {
            runCatching { File(target.path).delete() }
            _items.value = _items.value.filterNot { it.id == id }
        }
    }
}
