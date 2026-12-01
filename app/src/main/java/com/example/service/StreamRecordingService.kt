package com.example.service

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
import com.example.R
import com.example.data.local.HerthaDatabase
import com.example.data.local.RecordingEntity
import com.example.data.local.RecordingStatus
import com.example.data.network.HttpClientProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class StreamRecordingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<Long, Job>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_RECORDING) {
            val recId = intent.getLongExtra(EXTRA_RECORDING_ID, -1L)
            if (recId > 0) {
                activeJobs.remove(recId)?.cancel()
            } else {
                activeJobs.values.forEach { it.cancel() }
                activeJobs.clear()
                stopSelf()
            }
            return START_NOT_STICKY
        }

        val recId = intent?.getLongExtra(EXTRA_RECORDING_ID, -1L) ?: -1L
        val channelName = intent?.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty()
        val streamUrl = intent?.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        val durationMs = intent?.getLongExtra(EXTRA_DURATION_MS, 3_600_000L) ?: 3_600_000L

        if (recId <= 0 || streamUrl.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification("Aufnahme läuft: $channelName")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val job = serviceScope.launch {
            recordStream(recId, channelName, streamUrl, durationMs)
            activeJobs.remove(recId)
            if (activeJobs.isEmpty()) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        activeJobs[recId] = job

        return START_NOT_STICKY
    }

    private suspend fun recordStream(
        recordingId: Long,
        channelName: String,
        streamUrl: String,
        maxDurationMs: Long
    ) {
        val dao = HerthaDatabase.getInstance(applicationContext).dao()
        val recordingsDir = File(filesDir, "recordings").apply { mkdirs() }
        val safeName = channelName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
        val outFile = File(recordingsDir, "${safeName}_${System.currentTimeMillis()}.ts")
        var totalBytes = 0L

        try {
            val startTime = System.currentTimeMillis()
            dao.updateRecording(
                RecordingEntity(
                    id = recordingId,
                    channelName = channelName,
                    programTitle = "Live-Aufnahme ($channelName)",
                    streamUrl = streamUrl,
                    filePath = outFile.absolutePath,
                    status = RecordingStatus.RECORDING,
                    startTimeMillis = startTime,
                    endTimeMillis = startTime + maxDurationMs,
                    fileSizeBytes = 0L
                )
            )

            val request = Request.Builder().url(streamUrl).build()
            HttpClientProvider.client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    dao.updateRecordingStatus(recordingId, RecordingStatus.FAILED, 0L)
                    return
                }
                val input = resp.body?.byteStream() ?: run {
                    dao.updateRecordingStatus(recordingId, RecordingStatus.FAILED, 0L)
                    return
                }
                val buffer = ByteArray(16 * 1024)
                var lastDbSync = System.currentTimeMillis()
                FileOutputStream(outFile).use { output ->
                    input.use { stream ->
                        while (System.currentTimeMillis() - startTime < maxDurationMs) {
                            val read = stream.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastDbSync > 2500L) {
                                lastDbSync = now
                                dao.updateRecordingStatus(recordingId, RecordingStatus.RECORDING, totalBytes)
                            }
                        }
                    }
                }
            }
            dao.updateRecordingStatus(recordingId, RecordingStatus.COMPLETED, totalBytes)
        } catch (_: Exception) {
            val finalStatus = if (totalBytes > 4096L) RecordingStatus.COMPLETED else RecordingStatus.FAILED
            dao.updateRecordingStatus(recordingId, finalStatus, totalBytes)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "HERTHA ONE Aufnahmen",
                NotificationManager.IMPORTANCE_LOW
            )
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("HERTHA ONE DVR")
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "hertha_dvr_channel"
        private const val NOTIFICATION_ID = 1501
        const val ACTION_START_RECORDING = "com.example.ACTION_START_RECORDING"
        const val ACTION_STOP_RECORDING = "com.example.ACTION_STOP_RECORDING"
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
