package com.despiertaya.app.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.despiertaya.app.R
import com.despiertaya.app.alarm.AlarmIntents.putRing
import com.despiertaya.app.container
import com.despiertaya.app.ui.awake.AwakeCheckActivity

/**
 * "Still awake?" check after the challenge: the user must confirm within 60 seconds, otherwise
 * the full alarm rings again, the streak breaks and the next alarm is harder.
 */
object AwakeCheck {

    /** Called once the challenge is solved. */
    suspend fun afterSolved(context: Context, session: RingingSession) {
        val c = context.container
        if (session.alarm.awakeCheckEnabled) {
            val delay = if (session.ring.isTest) {
                AlarmScheduler.TEST_AWAKE_DELAY_MS
            } else {
                session.alarm.awakeCheckDelayMinutes * 60_000L
            }
            c.scheduler.scheduleAwakeCheck(session.ring, System.currentTimeMillis() + delay)
        } else if (!session.ring.isTest) {
            markPassed(context, session.ring)
        }
    }

    /** Posts the check: full-screen on a locked phone, heads-up with an "I'm awake" button otherwise. */
    fun show(context: Context, ring: AlarmIntents.Ring, checkAt: Long) {
        val deadline = checkAt + AlarmScheduler.AWAKE_WINDOW_MS
        val open = activityIntent(context, ring, checkAt, confirm = false, requestCode = REQUEST_OPEN)
        val confirm = activityIntent(context, ring, checkAt, confirm = true, requestCode = REQUEST_CONFIRM)
        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_AWAKE)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(context.getString(R.string.awake_title))
            .setContentText(context.getString(R.string.awake_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_check, context.getString(R.string.awake_button), confirm)
            .setTimeoutAfter(deadline - System.currentTimeMillis())
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(Notifications.ID_AWAKE, notification)
    }

    /** The user pressed "I'm awake" in time. Returns false if it was too late. */
    suspend fun confirm(context: Context, ring: AlarmIntents.Ring): Boolean {
        if (RingingController.session.value != null) return false
        val c = context.container
        c.scheduler.cancelAwakeCheck()
        context.getSystemService(NotificationManager::class.java).cancel(Notifications.ID_AWAKE)
        if (!ring.isTest) markPassed(context, ring)
        return true
    }

    /** Nobody answered: ring again with the challenge and punish the next alarm. */
    suspend fun timeout(context: Context, ring: AlarmIntents.Ring) {
        context.getSystemService(NotificationManager::class.java).cancel(Notifications.ID_AWAKE)
        if (!ring.isTest) context.container.settings.setPunishmentPending(true)
        RingingService.start(context, ring.copy(isReRing = true))
    }

    private suspend fun markPassed(context: Context, ring: AlarmIntents.Ring) {
        val stats = context.container.stats
        val record = stats.get(ring.recordId) ?: return
        // After a re-ring the session already counts as failed; keep it that way.
        if (!record.reRang) stats.update(record.copy(awakeCheckPassed = true))
    }

    private fun activityIntent(context: Context, ring: AlarmIntents.Ring, checkAt: Long, confirm: Boolean, requestCode: Int): PendingIntent {
        val intent = Intent(context, AwakeCheckActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putRing(ring)
            .putExtra(AlarmIntents.EXTRA_CHECK_AT, checkAt)
            .putExtra(AlarmIntents.EXTRA_CONFIRM, confirm)
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private const val REQUEST_OPEN = 20
    private const val REQUEST_CONFIRM = 21
}
