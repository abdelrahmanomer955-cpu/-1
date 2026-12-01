package com.sada.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class RecorderService : Service() {
    companion object {
        const val ACTION_START = "com.sada.app.ACTION_START"
        const val ACTION_STOP = "com.sada.app.ACTION_STOP"
        const val EXTRA_FORCE_CALL = "extra_force_call"
        private const val CHANNEL_ID = "sada_recorder_channel"
        private const val NOTIF_ID = 1001

        private val _state = MutableStateFlow(RecState())
        val state: StateFlow<RecState> = _state

        private val _notice = MutableStateFlow<String?>(null)
        val notice: StateFlow<String?> = _notice

        fun start(ctx: Context, forceCall: Boolean = false) {
            Repo.init(ctx)
            val intent = Intent(ctx, RecorderService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_FORCE_CALL, forceCall)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }

        fun stop(ctx: Context) {
            val intent = Intent(ctx, RecorderService::class.java).apply {
                action = ACTION_STOP
            }
            ctx.startService(intent)
        }

        fun clearNotice() {
            _notice.value = null
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recorder: CallAudioRecorder? = null
    private var job: Job? = null

    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRecording()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val forceCall = intent?.getBooleanExtra(EXTRA_FORCE_CALL, false) ?: false
                startForegroundCompat()
                startRecording(forceCall)
                return START_STICKY
            }
        }
    }

    private fun startRecording(forceCall: Boolean) {
        if (job?.isActive == true) return
        val rec = CallAudioRecorder(this, forceCall)
        recorder = rec
        job = scope.launch {
            try {
                rec.record()
            } finally {
                _state.value = RecState(recording = false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun stopRecording() {
        recorder?.running = false
        job?.cancel()
        recorder = null
        _state.value = RecState(recording = false)
    }

    private fun startForegroundCompat() {
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            startForeground(NOTIF_ID, notif, type)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تسجيل المكالمات والصوت",
                NotificationManager.IMPORTANCE_LOW
            )
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("صدى")
            .setContentText("جاري التسجيل الصوتي...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopRecording()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
