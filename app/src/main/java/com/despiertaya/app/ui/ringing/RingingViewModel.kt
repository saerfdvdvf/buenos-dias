package com.despiertaya.app.ui.ringing

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.alarm.RingingSession
import com.despiertaya.app.challenge.ChallengeRules
import com.despiertaya.app.challenge.ChallengeStep
import com.despiertaya.app.challenge.audio.AudioSession
import com.despiertaya.app.challenge.math.MathGenerator
import com.despiertaya.app.challenge.math.MathSession
import com.despiertaya.app.challenge.photo.BitmapFingerprints
import com.despiertaya.app.challenge.photo.Fingerprint
import com.despiertaya.app.challenge.photo.ImageComparator
import com.despiertaya.app.container
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Progress through the challenge steps, kept across configuration changes. */
class RingingViewModel(app: Application) : AndroidViewModel(app) {
    private var key = -1L
    private var session: RingingSession? = null
    private val steps = mutableListOf<ChallengeStep>()
    private val mathSessions = mutableMapOf<Int, MathSession>()
    private val audioSessions = mutableMapOf<Int, AudioSession>()

    var stepIndex by mutableIntStateOf(0)
        private set
    var reference by mutableStateOf<Fingerprint?>(null)
        private set

    var photoFailures by mutableIntStateOf(0)
        private set

    /** Indices of math steps that replace a photo or code the user could not match: harder math. */
    private val escapedSteps = mutableSetOf<Int>()

    /** Bumped when the step list changes so the screen recomposes. */
    var revision by mutableIntStateOf(0)
        private set

    val wrongAttempts: Int
        get() = mathSessions.values.sumOf { it.wrongAttempts } + audioSessions.values.sumOf { it.wrongAttempts } + photoFailures

    /** Code registered for the QR step. */
    val qrCode: String? get() = session?.alarm?.qrCode
    val currentStep: ChallengeStep? get() = steps.getOrNull(stepIndex)
    val stepCount: Int get() = steps.size

    fun bind(s: RingingSession) {
        if (key == s.startedAt) return
        key = s.startedAt
        session = s
        steps.clear()
        steps.addAll(s.plan.steps)
        mathSessions.clear()
        audioSessions.clear()
        escapedSteps.clear()
        photoFailures = 0
        stepIndex = 0
        reference = null
        if (ChallengeStep.PHOTO in steps) loadReference(s)
    }

    private fun loadReference(s: RingingSession) = viewModelScope.launch {
        val fingerprint = withContext(Dispatchers.IO) {
            val bitmap = getApplication<Application>().container.photos.load(s.alarm.referencePhoto) ?: return@withContext null
            try {
                BitmapFingerprints.fingerprint(bitmap)
            } finally {
                bitmap.recycle()
            }
        }
        // A missing, unreadable or featureless reference could never be matched.
        if (fingerprint == null || !ImageComparator.hasEnoughDetail(fingerprint)) stepUnavailable(ChallengeStep.PHOTO) else reference = fingerprint
    }

    fun mathForCurrentStep(): MathSession {
        val base = session!!.plan
        val plan = if (stepIndex in escapedSteps) ChallengeRules.photoEscape(base) else base
        return mathSessions.getOrPut(stepIndex) { MathSession(MathGenerator(), plan.difficulty, plan.mathOperations) }
    }

    fun audioForCurrentStep(): AudioSession {
        val plan = session!!.plan
        return audioSessions.getOrPut(stepIndex) { AudioSession(Random.Default, plan.difficulty, plan.mathOperations) }
    }

    /** "I can't reach the spot": harder math replaces the photo or QR step. */
    fun escapeCamera() {
        val step = currentStep?.takeIf { it == ChallengeStep.PHOTO || it == ChallengeStep.QR } ?: return
        escapedSteps += stepIndex
        stepUnavailable(step)
    }

    /** A wrong photo or a wrong code. */
    fun photoFailed() {
        photoFailures++
    }

    fun photoUnavailable() = stepUnavailable(ChallengeStep.PHOTO)
    fun qrUnavailable() = stepUnavailable(ChallengeStep.QR)
    fun audioUnavailable() = stepUnavailable(ChallengeStep.AUDIO)

    /** Camera, code, reference or speech unusable: math replaces the step so the alarm can be stopped. */
    private fun stepUnavailable(step: ChallengeStep) {
        val index = steps.indexOf(step)
        if (index < 0) return
        steps[index] = ChallengeStep.MATH
        mathSessions.remove(index)
        revision++
    }

    /** Returns true when every step is done. */
    fun completeStep(): Boolean {
        stepIndex++
        return stepIndex >= steps.size
    }
}
