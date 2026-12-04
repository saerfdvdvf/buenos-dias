package com.despiertaya.app.challenge

import com.despiertaya.app.challenge.math.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Test

class ChallengeRulesTest {

    private fun plan(
        type: ChallengeType = ChallengeType.MATH,
        difficulty: Difficulty = Difficulty.MEDIUM,
        operations: Int = 3,
        strictness: PhotoStrictness = PhotoStrictness.NORMAL,
        punished: Boolean = false,
        photoAvailable: Boolean = true,
    ) = ChallengeRules.plan(type, difficulty, operations, strictness, punished, photoAvailable)

    @Test
    fun mathAlarmHasOnlyAMathStep() {
        assertEquals(listOf(ChallengeStep.MATH), plan(ChallengeType.MATH).steps)
    }

    @Test
    fun photoAlarmHasOnlyAPhotoStep() {
        assertEquals(listOf(ChallengeStep.PHOTO), plan(ChallengeType.PHOTO).steps)
    }

    @Test
    fun bothMeansMathThenPhoto() {
        assertEquals(listOf(ChallengeStep.MATH, ChallengeStep.PHOTO), plan(ChallengeType.BOTH).steps)
    }

    @Test
    fun photoFallsBackToMathWhenPhotoIsUnavailable() {
        assertEquals(listOf(ChallengeStep.MATH), plan(ChallengeType.PHOTO, photoAvailable = false).steps)
        assertEquals(listOf(ChallengeStep.MATH), plan(ChallengeType.BOTH, photoAvailable = false).steps)
    }

    @Test
    fun notPunishedKeepsTheAlarmSettings() {
        val p = plan(difficulty = Difficulty.HARD, operations = 4, strictness = PhotoStrictness.LENIENT)
        assertEquals(Difficulty.HARD, p.difficulty)
        assertEquals(4, p.mathOperations)
        assertEquals(PhotoStrictness.LENIENT, p.photoStrictness)
    }

    @Test
    fun punishedAlarmIsOneLevelHarderWithMoreOperationsAndStricterPhoto() {
        val p = plan(difficulty = Difficulty.MEDIUM, operations = 3, strictness = PhotoStrictness.NORMAL, punished = true)
        assertEquals(Difficulty.HARD, p.difficulty)
        assertEquals(5, p.mathOperations)
        assertEquals(PhotoStrictness.STRICT, p.photoStrictness)
    }

    @Test
    fun maximumLevelsStayAtMaximumWhenPunished() {
        val p = plan(difficulty = Difficulty.BRUTAL, strictness = PhotoStrictness.VERY_STRICT, punished = true)
        assertEquals(Difficulty.BRUTAL, p.difficulty)
        assertEquals(PhotoStrictness.VERY_STRICT, p.photoStrictness)
    }

    @Test
    fun harderAndStricterStepOneLevel() {
        assertEquals(Difficulty.MEDIUM, Difficulty.EASY.harder())
        assertEquals(Difficulty.BRUTAL, Difficulty.HARD.harder())
        assertEquals(PhotoStrictness.NORMAL, PhotoStrictness.LENIENT.stricter())
    }

    @Test
    fun alwaysAtLeastOneOperation() {
        assertEquals(1, plan(operations = 0).mathOperations)
    }

    @Test
    fun photoEscapeIsOfferedOnlyAfterSeveralFailedAttempts() {
        assertEquals(false, ChallengeRules.canEscapePhoto(ChallengeRules.PHOTO_ATTEMPTS_BEFORE_ESCAPE - 1))
        assertEquals(true, ChallengeRules.canEscapePhoto(ChallengeRules.PHOTO_ATTEMPTS_BEFORE_ESCAPE))
    }

    @Test
    fun escapingThePhotoGivesHarderMathWithMoreOperations() {
        val escaped = ChallengeRules.photoEscape(plan(ChallengeType.PHOTO, Difficulty.MEDIUM, operations = 3))
        assertEquals(Difficulty.HARD, escaped.difficulty)
        assertEquals(5, escaped.mathOperations)
    }

    @Test
    fun qrAlarmScansItsCodeAndFallsBackToMath() {
        assertEquals(listOf(ChallengeStep.QR), ChallengeRules.plan(ChallengeType.QR, Difficulty.MEDIUM, 3, PhotoStrictness.NORMAL, false, photoAvailable = false, qrAvailable = true).steps)
        assertEquals(listOf(ChallengeStep.MATH), ChallengeRules.plan(ChallengeType.QR, Difficulty.MEDIUM, 3, PhotoStrictness.NORMAL, false, photoAvailable = true, qrAvailable = false).steps)
    }

    @Test
    fun audioAlarmHasAnAudioStep() {
        assertEquals(listOf(ChallengeStep.AUDIO), plan(ChallengeType.AUDIO).steps)
    }

    @Test
    fun screenReaderUsersGetAudioInsteadOfCameraSteps() {
        fun steps(type: ChallengeType) =
            ChallengeRules.plan(type, Difficulty.MEDIUM, 3, PhotoStrictness.NORMAL, false, true, true, screenReader = true).steps
        assertEquals(listOf(ChallengeStep.AUDIO), steps(ChallengeType.PHOTO))
        assertEquals(listOf(ChallengeStep.AUDIO), steps(ChallengeType.QR))
        assertEquals(listOf(ChallengeStep.MATH, ChallengeStep.AUDIO), steps(ChallengeType.BOTH))
        assertEquals(listOf(ChallengeStep.MATH), steps(ChallengeType.MATH))
    }
}
