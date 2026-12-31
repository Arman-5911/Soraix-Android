package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class EpisodeReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun scheduleEpisodeAlert(
        mediaKey: String,
        title: String,
        episode: Int,
        airingAtEpochSeconds: Long,
    ) {
        val triggerAtMillis = airingAtEpochSeconds * 1000L
        if (triggerAtMillis <= System.currentTimeMillis()) return

        EpisodeReminderReceiver.ensureChannel(appContext)
        val pendingIntent = buildPendingIntent(mediaKey, title, episode)
        runCatching {
            alarmManager?.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelEpisodeAlert(mediaKey: String, episode: Int) {
        val pendingIntent = buildPendingIntent(mediaKey, "", episode)
        runCatching {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        mediaKey: String,
        title: String,
        episode: Int,
    ): PendingIntent {
        val intent = Intent(appContext, EpisodeReminderReceiver::class.java).apply {
            putExtra(EpisodeReminderReceiver.EXTRA_MEDIA_KEY, mediaKey)
            putExtra(EpisodeReminderReceiver.EXTRA_TITLE, title)
            putExtra(EpisodeReminderReceiver.EXTRA_EPISODE, episode)
        }
        return PendingIntent.getBroadcast(
            appContext,
            (mediaKey + "_" + episode).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
