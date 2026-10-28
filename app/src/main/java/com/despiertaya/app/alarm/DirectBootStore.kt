package com.despiertaya.app.alarm

import android.content.Context
import android.os.UserManager

/**
 * Copy of the next ring times in device-protected storage. After a reboot the phone can stay locked
 * (for example after a night-time system update); until the first unlock the database is
 * unreadable, so alarms are re-armed and rung from this copy.
 */
object DirectBootStore {
    private const val PREFS = "direct_boot"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_RANG = "rang_while_locked"

    private fun prefs(context: Context) =
        context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isUnlocked(context: Context): Boolean = context.getSystemService(UserManager::class.java).isUserUnlocked

    fun save(context: Context, entries: List<BootBackupEntry>) {
        prefs(context).edit().putString(KEY_ENTRIES, BootBackupCodec.encode(entries)).apply()
    }

    fun load(context: Context): List<BootBackupEntry> = BootBackupCodec.decode(prefs(context).getString(KEY_ENTRIES, "").orEmpty())

    fun entry(context: Context, alarmId: Long): BootBackupEntry? = load(context).firstOrNull { it.alarmId == alarmId }

    /** Alarms that rang before the first unlock; one-shot ones are disabled once the database is readable. */
    fun markRang(context: Context, alarmId: Long) {
        val rang = prefs(context).getStringSet(KEY_RANG, emptySet()).orEmpty() + alarmId.toString()
        prefs(context).edit().putStringSet(KEY_RANG, rang).apply()
    }

    fun takeRang(context: Context): List<Long> {
        val rang = prefs(context).getStringSet(KEY_RANG, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }
        prefs(context).edit().remove(KEY_RANG).apply()
        return rang
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
