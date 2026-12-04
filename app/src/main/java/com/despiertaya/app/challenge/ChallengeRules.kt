package com.despiertaya.app.challenge

import com.despiertaya.app.challenge.math.Difficulty

enum class ChallengeStep { MATH, PHOTO, QR, AUDIO }

/** What the ringing screen will ask for, after applying punishment and fallbacks. */
data class ChallengePlan(
    val steps: List<ChallengeStep>,
    val difficulty: Difficulty,
    val mathOperations: Int,
    val photoStrictness: PhotoStrictness,
)

fun Difficulty.harder(): Difficulty = Difficulty.entries[(ordinal + 1).coerceAtMost(Difficulty.entries.lastIndex)]

fun PhotoStrictness.stricter(): PhotoStrictness =
    PhotoStrictness.entries[(ordinal + 1).coerceAtMost(PhotoStrictness.entries.lastIndex)]

object ChallengeRules {
    /** Extra operations for the alarm after a failed awake check. */
    const val PUNISHMENT_EXTRA_OPERATIONS = 2

    /** Failed photo or QR attempts after which "I can't reach the spot" is offered. */
    const val PHOTO_ATTEMPTS_BEFORE_ESCAPE = 5

    fun canEscapePhoto(failedAttempts: Int): Boolean = failedAttempts >= PHOTO_ATTEMPTS_BEFORE_ESCAPE

    /**
     * Replacement for a photo step that cannot be matched (away from home, spot changed): math one
     * level harder with more operations, so escaping is never the easy way out.
     */
    fun photoEscape(plan: ChallengePlan): ChallengePlan = plan.copy(
        steps = plan.steps.map { ChallengeStep.MATH },
        difficulty = plan.difficulty.harder(),
        mathOperations = plan.mathOperations + PUNISHMENT_EXTRA_OPERATIONS,
    )

    /**
     * @param photoAvailable false when the camera permission, the camera or the reference photo is
     *   missing. The photo step is then replaced by math so the alarm can always be stopped.
     * @param qrAvailable the same for the QR step (camera plus a registered code).
     * @param screenReader a screen reader (TalkBack) is on: camera steps become the audio challenge,
     *   which a blind user can complete.
     */
    fun plan(
        type: ChallengeType,
        difficulty: Difficulty,
        operations: Int,
        strictness: PhotoStrictness,
        punished: Boolean,
        photoAvailable: Boolean,
        qrAvailable: Boolean = false,
        screenReader: Boolean = false,
    ): ChallengePlan {
        val camera = if (screenReader) ChallengeStep.AUDIO else null
        val steps = when (type) {
            ChallengeType.MATH -> listOf(ChallengeStep.MATH)
            ChallengeType.AUDIO -> listOf(ChallengeStep.AUDIO)
            ChallengeType.PHOTO -> listOf(camera ?: if (photoAvailable) ChallengeStep.PHOTO else ChallengeStep.MATH)
            ChallengeType.QR -> listOf(camera ?: if (qrAvailable) ChallengeStep.QR else ChallengeStep.MATH)
            ChallengeType.BOTH -> when {
                camera != null -> listOf(ChallengeStep.MATH, camera)
                photoAvailable -> listOf(ChallengeStep.MATH, ChallengeStep.PHOTO)
                else -> listOf(ChallengeStep.MATH)
            }
        }
        val baseOperations = operations.coerceAtLeast(1)
        return if (punished) {
            ChallengePlan(steps, difficulty.harder(), baseOperations + PUNISHMENT_EXTRA_OPERATIONS, strictness.stricter())
        } else {
            ChallengePlan(steps, difficulty, baseOperations, strictness)
        }
    }
}
