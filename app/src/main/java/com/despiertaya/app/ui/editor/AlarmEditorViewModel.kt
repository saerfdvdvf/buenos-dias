package com.despiertaya.app.ui.editor

import android.content.ContentResolver
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.db.ProfileEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorUi(
    val draft: AlarmEntity? = null,
    val profiles: List<ProfileEntity> = emptyList(),
    val isNew: Boolean = true,
)

class AlarmEditorViewModel(
    private val c: AppContainer,
    private val alarmId: Long,
    private val preferredProfileId: Long?,
    private val defaultProfileName: String,
) : ViewModel() {

    private val _ui = MutableStateFlow(EditorUi())
    val ui: StateFlow<EditorUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val profiles = c.alarms.ensureDefaultProfile(defaultProfileName)
            val existing = if (alarmId > 0) c.alarms.alarm(alarmId) else null
            val profileId = preferredProfileId?.takeIf { id -> profiles.any { it.id == id } } ?: profiles.first().id
            val draft = existing ?: AlarmEntity(hour = 7, minute = 0, profileId = profileId)
            _ui.value = EditorUi(draft, profiles, existing == null)
        }
    }

    fun update(transform: (AlarmEntity) -> AlarmEntity) {
        _ui.update { state -> state.copy(draft = state.draft?.let(transform)) }
    }

    /** Saves and reschedules. Returns the alarm id. */
    suspend fun save(): Long {
        val draft = _ui.value.draft ?: return -1
        val clean = draft.copy(
            label = draft.label.trim().take(AlarmRepository.MAX_LABEL),
            mathOperations = draft.mathOperations.coerceIn(MIN_OPERATIONS, MAX_OPERATIONS),
            awakeCheckDelayMinutes = draft.awakeCheckDelayMinutes.coerceIn(MIN_AWAKE_DELAY, MAX_AWAKE_DELAY),
            enabled = true,
        )
        val id = c.alarms.save(clean)
        _ui.update { it.copy(draft = clean.copy(id = id), isNew = false) }
        c.scheduler.rescheduleAll()
        cleanUpPhotos()
        return id
    }

    fun saveAndTest() = viewModelScope.launch {
        val id = save()
        if (id > 0) c.scheduler.scheduleTest(id)
    }

    fun delete(onDone: () -> Unit) = viewModelScope.launch {
        val draft = _ui.value.draft ?: return@launch
        if (draft.id > 0) {
            c.scheduler.cancel(draft.id)
            c.alarms.delete(draft.id)
            c.photos.delete(draft.referencePhoto)
            c.scheduler.rescheduleAll()
        }
        onDone()
    }

    /** Stores a new reference photo (app-private storage only) and points the draft at it. */
    suspend fun setReferencePhoto(bitmap: Bitmap) {
        val name = withContext(Dispatchers.IO) { c.photos.save(bitmap) }
        update { it.copy(referencePhoto = name) }
    }

    fun removeReferencePhoto() = update { it.copy(referencePhoto = null) }

    /** Deletes photo files no saved alarm points to (replaced, removed or never saved). */
    private fun cleanUpPhotos() {
        CoroutineScope(Dispatchers.IO).launch {
            c.photos.deleteAllExcept(c.alarms.referencePhotos())
        }
    }

    override fun onCleared() {
        cleanUpPhotos()
        super.onCleared()
    }

    /** Keeps read access to a user-picked audio file across reboots. */
    fun setCustomSound(resolver: ContentResolver, uri: Uri) {
        runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        update { it.copy(sound = AlarmSound.CUSTOM, customSoundUri = uri.toString(), customSoundName = name?.take(80)) }
    }

    companion object {
        const val MIN_OPERATIONS = 1
        const val MAX_OPERATIONS = 10
        const val MIN_AWAKE_DELAY = 1
        const val MAX_AWAKE_DELAY = 30
    }
}
