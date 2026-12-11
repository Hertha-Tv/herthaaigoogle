package tv.own.owntv.core.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.Request
import tv.own.owntv.MainActivity
import tv.own.owntv.R
import tv.own.owntv.core.content.HttpClientProvider
import tv.own.owntv.core.database.GermanDatabase
import tv.own.owntv.core.model.RecordingStatus
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class StreamRecordingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recording = AtomicBoolean(false)
    private var currentJob: Job? = null
    private var currentRecordingId: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_RECORDING) {
            val recId = intent.getLongExtra(EXTRA_RECORDING_ID, -1L)
            if (recId == currentRecordingId) {
                recording.set(false)
                currentJob?.cancel()
            }
            stopSelf()
            return START_NOT_STICKY
        }

        val recId = intent?.getLongExtra(EXTRA_RECORDING_ID, -1L) ?: -1L
        val channelName = intent?.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty()
        val streamUrl = intent?.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        val durationMs = intent?.getLongExtra(EXTRA_DURATION_MS, 3_600_000L) ?: 3_600_000L
        if (streamUrl.isBlank() || recording.get()) {
            stopSelf()
            return START_NOT_STICKY
        }

        currentRecordingId = recId
        recording.set(true)
        startForeground(NOTIFICATION_ID, buildNotification(channelName))

        currentJob = serviceScope.launch {
            val dao = GermanDatabase.getInstance(applicationContext).dao()
            val dir = File(getExternalFilesDir(null) ?: cacheDir, "recordings").apply { mkdirs() }
            val file = File(dir, "rec_$recId.ts")
            val deadline = System.currentTimeMillis() + durationMs
            var written = 0L
            val completed = runCatching {
                val request = Request.Builder().url(streamUrl).build()
                HttpClientProvider.client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Leere Antwort")
                    body.byteStream().use { input ->
                        file.outputStream().use { out ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            while (recording.get() && System.currentTimeMillis() < deadline) {
                                read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                written += read
                                if (written % (5L * 1024 * 1024) < 8192) {
                                    dao.updateRecordingStatus(recId, RecordingStatus.RECORDING, written)
                                }
                            }
                        }
                    }
                }
                true
            }.getOrDefault(false)

            dao.updateRecordingStatus(
                recId,
                if (completed && written > 0) RecordingStatus.COMPLETED else RecordingStatus.FAILED,
                written
            )
            dao.updateRecording(
                dao.findRecordingById(recId)?.copy(filePath = file.absolutePath, fileSizeBytes = written)
                    ?: return@launch
            )
            recording.set(false)
            stopSelf()
        }
        return START_STICKY
    }

    private fun buildNotification(channelName: String): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Aufnahmen", NotificationManager.IMPORTANCE_LOW)
        )
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this, NOTIFICATION_ID, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hometv_notif)
            .setContentTitle("Aufnahme läuft")
            .setContentText(channelName.ifBlank { "Live-TV" })
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        recording.set(false)
        currentJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "german4k_dvr_channel"
        private const val NOTIFICATION_ID = 1501
        const val ACTION_START_RECORDING = "tv.own.owntv.ACTION_START_RECORDING"
        const val ACTION_STOP_RECORDING = "tv.own.owntv.ACTION_STOP_RECORDING"
        const val EXTRA_RECORDING_ID = "recording_id"
        const val EXTRA_CHANNEL_NAME = "channel_name"
        const val EXTRA_STREAM_URL = "stream_url"
        const val EXTRA_DURATION_MS = "duration_ms"

        fun start(
            context: Context,
            recordingId: Long,
            channelName: String,
            streamUrl: String,
            durationMs: Long = 3_600_000L
        ) {
            val intent = Intent(context, StreamRecordingService::class.java).apply {
                action = ACTION_START_RECORDING
                putExtra(EXTRA_RECORDING_ID, recordingId)
                putExtra(EXTRA_CHANNEL_NAME, channelName)
                putExtra(EXTRA_STREAM_URL, streamUrl)
                putExtra(EXTRA_DURATION_MS, durationMs)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context, recordingId: Long) {
            val intent = Intent(context, StreamRecordingService::class.java).apply {
                action = ACTION_STOP_RECORDING
                putExtra(EXTRA_RECORDING_ID, recordingId)
            }
            context.startService(intent)
        }
    }
}
