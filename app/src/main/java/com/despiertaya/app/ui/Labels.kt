package com.despiertaya.app.ui

import androidx.annotation.StringRes
import com.despiertaya.app.R
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.math.Difficulty

@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.BRUTAL -> R.string.difficulty_brutal
}

@StringRes
fun ChallengeType.labelRes(): Int = when (this) {
    ChallengeType.MATH -> R.string.challenge_math
    ChallengeType.PHOTO -> R.string.challenge_photo
    ChallengeType.BOTH -> R.string.challenge_both
}

@StringRes
fun PhotoStrictness.labelRes(): Int = when (this) {
    PhotoStrictness.LENIENT -> R.string.strictness_lenient
    PhotoStrictness.NORMAL -> R.string.strictness_normal
    PhotoStrictness.STRICT -> R.string.strictness_strict
    PhotoStrictness.VERY_STRICT -> R.string.strictness_very_strict
}
