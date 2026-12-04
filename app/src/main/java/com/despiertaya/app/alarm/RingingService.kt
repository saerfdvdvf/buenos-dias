package com.despiertaya.app.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.despiertaya.app.R
import com.despiertaya.app.alarm.AlarmIntents.putRing
import com.despiertaya.app.alarm.AlarmIntents.readRing
import com.despiertaya.app.alarm.sound.AlarmSoundPlayer
import com.despiertaya.app.challenge.ChallengeRules
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.container
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.ui.ringing.RingingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Foreground service that owns a ringing alarm: sound, vibration, forced volume, escalation and
 * the full-screen notification. It keeps ringing if the screen is closed and only stops when
 * the ringing screen reports the challenge as solved.
 */
class RingingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var sound: AlarmSoundPlayer
    private lateinit var vibration: VibrationController
    private lateinit var volume: VolumeEnforcer
    private var wakeLock: PowerManager.WakeLock? = null
    private var ticker: Job? = null
    private var currentLevel = -1
    private var pausedForCall = false
    private var callSince = 0L
    private var maxLevel = 0
    private var hiddenSince = 0L
    private var lastReminderAt = 0L

    /** Set synchronously so two alarms firing in the same instant cannot both start ringing. */
    private var busy = false

    /** Alarms (and re-rings) that fired while another one was ringing; they ring right after it. */
    private val queued = ArrayDeque<AlarmIntents.Ring>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        sound = AlarmSoundPlayer(this)
        vibration = VibrationController(this)
        volume = VolumeEnforcer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                // Must be called promptly after startForegroundService().
                startInForeground(buildRingingNotification(RingingController.session.value?.alarm))
                val ring = intent.readRing()
                if (!busy) {
                    busy = true
                    scope.launch { begin(ring) }
                } else if (!ring.isTest) {
                    queued.addLast(ring)
                }
            }
            ACTION_SOLVED -> {
                val wrong = intent.getIntExtra(EXTRA_WRONG_ATTEMPTS, 0)
                scope.launch { finishSolved(wrong) }
            }
            else -> if (!busy) stopSelf()
        }
        // If the process is killed while ringing, Android restarts the service and redelivers the alarm.
        return START_REDELIVER_INTENT
    }

    private suspend fun begin(ring: AlarmIntents.Ring) {
        if (!DirectBootStore.isUnlocked(this)) return beginLocked(ring)
        val c = container
        val stored = if (ring.alarmId != AlarmIntents.QUICK_TEST_ALARM_ID) c.alarms.alarm(ring.alarmId) else null
        var recordId = ring.recordId
        var punished = false

        if (!ring.isTest) {
            val existing = if (stored != null && !ring.isReRing) c.stats.find(stored.id, ring.scheduledAt) else null
            // An unsolved record means Android restarted us while this alarm was ringing.
            val resumed = existing != null && existing.solvedAt == null
            if (stored == null || (!resumed && !isEffectivelyEnabled(stored, ring))) {
                // Deleted or disabled after it was scheduled: never ring for it.
                c.scheduler.rescheduleAll()
                stopEverything()
                return
            }
            if (ring.isReRing) {
                // The awake check was missed: the streak breaks and the next real alarm is harder.
                c.settings.setPunishmentPending(true)
                c.stats.get(recordId)?.let { record ->
                    punished = record.punished
                    c.stats.update(record.copy(reRang = true, awakeCheckPassed = false))
                }
            } else if (existing != null) {
                if (!resumed) {
                    // Already solved earlier (duplicate delivery): just keep the schedule right.
                    c.scheduler.rescheduleAll()
                    stopEverything()
                    return
                }
                recordId = existing.id
                punished = existing.punished
            } else {
                punished = c.settings.consumePunishment()
                recordId = c.stats.insert(
                    WakeRecordEntity(
                        alarmId = stored.id,
                        scheduledAt = ring.scheduledAt,
                        rangAt = System.currentTimeMillis(),
                        punished = punished,
                    ),
                )
                if (stored.daysMask == 0) c.alarms.setEnabled(stored.id, false)
                c.scheduler.rescheduleAll()
            }
        }

        val alarm = stored ?: quickTestAlarm()
        val plan = ChallengeRules.plan(
            type = alarm.challengeType,
            difficulty = alarm.difficulty,
            operations = alarm.mathOperations,
            strictness = alarm.photoStrictness,
            punished = punished,
            photoAvailable = photoAvailable(alarm),
            qrAvailable = qrAvailable(alarm),
            screenReader = getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled,
        )
        startRinging(RingingSession(ring.copy(recordId = recordId), alarm, recordId, punished, System.currentTimeMillis(), plan))
    }

    /** Rings from the device-protected copy: math only (photos live in credential storage). */
    private fun beginLocked(ring: AlarmIntents.Ring) {
        val entry = DirectBootStore.entry(this, ring.alarmId)
        if (entry == null) {
            stopEverything()
            return
        }
        DirectBootStore.markRang(this, entry.alarmId)
        val time = Instant.ofEpochMilli(entry.at).atZone(ZoneId.systemDefault())
        val alarm = AlarmEntity(
            id = entry.alarmId,
            hour = time.hour,
            minute = time.minute,
            label = entry.label,
            profileId = 0,
            difficulty = entry.difficulty,
            mathOperations = entry.operations,
            sound = entry.sound,
            escalationEnabled = entry.escalation,
        )
        val plan = ChallengeRules.plan(ChallengeType.MATH, entry.difficulty, entry.operations, alarm.photoStrictness, false, false)
        startRinging(RingingSession(ring, alarm, -1, false, System.currentTimeMillis(), plan, directBoot = true))
    }

    private fun startRinging(session: RingingSession) {
        val alarm = session.alarm
        acquireWakeLock()
        RingingController.begin(session)
        RingingController.setHeadphones(volume.begin())
        currentLevel = 0
        maxLevel = 0
        pausedForCall = false
        callSince = 0L
        sound.start(alarm.sound, alarm.customSoundUri, 0)
        vibration.start(0)
        notificationManager().notify(Notifications.ID_RINGING, buildRingingNotification(alarm))
        launchScreen()
        ticker = scope.launch { tick(session) }
    }

    private suspend fun isEffectivelyEnabled(alarm: AlarmEntity, ring: AlarmIntents.Ring): Boolean {
        if (ring.isReRing) return true
        val profileEnabled = container.alarms.profile(alarm.profileId)?.enabled ?: false
        return alarm.enabled && profileEnabled
    }

    /** The QR step needs camera permission, a camera and a registered code. */
    private fun qrAvailable(alarm: AlarmEntity): Boolean =
        alarm.challengeType == ChallengeType.QR && !alarm.qrCode.isNullOrBlank() && cameraUsable()

    private fun cameraUsable(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    /** The photo step is only possible with camera permission, a camera and the reference photo. */
    private fun photoAvailable(alarm: AlarmEntity): Boolean =
        (alarm.challengeType == ChallengeType.PHOTO || alarm.challengeType == ChallengeType.BOTH) &&
            cameraUsable() && container.photos.exists(alarm.referencePhoto)

    private fun quickTestAlarm(): AlarmEntity {
        val now = LocalTime.now()
        return AlarmEntity(hour = now.hour, minute = now.minute, profileId = 0)
    }

    private suspend fun tick(session: RingingSession) {
        while (scope.isActive) {
            val now = System.currentTimeMillis()
            val level = Escalation.level(now - session.startedAt, session.alarm.escalationEnabled)
            if (level != currentLevel) {
                currentLevel = level
                maxLevel = maxOf(maxLevel, level)
                RingingController.setLevel(level)
                sound.setLevel(level)
                if (!pausedForCall) vibration.start(level)
            }
            // During a phone call the alarm pauses (sound, vibration, forced volume) and resumes after it.
            // Capped so a device stuck in a call audio mode can never silence the alarm for good.
            if (volume.inCall()) { if (callSince == 0L) callSince = now } else callSince = 0L
            val inCall = callSince != 0L && now - callSince < MAX_CALL_PAUSE_MS
            if (inCall != pausedForCall) {
                pausedForCall = inCall
                if (inCall) vibration.stop() else vibration.start(currentLevel)
            }
            if (!inCall) RingingController.setHeadphones(volume.enforce())
            sound.setMuted(inCall || RingingController.speaking.value)
            bringScreenBack(now)
            delay(TICK_MS)
        }
    }

    /** If the ringing screen was left, keep trying to bring it back while the alarm rings. */
    private fun bringScreenBack(now: Long) {
        if (RingingController.screenVisible) {
            hiddenSince = 0
            notificationManager().cancel(Notifications.ID_COME_BACK)
            return
        }
        if (hiddenSince == 0L) hiddenSince = now
        if (now - hiddenSince >= RETURN_AFTER_MS && now - lastReminderAt >= REMINDER_EVERY_MS) {
            lastReminderAt = now
            launchScreen()
            val nm = notificationManager()
            nm.cancel(Notifications.ID_COME_BACK)
            nm.notify(Notifications.ID_COME_BACK, buildComeBackNotification())
        }
    }

    private suspend fun finishSolved(wrongAttempts: Int) {
        val session = RingingController.session.value ?: return stopEverything()
        if (session.directBoot) return stopEverything()
        if (!session.ring.isTest) {
            container.stats.get(session.recordId)?.let { record ->
                container.stats.update(
                    record.copy(
                        solvedAt = record.solvedAt ?: System.currentTimeMillis(),
                        wrongAttempts = record.wrongAttempts + wrongAttempts,
                        maxEscalation = maxOf(record.maxEscalation, maxLevel),
                    ),
                )
            }
        }
        AwakeCheck.afterSolved(this, session)
        stopEverything()
    }

    private fun stopEverything() {
        busy = false
        ticker?.cancel()
        ticker = null
        sound.stop()
        vibration.stop()
        volume.restore()
        RingingController.end()
        notificationManager().cancel(Notifications.ID_COME_BACK)
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        val next = queued.removeFirstOrNull()
        if (next != null) {
            busy = true
            scope.launch { begin(next) }
            return
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        // Never leave sound, forced volume, a stale session or a wake lock behind.
        sound.stop()
        vibration.stop()
        volume.restore()
        RingingController.end()
        wakeLock?.let { if (it.isHeld) it.release() }
        scope.cancel()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DespiertaYa:ringing").apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_MS)
        }
    }

    private fun launchScreen() {
        try {
            startActivity(screenIntent(this))
        } catch (_: Exception) {
            // Background activity starts may be blocked; the full-screen notification covers that case.
        }
    }

    private fun startInForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else {
            0
        }
        ServiceCompat.startForeground(this, Notifications.ID_RINGING, notification, type)
    }

    private fun notificationManager() = getSystemService(NotificationManager::class.java)

    private fun screenPendingIntent(requestCode: Int) = PendingIntent.getActivity(
        this, requestCode, screenIntent(this), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun buildRingingNotification(alarm: AlarmEntity?): Notification {
        val title = alarm?.label?.takeIf { it.isNotBlank() } ?: getString(R.string.ringing_title)
        return NotificationCompat.Builder(this, Notifications.CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(getString(R.string.ringing_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(screenPendingIntent(REQUEST_SCREEN), true)
            .setContentIntent(screenPendingIntent(REQUEST_SCREEN))
            .build()
    }

    private fun buildComeBackNotification(): Notification =
        NotificationCompat.Builder(this, Notifications.CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(getString(R.string.come_back_title))
            .setContentText(getString(R.string.come_back_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(screenPendingIntent(REQUEST_COME_BACK), true)
            .setContentIntent(screenPendingIntent(REQUEST_COME_BACK))
            .build()

    companion object {
        private const val ACTION_START = "com.despiertaya.app.action.START_RINGING"
        private const val ACTION_SOLVED = "com.despiertaya.app.action.SOLVED"
        private const val EXTRA_WRONG_ATTEMPTS = "wrong_attempts"
        private const val TICK_MS = 250L
        private const val MAX_CALL_PAUSE_MS = 30 * 60_000L
        private const val RETURN_AFTER_MS = 2_000L
        private const val REMINDER_EVERY_MS = 10_000L
        private const val WAKE_LOCK_MS = 3L * 60 * 60 * 1000
        private const val REQUEST_SCREEN = 10
        private const val REQUEST_COME_BACK = 11

        fun start(context: Context, ring: AlarmIntents.Ring) {
            val intent = Intent(context, RingingService::class.java).setAction(ACTION_START).putRing(ring)
            ContextCompat.startForegroundService(context, intent)
        }

        /** Called by the ringing screen once every challenge step is complete. */
        fun solved(context: Context, wrongAttempts: Int) {
            val intent = Intent(context, RingingService::class.java)
                .setAction(ACTION_SOLVED)
                .putExtra(EXTRA_WRONG_ATTEMPTS, wrongAttempts)
            context.startService(intent)
        }

        fun screenIntent(context: Context): Intent = Intent(context, RingingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}
