package com.phoneuse.skydive

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import com.phoneuse.i18n.tr

/** Keeps the microphone available while another app is in front; its notification can end the session. */
class SkydiveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            SkydiveRuntime.stop()
            if (!SkydiveRuntime.running.value) stopSelf()
            return START_NOT_STICKY
        }
        val started = runCatching {
            startForeground(NOTIFICATION, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        }.isSuccess
        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }
        SkydiveRuntime.start(this, intent?.getStringExtra(EXTRA_GOAL).orEmpty(), microphone = true) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        SkydiveRuntime.stop()
        super.onDestroy()
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Skydive", NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, SkydiveService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle(tr("Skydive is running", "Skydive 실행 중"))
            .setContentText(tr("Sending the screen and microphone to OpenAI", "화면과 마이크를 OpenAI로 보내고 있어요"))
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, tr("Stop", "중지"), stop).build())
            .build()
    }

    companion object {
        private const val CHANNEL = "skydive_lab"
        private const val NOTIFICATION = 7301
        private const val ACTION_STOP = "com.phoneuse.skydive.STOP"
        private const val EXTRA_GOAL = "goal"

        fun start(context: Context, goal: String) {
            context.startForegroundService(Intent(context, SkydiveService::class.java).putExtra(EXTRA_GOAL, goal))
        }
    }
}
